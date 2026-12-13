package com.parlee.app.ui.judge

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.Assignment
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.components.IconCircle
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.ScreenHeading
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.Tag
import com.parlee.app.ui.components.textColor
import com.parlee.app.ui.home.BalancePanel
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.week.PrizeCard

/**
 * Aba Acordo: prêmio e regra vigente, sugestão de divisão (Gemini ou regras locais) com
 * prévia antes de aplicar, troca de tarefas e o equilíbrio da semana.
 */
@Composable
fun AiJudgeScreen(
    state: ParleeUiState,
    onBalance: () -> Unit,
    onApplyPlan: () -> Unit,
    onDismissPlan: () -> Unit,
    onSelectSwapChore: (String?) -> Unit,
    onSelectSwapOption: (Int) -> Unit,
    onProposeSwap: () -> Unit,
    onSetPrize: (String) -> Unit,
    onMarkPaid: (com.parlee.app.data.model.WeekEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenHeading("Acordo", "Ajuste a escala e veja como os pontos podem ficar.") }
        item { PrizeCard(state.currentWeek, state.residents, state.pendingDebts, onSetPrize, onMarkPaid) }
        item { RebalanceCard(state, onBalance, onApplyPlan, onDismissPlan) }
        item { SwapCard(state, onSelectSwapChore, onSelectSwapOption, onProposeSwap, Modifier) }
        item { BalancePanel(state.residents) }
    }
}

/** Pontos pendentes que cada pessoa assume, dada uma escala (choreId → residentId). */
internal fun pendingEffort(
    chores: List<ChoreEntity>,
    residents: List<ResidentEntity>,
    owner: (ChoreEntity) -> String?,
): Map<String, Int> = residents.associate { r ->
    r.id to chores.filter { !it.isCompleted && owner(it) == r.id }.sumOf { it.effortPoints }
}

private fun gapOf(values: Collection<Int>) = if (values.isEmpty()) 0 else values.max() - values.min()

@Composable
private fun RebalanceCard(
    state: ParleeUiState,
    onBalance: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val judge = state.judge
    val plan = judge.plan
    val gemini = state.isGeminiConfigured
    val scheme = MaterialTheme.colorScheme

    ParleeCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Reequilibrar a escala",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            val source = plan?.source ?: if (gemini) JudgeSource.AI else JudgeSource.OFFLINE
            Tag(
                if (source == JudgeSource.AI) "Gemini" else "Regras locais",
                scheme.surfaceContainerHigh,
                scheme.onSurfaceVariant,
                icon = if (source == JudgeSource.AI) Icons.Outlined.AutoAwesome else Icons.Outlined.Rule,
            )
        }
        Spacer(Modifier.height(8.dp))
        if (plan == null) {
            Text(
                if (gemini) {
                    "O Gemini considera os pontos da semana, o esforço das tarefas pendentes e a previsão do tempo."
                } else {
                    "As regras do Parlee consideram os pontos da semana, o esforço das tarefas pendentes e a previsão do tempo."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            PrimaryButton(
                text = when {
                    judge.isBalancing -> "Analisando a semana…"
                    gemini -> "Pedir sugestão à IA"
                    else -> "Ver sugestão de divisão"
                },
                onClick = onBalance,
                leadingIcon = if (gemini) Icons.Outlined.AutoAwesome else null,
                trailingIcon = if (gemini) null else Icons.AutoMirrored.Outlined.ArrowForward,
                loading = judge.isBalancing,
            )
        } else {
            PlanReview(state, plan, onApply, onDismiss)
        }
    }
}

