package com.parlee.app.ui.judge

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.data.model.WeekEntity
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.components.BrandSeal
import com.parlee.app.ui.components.EffortTag
import com.parlee.app.ui.components.HandoverTag
import com.parlee.app.ui.components.IconCircle
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.StatTile
import com.parlee.app.ui.components.TabBrand
import com.parlee.app.ui.components.TabHeader
import com.parlee.app.ui.components.TabPage
import com.parlee.app.ui.components.Tag
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Motion
import com.parlee.app.ui.theme.Spacing
import com.parlee.app.ui.week.PrizeCard
import com.parlee.app.ui.week.prizeSupport

/**
 * Aba Acordo: diagnóstico da semana no cabeçalho, com o pedido de sugestão (Gemini ou regras locais),
 * prévia da divisão antes de aplicar, troca de uma tarefa e o prêmio combinado.
 */
@Composable
fun AiJudgeScreen(
    state: ParleeUiState,
    brand: TabBrand,
    onBalance: () -> Unit,
    onApplyPlan: () -> Unit,
    onDismissPlan: () -> Unit,
    onSelectSwapChore: (String?) -> Unit,
    onSelectSwapOption: (Int) -> Unit,
    onProposeSwap: () -> Unit,
    onSetPrize: (String) -> Unit,
    onMarkPaid: (WeekEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    val plan = state.judge.plan
    val preview = remember(plan, state.chores, state.residents) {
        plan?.let { PlanPreview.of(it, state.chores, state.residents) }
    }
    val weather = (state.weather as? WeatherState.Available)?.info

    TabPage(
        contentPadding = contentPadding,
        header = {
            TabHeader(
                brand,
                title = "Acordo",
                support = prizeSupport(state.currentWeek?.prize.orEmpty()),
                action = { SourceSeal(plan?.source ?: if (state.isGeminiConfigured) JudgeSource.AI else JudgeSource.OFFLINE) },
                card = { WeekDiagnosis(state, preview, onBalance) },
            )
        },
    ) {
        if (plan != null && preview != null) {
            item(key = "plan-header") {
                Column(Modifier.animateItem(fadeInSpec = Motion.surfaceEnter()).padding(top = Spacing.xs)) {
                    PlanHeader(JudgeTexts.sourceNote(plan.source, state.isGeminiConfigured), plan.diagnosis, preview.changes.size)
                }
            }
            items(preview.changes, key = { "plan-${it.chore.id}" }) { change ->
                ChangeCard(change, weather, Modifier.animateItem(fadeInSpec = Motion.surfaceEnter()))
            }
            item(key = "plan-actions") {
                PlanActions(preview, onApplyPlan, onDismissPlan, Modifier.animateItem(fadeInSpec = Motion.surfaceEnter()))
            }
        }
        item(key = "swap") {
            SwapCard(state, onSelectSwapChore, onSelectSwapOption, onProposeSwap, Modifier.animateItem().padding(top = Spacing.xs))
        }
        item(key = "prize") {
            PrizeCard(
                state.currentWeek, state.residents, state.pendingDebts, state.houseName, state.weekNumber, onSetPrize, onMarkPaid,
                Modifier.animateItem(),
            )
        }
    }
}

// region Diagnóstico

/** De onde vêm as sugestões. Só um selo: não responde ao toque. */
@Composable
private fun SourceSeal(source: JudgeSource) {
    // O mesmo recuo da linha de apoio, que conta com uma ação de 48dp ao lado.
    Box(Modifier.padding(bottom = Spacing.sm)) {
        if (source == JudgeSource.AI) {
            BrandSeal("Gemini IA", Icons.Outlined.AutoAwesome)
        } else {
            BrandSeal("Regras locais", Icons.Outlined.Rule)
        }
    }
}

/** Cartão do cabeçalho: diferença registrada agora × projetada pela sugestão, e o pedido à IA. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeekDiagnosis(state: ParleeUiState, preview: PlanPreview?, onBalance: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val gemini = state.isGeminiConfigured
    val isBalancing = state.judge.isBalancing

    // Em tela estreita o selo desce para a linha de baixo, sem cortar o título.
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Diagnóstico da Semana",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(end = Spacing.sm).semantics { heading() },
        )
        Tag(JudgeTexts.balanceLimit(), scheme.secondaryContainer, scheme.onSecondaryContainer)
    }
    Spacer(Modifier.height(Spacing.md))
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        StatTile("Diferença agora", "${WeekReferee.judge(state.residents).gapPoints} pts", JudgeTexts.balanceStatus(state.residents), tile)
        if (preview != null) {
            StatTile(
                "Com nova escala",
                "${WeekReferee.judge(preview.projected).gapPoints} pts",
                JudgeTexts.balanceStatus(preview.projected),
                tile,
                container = scheme.secondaryContainer,
                valueColor = scheme.onSecondaryContainer,
                contentColor = scheme.onSecondaryContainer,
            )
        } else {
            StatTile(
                "Com nova escala",
                "–",
                if (isBalancing) "Calculando…" else "Peça uma sugestão",
                tile,
                valueColor = scheme.onSurfaceVariant,
            )
        }
    }
    if (preview == null) {
        Spacer(Modifier.height(Spacing.md))
        Text(
            "${if (gemini) "O Gemini considera" else "As regras do Parlee consideram"} os pontos da semana, " +
                "o esforço das tarefas pendentes e a previsão do tempo.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
        )
    }
    Spacer(Modifier.height(Spacing.md))
    PrimaryButton(
        text = when {
            isBalancing -> "Analisando a semana…"
            gemini -> "Pedir sugestão à IA"
            else -> "Ver sugestão de divisão"
        },
        onClick = onBalance,
        modifier = Modifier.height(48.dp),
        leadingIcon = if (gemini) Icons.Outlined.AutoAwesome else null,
        trailingIcon = if (gemini) null else Icons.AutoMirrored.Outlined.ArrowForward,
        loading = isBalancing,
    )
}

// endregion

// region Prévia da divisão

@Composable
private fun PlanHeader(sourceNote: String, diagnosis: String, changes: Int) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Prévia da divisão",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Spacer(Modifier.width(Spacing.sm))
        Tag(JudgeTexts.adjustments(changes), scheme.secondaryContainer, scheme.onSecondaryContainer, style = MonoStyle)
    }
    Spacer(Modifier.height(Spacing.xs))
    Text(sourceNote, style = MaterialTheme.typography.labelLarge, color = scheme.secondary)
    if (diagnosis.isNotBlank()) {
        Spacer(Modifier.height(Spacing.xs))
        Text(diagnosis, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    }
}

/** Uma tarefa que muda de mãos: pontos, "{de} → {para}", esforço ou clima, e o motivo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChangeCard(change: PlanChange, weather: WeatherInfo?, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalParleeColors.current
    val chore = change.chore
    ParleeCard(modifier.semantics(mergeDescendants = true) {}) {
        Row {
            Text(chore.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.sm))
            Text("${chore.effortPoints} pts", style = MonoStyle, color = scheme.primary, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.height(Spacing.sm))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            HandoverTag(change.from, change.to)
            if (chore.isOutdoor && weather != null) {
                val (label, rainy) = outdoorContext(weather)
                if (rainy) {
                    Tag(label, scheme.secondaryContainer, scheme.onSecondaryContainer, Icons.Outlined.Umbrella)
                } else {
                    Tag(label, extra.sunAmberContainer, extra.onSunAmberContainer, Icons.Outlined.WbSunny)
                }
            } else {
                EffortTag(chore.effortPoints)
            }
        }
        if (change.reason.isNotBlank()) {
            Spacer(Modifier.height(Spacing.sm))
            Text("Motivo: ${change.reason}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
    }
}

/** Resumo da projeção e a decisão: aplicar ou cancelar. */
@Composable
private fun PlanActions(preview: PlanPreview, onApply: () -> Unit, onDismiss: () -> Unit, modifier: Modifier) {
    val changes = preview.changes
    Column(modifier.fillMaxWidth()) {
        if (preview.unchanged > 0) {
            PlanNote(
                if (changes.isEmpty()) "A proposta mantém os responsáveis atuais."
                else "${preview.unchanged} ${if (preview.unchanged == 1) "tarefa mantém" else "tarefas mantêm"} o responsável atual.",
            )
        }
        PlanNote(
            "Projeção se as tarefas atribuídas forem concluídas: " +
                preview.projected.joinToString(" · ") { "${it.name} ${it.weeklyPoints} pts" } + ".",
        )
        PlanNote(
            "Esforço que cada pessoa assume: " +
                preview.projected.joinToString(" · ") { "${it.name} ${preview.effort[it.id] ?: 0} pts" } + ".",
        )
        Spacer(Modifier.height(Spacing.sm))
        if (changes.isNotEmpty()) {
            PrimaryButton("Aplicar divisão", onApply, leadingIcon = Icons.Outlined.CheckCircle)
            Text(
                "Nada muda até você aplicar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm),
            )
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Cancelar") }
        } else {
            SecondaryButton("Fechar prévia", onDismiss, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PlanNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = Spacing.xs),
    )
}

/** Contexto real do clima para uma tarefa externa: rótulo curto e se é chuva. */
private fun outdoorContext(w: WeatherInfo): Pair<String, Boolean> = when {
    w.condition == WeatherInfo.Condition.RAINY -> "Chovendo agora" to true
    w.hoursUntilRain != null && w.hoursUntilRain < 3 -> "Chuva às ${w.rainAtHour}h" to true
    w.rainAtHour != null -> "Antes das ${w.rainAtHour}h" to false
    !w.isDay -> "Amanhã cedo" to false
    else -> "Tempo firme" to false
}

// endregion

// region Troca

@Composable
private fun SwapCard(
    state: ParleeUiState,
    onSelectChore: (String?) -> Unit,
    onSelectOption: (Int) -> Unit,
    onPropose: () -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val judge = state.judge
    val residents = state.residentsById
    val chores = state.chores.associateBy { it.id }
    val selectedOption = judge.swap?.options?.getOrNull(judge.selectedSwapIndex)

    ParleeCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Outlined.SwapHoriz, size = 36.dp, container = LocalParleeColors.current.brandPanelInset)
            Spacer(Modifier.width(Spacing.sm))
            Text("Trocar uma tarefa", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
            if (selectedOption != null && isSameWeight(selectedOption, chores)) {
                Spacer(Modifier.width(Spacing.sm))
                Tag("Mesmo peso", scheme.surfaceContainerHigh, scheme.onSurfaceVariant, style = MonoStyle)
            }
        }
        Spacer(Modifier.height(Spacing.lg))
        Text("Não consigo fazer hoje:", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(Spacing.sm))
        ChorePicker(
            selected = judge.swapChoreId?.let(chores::get),
            candidates = state.chores.filter { !it.isCompleted && it.assignedResidentId != null },
            residents = residents,
            onSelect = onSelectChore,
        )

        if (judge.isSwapping) {
            Row(Modifier.padding(top = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(Spacing.sm))
                Text("Negociando uma troca justa…", style = MaterialTheme.typography.bodyMedium)
            }
        }

        judge.swap?.let { swap ->
            Spacer(Modifier.height(Spacing.md))
            Text(
                JudgeTexts.sourceNote(swap.source, state.isGeminiConfigured),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.secondary,
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(swap.message, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            swap.options.forEachIndexed { index, option ->
                Spacer(Modifier.height(Spacing.sm))
                SwapOptionBox(
                    option, chores, residents,
                    selected = index == judge.selectedSwapIndex,
                    effort = effortLine(state, option),
                ) { onSelectOption(index) }
            }
            Spacer(Modifier.height(Spacing.md))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onSelectChore(null) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancelar") }
                Spacer(Modifier.width(Spacing.sm))
                SecondaryButton("Aplicar troca", onPropose)
            }
        }
    }
}

/** Campo em pílula que abre a lista das tarefas pendentes com responsável. */
@Composable
private fun ChorePicker(
    selected: ChoreEntity?,
    candidates: List<ChoreEntity>,
    residents: Map<String, ResidentEntity>,
    onSelect: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            enabled = candidates.isNotEmpty(),
            shape = CircleShape,
            color = LocalParleeColors.current.brandPanelInset,
            border = BorderStroke(1.dp, scheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().semantics { role = Role.DropdownList },
        ) {
            Row(
                Modifier.heightIn(min = 48.dp).padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    selected?.let { "${it.title} (${it.effortPoints} pts)" }
                        ?: if (candidates.isEmpty()) "Nenhuma tarefa com dono pendente" else "Escolha uma tarefa",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected == null) scheme.onSurfaceVariant else scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
            containerColor = LocalParleeColors.current.brandPanel,
        ) {
            candidates.forEach { chore ->
                DropdownMenuItem(
                    text = { Text("${chore.title} (${chore.effortPoints} pts) · ${residents[chore.assignedResidentId]?.name.orEmpty()}") },
                    onClick = {
                        expanded = false
                        onSelect(chore.id)
                    },
                )
            }
        }
    }
}

