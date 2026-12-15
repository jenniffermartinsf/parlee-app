package com.parlee.app.ui.home

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import com.parlee.app.ui.components.EffortTag
import com.parlee.app.ui.components.OutdoorTag
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.TabHeaderAction
import com.parlee.app.ui.components.Tag
import com.parlee.app.ui.theme.Spacing
import com.parlee.app.ui.components.TabBrand
import com.parlee.app.ui.components.TabHeader
import com.parlee.app.ui.components.TabPage
import com.parlee.app.ui.week.prizeSupport
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.HourForecast
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.TabTexts
import com.parlee.app.ui.components.ColorDot
import com.parlee.app.ui.components.color
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Motion
import com.parlee.app.ui.week.CloseWeekDialog
import com.parlee.app.ui.week.PrizeDialog
import kotlin.math.min
import kotlin.math.sign

/**
 * Aba Hoje: equilíbrio da semana no cabeçalho, previsão do tempo, tarefas combinadas com filtro por
 * moradora e o fechamento da semana.
 */
@Composable
fun HomeScreen(
    state: ParleeUiState,
    brand: TabBrand,
    onToggleChore: (ChoreEntity) -> Unit,
    onFilter: (String?) -> Unit,
    onRefreshWeather: () -> Unit,
    onSetPrize: (String) -> Unit,
    onCloseWeek: () -> Unit,
    contentPadding: PaddingValues,
) {
    val prize = state.currentWeek?.prize.orEmpty()
    val residents = TabTexts.inOrder(state.residents, state.accountResidentId)
    val residentsById = state.residentsById
    val (done, pending) = state.visibleChores.partition { it.isCompleted }
    // Externas pendentes da casa toda: a orientação do clima vale para todo mundo.
    val outdoorPending = state.chores.filter { !it.isCompleted && it.isOutdoor }
    var showPrize by rememberSaveable { mutableStateOf(false) }
    var confirmClose by rememberSaveable { mutableStateOf(false) }

    TabPage(
        contentPadding = contentPadding,
        header = {
            TabHeader(
                brand,
                title = "Hoje",
                support = prizeSupport(prize),
                action = {
                    TabHeaderAction(
                        if (prize.isBlank()) "Combinar prêmio" else "Ver regras",
                        Icons.Outlined.EmojiEvents,
                    ) { showPrize = true }
                },
                card = { WeekBalance(residents) },
            )
        },
    ) {
        item(key = "weather") {
            WeatherCard(state.weather, outdoorPending, onRefreshWeather, Modifier.padding(top = Spacing.xs))
        }
        item(key = "chores-header") { ChoresHeader(residents, state.filterResidentId, pending.size, onFilter) }
        if (pending.isEmpty()) {
            item(key = "chores-empty") {
                Text(
                    if (done.isEmpty()) "Nenhuma tarefa por aqui." else "Tudo feito por aqui. 🎉",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Spacing.sm),
                )
            }
        }
        items(pending + done, key = { "c-${it.id}" }) { chore ->
            ChoreCard(chore, chore.assignedResidentId?.let(residentsById::get), Modifier.animateItem()) { onToggleChore(chore) }
        }
        item(key = "close-week") {
            SecondaryButton(
                if (state.isClosingWeek) "Fechando a semana…" else "Fechar semana e ver resultado",
                { if (!state.isClosingWeek) confirmClose = true },
                Modifier.fillMaxWidth().padding(top = Spacing.sm),
            )
        }
    }

    if (showPrize) {
        PrizeDialog(
            initial = prize,
            houseName = state.houseName,
            weekNumber = state.weekNumber,
            onDismiss = { showPrize = false },
            onSave = { onSetPrize(it); showPrize = false },
        )
    }
    if (confirmClose) {
        CloseWeekDialog(onConfirm = { confirmClose = false; onCloseWeek() }, onDismiss = { confirmClose = false })
    }
}

// region Equilíbrio da semana

