package com.parlee.app.ui.house

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import com.parlee.app.ui.AccountTexts
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.ScreenHeading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.Effort
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.ui.ParleeUiState
import com.parlee.app.ui.components.Avatar
import com.parlee.app.ui.components.AvatarPalette
import com.parlee.app.ui.components.EffortTag
import com.parlee.app.ui.components.OutdoorTag
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.ScreenTitle
import com.parlee.app.ui.components.SectionHeader
import com.parlee.app.ui.components.parseHex
import com.parlee.app.ui.theme.MonoStyle

private sealed interface Editing {
    data class Resident(val resident: ResidentEntity?) : Editing
    data class Chore(val chore: ChoreEntity?) : Editing
}

@Composable
fun HouseSetupScreen(
    state: ParleeUiState,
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
    var showInvite by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showResidents by rememberSaveable { mutableStateOf(false) }
    val residents = state.residents.sortedBy { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeading("Casa", "Gerencie as tarefas e quem divide a casa com você.") }
        item {
            SecondaryButton(
                "Convidar para a casa",
                { showInvite = true },
                Modifier.fillMaxWidth(),
                leadingIcon = Icons.Outlined.GroupAdd,
            )
        }
        item {
            SectionSwitcher(
                choresCount = state.chores.size,
                residentsCount = residents.size,
                showResidents = showResidents,
                onSelect = { showResidents = it },
            )
        }
        item {
            if (showResidents) {
                PrimaryButton("Adicionar morador", { editing = Editing.Resident(null) }, leadingIcon = Icons.Outlined.PersonAddAlt)
            } else {
                PrimaryButton("Nova tarefa", { editing = Editing.Chore(null) }, leadingIcon = Icons.Rounded.Add)
            }
        }
        if (showResidents) items(residents, key = { "r-${it.id}" }) { r ->
            ParleeCard(Modifier.animateItem(), onClick = { editing = Editing.Resident(r) }, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(r, 40.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium)
                        Text("${r.weeklyPoints} pts na semana", style = MonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (r.id in state.removableResidentIds) {
                        RoundAction(Icons.Outlined.PersonRemove, "Remover ${r.name} da casa") { removing = r }
                        Spacer(Modifier.width(8.dp))
                    }
                    RoundAction(Icons.Outlined.Edit, "Editar ${r.name}") { editing = Editing.Resident(r) }
                }
            }
        }
        if (!showResidents) items(state.chores.sortedByDescending { it.effortPoints }, key = { "c-${it.id}" }) { c ->
            ParleeCard(Modifier.animateItem(), onClick = { editing = Editing.Chore(c) }, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(c.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EffortTag(c.effortPoints, withPoints = true)
                            if (c.isOutdoor) OutdoorTag()
                        }
                    }
                    RoundAction(Icons.Outlined.Delete, "Excluir ${c.title}") { onDeleteChore(c) }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(onClick = onSignOut) {
                    Icon(Icons.Outlined.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sair da conta")
                }
                TextButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Outlined.PersonRemove, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(8.dp))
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
            onDelete = { onDeleteResident(it); editing = null },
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
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remover ${r.name} da casa?") },
            text = {
                Text(
                    "${r.name} perde o acesso à casa. Os pontos e o histórico continuam aqui. " +
                        "Para impedir que entre de novo com o mesmo código, troque o código no convite.",
                )
            },
            confirmButton = {
                TextButton(onClick = { removing = null; onRemoveFromHouse(r) }) {
                    Text("Remover", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancelar") } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir conta?") },
            text = { Text("Sua conta e o seu vínculo com a casa serão apagados. Isso não pode ser desfeito.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteAccount() }) {
                    Text("Excluir conta", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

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
    var confirmRotate by rememberSaveable { mutableStateOf(false) }
    if (confirmRotate) {
        AlertDialog(
            onDismissRequest = { confirmRotate = false },
            title = { Text("Trocar o código?") },
            text = { Text("O código atual para de funcionar. Quem já está na casa continua.") },
            confirmButton = { TextButton(onClick = { confirmRotate = false; onRotate() }) { Text("Trocar código") } },
            dismissButton = { TextButton(onClick = { confirmRotate = false }) { Text("Cancelar") } },
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Convidar para a casa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Quem for morar junto cria a conta no Parlee, toca em \"Entrar com código\" e digita:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        code ?: "Carregando…",
                        style = MaterialTheme.typography.headlineMedium.merge(MonoStyle),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 16.dp)
                            .semantics { contentDescription = code?.let { "Código ${it.toList().joinToString(" ")}" } ?: "Carregando o código" },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        "Copiar",
                        {
                            if (code != null) {
                                val clipboard = context.getSystemService(ClipboardManager::class.java)
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Código de convite do Parlee", code))
                                onCopied()
                            }
                        },
                        Modifier.weight(1f),
                        leadingIcon = Icons.Outlined.ContentCopy,
                    )
                    SecondaryButton(
                        "Compartilhar",
                        {
                            if (code != null) {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Convite para $houseName no Parlee")
                                    putExtra(Intent.EXTRA_TEXT, AccountTexts.inviteMessage(code))
                                }
                                context.startActivity(Intent.createChooser(send, "Compartilhar convite"))
                            }
                        },
                        Modifier.weight(1f),
                        leadingIcon = Icons.Outlined.Share,
                    )
                }
                if (canRotate) {
                    TextButton(onClick = { confirmRotate = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Trocar código")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

@Composable
private fun SmallPillButton(text: String, icon: ImageVector, filled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (filled) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun RoundAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.size(40.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (resident == null) "Novo morador" else "Editar morador") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ParleeTextField("Nome", name, { name = it.take(24) }, "Ex.: Paloma")
                Text("Cor no placar", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarPalette.forEach { hex ->
                        val selected = hex == color
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(parseHex(hex))
                                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { color = hex }
                                .semantics { contentDescription = "Cor $hex" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.surface)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = {
                onSave((resident ?: ResidentEntity(id = "", name = "", avatarColorHex = color)).copy(name = name.trim(), avatarColorHex = color))
            }) { Text("Salvar") }
        },
        dismissButton = {
            Row {
                if (resident != null) {
                    TextButton(onClick = { onDelete(resident) }) { Text("Remover", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoreDialog(
    chore: ChoreEntity?,
    residents: List<ResidentEntity>,
    onDismiss: () -> Unit,
    onSave: (ChoreEntity) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf(chore?.title.orEmpty()) }
    var effort by rememberSaveable { mutableStateOf(chore?.let { Effort.fromPoints(it.effortPoints) } ?: Effort.MEDIUM) }
    var outdoor by rememberSaveable { mutableStateOf(chore?.isOutdoor ?: false) }
    var assignee by rememberSaveable { mutableStateOf(chore?.assignedResidentId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (chore == null) "Nova tarefa" else "Editar tarefa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ParleeTextField("Tarefa", title, { title = it.take(40) }, "Ex.: Lavar louça")
                Text("Esforço", style = MaterialTheme.typography.labelMedium)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Effort.entries.forEachIndexed { i, e ->
                        SegmentedButton(
                            selected = effort == e,
                            onClick = { effort = e },
                            shape = SegmentedButtonDefaults.itemShape(i, Effort.entries.size),
                        ) { Text("${e.label} ${e.points}", style = MaterialTheme.typography.labelMedium) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tarefa externa", style = MaterialTheme.typography.labelLarge)
                        Text("Depende do clima (varal, quintal, janelas)", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = outdoor, onCheckedChange = { outdoor = it })
                }
                Text("Responsável", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssigneeChip("Juiz decide", assignee == null) { assignee = null }
                    residents.forEach { r -> AssigneeChip(r.name, assignee == r.id) { assignee = r.id } }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = {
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
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun AssigneeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
    }
}

/** Duas seções selecionáveis: Tarefas e Moradores. */
@Composable
private fun SectionSwitcher(choresCount: Int, residentsCount: Int, showResidents: Boolean, onSelect: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(scheme.surfaceContainerLow)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf(false to "Tarefas ($choresCount)", true to "Moradores ($residentsCount)").forEach { (residents, label) ->
            val selected = residents == showResidents
            Surface(
                selected = selected,
                onClick = { onSelect(residents) },
                shape = RoundedCornerShape(10.dp),
                color = if (selected) scheme.surfaceContainerLowest else androidx.compose.ui.graphics.Color.Transparent,
                contentColor = if (selected) scheme.primary else scheme.onSurfaceVariant,
                shadowElevation = if (selected) 1.dp else 0.dp,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { role = Role.Tab },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
