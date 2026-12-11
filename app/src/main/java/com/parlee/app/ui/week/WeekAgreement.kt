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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HourglassEmpty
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.parlee.app.data.local.ResidentEntity
import com.parlee.app.data.local.WeekEntity
import com.parlee.app.data.local.WeekOutcome
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle

private val PrizeIdeas = listOf("Brigadeiro da padaria", "Açaí de 500 ml", "Escolher o filme", "Café na cama")

/**
 * Card "Acordo da Semana" no Placar: o prêmio combinado, como a disputa está agora,
 * o botão de fechar a semana e as dívidas de prêmio ainda não pagas.
 */
@Composable
fun WeekAgreementCard(
    week: WeekEntity?,
    residents: List<ResidentEntity>,
    pendingDebts: List<WeekEntity>,
    isClosing: Boolean,
    onSetPrize: (String) -> Unit,
    onCloseWeek: () -> Unit,
    onMarkPaid: (WeekEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalParleeColors.current
    val scheme = MaterialTheme.colorScheme
    val prize = week?.prize.orEmpty()
    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmClose by rememberSaveable { mutableStateOf(false) }

    ParleeCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(extra.sunAmberContainer),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = extra.sunAmber) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Acordo da Semana", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (prize.isBlank()) "Combine um prêmio para quem carregar a casa." else "Em jogo: $prize",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (prize.isBlank()) scheme.onSurfaceVariant else scheme.primary,
                )
            }
            Surface(
                onClick = { editing = true },
                shape = CircleShape,
                color = scheme.surfaceContainerLow,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Edit, contentDescription = if (prize.isBlank()) "Combinar prêmio" else "Trocar prêmio", tint = scheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (residents.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            val (icon, text) = standing(residents)
            Surface(shape = MaterialTheme.shapes.medium, color = scheme.surfaceContainerLow) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(text, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }

        if (pendingDebts.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Prêmios a pagar", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            pendingDebts.take(3).forEach { debt ->
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${debt.payerNames} deve ${debt.prize.ifBlank { "o prêmio" }} a ${debt.winnerNames}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onMarkPaid(debt) }) { Text("Pago") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        SecondaryButton(
            text = if (isClosing) "Fechando a semana…" else "Fechar semana e ver resultado",
            onClick = { if (!isClosing) confirmClose = true },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = Icons.Outlined.EmojiEvents,
        )
    }

    if (editing) {
        PrizeDialog(initial = prize, onDismiss = { editing = false }, onSave = { onSetPrize(it); editing = false })
    }
    if (confirmClose) {
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text("Fechar a semana?") },
            text = {
                Text(
                    "O Juiz anuncia o resultado, o placar volta a zero e as tarefas reabrem. " +
                        "O prêmio combinado continua valendo para a próxima semana.",
                )
            },
            confirmButton = { TextButton(onClick = { confirmClose = false; onCloseWeek() }) { Text("Fechar semana") } },
            dismissButton = { TextButton(onClick = { confirmClose = false }) { Text("Cancelar") } },
        )
    }
}

/** Como a disputa está agora, pelas mesmas regras do fechamento. */
private fun standing(residents: List<ResidentEntity>): Pair<androidx.compose.ui.graphics.vector.ImageVector, String> {
    val result = WeekReferee.judge(residents)
    val leaderMissing = WeekReferee.GOAL - result.leaderPoints
    return when (result.outcome) {
        WeekOutcome.NO_PRIZE -> Icons.Outlined.HourglassEmpty to
            "Ninguém bateu a meta ainda: faltam $leaderMissing pts para quem está na frente valer o prêmio."
        WeekOutcome.COLLECTIVE -> Icons.Outlined.Handshake to
            "Diferença de ${result.gapPoints} pts: se fechar agora, o prêmio é da casa toda."
        WeekOutcome.WINNER -> Icons.Outlined.EmojiEvents to
            "${WeekReferee.joinNames(result.winners)} na frente por ${result.gapPoints} pts. " +
            "Até ${WeekReferee.BALANCED_GAP} pts de diferença, o prêmio vira coletivo."
    }
}

@Composable
private fun PrizeDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Qual é o prêmio?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Quem ficar atrás no fim da semana paga para quem ficou na frente. Se a casa ficar equilibrada, todo mundo ganha junto.",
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
                            "${week.payerNames} paga: ${week.prize.ifBlank { "o prêmio" }}",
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
