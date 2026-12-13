package com.parlee.app.data

import com.parlee.app.data.house.HouseRules
import com.parlee.app.data.house.LeavePlan
import com.parlee.app.data.house.MemberInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Quem sai da casa (ou exclui a conta): apagar a casa, passar a posse ou só sair. */
class LeavePlanTest {

    private val ana = MemberInfo(uid = "ana", residentId = "r1")
    private val bia = MemberInfo(uid = "bia", residentId = "r2")

    @Test fun membersFromCache_neverDecideTheLastPerson() {
        // Offline o cache só tem o próprio membro: decidir por ele apagaria a casa da outra pessoa.
        val error = assertThrows(OfflineException::class.java) {
            HouseRules.leavePlan(uid = "ana", ownerUid = "ana", members = listOf(ana), fromCache = true)
        }
        assertEquals(AuthErrors.NETWORK, error.message)
    }

    @Test fun lastPersonFromServer_deletesHouse() {
        assertEquals(
            LeavePlan.DeleteHouse(provisionalUids = emptyList()),
            HouseRules.leavePlan(uid = "ana", ownerUid = "ana", members = listOf(ana), fromCache = false),
        )
    }

    @Test fun ownerLeavingWithSomeoneElse_passesTheHouseOn() {
        // A regra só deixa a dona apagar a casa: a posse passa para quem fica.
        assertEquals(
            LeavePlan.TransferAndLeave(newOwnerUid = "bia"),
            HouseRules.leavePlan(uid = "ana", ownerUid = "ana", members = listOf(ana, bia), fromCache = false),
        )
    }

    @Test fun lastPersonWhoIsNotTheOwner_justLeaves() {
        // Casa antiga cuja dona saiu antes da troca de posse: a regra não deixa apagar.
        assertEquals(
            LeavePlan.Leave,
            HouseRules.leavePlan(uid = "bia", ownerUid = "ana", members = listOf(bia), fromCache = false),
        )
    }

    @Test fun provisionalMember_isNotSomeoneElse() {
        // Caio digitou o código e voltou sem rede: o membro provisório não segura a casa.
        val caio = MemberInfo(uid = "caio", residentId = null)
        assertEquals(
            LeavePlan.DeleteHouse(provisionalUids = listOf("caio")),
            HouseRules.leavePlan(uid = "ana", ownerUid = "ana", members = listOf(ana, caio), fromCache = false),
        )
    }

    @Test fun ownerLeaving_passesTheHouseToSomeoneWithAResident() {
        val caio = MemberInfo(uid = "caio", residentId = null)
        assertEquals(
            LeavePlan.TransferAndLeave(newOwnerUid = "bia"),
            HouseRules.leavePlan(uid = "ana", ownerUid = "ana", members = listOf(ana, caio, bia), fromCache = false),
        )
    }

    @Test fun withSomeoneElse_justLeaves() {
        assertEquals(
            LeavePlan.Leave,
            HouseRules.leavePlan(uid = "bia", ownerUid = "ana", members = listOf(ana, bia), fromCache = false),
        )
    }
}
