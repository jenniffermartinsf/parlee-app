package com.parlee.app.ui.house

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.Effort
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.ui.AccountTexts
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.TabTexts
import com.parlee.app.ui.components.AvatarPalette
import com.parlee.app.ui.components.ChoiceChip
import com.parlee.app.ui.components.CircleAction
import com.parlee.app.ui.components.ConfirmDialog
import com.parlee.app.ui.components.EffortTag
import com.parlee.app.ui.components.OutdoorTag
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.ParleeDialog
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.PersonAvatar
import com.parlee.app.ui.components.PillButton
import com.parlee.app.ui.components.PillSwitcher
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.TabBrand
import com.parlee.app.ui.components.TabHeader
import com.parlee.app.ui.components.TabPage
import com.parlee.app.ui.components.Tag
import com.parlee.app.ui.components.color
import com.parlee.app.ui.components.parseHex
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Spacing

private sealed interface Editing {
    data class Resident(val resident: ResidentEntity?) : Editing
    data class Chore(val chore: ChoreEntity?) : Editing
}

@Composable
fun HouseSetupScreen(
    state: ParleeUiState,
    brand: TabBrand,
    onSaveResident: (ResidentEntity) -> Unit,
    onDeleteResident: (ResidentEntity) -> Unit,
    onSaveChore: (ChoreEntity) -> Unit,
    onDeleteChore: (ChoreEntity) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onCopied: () -> Unit,
    onRotateCode: () -> Unit,
    onRemoveFromHouse: (ResidentEntity) -> Unit,
    contentPadding: PaddingValues,
) {
    var editing by remember { mutableStateOf<Editing?>(null) }
    var removing by remember { mutableStateOf<ResidentEntity?>(null) }
    var deletingResident by remember { mutableStateOf<ResidentEntity?>(null) }
    var deletingChore by remember { mutableStateOf<ChoreEntity?>(null) }
    var showInvite by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showResidents by rememberSaveable { mutableStateOf(false) }
    val residents = state.residents.sortedBy { it.id }

    TabPage(
        contentPadding = contentPadding,
        itemSpacing = Spacing.sm,
        header = {
            TabHeader(
                brand,
                title = "Casa",
                support = AnnotatedString(TabTexts.houseSummary(residents.size, state.chores.size)),
                card = { InviteCard(state.inviteCode, onCopied, onShowInvite = { showInvite = true }) },
            )
        },
    ) {
        item(key = "sections") {
            PillSwitcher(
                options = listOf("Tarefas (${state.chores.size})", "Moradores (${residents.size})"),
                selectedIndex = if (showResidents) 1 else 0,
                onSelect = { showResidents = it == 1 },
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        item(key = "section-title") {
            if (showResidents) {
                SectionTitle("Moradores da Casa", "Adicionar", "Adicionar morador") { editing = Editing.Resident(null) }
            } else {
                SectionTitle("Tarefas da Casa", "Nova tarefa") { editing = Editing.Chore(null) }
            }
        }
        if (showResidents) {
            items(residents, key = { "r-${it.id}" }) { r ->
                ResidentCard(
                    resident = r,
                    onEdit = { editing = Editing.Resident(r) },
                    onRemove = if (r.id in state.removableResidentIds) ({ removing = r }) else null,
                    modifier = Modifier.animateItem(),
                )
            }
        } else {
            if (state.chores.isEmpty()) {
                item(key = "chores-empty") {
                    Text(
                        "Nenhuma tarefa combinada ainda.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = Spacing.sm),
                    )
                }
            }
            items(state.chores.sortedByDescending { it.effortPoints }, key = { "c-${it.id}" }) { c ->
                HouseChoreCard(c, onEdit = { editing = Editing.Chore(c) }, onDelete = { deletingChore = c }, Modifier.animateItem())
            }
        }
        item(key = "account") {
            Column(Modifier.animateItem().fillMaxWidth().padding(top = Spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                SecondaryButton("Sair da conta", onSignOut, Modifier.fillMaxWidth(), leadingIcon = Icons.Outlined.Logout)
                Spacer(Modifier.height(Spacing.xs))
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(
                        Icons.Outlined.PersonRemove,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    Text("Excluir conta", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    when (val e = editing) {
        is Editing.Resident -> ResidentDialog(
            resident = e.resident,
            suggestedColor = AvatarPalette[residents.size % AvatarPalette.size],
            onDismiss = { editing = null },
            onSave = { onSaveResident(it); editing = null },
            onDelete = { deletingResident = it; editing = null },
        )
        is Editing.Chore -> ChoreDialog(
            chore = e.chore,
            residents = residents,
            onDismiss = { editing = null },
            onSave = { onSaveChore(it); editing = null },
        )
        null -> Unit
    }

    if (showInvite) {
        InviteDialog(
            code = state.inviteCode,
            houseName = state.houseName,
            canRotate = state.isHouseOwner,
            onCopied = onCopied,
            onRotate = onRotateCode,
            onDismiss = { showInvite = false },
        )
    }
    removing?.let { r ->
        ConfirmDialog(
            title = "Remover ${r.name} da casa?",
            text = "${r.name} perde o acesso à casa. Os pontos e o histórico continuam aqui. " +
                "Para impedir que entre de novo com o mesmo código, troque o código no convite.",
            confirmLabel = "Remover",
            icon = Icons.Outlined.PersonRemove,
            destructive = true,
            onConfirm = { removing = null; onRemoveFromHouse(r) },
            onDismiss = { removing = null },
        )
    }
    deletingChore?.let { c ->
        ConfirmDialog(
            title = "Excluir tarefa?",
            text = "\"${c.title}\" sai da lista para todo mundo da casa. Os pontos já ganhos e o histórico continuam.",
            confirmLabel = "Excluir",
            icon = Icons.Outlined.Delete,
            destructive = true,
            onConfirm = { deletingChore = null; onDeleteChore(c) },
            onDismiss = { deletingChore = null },
        )
    }
    deletingResident?.let { r ->
        ConfirmDialog(
            title = "Remover ${r.name}?",
            text = "${r.name} e os pontos desta semana saem do placar. As tarefas de ${r.name} ficam sem responsável, e o histórico continua.",
            confirmLabel = "Remover",
            icon = Icons.Outlined.PersonRemove,
            destructive = true,
            onConfirm = { deletingResident = null; onDeleteResident(r) },
            onDismiss = { deletingResident = null },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Excluir conta?",
            text = "Sua conta e o seu vínculo com a casa serão apagados. Isso não pode ser desfeito.",
            confirmLabel = "Excluir conta",
            icon = Icons.Outlined.PersonRemove,
            destructive = true,
            onConfirm = { confirmDelete = false; onDeleteAccount() },
            onDismiss = { confirmDelete = false },
        )
    }
}

// region Cartões

/** Cartão do cabeçalho: o código com "Copiar"; o ícone abre o convite completo (compartilhar e trocar o código). */
@Composable
private fun InviteCard(code: String?, onCopied: () -> Unit, onShowInvite: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "Convidar para a casa",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(Spacing.xs))
            InviteCode(code, InviteCodeStyle)
        }
        Spacer(Modifier.width(Spacing.xs))
        CircleAction(Icons.Outlined.Share, "Ver convite e compartilhar", onShowInvite, tint = scheme.primary)
        PillButton("Copiar", Icons.Outlined.ContentCopy, { if (code != null) copyInviteCode(context, code, onCopied) })
    }
}

private val InviteCodeStyle = MonoStyle.copy(fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)

/** O código em fonte mono; o TalkBack soletra. */
@Composable
private fun InviteCode(code: String?, style: TextStyle, modifier: Modifier = Modifier) {
    Text(
        code ?: "Carregando…",
        style = style,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.semantics {
            contentDescription = code?.let { "Código ${it.toList().joinToString(" ")}" } ?: "Carregando o código"
        },
    )
}

private fun copyInviteCode(context: Context, code: String, onCopied: () -> Unit) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("Código de convite do Parlee", code))
    onCopied()
}

private fun shareInvite(context: Context, code: String, houseName: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Convite para $houseName no Parlee")
        putExtra(Intent.EXTRA_TEXT, AccountTexts.inviteMessage(code))
    }
    context.startActivity(Intent.createChooser(send, "Compartilhar convite"))
}

@Composable
private fun SectionTitle(title: String, action: String, actionDescription: String = action, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Spacer(Modifier.width(Spacing.sm))
        PillButton(action, Icons.Rounded.Add, onAction, Modifier.semantics { contentDescription = actionDescription })
    }
}

/** Tocar no cartão edita; a lixeira exclui. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HouseChoreCard(chore: ChoreEntity, onEdit: () -> Unit, onDelete: () -> Unit, modifier: Modifier) {
    EditableCard("Editar ${chore.title}", onEdit, modifier) {
        Column(Modifier.weight(1f)) {
            Text(chore.title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                EffortTag(chore.effortPoints, withPoints = true)
                if (chore.isOutdoor) OutdoorTag()
            }
        }
        Spacer(Modifier.width(Spacing.sm))
        CircleAction(Icons.Outlined.Delete, "Excluir ${chore.title}", onDelete)
    }
}

/** Tocar no cartão edita. [onRemove] só existe para a dona, em quem tem conta na casa. */
@Composable
private fun ResidentCard(resident: ResidentEntity, onEdit: () -> Unit, onRemove: (() -> Unit)?, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    EditableCard("Editar ${resident.name}", onEdit, modifier) {
        PersonAvatar(resident.color, size = 40.dp)
        Spacer(Modifier.width(Spacing.md))
        Column(Modifier.weight(1f)) {
            Text(resident.name, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Tag(
                "${resident.weeklyPoints} pts na semana",
                scheme.surfaceContainerHigh,
                scheme.onSurfaceVariant,
                style = MonoStyle.copy(fontSize = 12.sp),
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        if (onRemove != null) {
            CircleAction(Icons.Outlined.PersonRemove, "Remover ${resident.name} da casa", onRemove)
        }
        CircleAction(Icons.Outlined.Edit, "Editar ${resident.name}", onEdit)
    }
}

@Composable
private fun EditableCard(editLabel: String, onEdit: () -> Unit, modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    ParleeCard(modifier, contentPadding = PaddingValues(0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = editLabel, role = Role.Button, onClick = onEdit)
                .padding(start = Spacing.lg, end = Spacing.md, top = Spacing.md, bottom = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

// endregion

// region Diálogos

/**
 * Código de convite da casa, com Copiar e Compartilhar (folha de compartilhamento do Android).
 * A dona ([canRotate]) também troca o código, com confirmação.
 */
@Composable
private fun InviteDialog(
    code: String?,
    houseName: String,
    canRotate: Boolean,
    onCopied: () -> Unit,
    onRotate: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var confirmRotate by rememberSaveable { mutableStateOf(false) }
    ParleeDialog(title = "Convidar para a casa", subtitle = houseName, icon = Icons.Outlined.GroupAdd, onDismiss = onDismiss) {
        Text(
            "Quem for morar junto cria a conta no Parlee, toca em \"Entrar com código\" e digita:",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.md))
        InviteCode(
            code,
            InviteCodeStyle.copy(fontSize = 22.sp, lineHeight = 28.sp, textAlign = TextAlign.Center),
            Modifier
                .fillMaxWidth()
                .background(LocalParleeColors.current.brandPanelInset, MaterialTheme.shapes.medium)
                .padding(vertical = Spacing.lg),
        )
        Spacer(Modifier.height(Spacing.lg))
        PrimaryButton(
            "Compartilhar",
            { if (code != null) shareInvite(context, code, houseName) },
            Modifier.height(48.dp),
            leadingIcon = Icons.Outlined.Share,
        )
        Spacer(Modifier.height(Spacing.sm))
        SecondaryButton(
            "Copiar código",
            { if (code != null) copyInviteCode(context, code, onCopied) },
            Modifier.fillMaxWidth(),
            leadingIcon = Icons.Outlined.ContentCopy,
        )
        if (canRotate) {
            Spacer(Modifier.height(Spacing.xs))
            TextButton(onClick = { confirmRotate = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.sm))
                Text("Trocar código")
            }
        }
    }
    // Depois do convite, para abrir por cima dele.
    if (confirmRotate) {
        ConfirmDialog(
            title = "Trocar o código?",
            text = "O código atual para de funcionar. Quem já está na casa continua.",
            confirmLabel = "Trocar código",
            icon = Icons.Outlined.RestartAlt,
            onConfirm = { confirmRotate = false; onRotate() },
            onDismiss = { confirmRotate = false },
        )
    }
}

/** Nomes das cores de [AvatarPalette], na mesma ordem, para o TalkBack. */
private val ColorNames = listOf("terracota", "verde-água", "azul", "âmbar", "violeta", "rosa", "verde", "anil")

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResidentDialog(
    resident: ResidentEntity?,
    suggestedColor: String,
    onDismiss: () -> Unit,
    onSave: (ResidentEntity) -> Unit,
    onDelete: (ResidentEntity) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(resident?.name.orEmpty()) }
    var color by rememberSaveable { mutableStateOf(resident?.avatarColorHex ?: suggestedColor) }
    ParleeDialog(
        title = if (resident == null) "Novo morador" else "Editar morador",
        icon = if (resident == null) Icons.Outlined.PersonAddAlt else Icons.Outlined.Edit,
        onDismiss = onDismiss,
        confirmLabel = "Salvar",
        confirmIcon = Icons.Rounded.Check,
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            onSave((resident ?: ResidentEntity(id = "", name = "", avatarColorHex = color)).copy(name = name.trim(), avatarColorHex = color))
        },
    ) {
        ParleeTextField(
            "Nome", name, { name = it.take(24) }, "Ex.: Paloma",
            containerColor = LocalParleeColors.current.brandPanelInset,
        )
        Spacer(Modifier.height(Spacing.lg))
        FieldLabel("Cor no placar")
        // Recuo que alinha os círculos visíveis, não os alvos, com os campos.
        FlowRow(Modifier.offset(x = (-6).dp).selectableGroup()) {
            AvatarPalette.forEachIndexed { i, hex ->
                ColorSwatch(hex, ColorNames.getOrElse(i) { hex }, selected = hex == color) { color = hex }
            }
        }
        if (resident != null) {
            Spacer(Modifier.height(Spacing.sm))
            TextButton(onClick = { onDelete(resident) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text("Remover", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** Círculo de 36dp com alvo de 48dp; a cor escolhida ganha um anel e o visto. */
@Composable
private fun ColorSwatch(hex: String, name: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "Cor $name" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .background(parseHex(hex), CircleShape)
                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoreDialog(
    chore: ChoreEntity?,
    residents: List<ResidentEntity>,
    onDismiss: () -> Unit,
    onSave: (ChoreEntity) -> Unit,
) {
    val inset = LocalParleeColors.current.brandPanelInset
    var title by rememberSaveable { mutableStateOf(chore?.title.orEmpty()) }
    var effort by rememberSaveable { mutableStateOf(chore?.let { Effort.fromPoints(it.effortPoints) } ?: Effort.MEDIUM) }
    var outdoor by rememberSaveable { mutableStateOf(chore?.isOutdoor ?: false) }
    var assignee by rememberSaveable { mutableStateOf(chore?.assignedResidentId) }
    ParleeDialog(
        title = if (chore == null) "Nova tarefa" else "Editar tarefa",
        icon = if (chore == null) Icons.Outlined.TaskAlt else Icons.Outlined.Edit,
        onDismiss = onDismiss,
        confirmLabel = "Salvar",
        confirmIcon = Icons.Rounded.Check,
        confirmEnabled = title.isNotBlank(),
        onConfirm = {
            val base = chore ?: ChoreEntity(id = "", title = "", effortPoints = effort.points)
            onSave(
                base.copy(
                    title = title.trim(),
                    effortPoints = effort.points,
                    isOutdoor = outdoor,
                    assignedResidentId = assignee,
                    aiJustification = if (assignee != chore?.assignedResidentId) null else base.aiJustification,
                ),
            )
        },
    ) {
        ParleeTextField("Tarefa", title, { title = it.take(40) }, "Ex.: Lavar louça", containerColor = inset)
        Spacer(Modifier.height(Spacing.lg))
        FieldLabel("Esforço")
        PillSwitcher(
            options = Effort.entries.map { "${it.label} ${it.points}" },
            selectedIndex = effort.ordinal,
            onSelect = { effort = Effort.entries[it] },
            container = inset,
            role = Role.RadioButton,
        )
        Spacer(Modifier.height(Spacing.lg))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(inset)
                .toggleable(value = outdoor, role = Role.Switch, onValueChange = { outdoor = it })
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Tarefa externa", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Depende do clima (varal, quintal, janelas)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(Spacing.sm))
            Switch(checked = outdoor, onCheckedChange = null)
        }
        Spacer(Modifier.height(Spacing.lg))
        Text("Responsável", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        // Os 48dp de alvo de cada chip já separam as linhas.
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ChoiceChip("Juiz decide", assignee == null) { assignee = null }
            residents.forEach { r -> ChoiceChip(r.name, assignee == r.id) { assignee = r.id } }
        }
    }
}

// endregion
