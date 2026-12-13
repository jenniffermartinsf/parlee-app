package com.parlee.app.data

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.parlee.app.data.ai.FairJudge
import com.parlee.app.data.ai.JudgeContext
import com.parlee.app.data.house.PointsMath
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.HistoryEntity
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.SwapProposal
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.data.model.WeekEntity
import com.parlee.app.data.remote.OpenMeteoApi
import com.parlee.app.data.remote.toChore
import com.parlee.app.data.remote.toHistory
import com.parlee.app.data.remote.toMap
import com.parlee.app.data.remote.toResident
import com.parlee.app.data.remote.toWeek
import com.parlee.app.data.week.WeekClosing
import com.parlee.app.data.week.WeekReferee
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * Ação que precisa do servidor e está sem internet. A mensagem vai direto para a tela
 * (padrão: fechar a semana; conta e casa usam [AuthErrors.NETWORK]).
 */
class OfflineException(message: String = CLOSE_WEEK_OFFLINE) : IllegalStateException(message) {
    companion object {
        const val CLOSE_WEEK_OFFLINE = "Conecte-se para fechar a semana."
    }
}

/** A moradora tem conta ligada: quem sai da casa é a própria pessoa, pelo app. */
class ResidentHasAccountException : IllegalStateException("Essa moradora tem conta. Ela mesma precisa sair da casa pelo app.")

/**
 * A casa [houseId] no Firestore, fonte única da verdade. Os `Flow` vêm de snapshot listeners
 * (com o cache offline do SDK). Escritas que precisam funcionar offline (concluir tarefa,
 * editar a casa, prêmio) não esperam o servidor: o SDK guarda e sincroniza depois.
 * Cada escrita segue `firestore.rules` (ver `firestore-tests/rules.test.mjs`).
 */
