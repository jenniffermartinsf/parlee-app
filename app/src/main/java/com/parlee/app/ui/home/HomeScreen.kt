package com.parlee.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate as drawRotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.Effort
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.HourForecast
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.components.ColorDot
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.ScreenHeading
import com.parlee.app.ui.components.color
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Motion
import com.parlee.app.ui.week.CloseWeekDialog
import com.parlee.app.ui.week.PrizeDialog
import kotlin.math.min
import kotlin.math.sign

/**
 * Aba Hoje: faixa do prêmio, tarefas combinadas (com filtro, previsão do tempo e concluídas
 * recolhíveis) e o equilíbrio da semana com o fechamento.
 */
@Composable
fun HomeScreen(
    state: ParleeUiState,
    onToggleChore: (ChoreEntity) -> Unit,
    onFilter: (String?) -> Unit,
    onRefreshWeather: () -> Unit,
    onSetPrize: (String) -> Unit,
    onCloseWeek: () -> Unit,
    onOpenAgreement: () -> Unit,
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
        item { ScreenHeading("Hoje") }
        item { PrizeStrip(state.currentWeek?.prize.orEmpty(), onSetPrize, onOpenAgreement) }
        item { TasksCard(state, onToggleChore, onFilter, onRefreshWeather) }
        item { BalanceCard(state.residents, state.isClosingWeek, onCloseWeek, onOpenAgreement) }
    }
}

// region Prêmio

