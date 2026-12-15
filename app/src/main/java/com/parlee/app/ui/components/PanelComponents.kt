package com.parlee.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.Motion
import com.parlee.app.ui.theme.Spacing

// Peças dos cartões e dos diálogos no layout novo: painel claro, blocos rosados e pílulas terracota.

/** Pílula terracota compacta, com alvo de 48dp ("Copiar", "Nova tarefa"). */
@Composable
fun PillButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier.semantics { role = Role.Button },
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
        }
    }
}

/** Ação só com ícone: círculo suave de 36dp com alvo de 48dp. */
@Composable
fun CircleAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = LocalParleeColors.current.brandPanelInset,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(36.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Seletor em pílula: uma opção por vez, com a escolhida em terracota.
 * [role] é [Role.Tab] quando troca de seção e [Role.RadioButton] quando escolhe um valor.
 */
@Composable
fun PillSwitcher(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    role: Role = Role.Tab,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().background(container, CircleShape).padding(horizontal = Spacing.xs).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val color by animateColorAsState(
                if (selected) scheme.primary else scheme.primary.copy(alpha = 0f), Motion.stateChange(), label = "switcher",
            )
            // 40dp visíveis; a própria Surface completa os 48dp de alvo.
            Surface(
                selected = selected,
                onClick = { onSelect(index) },
                shape = CircleShape,
                color = color,
                contentColor = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).semantics { this.role = role },
            ) {
                Box(Modifier.heightIn(min = 40.dp).padding(horizontal = Spacing.xs), contentAlignment = Alignment.Center) {
                    Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Pílula de escolha dentro dos diálogos (ideias de prêmio, responsável). */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 7.dp),
        )
    }
}

/** Moldura dos diálogos do app: painel com cantos de 24dp, até 480dp de largura. */
@Composable
fun ParleeDialogFrame(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    // A janela ocupa a tela toda para o painel encolher com o teclado, sem esconder os botões.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Camada atrás do painel: só o toque fora dele fecha.
            Box(Modifier.fillMaxSize().pointerInput(onDismiss) { detectTapGestures { onDismiss() } })
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = LocalParleeColors.current.brandPanel,
                modifier = Modifier.safeDrawingPadding().padding(Spacing.lg).widthIn(max = 480.dp).fillMaxWidth(),
            ) { Column(content = content) }
        }
    }
}

/**
 * Diálogo do app: ícone, título e "Fechar" no topo, [content] que rola e, fixo no fim, o par
 * "Cancelar" + [confirmLabel]. Sem [confirmLabel], fecha só pelo X (ou tocando fora).
 */
@Composable
fun ParleeDialog(
    title: String,
    onDismiss: () -> Unit,
    icon: ImageVector,
    subtitle: String? = null,
    confirmLabel: String? = null,
    confirmIcon: ImageVector? = null,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    onConfirm: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    ParleeDialogFrame(onDismiss) {
        Row(
            Modifier.padding(start = Spacing.xl, end = Spacing.md, top = Spacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircle(
                icon,
                44.dp,
                tint = if (destructive) scheme.onErrorContainer else scheme.onSecondaryContainer,
                container = if (destructive) scheme.errorContainer else scheme.secondaryContainer,
            )
            Spacer(Modifier.width(Spacing.sm))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            CircleAction(Icons.Rounded.Close, "Fechar", onDismiss, tint = scheme.onSurface)
        }
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.lg, bottom = Spacing.xl),
            content = content,
        )
        if (confirmLabel != null) {
            Row(
                Modifier.padding(start = Spacing.xl, end = Spacing.xl, bottom = Spacing.xl),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                SecondaryButton("Cancelar", onDismiss, Modifier.weight(0.42f))
                PrimaryButton(
                    confirmLabel,
                    onConfirm,
                    Modifier.weight(0.58f).height(48.dp),
                    leadingIcon = confirmIcon,
                    enabled = confirmEnabled,
                    destructive = destructive,
                    contentPadding = PaddingValues(horizontal = Spacing.md),
                )
            }
        }
    }
}

/** Confirmação com um texto só; [destructive] pinta de vermelho o que não tem volta. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    icon: ImageVector,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    ParleeDialog(
        title = title,
        onDismiss = onDismiss,
        icon = icon,
        confirmLabel = confirmLabel,
        destructive = destructive,
        onConfirm = onConfirm,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Bloco com rótulo, número grande e uma linha de apoio ("Diferença agora · 90 pts · Desequilibrado"). */
@Composable
fun StatTile(
    label: String,
    value: String,
    support: String?,
    modifier: Modifier = Modifier,
    container: Color = LocalParleeColors.current.brandPanelInset,
    valueColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Column(
        modifier
            .background(container, MaterialTheme.shapes.medium)
            .semantics(mergeDescendants = true) {}
            .padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = contentColor)
        Text(value, style = MaterialTheme.typography.headlineLarge, color = valueColor)
        if (support != null) Text(support, style = MaterialTheme.typography.bodySmall, color = contentColor)
    }
}
