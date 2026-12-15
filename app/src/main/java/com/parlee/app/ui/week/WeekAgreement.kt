package com.parlee.app.ui.week

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeekEntity
import com.parlee.app.data.model.WeekOutcome
import com.parlee.app.data.week.WeekReferee
import com.parlee.app.ui.components.BrandSeal
import com.parlee.app.ui.components.ChoiceChip
import com.parlee.app.ui.components.CircleAction
import com.parlee.app.ui.components.ConfirmDialog
import com.parlee.app.ui.components.IconCircle
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.ParleeDialog
import com.parlee.app.ui.components.ParleeDialogFrame
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.StatTile
import com.parlee.app.ui.components.brandBrush
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.Spacing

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
    val scheme = MaterialTheme.colorScheme
    val prize = week?.prize.orEmpty()
    var editing by rememberSaveable { mutableStateOf(false) }

    ParleeCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Filled.EmojiEvents, 36.dp, tint = scheme.onSecondaryContainer, container = scheme.secondaryContainer)
            Spacer(Modifier.width(Spacing.sm))
            Column(Modifier.weight(1f)) {
                Text("Prêmio da semana", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                Text(
                    prize.ifBlank { "Nenhum prêmio combinado" },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (prize.isBlank()) scheme.onSurfaceVariant else scheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(Spacing.md))
        Text(prizeRuleText(residents), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        Spacer(Modifier.height(Spacing.md))
        SecondaryButton(
            if (prize.isBlank()) "Combinar prêmio" else "Editar prêmio",
            { editing = true },
            Modifier.align(Alignment.End),
        )
        if (pendingDebts.isNotEmpty()) {
            Spacer(Modifier.height(Spacing.md))
            Text("Prêmios a entregar", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            pendingDebts.take(3).forEach { debt ->
                Spacer(Modifier.height(Spacing.sm))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(LocalParleeColors.current.brandPanelInset, MaterialTheme.shapes.medium)
                        .padding(start = Spacing.md, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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

    if (editing) {
        PrizeDialog(prize, houseName, weekNumber, onDismiss = { editing = false }, onSave = { onSetPrize(it); editing = false })
    }
}

/** Confirmação antes de fechar a semana. */
@Composable
fun CloseWeekDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = "Fechar a semana?",
        text = "O resultado é anunciado, o placar volta a zero e as tarefas reabrem. " +
            "O prêmio combinado continua valendo para a próxima semana.",
        confirmLabel = "Fechar semana",
        icon = Icons.Outlined.Flag,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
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
    var text by rememberSaveable { mutableStateOf(initial) }
    ParleeDialog(
        title = "Prêmio da semana",
        subtitle = "$houseName · Semana $weekNumber",
        icon = Icons.Filled.EmojiEvents,
        onDismiss = onDismiss,
        confirmLabel = "Salvar prêmio",
        confirmIcon = Icons.Rounded.Check,
        confirmEnabled = text.isNotBlank(),
        onConfirm = { onSave(text) },
    ) {
        ParleeTextField(
            label = "O que está em jogo?",
            value = text,
            onValueChange = { text = it.take(60) },
            placeholder = "Ex.: açaí no domingo",
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
            onImeAction = { if (text.isNotBlank()) onSave(text) },
            containerColor = LocalParleeColors.current.brandPanelInset,
        )
        Spacer(Modifier.height(Spacing.lg))
        Text("Ideias rápidas", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Os 48dp de alvo de cada chip já separam as linhas.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            PrizeIdeas.forEach { idea -> ChoiceChip(idea, selected = text == idea) { text = idea } }
        }
        Spacer(Modifier.height(Spacing.sm))
        AgreementRules()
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

/** Resultado ao fechar a semana: anúncio no cabeçalho terracota, quem oferece o quê e os números finais. */
@Composable
fun WeekResultDialog(week: WeekEntity, weekNumber: Int, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    ParleeDialogFrame(onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(brandBrush())
                .padding(start = Spacing.xl, end = Spacing.md, top = Spacing.md, bottom = Spacing.xl),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandSeal("Semana $weekNumber encerrada", Icons.Outlined.Celebration)
                Spacer(Modifier.weight(1f))
                CircleAction(Icons.Rounded.Close, "Fechar", onDismiss, container = Color.Black.copy(alpha = 0.22f), tint = Color.White)
            }
            Spacer(Modifier.height(Spacing.sm))
            Text(
                "Resultado da semana",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                modifier = Modifier.semantics { heading() },
            )
            week.message?.let {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    "\"$it\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.padding(end = Spacing.sm),
                )
            }
        }
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            OutcomeCard(week)
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                val tile = Modifier.weight(1f).fillMaxHeight()
                StatTile("Líder", "${week.leaderPoints ?: 0} pts", null, tile)
                StatTile("Diferença", "${week.gapPoints ?: 0} pts", null, tile)
            }
            Text(
                "O placar voltou a zero e as tarefas reabriram, com o mesmo prêmio combinado.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            PrimaryButton("Começar nova semana", onClick = onDismiss, trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward)
        }
    }
}

/** Quem venceu e o que está em jogo; neutro quando ninguém chegou à meta. */
@Composable
private fun OutcomeCard(week: WeekEntity) {
    val scheme = MaterialTheme.colorScheme
    val outcome = week.outcomeType ?: WeekOutcome.NO_PRIZE
    val prize = week.prize.ifBlank { "o prêmio" }
    val (title, support) = when (outcome) {
        WeekOutcome.WINNER -> "${week.winnerNames} venceu!" to week.payerNames?.let { "$it oferece: $prize" }
        WeekOutcome.COLLECTIVE -> "Vitória da casa!" to null
        WeekOutcome.NO_PRIZE -> "Sem prêmio essa semana" to null
    }
    val hasPrize = outcome != WeekOutcome.NO_PRIZE
    val content = if (hasPrize) scheme.onSecondaryContainer else scheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                if (hasPrize) scheme.secondaryContainer else LocalParleeColors.current.brandPanelInset,
                MaterialTheme.shapes.large,
            )
            .semantics(mergeDescendants = true) {}
            .padding(Spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconCircle(
            when (outcome) {
                WeekOutcome.WINNER -> Icons.Filled.EmojiEvents
                WeekOutcome.COLLECTIVE -> Icons.Outlined.Handshake
                WeekOutcome.NO_PRIZE -> Icons.Outlined.HourglassEmpty
            },
            size = 40.dp,
            tint = if (hasPrize) scheme.secondary else scheme.onSurfaceVariant,
            container = LocalParleeColors.current.brandPanel,
        )
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = content)
            if (support != null) Text(support, style = MaterialTheme.typography.bodyMedium, color = content)
        }
    }
}
