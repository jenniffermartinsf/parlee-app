package com.parlee.app.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.data.local.ChoreEntity
import com.parlee.app.data.local.ResidentEntity
import com.parlee.app.data.model.HourForecast
import com.parlee.app.data.model.WeatherInfo
import com.parlee.app.data.model.WeatherState
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.components.AppHeader
import com.parlee.app.ui.components.Avatar
import com.parlee.app.ui.components.ColorDot
import com.parlee.app.ui.components.EffortTag
import com.parlee.app.ui.components.OutdoorTag
import com.parlee.app.ui.components.OutlinePill
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.ScreenTitle
import com.parlee.app.ui.components.SectionHeader
import com.parlee.app.ui.components.color
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Motion
import com.parlee.app.data.local.WeekEntity
import com.parlee.app.ui.week.WeekAgreementCard

@Composable
fun HomeScreen(
    state: ParleeUiState,
    onToggleChore: (ChoreEntity) -> Unit,
    onFilter: (Int?) -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleTheme: () -> Unit,
    onSetPrize: (String) -> Unit,
    onCloseWeek: () -> Unit,
    onMarkPaid: (WeekEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    val residentsById = state.residentsById
    val pending = state.chores.filter { !it.isCompleted }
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
        item {
            ScreenTitle("Placar & Hoje") {
                OutlinePill("Meta: ${ParleeUiState.WEEKLY_GOAL} pts/sem")
            }
        }
        item { ScoreboardCard(state.residents, Modifier.padding(top = 4.dp)) }
        item {
            WeekAgreementCard(
                week = state.currentWeek,
                residents = state.residents,
                pendingDebts = state.pendingDebts,
                isClosing = state.isClosingWeek,
                onSetPrize = onSetPrize,
                onCloseWeek = onCloseWeek,
                onMarkPaid = onMarkPaid,
            )
        }
        item { WeatherCard(state.weather, pending, onRefreshWeather, Modifier.padding(top = 8.dp)) }
        item {
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Tarefas de Hoje") { OutlinePill("${pending.size} pendentes") }
                ResidentFilter(state.residents, state.filterResidentId, onFilter)
            }
        }
        if (state.visibleChores.isEmpty()) {
            item {
                Text(
                    "Nenhuma tarefa por aqui. 🎉",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(state.visibleChores, key = { it.id }) { chore ->
            ChoreCard(
                chore = chore,
                resident = chore.assignedResidentId?.let(residentsById::get),
                onToggle = { onToggleChore(chore) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

// region Placar

@Composable
private fun ScoreboardCard(residents: List<ResidentEntity>, modifier: Modifier = Modifier) {
    val ranked = residents.sortedByDescending { it.weeklyPoints }
    val total = ranked.sumOf { it.weeklyPoints }
    val goal = (ParleeUiState.WEEKLY_GOAL * ranked.size).coerceAtLeast(1)
    val maxBar = maxOf(ParleeUiState.WEEKLY_GOAL, ranked.firstOrNull()?.weeklyPoints ?: 0).toFloat()
    val animatedTotal by animateIntAsState(total, Motion.surfaceEnter(), label = "total")
    val ring by animateFloatAsState((total / goal.toFloat()).coerceIn(0f, 1f), Motion.surfaceEnter(), label = "ring")

    ParleeCard(modifier, elevation = 6.dp, contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Placar da Casa", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Quem carregou a casa essa semana?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.semantics { contentDescription = "$total pontos da casa" }) {
                CircularProgressIndicator(
                    progress = { ring },
                    modifier = Modifier.size(52.dp),
                    strokeWidth = 5.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                )
                Text("$animatedTotal", style = MonoStyle, color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(16.dp))
        if (ranked.isEmpty()) {
            Text("Cadastre os moradores na aba Casa para começar.", style = MaterialTheme.typography.bodyMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ranked.forEachIndexed { index, resident ->
                ScoreRow(resident, isLeader = index == 0 && resident.weeklyPoints > 0, maxBar = maxBar)
            }
        }
    }
}

@Composable
private fun ScoreRow(resident: ResidentEntity, isLeader: Boolean, maxBar: Float) {
    val points by animateIntAsState(resident.weeklyPoints, Motion.surfaceEnter(), label = "points")
    val progress by animateFloatAsState((resident.weeklyPoints / maxBar).coerceIn(0f, 1f), Motion.surfaceEnter(), label = "bar")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(resident, 28.dp)
            Spacer(Modifier.width(10.dp))
            Text(resident.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (isLeader) {
                Spacer(Modifier.width(8.dp))
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = CircleShape) {
                    Text(
                        "Líder",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text("$points pts", style = MonoStyle)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = resident.color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

// endregion

// region Clima & Casa

@Composable
private fun WeatherCard(state: WeatherState, pending: List<ChoreEntity>, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val extra = LocalParleeColors.current
    val scheme = MaterialTheme.colorScheme
    data class Look(val title: String, val text: String, val icon: ImageVector, val tint: Color, val top: Color, val onColor: Color)

    val info = (state as? WeatherState.Available)?.info
    val look = when (state) {
        WeatherState.Loading -> Look("Clima & Casa", "Consultando o céu…", Icons.Outlined.Cloud, scheme.outline, scheme.surfaceContainer, scheme.onSurface)
        is WeatherState.Unavailable -> Look("Clima & Casa · offline", state.reason, Icons.Outlined.CloudOff, scheme.outline, scheme.surfaceContainer, scheme.onSurface)
        is WeatherState.Available -> {
            val w = state.info
            val title = "Clima & Casa · ${shortCity(w.city)} ${w.temperatureC}°C"
            val outdoor = pending.filter { it.isOutdoor }.map { it.title.replaceFirstChar(Char::lowercase) }
            val list = when (outdoor.size) {
                0 -> null
                1 -> outdoor[0]
                else -> outdoor.dropLast(1).joinToString(", ") + " e " + outdoor.last()
            }
            val tip = when {
                !w.isGoodForOutdoor -> "tarefas externas ficam para depois — hoje o foco é dentro de casa."
                list == null -> "aproveite para arejar a casa."
                w.rainAtHour != null -> "faça $list antes da chuva."
                !w.isDay -> "deixe $list para amanhã cedo."
                w.condition == WeatherInfo.Condition.SUNNY -> "ótimo dia para $list."
                else -> "dá para $list, de olho no céu."
            }
            val text = "${w.outlook}: $tip"
            when {
                w.condition == WeatherInfo.Condition.RAINY -> Look(title, text, Icons.Outlined.Umbrella, scheme.secondary, scheme.secondaryContainer, scheme.onSecondaryContainer)
                w.condition == WeatherInfo.Condition.SUNNY && w.isDay -> Look(title, text, Icons.Outlined.WbSunny, extra.sunAmber, extra.sunAmberContainer, extra.onSunAmberContainer)
                !w.isDay -> Look(title, text, Icons.Outlined.DarkMode, scheme.tertiary, scheme.tertiaryContainer, scheme.onTertiaryContainer)
                else -> Look(title, text, Icons.Outlined.Cloud, scheme.tertiary, scheme.tertiaryContainer, scheme.onTertiaryContainer)
            }
        }
    }
    Surface(
        onClick = onRetry,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = BorderStroke(1.dp, look.top.copy(alpha = 0.9f)),
    ) {
        Column(
            Modifier
                .background(Brush.linearGradient(listOf(look.top, scheme.surfaceContainerLow)))
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(scheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state == WeatherState.Loading) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = look.tint)
                    } else {
                        Icon(look.icon, contentDescription = null, tint = look.tint)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(look.title, style = MaterialTheme.typography.titleMedium, color = look.onColor)
                    Text(look.text, style = MaterialTheme.typography.bodyMedium, color = look.onColor.copy(alpha = 0.85f))
                }
            }
            if (info != null && info.next12h.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                HourlyStrip(info.next12h.take(6), look.onColor)
                Text(
                    "Dados: Open-Meteo.com",
                    style = MaterialTheme.typography.labelSmall,
                    color = look.onColor.copy(alpha = 0.55f),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** Faixa compacta das próximas horas: hora, ícone e chance de chuva. */
@Composable
private fun HourlyStrip(hours: List<HourForecast>, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        hours.forEach { h ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${h.hour}h", style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.75f))
                Icon(
                    when {
                        h.condition == WeatherInfo.Condition.RAINY || h.precipitationProbability >= 50 -> Icons.Outlined.Umbrella
                        h.condition == WeatherInfo.Condition.SUNNY && h.isDay -> Icons.Outlined.WbSunny
                        !h.isDay -> Icons.Outlined.DarkMode
                        else -> Icons.Outlined.Cloud
                    },
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp).padding(vertical = 1.dp),
                )
                Text("${h.precipitationProbability}%", style = MonoStyle.copy(fontSize = 11.sp), color = color)
            }
        }
    }
}

private fun shortCity(city: String) = when (city.lowercase()) {
    "são paulo", "sao paulo" -> "SP"
    "rio de janeiro" -> "RJ"
    "belo horizonte" -> "BH"
    else -> city
}

// endregion

// region Tarefas

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResidentFilter(residents: List<ResidentEntity>, selected: Int?, onSelect: (Int?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterPill("Todos", null, selected == null) { onSelect(null) }
        residents.forEach { r -> FilterPill(r.name, r.color, selected == r.id) { onSelect(r.id) } }
    }
}

@Composable
private fun FilterPill(text: String, dot: Color?, selected: Boolean, onClick: () -> Unit) {
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
        Motion.stateChange(), label = "chip",
    )
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = content,
        shadowElevation = if (selected) 0.dp else 1.dp,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) {
                ColorDot(if (selected) MaterialTheme.colorScheme.onPrimary else dot)
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoreCard(chore: ChoreEntity, resident: ResidentEntity?, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val success = LocalParleeColors.current.success
    ParleeCard(modifier, onClick = onToggle, elevation = 2.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CheckCircle(chore.isCompleted, chore.title, onToggle)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).alpha(if (chore.isCompleted) 0.6f else 1f)) {
                Text(
                    chore.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (chore.isCompleted) TextDecoration.LineThrough else null,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ColorDot(resident?.color ?: MaterialTheme.colorScheme.outline)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            resident?.name ?: "Sem dono",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    EffortTag(chore.effortPoints)
                    if (chore.isOutdoor) OutdoorTag()
                }
                chore.aiJustification?.takeIf { it.isNotBlank() && !chore.isCompleted }?.let {
                    Text(
                        "Motivo IA: $it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (chore.isCompleted) {
                Text("Feito · ${chore.effortPoints} pts", style = MonoStyle, color = success)
            } else {
                Text("+${chore.effortPoints} pts", style = MonoStyle, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun CheckCircle(checked: Boolean, label: String, onToggle: () -> Unit) {
    val fill by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary else Color.Transparent, Motion.stateChange(), label = "check",
    )
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = fill,
        border = if (checked) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.size(24.dp).semantics {
            contentDescription = if (checked) "Desmarcar $label" else "Concluir $label"
        },
    ) {
        if (checked) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

// endregion
