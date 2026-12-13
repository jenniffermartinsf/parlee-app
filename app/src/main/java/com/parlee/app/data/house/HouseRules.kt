package com.parlee.app.data.house

import com.parlee.app.data.AuthErrors
import com.parlee.app.data.OfflineException

/** Membro da casa como as regras de saída o veem. `residentId == null` = ainda escolhendo quem é. */
data class MemberInfo(val uid: String, val residentId: String?)

/** O que fazer quando alguém sai da casa ou exclui a conta. */
sealed interface LeavePlan {
    /** Última pessoa: apaga a casa (e os membros provisórios [provisionalUids]). */
    data class DeleteHouse(val provisionalUids: List<String>) : LeavePlan

    /** A dona sai com gente na casa: a posse passa para [newOwnerUid] no mesmo lote. */
    data class TransferAndLeave(val newOwnerUid: String) : LeavePlan

    /** Só sai: apaga o próprio membro e desliga a moradora. */
    data object Leave : LeavePlan
}

/** Regras puras da casa (sem Firebase), usadas pelo [HouseRepository] e pela UI. */
object HouseRules {

    /** Cores de avatar das moradoras, na ordem em que são oferecidas. */
    val PALETTE: List<String> = listOf(
        "#C2410C", "#006A63", "#0051AF", "#B45309", "#7C3AED", "#BE185D", "#15803D", "#4338CA",
    )

    /** Primeira cor da paleta que ninguém da casa usa; com todas usadas, volta à primeira. */
    fun firstFreeColor(used: Set<String>): String {
        val taken = used.map { it.uppercase() }.toSet()
        return PALETTE.firstOrNull { it.uppercase() !in taken } ?: PALETTE.first()
    }

    /** Sem nenhuma pessoa com moradora depois da saída, a casa (e o código de convite) é apagada. */
    /**
     * Decide a saída a partir dos membros lidos do servidor. Lista vinda do cache lança
     * [OfflineException]: offline o cache só tem o próprio membro, e "sou a última" apagaria
     * a casa compartilhada quando a rede voltasse.
     */
    fun leavePlan(uid: String, ownerUid: String?, members: List<MemberInfo>, fromCache: Boolean): LeavePlan {
        if (fromCache) throw OfflineException(AuthErrors.NETWORK)
        val others = members.filter { it.uid != uid }
        // Membro provisório (digitou o código, ainda sem moradora) não é "outra pessoa".
        val (residents, provisional) = others.partition { it.residentId != null }
        val isOwner = uid == ownerUid
        return when {
            !isOwner -> LeavePlan.Leave
            shouldDeleteHouse(residents.size) -> LeavePlan.DeleteHouse(provisionalUids = provisional.map { it.uid })
            else -> LeavePlan.TransferAndLeave(newOwnerUid = residents.first().uid)
        }
    }

    fun shouldDeleteHouse(remainingMembers: Int): Boolean = remainingMembers <= 0
}
