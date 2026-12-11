package com.parlee.app.ui.judge

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.parlee.app.data.local.ChoreEntity
import com.parlee.app.data.local.Effort
import com.parlee.app.data.local.ResidentEntity
import com.parlee.app.data.model.Assignment
import com.parlee.app.data.model.JudgeSource
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.components.AppHeader
import com.parlee.app.ui.components.IconCircle
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.ScreenTitle
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.SectionHeader
import com.parlee.app.ui.components.Tag
import com.parlee.app.ui.components.textColor
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import kotlin.math.roundToInt

@Composable
fun AiJudgeScreen(
    state: ParleeUiState,
    onBalance: () -> Unit,
    onApplyPlan: () -> Unit,
    onSelectSwapChore: (Int?) -> Unit,
    onSelectSwapOption: (Int) -> Unit,
    onProposeSwap: () -> Unit,
    onToggleTheme: () -> Unit,
    contentPadding: PaddingValues,
) {
    val judge = state.judge
    val residents = state.residentsById
    val chores = state.chores.associateBy { it.id }
    val plan = judge.plan
    val weather = (state.weather as? WeatherState.Available)?.info

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { AppHeader(state.houseLabel, state.isDarkTheme, onToggleTheme) }
        item { ScreenTitle("Juiz IA") }
        item { DiagnosisCard(state.residents, plan?.diagnosis, plan?.summary) }
        item {
            PrimaryButton(
                text = if (judge.isBalancing) "O Juiz está deliberando…" else "Equilibrar Semana com IA",
                onClick = onBalance,
                leadingIcon = Icons.Outlined.AutoAwesome,
                loading = judge.isBalancing,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        if (!state.isGeminiConfigured && plan == null) {
            item {
                Text(
                    "Modo offline: o Juiz usa regras locais. Adicione GEMINI_API_KEY para ativar o Gemini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (plan != null) {
            val changes = plan.assignments.count { chores[it.choreId]?.assignedResidentId != it.residentId }
            item {
                SectionHeader("Escala Sugerida") {
                    Tag(
                        "$changes ajuste${if (changes == 1) "" else "s"}",
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MonoStyle,
                    )
                }
                Text(
                    if (plan.source == JudgeSource.AI) "Gerado pelo Gemini" else "Gerado offline pelas regras do Juiz",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(plan.assignments, key = { "plan-${it.choreId}" }) { a ->
                val chore = chores[a.choreId] ?: return@items
                AssignmentCard(a, chore, residents[a.residentId], weather, Modifier.animateItem())
            }
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    PrimaryButton(
                        "Aplicar Escala na Casa",
                        onApplyPlan,
                        leadingIcon = Icons.Outlined.CheckCircle,
                        enabled = plan.assignments.isNotEmpty(),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }

        item { SwapCard(state, onSelectSwapChore, onSelectSwapOption, onProposeSwap, Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun DiagnosisCard(residents: List<ResidentEntity>, aiDiagnosis: String?, summary: String?) {
    val over = residents.maxByOrNull { it.weeklyPoints }
    val under = residents.minByOrNull { it.weeklyPoints }
    val avg = if (residents.isEmpty()) 0 else residents.sumOf { it.weeklyPoints }.toDouble().div(residents.size).roundToInt()
    val unbalanced = over != null && under != null && over.weeklyPoints - under.weeklyPoints > 30

    ParleeCard(elevation = 6.dp, contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Outlined.Balance, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Text("Diagnóstico da Semana", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            if (unbalanced) {
                Tag("Desequilíbrio", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
            } else {
                Tag("Equilibrado", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Spacer(Modifier.height(14.dp))
        val quote = aiDiagnosis ?: when {
            over == null || under == null -> "Cadastre os moradores para o Juiz analisar a semana."
            unbalanced -> "${over.name} carregou a casa nas costas essa semana — hora de ${under.name} entrar em campo!"
            else -> "Casa em harmonia: ninguém está carregando mais do que deveria. 🤝"
        }
        Text("\"$quote\"", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Normal)
        summary?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (over != null && under != null && over.id != under.id) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BentoTile("Carregou mais", over, "+${over.weeklyPoints - avg} pts acima", over.textColor, Modifier.weight(1f))
                BentoTile("Precisa compensar", under, "${under.weeklyPoints - avg} pts abaixo", under.textColor, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BentoTile(label: String, resident: ResidentEntity, detail: String, nameColor: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(resident.name, style = MaterialTheme.typography.headlineMedium, color = nameColor)
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MonoStyle)
        }
    }
}

@Composable
private fun AssignmentCard(a: Assignment, chore: ChoreEntity, resident: ResidentEntity?, weather: WeatherInfo?, modifier: Modifier) {
    val extra = LocalParleeColors.current
    ParleeCard(modifier, elevation = 2.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(chore.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text("${chore.effortPoints} pts", style = MonoStyle, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tint = resident?.textColor ?: MaterialTheme.colorScheme.outline
            Tag("→ ${resident?.name ?: "?"}", tint.copy(alpha = 0.18f), tint)
            if (chore.isOutdoor && weather != null) {
                when (weather.condition) {
                    WeatherInfo.Condition.RAINY -> Tag("Chuva ${weather.temperatureC}°C", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, Icons.Outlined.Umbrella)
                    WeatherInfo.Condition.SUNNY -> Tag("Sol ${weather.temperatureC}°C", extra.sunAmberContainer, extra.onSunAmberContainer, Icons.Outlined.WbSunny)
                    WeatherInfo.Condition.CLOUDY -> Tag("Nublado ${weather.temperatureC}°C", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                }
            } else {
                Text(Effort.fromPoints(chore.effortPoints).label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Motivo IA: ${a.justification}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SwapCard(
    state: ParleeUiState,
    onSelectChore: (Int?) -> Unit,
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
            Text("Troca Justa", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            Tag("Equivalente", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant, style = MonoStyle)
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
            Text(swap.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            swap.options.forEachIndexed { index, option ->
                Spacer(Modifier.height(10.dp))
                SwapOptionBox(option, chores, residents, index == judge.selectedSwapIndex, success) { onSelectOption(index) }
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onSelectChore(null) }) { Text("Cancelar") }
                Spacer(Modifier.width(8.dp))
                SecondaryButton("Propor troca", onPropose)
            }
        }
    }
}

@Composable
private fun SwapOptionBox(
    option: SwapOption,
    chores: Map<Int, ChoreEntity>,
    residents: Map<Int, ResidentEntity>,
    selected: Boolean,
    labelColor: androidx.compose.ui.graphics.Color,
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
        }
    }
}