/** A troca dá e recebe os mesmos pontos? Repasse (sem tarefa de volta) não conta. */
private fun isSameWeight(option: SwapOption, chores: Map<String, ChoreEntity>): Boolean {
    val given = chores[option.givenChoreId] ?: return false
    val received = option.receivedChoreId?.let(chores::get) ?: return false
    return given.effortPoints == received.effortPoints
}

@Composable
private fun SwapOptionBox(
    option: SwapOption,
    chores: Map<String, ChoreEntity>,
    residents: Map<String, ResidentEntity>,
    selected: Boolean,
    effort: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val given = chores[option.givenChoreId]
    val received = option.receivedChoreId?.let(chores::get)
    val partner = residents[option.withResidentId]
    val border by animateColorAsState(if (selected) scheme.primary else scheme.outlineVariant, Motion.stateChange(), label = "swap")
    Surface(
        selected = selected,
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = LocalParleeColors.current.brandPanelInset,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
    ) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                if (received != null) "Troca equivalente sugerida:" else "Sugestão de repasse:",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.secondary,
            )
            Text(
                if (received != null) {
                    "${received.title} (${received.effortPoints} pts) com ${partner?.name.orEmpty()}."
                } else {
                    "${partner?.name.orEmpty()} assume ${given?.title.orEmpty()} (${given?.effortPoints ?: 0} pts)."
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(option.justification, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            Text(effort, style = MaterialTheme.typography.labelMedium, color = scheme.secondary)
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

// endregion
