package com.parlee.app.data.house

import android.util.Log
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.parlee.app.data.ServerCalls
import com.parlee.app.data.model.House
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.UserProfile
import com.parlee.app.data.model.WeekEntity
import com.parlee.app.data.remote.toHouse
import com.parlee.app.data.remote.toMap
import com.parlee.app.data.remote.toResident
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * O que a pessoa vê depois de digitar o código: o nome da casa e as moradoras que ainda
 * não têm conta ("Sou a Paloma"). Montado depois de criar o próprio `members/{uid}`.
 */
data class JoinPreview(
    val houseId: String,
    val houseName: String,
    val code: String,
    val unclaimedResidents: List<ResidentEntity>,
    /** Todas as moradoras da casa, inclusive as que já têm conta. */
    val residentCount: Int,
)

/** A moradora escolhida já foi ligada a outra conta enquanto a pessoa decidia. */
class ResidentAlreadyClaimedException : IllegalStateException("Essa moradora já entrou com outra conta.")

/** Não achou um código de convite livre em [HouseRepository.MAX_CODE_ATTEMPTS] tentativas. */
class NoFreeInviteCodeException : IllegalStateException("Não deu para gerar o código de convite. Tente de novo.")

/**
 * Casa compartilhada no Firestore: criar, entrar com código, sair e observar.
 * Cada escrita segue `firestore.rules` (ver `firestore-tests/rules.test.mjs`).
 * As ações públicas precisam do servidor e passam por [ServerCalls.withServer]: sem rede,
 * "Sem internet" em até 15 s em vez de uma tela parada.
 */
