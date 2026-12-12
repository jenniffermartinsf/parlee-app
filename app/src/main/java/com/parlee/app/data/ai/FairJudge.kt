package com.parlee.app.data.ai

import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.HistoryEntity
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.SwapProposal
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.week.WeekResult

/** O que o Juiz precisa saber para decidir. */
data class JudgeContext(
    val residents: List<ResidentEntity>,
    val pendingChores: List<ChoreEntity>,
    val weather: WeatherInfo?,
    val recentHistory: List<HistoryEntity>,
)

/** "Juiz Justo": distribui tarefas equilibrando pontos e sugere trocas equivalentes. */
interface FairJudge {
    suspend fun balance(ctx: JudgeContext): BalancePlan

    suspend fun swap(ctx: JudgeContext, chore: ChoreEntity, requester: ResidentEntity): SwapProposal

    /** Frase curta e divertida anunciando o resultado do Acordo da Semana. */
    suspend fun weekRecap(result: WeekResult, prize: String, residents: List<ResidentEntity>): String
}

/** Tenta o Gemini; se não houver chave, internet ou resposta válida, usa as regras offline. */
class FallbackJudge(
    private val primary: FairJudge?,
    private val fallback: FairJudge,
) : FairJudge {

    override suspend fun balance(ctx: JudgeContext): BalancePlan =
        primary?.let { runCatchingNonCancel { it.balance(ctx) } } ?: fallback.balance(ctx)

    override suspend fun swap(ctx: JudgeContext, chore: ChoreEntity, requester: ResidentEntity): SwapProposal =
        primary?.let { runCatchingNonCancel { it.swap(ctx, chore, requester) } } ?: fallback.swap(ctx, chore, requester)

    override suspend fun weekRecap(result: WeekResult, prize: String, residents: List<ResidentEntity>): String =
        primary?.let { runCatchingNonCancel { it.weekRecap(result, prize, residents) } }
            ?: fallback.weekRecap(result, prize, residents)

    private inline fun <T> runCatchingNonCancel(block: () -> T): T? = try {
        block()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.w("Parlee", "Gemini indisponível, usando o Juiz offline", e)
        null
    }
}
