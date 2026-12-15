package com.parlee.app.ui.week

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

private val PrizeIdeas = listOf("Brigadeiro da padaria", "Açaí de 500 ml", "Escolher o filme", "Café na cama")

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
        PrizeDialog(initial = prize, onDismiss = { editing = false }, onSave = { onSetPrize(it); editing = false })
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

@Composable
fun PrizeDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("O que vocês combinaram?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "No fim da semana, quem somou menos oferece o prêmio a quem somou mais. Se a casa ficar equilibrada, todo mundo ganha junto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(60) },
                    placeholder = { Text("Ex.: brigadeiro da padaria") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onSave(text) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                PrizeIdeas.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { idea ->
                            Surface(
                                onClick = { text = idea },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(idea, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }, enabled = text.isNotBlank()) { Text("Combinar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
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
