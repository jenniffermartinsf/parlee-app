package com.parlee.app.data.ai

import com.parlee.app.data.model.Assignment
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.SwapOption
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GeminiJudgeParsingTest {

    private val ana = ResidentEntity("r1", "Ana", "#FF8A65", weeklyPoints = 60)
    private val bia = ResidentEntity("r2", "Bia", "#4DB6AC", weeklyPoints = 10)
    private val louca = ChoreEntity("c1", "Lavar louça", 20, assignedResidentId = "r1")
    private val quintal = ChoreEntity("c2", "Lavar quintal", 40, isOutdoor = true, assignedResidentId = "r2")
    private val lixo = ChoreEntity("c3", "Tirar o lixo", 20, assignedResidentId = "r2")
    private val ctx = JudgeContext(
        residents = listOf(ana, bia),
        pendingChores = listOf(louca, quintal, lixo),
        weather = null,
        recentHistory = emptyList(),
    )

    @Test fun validBalanceJson_becomesAiPlan() {
        val json = """
            {"diagnosis":" 50 pts de diferença na semana. ","summary":"A divisão aproxima os pontos.",
             "assignments":[
               {"choreId":"c1","residentId":"r2","justification":"Bia tem menos pontos."},
               {"choreId":"c2","residentId":"r2","justification":"Tempo firme hoje."},
               {"choreId":"c3","residentId":"r1","justification":"Tarefa leve para Ana."}]}
        """.trimIndent()

        val plan = GeminiParsing.parseBalance(json, ctx)

        assertEquals(JudgeSource.AI, plan.source)
        assertEquals("50 pts de diferença na semana.", plan.diagnosis)
        assertEquals("A divisão aproxima os pontos.", plan.summary)
        assertEquals(
            listOf(
                Assignment("c1", "r2", "Bia tem menos pontos."),
                Assignment("c2", "r2", "Tempo firme hoje."),
                Assignment("c3", "r1", "Tarefa leve para Ana."),
            ),
            plan.assignments,
        )
    }

    @Test fun unknownIds_areDiscarded() {
        val json = """
            {"diagnosis":"d","summary":"s","assignments":[
               {"choreId":"c1","residentId":"r2","justification":"ok"},
               {"choreId":"c-fantasma","residentId":"r1","justification":"tarefa inventada"},
               {"choreId":"c2","residentId":"r-fantasma","justification":"moradora inventada"},
               {"choreId":"c2","residentId":"r1","justification":"ok"},
               {"choreId":"c3","residentId":"r1","justification":"ok"},
               {"choreId":"c3","residentId":"r2","justification":"repetida"}]}
        """.trimIndent()

        val plan = GeminiParsing.parseBalance(json, ctx)

        assertEquals(listOf("c1" to "r2", "c2" to "r1", "c3" to "r1"), plan.assignments.map { it.choreId to it.residentId })
    }

    @Test fun balanceMissingAChore_isRejected() {
        val json = """{"diagnosis":"d","summary":"s","assignments":[
            {"choreId":"c1","residentId":"r2","justification":"ok"},
            {"choreId":"c-fantasma","residentId":"r1","justification":"x"}]}"""

        assertThrows(IllegalStateException::class.java) { GeminiParsing.parseBalance(json, ctx) }
    }

    @Test fun swapWithoutReceivedChore_becomesHandOver() {
        val json = """
            {"message":"Bia pode assumir a louça hoje.","options":[
               {"withResidentId":"r2","justification":"Bia tem menos pontos."},
               {"withResidentId":"r2","receivedChoreId":"","justification":"repetida"},
               {"withResidentId":"r1","justification":"é quem pediu"},
               {"withResidentId":"r2","receivedChoreId":"c-fantasma","justification":"tarefa inventada"},
               {"withResidentId":"r2","receivedChoreId":"c3","justification":"Mesmo esforço."}]}
        """.trimIndent()

        val proposal = GeminiParsing.parseSwap(json, ctx, chore = louca, requester = ana)

        assertEquals(JudgeSource.AI, proposal.source)
        assertEquals("Bia pode assumir a louça hoje.", proposal.message)
        assertEquals(
            listOf(
                SwapOption("c1", "r2", null, "Bia tem menos pontos."),
                SwapOption("c1", "r2", "c3", "Mesmo esforço."),
            ),
            proposal.options,
        )
    }

    @Test fun recap_isTrimmedAndBlankIsRejected() {
        assertEquals("Bia venceu! 🎉", GeminiParsing.parseRecap("""{"message":"  Bia venceu! 🎉 "}"""))
        assertThrows(IllegalStateException::class.java) { GeminiParsing.parseRecap("""{"message":"  "}""") }
    }

    @Test fun judge_sendsPromptToModelAndParsesAnswer() = runTest {
        var sentSystem = ""
        val model = JsonModel { system, prompt, _ ->
            sentSystem = system
            check(prompt.startsWith("Contexto da casa:")) { prompt }
            """{"diagnosis":"d","summary":"s","assignments":[
                {"choreId":"c1","residentId":"r2","justification":"a"},
                {"choreId":"c2","residentId":"r2","justification":"b"},
                {"choreId":"c3","residentId":"r1","justification":"c"}]}"""
        }

        val plan = GeminiJudge(model).balance(ctx)

        assertEquals(JudgeSource.AI, plan.source)
        assertEquals(3, plan.assignments.size)
        assertEquals(true, sentSystem.startsWith("Você é o \"Juiz Justo\""))
    }
}