/** Conteúdo do cartão do cabeçalho: diferença, barra inclinada, pontos por moradora e a regra. */
@Composable
private fun WeekBalance(residents: List<ResidentEntity>) {
    val scheme = MaterialTheme.colorScheme
    val gap = if (residents.isEmpty()) 0 else residents.maxOf { it.weeklyPoints } - residents.minOf { it.weeklyPoints }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Balance, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(Spacing.xs))
        Text(
            "Equilíbrio da semana",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Spacer(Modifier.width(Spacing.sm))
        Box(Modifier.clearAndSetSemantics { contentDescription = "$gap pontos de diferença" }) {
            Tag("$gap pts dif.", scheme.surfaceContainerHigh, scheme.primary, style = MonoStyle)
        }
    }
    if (residents.isEmpty()) {
        Spacer(Modifier.height(Spacing.sm))
        Text("Cadastre os moradores na aba Casa.", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        return
    }
    Spacer(Modifier.height(Spacing.md))
    BalanceBar(residents)
    Spacer(Modifier.height(Spacing.md))
    // Quatro moradoras ficam melhor em 2×2 do que em 3+1.
    val columns = if (residents.size == 4) 2 else minOf(residents.size, 3)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        residents.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                row.forEach { ResidentScore(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Spacer(Modifier.height(Spacing.md))
    Text(TabTexts.balanceRule(), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
}

/** Barra com a fatia de cada moradora, pendendo para a ponta com mais pontos. Os números vêm nos blocos abaixo. */
@Composable
private fun BalanceBar(residents: List<ResidentEntity>) {
    val points = residents.map { it.weeklyPoints.coerceAtLeast(0) }
    val tilt by animateFloatAsState(TabTexts.balanceTilt(points), Motion.surfaceEnter(), label = "tilt")
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        Modifier.fillMaxWidth().height(20.dp).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { rotationZ = tilt }
                .height(8.dp)
                .clip(CircleShape)
                .background(track),
        ) {
            residents.zip(points).filter { it.second > 0 }.forEach { (resident, value) ->
                key(resident.id) {
                    val share by animateFloatAsState(value.toFloat(), Motion.surfaceEnter(), label = "share")
                    Box(Modifier.weight(share.coerceAtLeast(0.01f)).fillMaxHeight().background(resident.color))
                }
            }
        }
    }
}

@Composable
private fun ResidentScore(resident: ResidentEntity, modifier: Modifier) {
    Column(
        modifier
            .background(LocalParleeColors.current.brandPanelInset, MaterialTheme.shapes.medium)
            .semantics(mergeDescendants = true) { contentDescription = "${resident.name}, ${resident.weeklyPoints} pontos" }
            .padding(horizontal = Spacing.sm, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorDot(resident.color, 10.dp)
            Spacer(Modifier.width(Spacing.xs))
            Text(resident.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("${resident.weeklyPoints} pts", style = MonoStyle, maxLines = 1)
    }
}

// endregion

// region Tarefas

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoresHeader(residents: List<ResidentEntity>, filter: String?, pending: Int, onFilter: (String?) -> Unit) {
    Column(Modifier.padding(top = Spacing.xs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Tarefas combinadas",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Spacer(Modifier.width(Spacing.sm))
            Tag(
                TabTexts.pending(pending),
                LocalParleeColors.current.brandPanel,
                MaterialTheme.colorScheme.primary,
                style = MonoStyle.copy(fontSize = 12.sp),
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        // Os 48dp de alvo de cada pílula já separam as linhas.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FilterPill("Todos", null, filter == null) { onFilter(null) }
            residents.forEach { r -> FilterPill(r.name, r.color, filter == r.id) { onFilter(r.id) } }
        }
    }
}

@Composable
private fun FilterPill(text: String, dot: Color?, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) scheme.primary else LocalParleeColors.current.brandPanel, Motion.stateChange(), label = "chip",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        shadowElevation = 1.dp,
        modifier = Modifier.semantics { this.selected = selected },
    ) {
        Row(Modifier.padding(horizontal = Spacing.lg, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                // Na pílula selecionada o ponto ganha um anel: a cor da moradora pode ser a do próprio fundo.
                Box(Modifier.background(if (selected) scheme.onPrimary else Color.Transparent, CircleShape).padding(1.5.dp)) {
                    ColorDot(dot, 10.dp)
                }
                Spacer(Modifier.width(Spacing.xs))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** O cartão inteiro é o alvo de toque: concluir ou reabrir. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoreCard(chore: ChoreEntity, resident: ResidentEntity?, modifier: Modifier, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val done = chore.isCompleted
    val container by animateColorAsState(
        if (done) scheme.surfaceContainerLow else LocalParleeColors.current.brandPanel, Motion.stateChange(), label = "chore",
    )
    Surface(
        shape = MaterialTheme.shapes.large,
        color = container,
        shadowElevation = if (done) 0.dp else 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .toggleable(value = done, role = Role.Checkbox, onValueChange = { onToggle() })
                .clearAndSetSemantics { contentDescription = TabTexts.choreAction(chore, resident?.name) }
                .padding(Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckCircle(done)
            Spacer(Modifier.width(Spacing.md))
            Column(Modifier.weight(1f)) {
                Row {
                    Text(
                        chore.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (done) scheme.onSurfaceVariant else scheme.onSurface,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text(
                        if (done) "Feito · ${chore.effortPoints} pts" else "+${chore.effortPoints} pts",
                        style = MonoStyle,
                        color = if (done) scheme.secondary else scheme.primary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.height(Spacing.xs))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Row(Modifier.align(Alignment.CenterVertically), verticalAlignment = Alignment.CenterVertically) {
                        ColorDot(resident?.color ?: scheme.outline)
                        Spacer(Modifier.width(Spacing.xs))
                        Text(
                            resident?.name ?: "Sem responsável",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    EffortTag(chore.effortPoints)
                    if (chore.isOutdoor) OutdoorTag()
                }
            }
        }
    }
}

@Composable
private fun CheckCircle(checked: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (checked) scheme.primary else Color.Transparent, Motion.stateChange(), label = "check")
    Box(
        Modifier
            .size(22.dp)
            .background(fill, CircleShape)
            .border(1.5.dp, if (checked) scheme.primary else scheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
    }
}

// endregion

// region Clima

@Composable
private fun WeatherCard(state: WeatherState, outdoorPending: List<ChoreEntity>, onRetry: () -> Unit, modifier: Modifier) {
    val extra = LocalParleeColors.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val info = (state as? WeatherState.Available)?.info
    val onColor = extra.onSunAmberContainer

    Surface(shape = MaterialTheme.shapes.large, color = extra.sunAmberContainer, contentColor = onColor, modifier = modifier.fillMaxWidth()) {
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
                    .semantics { if (info != null) stateDescription = if (expanded) "Expandido" else "Recolhido" }
                    .padding(Spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).background(extra.brandPanel, CircleShape), contentAlignment = Alignment.Center) {
                    when {
                        state is WeatherState.Loading -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = extra.sunAmber)
                        info == null -> Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = extra.sunAmber, modifier = Modifier.size(20.dp))
                        else -> Icon(weatherIcon(info.condition, info.isDay, 0), contentDescription = null, tint = extra.sunAmber, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(Spacing.sm))
                Column(Modifier.weight(1f)) {
                    val (title, detail) = when {
                        info != null -> "${info.city} · ${info.temperatureC}°C" to TabTexts.weatherWindow(info)
                        state is WeatherState.Loading -> "Consultando a previsão…" to "Open-Meteo"
                        else -> "Previsão indisponível" to "Sem conexão agora. Toque para tentar de novo."
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(detail, style = MaterialTheme.typography.bodySmall)
                }
                if (info != null) {
                    val rotation by animateFloatAsState(if (expanded) 180f else 0f, Motion.stateChange(), label = "hourly")
                    Spacer(Modifier.width(Spacing.sm))
                    Row(
                        Modifier
                            .background(extra.brandPanel, CircleShape)
                            .padding(start = Spacing.md, end = Spacing.sm, top = Spacing.xs, bottom = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Por hora", style = MaterialTheme.typography.labelSmall)
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(16.dp).rotate(rotation))
                    }
                }
            }
            if (info != null) {
                AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column {
                        HorizontalDivider(color = onColor.copy(alpha = 0.2f))
                        Column(Modifier.padding(Spacing.lg)) {
                            outdoorAdvice(info, outdoorPending)?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(Spacing.sm))
                            }
                            Text("Chance de chuva nas próximas 12 horas", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(Spacing.sm))
                            info.next12h.chunked(6).forEach { row ->
                                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { h -> HourChip(h, Modifier.weight(1f)) }
                                    repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            Text("Dados: Open-Meteo.com", style = MaterialTheme.typography.labelSmall, color = onColor.copy(alpha = 0.8f))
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

// region Equilíbrio (cartão da aba Acordo)

/** Card verde "Equilíbrio da semana": balança, diferença e barras por pessoa. Só a aba Acordo usa. */
@Composable
fun BalancePanel(residents: List<ResidentEntity>) {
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
            )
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

// endregion
