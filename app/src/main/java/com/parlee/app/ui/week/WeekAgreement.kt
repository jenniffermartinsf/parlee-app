package com.parlee.app.ui.week

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.IconButton
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.DialogProperties
import com.parlee.app.ui.components.IconCircle
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.theme.Spacing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeekEntity
import com.parlee.app.data.model.WeekOutcome
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle

private val PrizeIdeas = listOf("Açaí no domingo", "Brigadeiro de panela", "Escolher o filme", "Pizza na sexta")

/** Linha de apoio do cabeçalho de Hoje e Acordo: "Prêmio: **açaí**". */
fun prizeSupport(prize: String): AnnotatedString = buildAnnotatedString {
    if (prize.isBlank()) {
        append("Nenhum prêmio combinado")
    } else {
        append("Prêmio: ")
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(prize) }
    }
}

/** Regra vigente do prêmio, já aplicada ao placar atual (mesmas regras do fechamento). */
fun prizeRuleText(residents: List<ResidentEntity>): String {
    val result = WeekReferee.judge(residents)
    return when (result.outcome) {
        WeekOutcome.COLLECTIVE -> "${result.gapPoints} pts de diferença na semana: se fecharem agora, o prêmio é da casa toda."
        WeekOutcome.WINNER -> "${result.gapPoints} pts de diferença na semana. Com pelo menos uma pessoa em " +
            "${WeekReferee.GOAL} pts e até ${WeekReferee.BALANCED_GAP} pts de diferença, a casa toda ganha; " +
            "acima disso, quem somou menos oferece o prêmio a quem somou mais."
        WeekOutcome.NO_PRIZE -> "O prêmio vale quando alguém chega a ${WeekReferee.GOAL} pts. " +
            "Com até ${WeekReferee.BALANCED_GAP} pts de diferença, a casa toda ganha."
    }
}

/**
 * Área do prêmio na aba Acordo: prêmio combinado, regra vigente, "Editar prêmio"
 * e os prêmios de semanas anteriores ainda não entregues.
 */
@Composable
fun PrizeCard(
    week: WeekEntity?,
    residents: List<ResidentEntity>,
    pendingDebts: List<WeekEntity>,
    houseName: String,
    weekNumber: Int,
    onSetPrize: (String) -> Unit,
    onMarkPaid: (WeekEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalParleeColors.current
    val scheme = MaterialTheme.colorScheme
    val prize = week?.prize.orEmpty()
    var editing by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = extra.prizeContainer,
        border = BorderStroke(1.dp, extra.prizeIconContainer),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(extra.prizeIconContainer),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = extra.onPrizeContainer, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Prêmio da semana", style = MaterialTheme.typography.labelMedium, color = extra.onPrizeContainer)
                    Text(
                        prize.ifBlank { "Nenhum prêmio combinado" },
                        style = MaterialTheme.typography.titleLarge,
                        color = if (prize.isBlank()) scheme.onSurfaceVariant else scheme.onSurface,
                    )
                }
                TextButton(onClick = { editing = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (prize.isBlank()) "Combinar prêmio" else "Editar prêmio", color = scheme.primary)
                }
            }
            Text(
                prizeRuleText(residents),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (pendingDebts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("Prêmios a entregar", style = MaterialTheme.typography.labelMedium, color = extra.onPrizeContainer)
                pendingDebts.take(3).forEach { debt ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${debt.payerNames} → ${debt.winnerNames}: ${debt.prize.ifBlank { "prêmio" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onMarkPaid(debt) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Entregue") }
                    }
                }
            }
        }
    }

    if (editing) {
        PrizeDialog(prize, houseName, weekNumber, onDismiss = { editing = false }, onSave = { onSetPrize(it); editing = false })
    }
}

