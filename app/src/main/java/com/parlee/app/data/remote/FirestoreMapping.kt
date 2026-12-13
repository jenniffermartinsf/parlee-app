package com.parlee.app.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.HistoryEntity
import com.parlee.app.data.model.House
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.UserProfile
import com.parlee.app.data.model.WeekEntity

/*
 * Conversão entre os modelos da casa e os documentos do Firestore.
 * - O `id` vem sempre do ID do documento, nunca de um campo do mapa.
 * - As funções `xFromMap` são puras (testáveis sem Firebase); `DocumentSnapshot.toX()` só as chama.
 * - O Firestore devolve inteiros como Long, então números são lidos como [Number].
 * - Campo obrigatório ausente ou com tipo errado → `null` (documento ignorado).
 * - `createdAt`/`joinedAt` são gravados pelos repositórios com `FieldValue.serverTimestamp()`.
 */

private fun Map<String, Any?>.string(key: String): String? = this[key] as? String
private fun Map<String, Any?>.int(key: String): Int? = (this[key] as? Number)?.toInt()
private fun Map<String, Any?>.long(key: String): Long? = (this[key] as? Number)?.toLong()
private fun Map<String, Any?>.bool(key: String): Boolean? = this[key] as? Boolean

private fun DocumentSnapshot.fields(): Map<String, Any?>? = data

// Moradora: houses/{houseId}/residents/{id}

fun ResidentEntity.toMap(): Map<String, Any?> = mapOf(
    "name" to name,
    "colorHex" to avatarColorHex,
    "weeklyPoints" to weeklyPoints,
    "uid" to uid,
)

fun residentFromMap(id: String, map: Map<String, Any?>): ResidentEntity? {
    return ResidentEntity(
        id = id,
        name = map.string("name") ?: return null,
        avatarColorHex = map.string("colorHex") ?: return null,
        weeklyPoints = map.int("weeklyPoints") ?: 0,
        uid = map.string("uid"),
    )
}

fun DocumentSnapshot.toResident(): ResidentEntity? = fields()?.let { residentFromMap(id, it) }

// Tarefa: houses/{houseId}/chores/{id}

fun ChoreEntity.toMap(): Map<String, Any?> = mapOf(
    "title" to title,
    "effortPoints" to effortPoints,
    "isOutdoor" to isOutdoor,
    "assignedResidentId" to assignedResidentId,
    "isCompleted" to isCompleted,
    "aiJustification" to aiJustification,
    "completedBy" to completedBy,
)

fun choreFromMap(id: String, map: Map<String, Any?>): ChoreEntity? {
    return ChoreEntity(
        id = id,
        title = map.string("title") ?: return null,
        effortPoints = map.int("effortPoints") ?: return null,
        isOutdoor = map.bool("isOutdoor") ?: false,
        assignedResidentId = map.string("assignedResidentId"),
        isCompleted = map.bool("isCompleted") ?: false,
        aiJustification = map.string("aiJustification"),
        completedBy = map.string("completedBy"),
    )
}

fun DocumentSnapshot.toChore(): ChoreEntity? = fields()?.let { choreFromMap(id, it) }

// Histórico: houses/{houseId}/history/{id}

fun HistoryEntity.toMap(): Map<String, Any?> = mapOf(
    "choreTitle" to choreTitle,
    "residentName" to residentName,
    "pointsEarned" to pointsEarned,
    "completedAt" to completedAt,
)

fun historyFromMap(id: String, map: Map<String, Any?>): HistoryEntity? {
    return HistoryEntity(
        id = id,
        choreTitle = map.string("choreTitle") ?: return null,
        residentName = map.string("residentName") ?: return null,
        pointsEarned = map.int("pointsEarned") ?: return null,
        completedAt = map.long("completedAt") ?: return null,
    )
}

fun DocumentSnapshot.toHistory(): HistoryEntity? = fields()?.let { historyFromMap(id, it) }

// Semana: houses/{houseId}/weeks/{id}

fun WeekEntity.toMap(): Map<String, Any?> = mapOf(
    "prize" to prize,
    "startedAt" to startedAt,
    "closedAt" to closedAt,
    "outcome" to outcome,
    "winnerNames" to winnerNames,
    "payerNames" to payerNames,
    "leaderPoints" to leaderPoints,
    "gapPoints" to gapPoints,
    "message" to message,
    "isPaid" to isPaid,
)

fun weekFromMap(id: String, map: Map<String, Any?>): WeekEntity? {
    return WeekEntity(
        id = id,
        prize = map.string("prize") ?: "",
        startedAt = map.long("startedAt") ?: return null,
        closedAt = map.long("closedAt"),
        outcome = map.string("outcome"),
        winnerNames = map.string("winnerNames"),
        payerNames = map.string("payerNames"),
        leaderPoints = map.int("leaderPoints"),
        gapPoints = map.int("gapPoints"),
        message = map.string("message"),
        isPaid = map.bool("isPaid") ?: false,
    )
}

fun DocumentSnapshot.toWeek(): WeekEntity? = fields()?.let { weekFromMap(id, it) }

// Casa: houses/{houseId}

fun House.toMap(): Map<String, Any?> = mapOf(
    "name" to name,
    "inviteCode" to inviteCode,
    "ownerUid" to ownerUid,
    "currentWeekId" to currentWeekId,
)

fun houseFromMap(id: String, map: Map<String, Any?>): House? {
    return House(
        id = id,
        name = map.string("name") ?: return null,
        inviteCode = map.string("inviteCode") ?: return null,
        ownerUid = map.string("ownerUid") ?: return null,
        currentWeekId = map.string("currentWeekId"),
    )
}

fun DocumentSnapshot.toHouse(): House? = fields()?.let { houseFromMap(id, it) }

// Perfil: users/{uid}

fun UserProfile.toMap(): Map<String, Any?> = mapOf(
    "name" to name,
    "email" to email,
    "houseId" to houseId,
)

fun userProfileFromMap(uid: String, map: Map<String, Any?>): UserProfile? {
    return UserProfile(
        uid = uid,
        name = map.string("name") ?: return null,
        email = map.string("email") ?: "",
        houseId = map.string("houseId"),
    )
}

fun DocumentSnapshot.toUserProfile(): UserProfile? = fields()?.let { userProfileFromMap(id, it) }