class ParleeRepository(
    private val firestore: FirebaseFirestore,
    val houseId: String,
    private val judge: FairJudge,
    private val weatherApi: OpenMeteoApi,
    private val weatherCity: String,
    private val latitude: Double,
    private val longitude: Double,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val houseRef = firestore.collection(HOUSES).document(houseId)
    private val residentsRef = houseRef.collection(RESIDENTS)
    private val choresRef = houseRef.collection(CHORES)
    private val weeksRef = houseRef.collection(WEEKS)
    private val historyRef = houseRef.collection(HISTORY)

    val residents: Flow<List<ResidentEntity>> = residentsRef.observe { it.toResident() }
        .map { list -> list.sortedWith(compareByDescending<ResidentEntity> { it.weeklyPoints }.thenBy { it.name }) }

    val chores: Flow<List<ChoreEntity>> = choresRef.observe { it.toChore() }
        .map { list ->
            list.sortedWith(compareBy<ChoreEntity> { it.isCompleted }.thenByDescending { it.effortPoints }.thenBy { it.title })
        }

    val history: Flow<List<HistoryEntity>> =
        historyRef.orderBy("completedAt", Query.Direction.DESCENDING).limit(HISTORY_LIMIT).observe { it.toHistory() }

    private val weeks: Flow<List<WeekEntity>> = weeksRef.observe { it.toWeek() }

    /** Semana aberta (sem `closedAt`), a mais recente. */
    val currentWeek: Flow<WeekEntity?> = weeks.map(::openWeekOf)

    /** Semanas fechadas, mais recente primeiro. */
    val closedWeeks: Flow<List<WeekEntity>> =
        weeks.map { list -> list.filter { it.closedAt != null }.sortedByDescending { it.closedAt } }

    /** Último clima válido: o Juiz continua usando-o se a rede cair. */
    @Volatile private var lastWeather: WeatherInfo? = null

    // region Tarefas do dia

    /**
     * Concluir/reabrir num único lote: `isCompleted`, `completedBy`, pontos com `FieldValue.increment`
     * (duas pessoas ao mesmo tempo não se anulam) e a entrada (ou remoção) no histórico.
     * Reabrir desconta de quem ganhou os pontos ([ChoreEntity.completedBy]), mesmo que a tarefa
     * tenha sido reatribuída depois ([PointsMath.pointsChange]).
     */
    suspend fun setChoreCompleted(choreId: String, completed: Boolean) {
        val chore = choresRef.document(choreId).getCacheFirst()?.toChore() ?: return
        if (chore.isCompleted == completed) return
        val change = PointsMath.pointsChange(chore, completed)
        val resident = change?.let { residentsRef.document(it.residentId).getCacheFirst()?.toResident() }
        val batch = firestore.batch().update(
            choresRef.document(choreId),
            mapOf("isCompleted" to completed, "completedBy" to if (completed) resident?.id else null),
        )
        if (change != null && resident != null) {
            batch.update(residentsRef.document(resident.id), "weeklyPoints", FieldValue.increment(change.delta.toLong()))
            if (completed) {
                val entry = HistoryEntity(
                    id = "",
                    choreTitle = chore.title,
                    residentName = resident.name,
                    pointsEarned = chore.effortPoints,
                    completedAt = clock(),
                )
                batch.set(historyRef.document(), entry.toMap())
            } else {
                latestHistory(chore.title, resident.name)?.let { batch.delete(historyRef.document(it.id)) }
            }
        }
        batch.commit().logFailure("concluir tarefa")
    }

    private suspend fun latestHistory(choreTitle: String, residentName: String): HistoryEntity? {
        val query = historyRef.whereEqualTo("choreTitle", choreTitle).whereEqualTo("residentName", residentName)
        // Consulta no cache não falha: volta vazia se a entrada não foi baixada (vai à rede).
        val entries = CacheFirst.read(
            cache = { query.get(Source.CACHE).await().documents.mapNotNull { it.toHistory() }.ifEmpty { null } },
            fallback = { query.get().await().documents.mapNotNull { it.toHistory() } },
        )
        return entries?.maxByOrNull { it.completedAt }
    }

    /** Documento do cache (o listener o mantém atualizado); fora dele, `get()` padrão. */
    private suspend fun DocumentReference.getCacheFirst(): DocumentSnapshot? = CacheFirst.read(
        cache = { get(Source.CACHE).await().takeIf { it.exists() } },
        fallback = { get().await().takeIf { it.exists() } },
    )

    // endregion

    // region Acordo da Semana

    suspend fun setPrize(prize: String) {
        val value = prize.trim().take(60)
        val open = openWeekOf(weeksRef.get().await().documents.mapNotNull { it.toWeek() })
        if (open != null) {
            weeksRef.document(open.id).update("prize", value).logFailure("prêmio")
            return
        }
        // Casa sem semana aberta (não deveria acontecer: createHouse já abre uma).
        val ref = weeksRef.document()
        firestore.batch()
            .set(ref, WeekEntity(id = ref.id, prize = value, startedAt = clock()).toMap())
            .update(houseRef, "currentWeekId", ref.id)
            .commit().logFailure("abrir semana")
    }

    /**
     * Fecha a semana numa transação: grava o resultado, zera os pontos, reabre as tarefas,
     * abre a próxima semana com o mesmo prêmio e aponta `currentWeekId` para ela.
     * Sem internet lança [OfflineException]. Se outro celular já fechou (mesmo que já tenha
     * aberto a próxima), devolve a semana que ele fechou, sem fechar de novo ([WeekClosing]).
     *
     * Transação do SDK não faz consulta: as listas de moradoras e tarefas são lidas antes dela
     * (depois do resumo do Juiz, para a janela ser uma ida ao servidor, não os segundos do Gemini).
     * O que for criado nessa janela é pego logo depois do commit: a lista é relida do servidor e
     * quem ficou de fora é zerado/reaberto ([WeekClosing.residentsLeftOut], [WeekClosing.choresLeftOut]).
     */
    suspend fun closeWeek(): WeekEntity = offlineAware {
        // Leituras do servidor: com dado de cache, dois celulares poderiam fechar placares diferentes.
        val preview = residentsRef.get(Source.SERVER).await().documents.mapNotNull { it.toResident() }
        val previewWeek = openWeekOf(weeksRef.get(Source.SERVER).await().documents.mapNotNull { it.toWeek() })
        val previewResult = WeekReferee.judge(preview)
        // Rede fora da transação: o Gemini pode levar alguns segundos (e a transação pode repetir).
        val recap = judge.weekRecap(previewResult, previewWeek?.prize.orEmpty(), preview)
        // Listas relidas depois do Gemini. Todas as tarefas: a transação relê cada uma
        // (uma concluída depois desta leitura também reabre).
        val residentIds = residentsRef.get(Source.SERVER).await().documents.map { it.id }.toSet()
        val choreIds = choresRef.get(Source.SERVER).await().documents.map { it.id }.toSet()

        val closing = firestore.runTransaction { tx ->
            val houseSnap = tx.get(houseRef)
            val currentWeekId = houseSnap.getString("currentWeekId")
            val openSnap = currentWeekId?.let { tx.get(weeksRef.document(it)) }
            val open = openSnap?.toWeek()
            WeekClosing.alreadyClosedWeekId(currentWeekId, open?.closedAt != null, previewWeek?.id)?.let { id ->
                // Outro celular fechou: devolve a semana que ele fechou, sem gravar nada.
                val closedByOther = if (id == open?.id) open else tx.get(weeksRef.document(id)).toWeek()
                if (closedByOther != null) return@runTransaction Closing(closedByOther, wrote = false)
            }

            val residents = residentIds.mapNotNull { tx.get(residentsRef.document(it)).toResident() }
            val choresToReopen = WeekClosing.choresToReopen(choreIds.mapNotNull { tx.get(choresRef.document(it)).toChore() })
            val result = WeekReferee.judge(residents)
            val prize = open?.prize ?: previewWeek?.prize.orEmpty()
            val message = if (result == previewResult) recap else WeekReferee.defaultMessage(result, prize)
            val now = clock()

            val closedRef = open?.let { weeksRef.document(it.id) } ?: weeksRef.document()
            val closed = (open ?: WeekEntity(id = closedRef.id, prize = prize, startedAt = now)).copy(
                closedAt = now,
                outcome = result.outcome.name,
                winnerNames = WeekReferee.joinNames(result.winners).ifBlank { null },
                payerNames = WeekReferee.joinNames(result.payers).ifBlank { null },
                leaderPoints = result.leaderPoints,
                gapPoints = result.gapPoints,
                message = message,
            )
            val nextRef = weeksRef.document()
            tx.set(closedRef, closed.toMap())
            residents.forEach { tx.update(residentsRef.document(it.id), "weeklyPoints", 0) }
            choresToReopen.forEach {
                tx.update(choresRef.document(it), mapOf("isCompleted" to false, "completedBy" to null))
            }
            tx.set(nextRef, WeekEntity(id = nextRef.id, prize = prize, startedAt = now).toMap())
            tx.update(houseRef, "currentWeekId", nextRef.id)
            Closing(closed, wrote = true)
        }.await()
        if (closing.wrote) {
            // A semana já fechou: falha aqui só vai para o log, para a tela não dizer que não fechou.
            try {
                resetLeftOut(residentIds, choreIds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Falha ao zerar quem ficou fora do fechamento", e)
            }
        }
        closing.week
    }

    private class Closing(val week: WeekEntity, val wrote: Boolean)

    /** Zera moradoras e reabre tarefas criadas entre a leitura das listas e o commit do fechamento. */
    private suspend fun resetLeftOut(residentIds: Set<String>, choreIds: Set<String>) {
        val residents = WeekClosing.residentsLeftOut(
            residentIds,
            residentsRef.get(Source.SERVER).await().documents.mapNotNull { it.toResident() },
        )
        val chores = WeekClosing.choresLeftOut(
            choreIds,
            choresRef.get(Source.SERVER).await().documents.mapNotNull { it.toChore() },
        )
        if (residents.isEmpty() && chores.isEmpty()) return
        val batch = firestore.batch()
        residents.forEach { batch.update(residentsRef.document(it), "weeklyPoints", 0) }
        chores.forEach { batch.update(choresRef.document(it), mapOf("isCompleted" to false, "completedBy" to null)) }
        batch.commit().await()
    }

    fun setWeekPaid(weekId: String, paid: Boolean) {
        weeksRef.document(weekId).update("isPaid", paid).logFailure("prêmio pago")
    }

    // endregion

    // region Casa (CRUD)

    /** `id` vazio = moradora nova. Na edição, só nome e cor mudam (pontos e conta ficam). */
    fun saveResident(resident: ResidentEntity) {
        if (resident.id.isBlank()) {
            val ref = residentsRef.document()
            ref.set(resident.copy(id = ref.id, uid = null).toMap()).logFailure("salvar moradora")
        } else {
            residentsRef.document(resident.id)
                .update(mapOf("name" to resident.name, "colorHex" to resident.avatarColorHex))
                .logFailure("salvar moradora")
        }
    }

    /** Tira a moradora das tarefas e apaga. Quem tem conta sai pela própria conta. */
    suspend fun deleteResident(resident: ResidentEntity) {
        val current = residentsRef.document(resident.id).get().await().toResident() ?: return
        if (current.uid != null) throw ResidentHasAccountException()
        val batch = firestore.batch()
        choresRef.whereEqualTo("assignedResidentId", resident.id).get().await().documents.forEach {
            batch.update(it.reference, "assignedResidentId", null)
        }
        batch.delete(residentsRef.document(resident.id))
        batch.commit().logFailure("apagar moradora")
    }

    /** `id` vazio = tarefa nova. Na edição, `isCompleted` fica como está no servidor. */
    fun saveChore(chore: ChoreEntity) {
        if (chore.id.isBlank()) {
            val ref = choresRef.document()
            ref.set(chore.copy(id = ref.id).toMap()).logFailure("salvar tarefa")
        } else {
            choresRef.document(chore.id).update(
                mapOf(
                    "title" to chore.title,
                    "effortPoints" to chore.effortPoints,
                    "isOutdoor" to chore.isOutdoor,
                    "assignedResidentId" to chore.assignedResidentId,
                    "aiJustification" to chore.aiJustification,
                ),
            ).logFailure("salvar tarefa")
        }
    }

    fun deleteChore(chore: ChoreEntity) {
        choresRef.document(chore.id).delete().logFailure("apagar tarefa")
    }

    // endregion

    // region Clima

    suspend fun fetchWeather(): WeatherState = try {
        val response = weatherApi.forecast(latitude = latitude, longitude = longitude)
        val info = WeatherMapper.map(response, weatherCity)
        lastWeather = info
        WeatherState.Available(info)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        lastWeather?.let { WeatherState.Available(it) }
            ?: WeatherState.Unavailable("Sem conexão: clima indisponível. O resto da casa segue offline.")
    }

    // endregion

    // region Juiz IA

    private suspend fun judgeContext(): JudgeContext = JudgeContext(
        residents = residentsRef.get().await().documents.mapNotNull { it.toResident() },
        pendingChores = choresRef.get().await().documents.mapNotNull { it.toChore() }.filter { !it.isCompleted },
        weather = lastWeather,
        recentHistory = historyRef.whereGreaterThanOrEqualTo("completedAt", clock() - TimeUnit.DAYS.toMillis(7))
            .get().await().documents.mapNotNull { it.toHistory() }.sortedByDescending { it.completedAt },
    )

    suspend fun balanceWeek(): BalancePlan = judge.balance(judgeContext())

    /** Aplica a divisão num lote; ignora tarefas ou moradoras que não existem mais. */
    suspend fun applyPlan(plan: BalancePlan) {
        val choreIds = choresRef.get().await().documents.map { it.id }.toSet()
        val residentIds = residentsRef.get().await().documents.map { it.id }.toSet()
        val batch = firestore.batch()
        plan.assignments
            .filter { it.choreId in choreIds && it.residentId in residentIds }
            .forEach { a ->
                batch.update(
                    choresRef.document(a.choreId),
                    mapOf("assignedResidentId" to a.residentId, "aiJustification" to a.justification),
                )
            }
        batch.commit().logFailure("aplicar divisão")
    }

    suspend fun suggestSwap(choreId: String): SwapProposal? {
        val ctx = judgeContext()
        val chore = ctx.pendingChores.firstOrNull { it.id == choreId } ?: return null
        val requester = ctx.residents.firstOrNull { it.id == chore.assignedResidentId } ?: return null
        return judge.swap(ctx, chore, requester)
    }

    /** Troca em lote: a tarefa dada vai para [SwapOption.withResidentId] e a recebida para quem pediu. */
    suspend fun applySwap(option: SwapOption) {
        val given = choresRef.document(option.givenChoreId).get().await().toChore() ?: return
        val requesterId = given.assignedResidentId
        val batch = firestore.batch().update(
            choresRef.document(given.id),
            mapOf("assignedResidentId" to option.withResidentId, "aiJustification" to option.justification),
        )
        option.receivedChoreId
            ?.let { choresRef.document(it).get().await() }
            ?.takeIf { it.exists() }
            ?.let { received ->
                batch.update(
                    received.reference,
                    mapOf("assignedResidentId" to requesterId, "aiJustification" to "Troca justa: ${option.justification}"),
                )
            }
        batch.commit().logFailure("trocar tarefa")
    }

    // endregion

    private fun openWeekOf(weeks: List<WeekEntity>): WeekEntity? =
        weeks.filter { it.closedAt == null }.maxByOrNull { it.startedAt }

    private fun <T : Any> Query.observe(parse: (DocumentSnapshot) -> T?): Flow<List<T>> = callbackFlow {
        val registration = addSnapshotListener { snapshot: QuerySnapshot?, error ->
            if (error != null) {
                // Sem acesso (saiu da casa) ou erro do servidor: lista vazia em vez de travar a tela.
                Log.w(TAG, "Falha ao observar a casa", error)
                trySend(emptyList())
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.mapNotNull(parse).orEmpty())
        }
        awaitClose { registration.remove() }
    }

    private fun <T : Any> CollectionReference.observe(parse: (DocumentSnapshot) -> T?): Flow<List<T>> =
        (this as Query).observe(parse)

    /** Sem esperar o servidor (funciona offline); falha de regra só vai para o log. */
    private fun Task<*>.logFailure(what: String) {
        addOnFailureListener { Log.w(TAG, "Falha ao gravar ($what)", it) }
    }

    private suspend fun <T> offlineAware(block: suspend () -> T): T = try {
        block()
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) throw OfflineException()
        throw e
    }

    private companion object {
        const val TAG = "Parlee"
        const val HISTORY_LIMIT = 200L
        const val HOUSES = "houses"
        const val RESIDENTS = "residents"
        const val CHORES = "chores"
        const val WEEKS = "weeks"
        const val HISTORY = "history"
    }
}