class HouseRepository(
    private val firestore: FirebaseFirestore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val newCode: () -> String = { InviteCode.generate() },
) {

    private val houses get() = firestore.collection(HOUSES)
    private val inviteCodes get() = firestore.collection(INVITE_CODES)
    private fun house(houseId: String) = houses.document(houseId)
    private fun members(houseId: String) = house(houseId).collection(MEMBERS)
    private fun residents(houseId: String) = house(houseId).collection(RESIDENTS)
    private fun user(uid: String) = firestore.collection(USERS).document(uid)

    /**
     * Cria a casa com a moradora da pessoa (primeira cor da paleta), a semana aberta,
     * as [StarterChores] e o código de convite, tudo num único lote. Devolve o `houseId`.
     */
    suspend fun createHouse(profile: UserProfile, houseName: String): String =
        ServerCalls.withServer { createHouseNow(profile, houseName) }

    private suspend fun createHouseNow(profile: UserProfile, houseName: String): String {
        val name = houseName.trim()
        require(name.isNotEmpty()) { "Dê um nome para a sua casa." }
        val code = findFreeCode()

        val houseRef = houses.document()
        val residentRef = residents(houseRef.id).document()
        val weekRef = houseRef.collection(WEEKS).document()
        val batch = firestore.batch()

        val house = House(id = houseRef.id, name = name, inviteCode = code, ownerUid = profile.uid, currentWeekId = weekRef.id)
        batch.set(houseRef, house.toMap() + ("createdAt" to FieldValue.serverTimestamp()))
        batch.set(members(houseRef.id).document(profile.uid), memberMap(profile, code, residentId = residentRef.id))
        batch.set(
            residentRef,
            ResidentEntity(id = residentRef.id, name = profile.name, avatarColorHex = HouseRules.PALETTE.first(), uid = profile.uid).toMap(),
        )
        batch.set(weekRef, WeekEntity(id = weekRef.id, startedAt = clock()).toMap())
        StarterChores.all.forEach { chore -> batch.set(houseRef.collection(CHORES).document(), chore.toMap()) }
        batch.set(inviteCodes.document(code), mapOf("houseId" to houseRef.id))
        batch.set(user(profile.uid), userMap(profile, houseRef.id), SetOptions.merge())
        batch.commit().await()
        return houseRef.id
    }

    /**
     * Procura a casa pelo código digitado. Quem ainda não é membro só lê `inviteCodes/{code}`;
     * por isso cria o próprio `members/{uid}` com o código (a regra valida) e só então lê
     * o nome da casa e as moradoras sem conta. `null` = "Código não encontrado".
     * Se a pessoa desistir, chame [cancelJoin].
     */
    suspend fun findHouseByCode(profile: UserProfile, rawCode: String): JoinPreview? =
        ServerCalls.withServer { findHouseByCodeNow(profile, rawCode) }

    private suspend fun findHouseByCodeNow(profile: UserProfile, rawCode: String): JoinPreview? {
        val code = InviteCode.normalize(rawCode) ?: return null
        val houseId = inviteCodes.document(code).get(Source.SERVER).await().getString("houseId") ?: return null

        val memberRef = members(houseId).document(profile.uid)
        try {
            // Já pode existir se a pessoa voltou para esta tela; recriar mudaria joinedAt (a regra recusa).
            if (!memberRef.get(Source.SERVER).await().exists()) {
                memberRef.set(memberMap(profile, code, residentId = null)).await()
            }
        } catch (e: FirebaseFirestoreException) {
            // Código órfão (casa apagada) ou que não bate com a casa: a regra recusa.
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) return null
            throw e
        }

        val house = house(houseId).get(Source.SERVER).await().toHouse() ?: return null
        val all = residents(houseId).get(Source.SERVER).await().documents.mapNotNull { it.toResident() }
        return JoinPreview(
            houseId = houseId,
            houseName = house.name,
            code = code,
            unclaimedResidents = all.filter { it.uid == null },
            residentCount = all.size,
        )
    }

    /**
     * Desfaz o [findHouseByCode] de quem desistiu de entrar (só se ainda não ligou uma moradora).
     * Não espera o servidor: sem rede, o SDK guarda a exclusão (também no disco, se o app fechar)
     * e manda quando a conexão voltar. Enquanto isso o membro provisório não conta como pessoa
     * da casa ([HouseRules.leavePlan]) e a dona o apaga junto se apagar a casa.
     */
    suspend fun cancelJoin(uid: String, preview: JoinPreview) {
        val memberRef = members(preview.houseId).document(uid)
        val cached = try {
            memberRef.get(Source.CACHE).await()
        } catch (e: FirebaseFirestoreException) {
            null // fora do cache: apaga do mesmo jeito (apagar o que não existe não falha)
        }
        if (cached?.exists() == true && cached.getString("residentId") != null) return
        memberRef.delete().addOnFailureListener { Log.w(TAG, "Falha ao desfazer a entrada na casa", it) }
    }

    /**
     * Entra na casa do [preview]: liga a conta à moradora [claimResidentId] ou, com `null`,
     * cria uma moradora nova com a primeira cor livre. Grava `members/{uid}.residentId`
     * e `users/{uid}.houseId`. Lança [ResidentAlreadyClaimedException] se a moradora já tem conta.
     */
    suspend fun joinHouse(profile: UserProfile, preview: JoinPreview, claimResidentId: String?) =
        ServerCalls.withServer { joinHouseNow(profile, preview, claimResidentId) }

    private suspend fun joinHouseNow(profile: UserProfile, preview: JoinPreview, claimResidentId: String?) {
        val houseId = preview.houseId
        val memberRef = members(houseId).document(profile.uid)
        val userRef = user(profile.uid)

        if (claimResidentId != null) {
            val residentRef = residents(houseId).document(claimResidentId)
            firestore.runTransaction { tx ->
                val resident = tx.get(residentRef)
                val owner = resident.getString("uid")
                if (!resident.exists() || (owner != null && owner != profile.uid)) throw ResidentAlreadyClaimedException()
                tx.update(residentRef, "uid", profile.uid)
                tx.update(memberRef, "residentId", claimResidentId)
                tx.set(userRef, userMap(profile, houseId), SetOptions.merge())
            }.await()
            return
        }

        // Do servidor: sem rede falha logo em vez de deixar o lote preso na fila.
        val usedColors = residents(houseId).get(Source.SERVER).await().documents
            .mapNotNull { it.toResident()?.avatarColorHex }
            .toSet()
        val residentRef = residents(houseId).document()
        val resident = ResidentEntity(
            id = residentRef.id,
            name = profile.name,
            avatarColorHex = HouseRules.firstFreeColor(usedColors),
            uid = profile.uid,
        )
        firestore.batch()
            .set(residentRef, resident.toMap())
            .update(memberRef, "residentId", residentRef.id)
            .set(userRef, userMap(profile, houseId), SetOptions.merge())
            .commit().await()
    }

    /**
     * Sai da casa: desliga o `uid` da moradora, apaga `members/{uid}` e limpa `users/{uid}.houseId`.
     * Se não sobrar ninguém, apaga a casa, as subcoleções e `inviteCodes/{code}`; se a dona sai
     * com gente na casa, a posse passa para outra pessoa no mesmo lote (só a dona apaga a casa).
     * Todas as leituras vêm do servidor ([Source.SERVER]): sem internet falha logo
     * ("Sem internet") em vez de decidir "última pessoa" pelo cache e apagar a casa.
     */
    suspend fun leaveHouse(uid: String, houseId: String) = ServerCalls.withServer { leaveHouseNow(uid, houseId) }

    private suspend fun leaveHouseNow(uid: String, houseId: String) {
        val memberRef = members(houseId).document(uid)
        val member = memberRef.get(Source.SERVER).await()
        val userRef = user(uid)
        if (!member.exists()) {
            userRef.set(mapOf("houseId" to null), SetOptions.merge()).await()
            return
        }

        val houseSnap = house(houseId).get(Source.SERVER).await()
        val membersSnap = members(houseId).get(Source.SERVER).await()
        val plan = HouseRules.leavePlan(
            uid = uid,
            ownerUid = houseSnap.getString("ownerUid"),
            members = membersSnap.documents.map { MemberInfo(it.id, it.getString("residentId")) },
            fromCache = membersSnap.metadata.isFromCache,
        )
        if (plan is LeavePlan.DeleteHouse) {
            deleteHouse(houseId, houseSnap.getString("inviteCode"), plan.provisionalUids, memberRef, userRef)
            return
        }

        val batch = firestore.batch()
        if (plan is LeavePlan.TransferAndLeave) batch.update(house(houseId), "ownerUid", plan.newOwnerUid)
        val residentId = member.getString("residentId")
        if (residentId != null) {
            val residentRef = residents(houseId).document(residentId)
            if (residentRef.get(Source.SERVER).await().getString("uid") == uid) batch.update(residentRef, "uid", null)
        }
        batch.delete(memberRef)
        batch.set(userRef, mapOf("houseId" to null), SetOptions.merge())
        batch.commit().await()
    }

    /**
     * A dona troca o código (ex.: vazou ou tirou alguém): cria `inviteCodes/{novo}`, aponta a casa
     * para ele e apaga o antigo no mesmo lote. Quem já está na casa continua. Devolve o código novo.
     */
    suspend fun rotateInviteCode(houseId: String): String = ServerCalls.withServer { rotateInviteCodeNow(houseId) }

    private suspend fun rotateInviteCodeNow(houseId: String): String {
        val old = house(houseId).get(Source.SERVER).await().getString("inviteCode")
        val code = findFreeCode()
        val batch = firestore.batch()
            .set(inviteCodes.document(code), mapOf("houseId" to houseId))
            .update(house(houseId), "inviteCode", code)
        if (old != null && old != code) batch.delete(inviteCodes.document(old))
        batch.commit().await()
        return code
    }

    /**
     * A dona tira da casa a pessoa ligada à moradora [residentId]: apaga `members/{uid}` e
     * desliga a moradora (pontos e histórico ficam). O `users/{uid}` da pessoa é dela; o app
     * dela limpa o `houseId` sozinho ao perder o acesso ([clearHouseIfRemoved]).
     */
    suspend fun removeFromHouse(houseId: String, residentId: String) =
        ServerCalls.withServer { removeFromHouseNow(houseId, residentId) }

    private suspend fun removeFromHouseNow(houseId: String, residentId: String) {
        val residentRef = residents(houseId).document(residentId)
        val uid = residentRef.get(Source.SERVER).await().getString("uid") ?: return
        firestore.batch()
            .update(residentRef, "uid", null)
            .delete(members(houseId).document(uid))
            .commit().await()
    }

    /**
     * Perdeu o acesso à casa (a dona tirou a pessoa): se o servidor confirma que `members/{uid}`
     * não existe mais, limpa `users/{uid}.houseId` e o app volta para "Sua casa".
     */
    suspend fun clearHouseIfRemoved(uid: String, houseId: String) =
        ServerCalls.withServer { clearHouseIfRemovedNow(uid, houseId) }

    private suspend fun clearHouseIfRemovedNow(uid: String, houseId: String) {
        if (members(houseId).document(uid).get(Source.SERVER).await().exists()) return
        user(uid).set(mapOf("houseId" to null), SetOptions.merge()).await()
    }

    /** A casa em tempo real; `null` se não existe ou a pessoa perdeu o acesso. */
    fun observeHouse(houseId: String): Flow<House?> = callbackFlow {
        val registration = house(houseId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(null)
                return@addSnapshotListener
            }
            trySend(snapshot?.toHouse())
        }
        awaitClose { registration.remove() }
    }

    /**
     * Última pessoa saindo. As subcoleções vão em lotes antes do membro, porque a regra
     * de escrita exige que o membro ainda exista; o membro, a casa e o código vão juntos no fim.
     */
    private suspend fun deleteHouse(
        houseId: String,
        inviteCode: String?,
        provisionalUids: List<String>,
        memberRef: DocumentReference,
        userRef: DocumentReference,
    ) {
        val houseRef = house(houseId)
        for (name in listOf(CHORES, HISTORY, WEEKS, RESIDENTS)) deleteCollection(houseRef.collection(name))

        val batch = firestore.batch()
        // Quem digitou o código e desistiu sem rede: a dona apaga junto (a regra permite).
        provisionalUids.forEach { batch.delete(members(houseId).document(it)) }
        if (inviteCode != null) batch.delete(inviteCodes.document(inviteCode))
        batch.delete(houseRef)
        batch.delete(memberRef)
        batch.set(userRef, mapOf("houseId" to null), SetOptions.merge())
        batch.commit().await()
    }

    private suspend fun deleteCollection(collection: CollectionReference) {
        collection.get(Source.SERVER).await().documents.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
    }

    private suspend fun findFreeCode(): String {
        repeat(MAX_CODE_ATTEMPTS) {
            val code = newCode()
            if (!inviteCodes.document(code).get(Source.SERVER).await().exists()) return code
        }
        throw NoFreeInviteCodeException()
    }

    private fun memberMap(profile: UserProfile, code: String, residentId: String?): Map<String, Any?> = mapOf(
        "name" to profile.name,
        "residentId" to residentId,
        "code" to code,
        "joinedAt" to FieldValue.serverTimestamp(),
    )

    private fun userMap(profile: UserProfile, houseId: String): Map<String, Any?> = mapOf(
        "name" to profile.name,
        "email" to profile.email,
        "houseId" to houseId,
    )

    companion object {
        const val MAX_CODE_ATTEMPTS = 5
        private const val TAG = "HouseRepository"
        private const val BATCH_LIMIT = 400
        private const val USERS = "users"
        private const val INVITE_CODES = "inviteCodes"
        private const val HOUSES = "houses"
        private const val MEMBERS = "members"
        private const val RESIDENTS = "residents"
        private const val CHORES = "chores"
        private const val WEEKS = "weeks"
        private const val HISTORY = "history"
    }
}