/** Confirmação antes de fechar a semana. */
@Composable
fun CloseWeekDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fechar a semana?") },
        text = {
            Text(
                "O resultado é anunciado, o placar volta a zero e as tarefas reabrem. " +
                    "O prêmio combinado continua valendo para a próxima semana.",
            )
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Fechar semana") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Diálogo "Prêmio da semana": o que está em jogo, ideias rápidas e as regras do acordo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrizeDialog(
    initial: String,
    houseName: String,
    weekNumber: Int,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val extra = LocalParleeColors.current
    var text by rememberSaveable { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = extra.brandPanel,
            modifier = Modifier.padding(Spacing.lg).widthIn(max = 480.dp).fillMaxWidth(),
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(Spacing.xl)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(Icons.Filled.EmojiEvents, 44.dp, tint = scheme.onSecondaryContainer, container = scheme.secondaryContainer)
                    Spacer(Modifier.width(Spacing.sm))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Prêmio da semana",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            "$houseName · Semana $weekNumber",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.offset(x = 6.dp).size(48.dp)) {
                        Box(
                            Modifier.size(36.dp).background(extra.brandPanelInset, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Close, contentDescription = "Fechar", modifier = Modifier.size(18.dp)) }
                    }
                }
                Spacer(Modifier.height(Spacing.lg))
                ParleeTextField(
                    label = "O que está em jogo?",
                    value = text,
                    onValueChange = { text = it.take(60) },
                    placeholder = "Ex.: açaí no domingo",
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                    onImeAction = { if (text.isNotBlank()) onSave(text) },
                    containerColor = extra.brandPanelInset,
                )
                Spacer(Modifier.height(Spacing.lg))
                Text("Ideias rápidas", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                // Os 48dp de alvo de cada chip já separam as linhas.
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    PrizeIdeas.forEach { idea -> IdeaChip(idea, selected = text == idea) { text = idea } }
                }
                Spacer(Modifier.height(Spacing.sm))
                AgreementRules()
                Spacer(Modifier.height(Spacing.xl))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SecondaryButton("Cancelar", onDismiss, Modifier.weight(0.42f))
                    PrimaryButton(
                        "Salvar prêmio",
                        { onSave(text) },
                        Modifier.weight(0.58f).height(48.dp),
                        leadingIcon = Icons.Rounded.Check,
                        enabled = text.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = Spacing.md),
                    )
                }
            }
        }
    }
}

@Composable
private fun IdeaChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        modifier = Modifier.semantics { this.selected = selected },
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = Spacing.md, vertical = 7.dp))
    }
}

/** "Como funciona o acordo": as regras do fechamento, com os números do [WeekReferee]. */
@Composable
private fun AgreementRules() {
    val scheme = MaterialTheme.colorScheme
    Surface(color = LocalParleeColors.current.brandPanelInset, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Balance, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    "Como funciona o acordo",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Rule("Meta mínima: ", "${WeekReferee.GOAL} pts", " na semana, de pelo menos uma pessoa.")
            Rule("Diferença de até ", "${WeekReferee.BALANCED_GAP} pts", ": prêmio coletivo, todo mundo ganha!")
            Rule("Acima de ", "${WeekReferee.BALANCED_GAP} pts", ": quem somou menos oferece a quem somou mais.")
        }
    }
}

@Composable
private fun Rule(before: String, strong: String, after: String) {
    Text(
        buildAnnotatedString {
            append("• $before")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(strong) }
            append(after)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Tela de resultado ao fechar a semana. */
@Composable
fun WeekResultDialog(week: WeekEntity, onDismiss: () -> Unit) {
    val extra = LocalParleeColors.current
    val scheme = MaterialTheme.colorScheme
    val outcome = week.outcomeType ?: WeekOutcome.NO_PRIZE
    val (emoji, title) = when (outcome) {
        WeekOutcome.WINNER -> "🏆" to "${week.winnerNames} venceu!"
        WeekOutcome.COLLECTIVE -> "🤝" to "Vitória da casa!"
        WeekOutcome.NO_PRIZE -> "😅" to "Sem prêmio essa semana"
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainerLowest) {
            Column(
                Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(84.dp).clip(CircleShape).background(extra.sunAmberContainer),
                    contentAlignment = Alignment.Center,
                ) { Text(emoji, style = MaterialTheme.typography.displaySmall) }
                Text("Resultado da semana", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                if (outcome == WeekOutcome.WINNER && week.payerNames != null) {
                    Surface(shape = CircleShape, color = scheme.primaryContainer) {
                        Text(
                            "${week.payerNames} oferece: ${week.prize.ifBlank { "o prêmio" }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
                week.message?.let {
                    Text("\"$it\"", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
                Text(
                    "Líder: ${week.leaderPoints ?: 0} pts · diferença: ${week.gapPoints ?: 0} pts",
                    style = MonoStyle,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                PrimaryButton("Começar nova semana", onClick = onDismiss)
            }
        }
    }
}