@Composable
private fun PlanReview(state: ParleeUiState, plan: BalancePlan, onApply: () -> Unit, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val residents = state.residents.sortedBy { it.id }
    val residentsById = state.residentsById
    val choresById = state.chores.associateBy { it.id }
    val weather = (state.weather as? WeatherState.Available)?.info
    val proposed = plan.assignments.associate { it.choreId to it.residentId }
    val changes = plan.assignments.filter { a ->
        val chore = choresById[a.choreId]
        chore != null && !chore.isCompleted && chore.assignedResidentId != a.residentId && residentsById.containsKey(a.residentId)
    }
    val unchanged = plan.assignments.size - changes.size

    val nowGap = gapOf(residents.map { it.weeklyPoints })
    val effortAfter = pendingEffort(state.chores, residents) { proposed[it.id] ?: it.assignedResidentId }
    val projected = residents.associate { it.id to it.weeklyPoints + (effortAfter[it.id] ?: 0) }
    val afterGap = gapOf(projected.values)

    Text(
        JudgeTexts.sourceNote(plan.source, state.isGeminiConfigured),
        style = MaterialTheme.typography.labelLarge,
        color = scheme.secondary,
    )
    if (plan.diagnosis.isNotBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(plan.diagnosis, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    }

    // Diferença registrada agora × projetada se as tarefas atribuídas forem concluídas.
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(scheme.secondaryContainer.copy(alpha = 0.45f))
            .padding(14.dp),
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text("Diferença agora", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Text("$nowGap pts", style = MaterialTheme.typography.displaySmall)
        }
        Box(Modifier.width(1.dp).height(56.dp).background(scheme.secondary.copy(alpha = 0.3f)))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text("Com a nova escala", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Text("$afterGap pts", style = MaterialTheme.typography.displaySmall, color = scheme.secondary)
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        "Projeção se as tarefas atribuídas forem concluídas: " +
            residents.joinToString(" · ") { "${it.name} ${projected[it.id]} pts" } + ".",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
    )
    Text(
        "Esforço que cada pessoa assume: " +
            residents.joinToString(" · ") { "${it.name} ${effortAfter[it.id]} pts" } + ".",
        style = MaterialTheme.typography.bodySmall,
        color = scheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 2.dp),
    )

    changes.forEach { a ->
        val chore = choresById.getValue(a.choreId)
        HorizontalDivider(Modifier.padding(top = 12.dp), color = scheme.outlineVariant)
        RevisionRow(a, chore, chore.assignedResidentId?.let(residentsById::get), residentsById[a.residentId], weather)
    }
    if (unchanged > 0) {
        Text(
            if (changes.isEmpty()) "A proposta mantém os responsáveis atuais."
            else "$unchanged ${if (unchanged == 1) "tarefa mantém" else "tarefas mantêm"} o responsável atual.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }

    Spacer(Modifier.height(14.dp))
    if (changes.isNotEmpty()) {
        PrimaryButton("Aplicar divisão", onApply, trailingIcon = null)
        Text(
            "${changes.size} ${if (changes.size == 1) "ajuste" else "ajustes"} na escala. Nada muda até você aplicar.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
        )
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Cancelar") }
    } else {
        SecondaryButton("Fechar prévia", onDismiss, Modifier.fillMaxWidth())
    }
}

@Composable
private fun RevisionRow(
    a: Assignment,
    chore: ChoreEntity,
    current: ResidentEntity?,
    suggested: ResidentEntity?,
    weather: WeatherInfo?,
) {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalParleeColors.current
    Column(Modifier.padding(top = 10.dp).semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(chore.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text("${chore.effortPoints} pts", style = MonoStyle, color = scheme.primary)
        }
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                current?.name ?: "Sem responsável",
                style = MaterialTheme.typography.labelLarge,
                color = current?.textColor ?: scheme.onSurfaceVariant,
            )
            Icon(
                Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "passa para",
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp).size(14.dp),
            )
            Text(
                suggested?.name ?: "?",
                style = MaterialTheme.typography.labelLarge,
                color = suggested?.textColor ?: scheme.onSurfaceVariant,
            )
            if (chore.isOutdoor && weather != null) {
                Spacer(Modifier.width(8.dp))
                val (label, rainy) = outdoorContext(weather)
                if (rainy) {
                    Tag(label, scheme.secondaryContainer, scheme.onSecondaryContainer, Icons.Outlined.Umbrella)
                } else {
                    Tag(label, extra.sunAmberContainer, extra.onSunAmberContainer, Icons.Outlined.WbSunny)
                }
            }
        }
        if (a.justification.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(a.justification, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

/** Contexto real do clima para uma tarefa externa: rótulo curto e se é chuva. */
private fun outdoorContext(w: WeatherInfo): Pair<String, Boolean> = when {
    w.condition == WeatherInfo.Condition.RAINY -> "Chovendo agora" to true
    w.hoursUntilRain != null && w.hoursUntilRain < 3 -> "Chuva às ${w.rainAtHour}h" to true
    w.rainAtHour != null -> "Antes das ${w.rainAtHour}h" to false
    !w.isDay -> "Amanhã cedo" to false
    else -> "Tempo firme" to false
}

@Composable
private fun SwapCard(
    state: ParleeUiState,
    onSelectChore: (String?) -> Unit,
    onSelectOption: (Int) -> Unit,
    onPropose: () -> Unit,
    modifier: Modifier,
) {
    val judge = state.judge
    val residents = state.residentsById
    val chores = state.chores.associateBy { it.id }
    val candidates = state.chores.filter { !it.isCompleted && it.assignedResidentId != null }
    val selected = judge.swapChoreId?.let(chores::get)
    var expanded by remember { mutableStateOf(false) }
    val success = LocalParleeColors.current.success

    ParleeCard(modifier, elevation = 4.dp, contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Outlined.SwapHoriz, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Text("Trocar uma tarefa", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).semantics { heading() })
        }
        Spacer(Modifier.height(16.dp))
        Text("Não consigo fazer hoje:", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(8.dp))
        Box {
            Surface(
                onClick = { expanded = true },
                enabled = candidates.isNotEmpty(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        selected?.let { "${it.title} (${it.effortPoints} pts)" }
                            ?: if (candidates.isEmpty()) "Nenhuma tarefa com dono pendente" else "Escolha uma tarefa",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selected == null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                candidates.forEach { chore ->
                    DropdownMenuItem(
                        text = { Text("${chore.title} (${chore.effortPoints} pts) · ${residents[chore.assignedResidentId]?.name.orEmpty()}") },
                        onClick = {
                            expanded = false
                            onSelectChore(chore.id)
                        },
                    )
                }
            }
        }

        if (judge.isSwapping) {
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("Negociando uma troca justa…", style = MaterialTheme.typography.bodyMedium)
            }
        }

        judge.swap?.let { swap ->
            Spacer(Modifier.height(12.dp))
            Text(
                JudgeTexts.sourceNote(swap.source, state.isGeminiConfigured),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(swap.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            swap.options.forEachIndexed { index, option ->
                Spacer(Modifier.height(10.dp))
                SwapOptionBox(option, chores, residents, index == judge.selectedSwapIndex, success, effortLine(state, option)) { onSelectOption(index) }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onSelectChore(null) }) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                SecondaryButton("Aplicar troca", onPropose)
            }
        }
    }
}

@Composable
private fun SwapOptionBox(
    option: SwapOption,
    chores: Map<String, ChoreEntity>,
    residents: Map<String, ResidentEntity>,
    selected: Boolean,
    labelColor: androidx.compose.ui.graphics.Color,
    effort: String,
    onClick: () -> Unit,
) {
    val given = chores[option.givenChoreId]
    val received = option.receivedChoreId?.let(chores::get)
    val partner = residents[option.withResidentId]
    val points = received?.effortPoints ?: given?.effortPoints ?: 0
    val headline = if (received != null) {
        "Sugestão equivalente ($points pts):"
    } else {
        "Sugestão de repasse:"
    }
    val body = if (received != null) {
        "${received.title} (${received.effortPoints} pts) com ${partner?.name.orEmpty()}."
    } else {
        "${partner?.name.orEmpty()} assume ${given?.title.orEmpty()} (${given?.effortPoints ?: 0} pts)."
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(headline, style = MaterialTheme.typography.labelMedium, color = labelColor)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(4.dp))
            Text(option.justification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(effort, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

/** "Com a troca: Jenniffer assume 75 pts · Paloma assume 90 pts" (esforço pendente). */
private fun effortLine(state: ParleeUiState, option: SwapOption): String {
    val given = state.chores.firstOrNull { it.id == option.givenChoreId }
    val requester = given?.assignedResidentId
    val effort = pendingEffort(state.chores, state.residents) { chore ->
        when (chore.id) {
            option.givenChoreId -> option.withResidentId
            option.receivedChoreId -> requester
            else -> chore.assignedResidentId
        }
    }
    val involved = state.residents.filter { it.id == requester || it.id == option.withResidentId }.sortedBy { it.id }
    return "Com a troca: " + involved.joinToString(" · ") { "${it.name} assume ${effort[it.id] ?: 0} pts" }
}
