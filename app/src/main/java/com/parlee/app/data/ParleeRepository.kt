package com.parlee.app.data

import androidx.room.withTransaction
import com.parlee.app.data.ai.FairJudge
import com.parlee.app.data.ai.JudgeContext
import com.parlee.app.data.local.ChoreEntity
import com.parlee.app.data.local.HistoryEntity
import com.parlee.app.data.local.ParleeDatabase
import com.parlee.app.data.local.ResidentEntity
import com.parlee.app.data.local.SeedData
import com.parlee.app.data.local.WeekEntity
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.SwapProposal
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.data.remote.OpenMeteoApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

/** Fonte única da verdade: o Room manda; rede e IA só alimentam o banco. */
class ParleeRepository(
    private val db: ParleeDatabase,
    private val weatherApi: OpenMeteoApi,
    private val judge: FairJudge,
    private val weatherCity: String,
    private val latitude: Double,
    private val longitude: Double,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val residentDao = db.residentDao()
    private val choreDao = db.choreDao()
    private val historyDao = db.historyDao()
    private val weekDao = db.weekDao()

    val residents: Flow<List<ResidentEntity>> = residentDao.observeAll()
    val chores: Flow<List<ChoreEntity>> = choreDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val currentWeek: Flow<WeekEntity?> = weekDao.observeCurrent()
    val closedWeeks: Flow<List<WeekEntity>> = weekDao.observeClosed()

    /** Último clima válido: o Juiz continua usando-o se a rede cair. */
    @Volatile private var lastWeather: WeatherInfo? = null

    suspend fun seedIfEmpty() = db.withTransaction {
        if (residentDao.count() > 0) return@withTransaction
        val ids = residentDao.insertAll(SeedData.residents).map { it.toInt() }
        choreDao.insertAll(SeedData.chores(ids))
        historyDao.insertAll(SeedData.history(clock()))
    }

    // region Tarefas do dia

    suspend fun setChoreCompleted(choreId: Int, completed: Boolean) = db.withTransaction {
        val chore = choreDao.getById(choreId) ?: return@withTransaction
        if (chore.isCompleted == completed) return@withTransaction
        val resident = chore.assignedResidentId?.let { residentDao.getById(it) }
        choreDao.update(chore.copy(isCompleted = completed))
        if (resident == null) return@withTransaction
        if (completed) {
            residentDao.addPoints(resident.id, chore.effortPoints)
            historyDao.insert(HistoryEntity(choreTitle = chore.title, residentName = resident.name, pointsEarned = chore.effortPoints, completedAt = clock()))
        } else {
            residentDao.addPoints(resident.id, -chore.effortPoints)
            historyDao.deleteLatest(chore.title, resident.name)
        }
    }

    // endregion

    // region Acordo da Semana

    /** Garante que exista uma semana aberta (instalações antigas ou primeira abertura). */
    suspend fun ensureOpenWeek() = db.withTransaction {
        if (weekDao.getCurrent() == null) weekDao.upsert(WeekEntity(startedAt = clock()))
    }

    suspend fun setPrize(prize: String) = db.withTransaction {
        val week = weekDao.getCurrent() ?: WeekEntity(startedAt = clock())
        weekDao.upsert(week.copy(prize = prize.trim().take(60)))
    }

    /**
     * Fecha a semana: calcula o resultado, pede a frase ao Juiz (Gemini ou offline),
     * guarda no histórico, zera o placar, reabre as tarefas e abre a próxima semana
     * mantendo o mesmo prêmio combinado. Devolve a semana fechada.
     */
    suspend fun closeWeek(): WeekEntity {
        val residents = residentDao.getAll()
        val open = weekDao.getCurrent() ?: WeekEntity(startedAt = clock())
        val result = WeekReferee.judge(residents)
        // Rede fora da transação: o Gemini pode levar alguns segundos.
        val message = judge.weekRecap(result, open.prize, residents)
        return db.withTransaction {
            val closed = open.copy(
                closedAt = clock(),
                outcome = result.outcome.name,
                winnerNames = WeekReferee.joinNames(result.winners).ifBlank { null },
                payerNames = WeekReferee.joinNames(result.payers).ifBlank { null },
                leaderPoints = result.leaderPoints,
                gapPoints = result.gapPoints,
                message = message,
            )
            val id = weekDao.upsert(closed).toInt().takeIf { it > 0 } ?: closed.id
            residentDao.resetPoints()
            choreDao.resetCompletion()
            weekDao.upsert(WeekEntity(prize = open.prize, startedAt = clock()))
            weekDao.getById(id) ?: closed.copy(id = id)
        }
    }

    suspend fun setWeekPaid(weekId: Int, paid: Boolean) = weekDao.setPaid(weekId, paid)

    // endregion

    // region Casa (CRUD)

    suspend fun saveResident(resident: ResidentEntity) {
        residentDao.upsert(resident)
    }

    /** Garante que quem criou a conta também é morador da casa. */
    suspend fun ensureResident(name: String, colorHex: String) = db.withTransaction {
        if (residentDao.getAll().none { it.name.equals(name, ignoreCase = true) }) {
            residentDao.upsert(ResidentEntity(name = name, avatarColorHex = colorHex))
        }
    }

    suspend fun deleteResident(resident: ResidentEntity) = db.withTransaction {
        choreDao.unassignResident(resident.id)
        residentDao.delete(resident)
    }

    suspend fun saveChore(chore: ChoreEntity) {
        choreDao.upsert(chore)
    }

    suspend fun deleteChore(chore: ChoreEntity) = choreDao.delete(chore)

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
        residents = residentDao.getAll(),
        pendingChores = choreDao.getAll().filter { !it.isCompleted },
        weather = lastWeather,
        recentHistory = historyDao.getSince(clock() - TimeUnit.DAYS.toMillis(7)),
    )

    suspend fun balanceWeek(): BalancePlan = judge.balance(judgeContext())

    suspend fun applyPlan(plan: BalancePlan) = db.withTransaction {
        plan.assignments.forEach { a ->
            val chore = choreDao.getById(a.choreId) ?: return@forEach
            if (residentDao.getById(a.residentId) == null) return@forEach
            choreDao.update(chore.copy(assignedResidentId = a.residentId, aiJustification = a.justification))
        }
    }

    suspend fun suggestSwap(choreId: Int): SwapProposal? {
        val ctx = judgeContext()
        val chore = ctx.pendingChores.firstOrNull { it.id == choreId } ?: return null
        val requester = ctx.residents.firstOrNull { it.id == chore.assignedResidentId } ?: return null
        return judge.swap(ctx, chore, requester)
    }

    suspend fun applySwap(option: SwapOption) = db.withTransaction {
        val given = choreDao.getById(option.givenChoreId) ?: return@withTransaction
        val requesterId = given.assignedResidentId
        choreDao.update(given.copy(assignedResidentId = option.withResidentId, aiJustification = option.justification))
        option.receivedChoreId?.let { choreDao.getById(it) }?.let { received ->
            choreDao.update(received.copy(assignedResidentId = requesterId, aiJustification = "Troca justa: ${option.justification}"))
        }
    }

    // endregion
}