@Composable
private fun PrizeStrip(prize: String, onSetPrize: (String) -> Unit, onOpenAgreement: () -> Unit) {
    val extra = LocalParleeColors.current
    val scheme = MaterialTheme.colorScheme
    var editing by rememberSaveable { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extra.prizeContainer,
        border = BorderStroke(1.dp, extra.prizeIconContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(extra.prizeIconContainer),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = extra.onPrizeContainer, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Prêmio da semana", style = MaterialTheme.typography.labelSmall, color = extra.onPrizeContainer)
                Text(
                    prize.ifBlank { "Ainda sem prêmio" },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (prize.isBlank()) scheme.onSurfaceVariant else scheme.onSurface,
                )
            }
            if (prize.isBlank()) {
                TextButton(onClick = { editing = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Combinar prêmio", color = scheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                TextButton(onClick = onOpenAgreement, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Ver regras", color = scheme.primary, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
    if (editing) {
        PrizeDialog(initial = prize, onDismiss = { editing = false }, onSave = { onSetPrize(it); editing = false })
    }
}

// endregion

// region Tarefas

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasksCard(
    state: ParleeUiState,
    onToggleChore: (ChoreEntity) -> Unit,
    onFilter: (String?) -> Unit,
    onRefreshWeather: () -> Unit,
) {
    val residentsById = state.residentsById
    val visible = state.visibleChores
    val pending = visible.filter { !it.isCompleted }
    val done = visible.filter { it.isCompleted }
    // Externas pendentes da casa toda: a orientação do clima vale para todo mundo.
    val outdoorPending = state.chores.filter { !it.isCompleted && it.isOutdoor }
    var showDone by rememberSaveable { mutableStateOf(false) }

    ParleeCard(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Tarefas combinadas",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Text(
                "${pending.size} ${if (pending.size == 1) "pendente" else "pendentes"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterPill("Todos", null, state.filterResidentId == null) { onFilter(null) }
            val mine = state.accountResidentId
            val ordered = state.residents.sortedWith(compareBy<ResidentEntity>({ it.id != mine }, { it.id }))
            ordered.forEach { r ->
                FilterPill(if (r.id == mine) "Minhas" else r.name, r.color, state.filterResidentId == r.id) { onFilter(r.id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        WeatherStrip(state.weather, outdoorPending, onRefreshWeather)
        Spacer(Modifier.height(4.dp))

        if (pending.isEmpty()) {
            Text(
                if (visible.isEmpty()) "Nenhuma tarefa por aqui." else "Tudo feito por aqui. 🎉",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
        pending.forEachIndexed { index, chore ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            TaskRow(chore, chore.assignedResidentId?.let(residentsById::get)) { onToggleChore(chore) }
        }

        if (done.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            val rotation by animateFloatAsState(if (showDone) 180f else 0f, Motion.stateChange(), label = "chevron")
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClickLabel = if (showDone) "Recolher concluídas" else "Mostrar concluídas") { showDone = !showDone }
                    .semantics { stateDescription = if (showDone) "Expandido" else "Recolhido" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Concluídas (${done.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(rotation),
                )
            }
            AnimatedVisibility(showDone, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Column {
                    done.forEachIndexed { index, chore ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        TaskRow(chore, chore.assignedResidentId?.let(residentsById::get)) { onToggleChore(chore) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(text: String, dot: Color?, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) scheme.primaryContainer.copy(alpha = 0.16f) else Color.Transparent, Motion.stateChange(), label = "chip",
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = container,
        contentColor = if (selected) scheme.primary else scheme.onSurfaceVariant,
        border = if (selected) BorderStroke(1.dp, scheme.primary.copy(alpha = 0.35f)) else null,
        modifier = Modifier.heightIn(min = 44.dp).semantics { this.selected = selected },
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                ColorDot(dot)
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Linha inteira é o alvo de toque: concluir ou reabrir. */
@Composable
private fun TaskRow(chore: ChoreEntity, resident: ResidentEntity?, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val done = chore.isCompleted
    val owner = resident?.name ?: "Sem responsável"
    val effort = Effort.fromPoints(chore.effortPoints).label
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = done, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics(mergeDescendants = true) {
                contentDescription = "${if (done) "Reabrir" else "Concluir"} ${chore.title}, $owner, ${chore.effortPoints} pontos"
            }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CheckBox(done)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                chore.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (done) scheme.onSurfaceVariant else scheme.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(resident?.color ?: scheme.outline, 7.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    "$owner · $effort${if (chore.isOutdoor) " · Externa" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            if (done) "${chore.effortPoints} pts" else "+${chore.effortPoints} pts",
            style = MonoStyle,
            color = if (done) scheme.onSurfaceVariant else scheme.primary,
        )
    }
}

@Composable
private fun CheckBox(checked: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (checked) scheme.secondary else Color.Transparent, Motion.stateChange(), label = "check")
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .size(24.dp)
            .clip(shape)
            .background(fill)
            .border(1.5.dp, if (checked) scheme.secondary else scheme.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.onSecondary, modifier = Modifier.size(16.dp))
    }
}

// endregion

// region Clima

@Composable
private fun WeatherStrip(state: WeatherState, outdoorPending: List<ChoreEntity>, onRetry: () -> Unit) {
    val extra = LocalParleeColors.current
    val scheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(false) }
    val info = (state as? WeatherState.Available)?.info
    val onColor = extra.onSunAmberContainer

    Surface(shape = RoundedCornerShape(12.dp), color = extra.sunAmberContainer, contentColor = onColor, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(
                        onClickLabel = when {
                            info != null -> if (expanded) "Recolher previsão por hora" else "Ver previsão por hora"
                            state is WeatherState.Unavailable -> "Tentar de novo"
                            else -> null
                        },
                        enabled = state !is WeatherState.Loading,
                    ) { if (info != null) expanded = !expanded else onRetry() }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                    when {
                        state is WeatherState.Loading -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = onColor)
                        info == null -> Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(22.dp))
                        else -> Icon(weatherIcon(info.condition, info.isDay, 0), contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    when {
                        state is WeatherState.Loading -> {
                            Text("Consultando a previsão…", style = MaterialTheme.typography.titleSmall)
                            Text("Open-Meteo", style = MaterialTheme.typography.bodySmall, color = onColor.copy(alpha = 0.8f))
                        }
                        state is WeatherState.Unavailable -> {
                            Text("Previsão indisponível", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Sem conexão agora. Toque para tentar de novo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = onColor.copy(alpha = 0.85f),
                            )
                        }
                        info != null -> {
                            Text("${info.city} · ${info.temperatureC}°C", style = MaterialTheme.typography.titleSmall)
                            Text(nextWindow(info), style = MaterialTheme.typography.bodySmall, color = onColor.copy(alpha = 0.9f))
                        }
                    }
                }
                if (info != null) {
                    val rotation by animateFloatAsState(if (expanded) 180f else 0f, Motion.stateChange(), label = "hourly")
                    Text("Por hora", style = MaterialTheme.typography.labelMedium)
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp).rotate(rotation))
                }
            }
            if (info != null) {
                AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column {
                        HorizontalDivider(color = onColor.copy(alpha = 0.2f))
                        Column(Modifier.padding(12.dp)) {
                            outdoorAdvice(info, outdoorPending)?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(8.dp))
                            }
                            Text("Chance de chuva nas próximas 12 horas", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(8.dp))
                            info.next12h.chunked(6).forEach { row ->
                                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { h -> HourChip(h, Modifier.weight(1f)) }
                                    repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            Text("Dados: Open-Meteo.com", style = MaterialTheme.typography.labelSmall, color = onColor.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourChip(h: HourForecast, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val rainy = h.precipitationProbability >= 50 || h.condition == WeatherInfo.Condition.RAINY
    val bg = if (rainy) scheme.secondaryContainer else scheme.surfaceContainerLowest.copy(alpha = 0.7f)
    val fg = if (rainy) scheme.onSecondaryContainer else LocalParleeColors.current.onSunAmberContainer
    Column(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = "${h.hour} horas, ${h.precipitationProbability}% de chance de chuva" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("${h.hour}h", style = MaterialTheme.typography.labelSmall, color = fg)
        Icon(weatherIcon(h.condition, h.isDay, h.precipitationProbability), contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Text("${h.precipitationProbability}%", style = MonoStyle.copy(fontSize = 12.sp), color = fg)
    }
}

private fun weatherIcon(condition: WeatherInfo.Condition, isDay: Boolean, rainChance: Int): ImageVector = when {
    condition == WeatherInfo.Condition.RAINY || rainChance >= 50 -> Icons.Outlined.Umbrella
    condition == WeatherInfo.Condition.SUNNY && isDay -> Icons.Outlined.WbSunny
    !isDay -> Icons.Outlined.DarkMode
    else -> Icons.Outlined.Cloud
}

/** A próxima janela relevante: quando a chuva chega ou quando ela passa. */
private fun nextWindow(info: WeatherInfo): String = when {
    info.condition == WeatherInfo.Condition.RAINY -> info.outlook
    info.rainAtHour != null -> "Chuva prevista às ${info.rainAtHour}h"
    else -> info.outlook
}

/** Vale adiantar ou adiar as tarefas externas pendentes? */
private fun outdoorAdvice(info: WeatherInfo, outdoor: List<ChoreEntity>): String? {
    if (outdoor.isEmpty()) return null
    val names = WeekReferee.joinNames(outdoor.map { it.title.replaceFirstChar(Char::lowercase) })
    return when {
        info.condition == WeatherInfo.Condition.RAINY -> "Adie $names: ${info.outlook.replaceFirstChar(Char::lowercase)}."
        info.hoursUntilRain != null && info.hoursUntilRain < 3 -> "Adie $names: chuva prevista às ${info.rainAtHour}h."
        info.rainAtHour != null -> "Vale adiantar $names antes das ${info.rainAtHour}h."
        !info.isDay -> "Deixe $names para amanhã cedo."
        else -> "Tempo firme: bom momento para $names."
    }
}

// endregion

// region Equilíbrio

@Composable
private fun BalanceCard(
    residents: List<ResidentEntity>,
    isClosing: Boolean,
    onCloseWeek: () -> Unit,
    onOpenAgreement: () -> Unit,
) {
    var confirmClose by rememberSaveable { mutableStateOf(false) }
    BalancePanel(residents) {
        Spacer(Modifier.height(4.dp))
        BalanceAction(if (isClosing) "Fechando a semana…" else "Fechar semana e ver resultado", enabled = !isClosing) { confirmClose = true }
        Spacer(Modifier.height(8.dp))
        BalanceAction("Ver acordo da semana", enabled = true, onClick = onOpenAgreement)
    }
    if (confirmClose) {
        CloseWeekDialog(onConfirm = { confirmClose = false; onCloseWeek() }, onDismiss = { confirmClose = false })
    }
}

/** Card verde "Equilíbrio da semana": balança, diferença e barras por pessoa. Reutilizado no Acordo. */
@Composable
fun BalancePanel(residents: List<ResidentEntity>, actions: @Composable () -> Unit = {}) {
    val extra = LocalParleeColors.current
    val byId = residents.sortedBy { it.id }
    val gap = if (residents.isEmpty()) 0 else residents.maxOf { it.weeklyPoints } - residents.minOf { it.weeklyPoints }
    val biggest = maxOf(WeekReferee.GOAL, residents.maxOfOrNull { it.weeklyPoints } ?: 0).toFloat()
    val first = byId.firstOrNull()?.weeklyPoints ?: 0
    val last = byId.lastOrNull()?.weeklyPoints ?: 0
    val tilt by animateFloatAsState(sign((last - first).toFloat()) * min(9f, gap / 12f), Motion.surfaceEnter(), label = "tilt")

    Surface(shape = MaterialTheme.shapes.large, color = extra.balanceContainer, contentColor = extra.onBalanceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Equilíbrio da semana", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f).semantics { heading() })
                Text("Parcial", style = MaterialTheme.typography.labelSmall, color = extra.balanceMuted)
            }
            if (byId.size >= 2) {
                val leftColor = lerp(byId.first().color, Color.White, 0.55f)
                val rightColor = lerp(byId.last().color, Color.White, 0.6f)
                val leftSize = 16f + 10f * (first / biggest).coerceIn(0f, 1f)
                val rightSize = 16f + 10f * (last / biggest).coerceIn(0f, 1f)
                val line = extra.balanceMuted
                Canvas(Modifier.fillMaxWidth().height(96.dp).clearAndSetSemantics { }) {
                    val cx = size.width / 2
                    val cy = size.height * 0.5f
                    // Fulcro
                    drawArc(line.copy(alpha = 0.6f), 180f, 180f, false, topLeft = Offset(cx - 22.dp.toPx(), cy + 4.dp.toPx()), size = androidx.compose.ui.geometry.Size(44.dp.toPx(), 56.dp.toPx()), style = Stroke(1.dp.toPx()))
                    drawRotate(tilt, Offset(cx, cy)) {
                        val half = size.width * 0.36f
                        drawLine(line, Offset(cx - half, cy), Offset(cx + half, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(leftColor, leftSize.dp.toPx(), Offset(cx - half + leftSize.dp.toPx(), cy - leftSize.dp.toPx()))
                        drawCircle(rightColor, rightSize.dp.toPx(), Offset(cx + half - rightSize.dp.toPx(), cy - rightSize.dp.toPx()))
                        drawCircle(line, 5.dp.toPx(), Offset(cx, cy))
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text("$gap", style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp))
                Spacer(Modifier.width(8.dp))
                Text("pts de diferença", style = MaterialTheme.typography.bodyMedium, color = extra.balanceMuted, modifier = Modifier.padding(bottom = 5.dp))
            }
            Spacer(Modifier.height(12.dp))
            byId.forEach { r ->
                val progress by animateFloatAsState((r.weeklyPoints / biggest).coerceIn(0f, 1f), Motion.surfaceEnter(), label = "bar")
                Column(Modifier.padding(bottom = 10.dp).semantics(mergeDescendants = true) {}) {
                    Row {
                        Text(r.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("${r.weeklyPoints} pts", style = MonoStyle)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                        Box(Modifier.fillMaxWidth(progress).height(6.dp).clip(CircleShape).background(lerp(r.color, Color.White, 0.5f)))
                    }
                }
            }
            Text(
                weekStanding(residents, gap),
                style = MaterialTheme.typography.bodySmall,
                color = extra.balanceMuted,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            actions()
        }
    }
}

private fun weekStanding(residents: List<ResidentEntity>, gap: Int): String {
    if (residents.isEmpty()) return "Cadastre os moradores na aba Casa."
    val leader = residents.maxOf { it.weeklyPoints }
    return when {
        leader < WeekReferee.GOAL -> "Faltam ${WeekReferee.GOAL - leader} pts para alguém chegar à meta de ${WeekReferee.GOAL} pts."
        gap <= WeekReferee.BALANCED_GAP -> "Até ${WeekReferee.BALANCED_GAP} pts de diferença: se fecharem agora, o prêmio é da casa toda."
        else -> "Acima de ${WeekReferee.BALANCED_GAP} pts de diferença, o prêmio vai para quem somou mais."
    }
}

@Composable
private fun BalanceAction(text: String, enabled: Boolean, onClick: () -> Unit) {
    val extra = LocalParleeColors.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, extra.balanceMuted.copy(alpha = 0.5f)),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            contentColor = extra.onBalanceContainer,
            disabledContentColor = extra.onBalanceContainer.copy(alpha = 0.6f),
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

// endregion
