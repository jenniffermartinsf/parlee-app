package com.parlee.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.material.icons.rounded.AddHome
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.data.house.InviteCode
import com.parlee.app.data.house.JoinPreview
import com.parlee.app.data.house.StarterChores
import com.parlee.app.ui.AccountTexts
import com.parlee.app.ui.OnboardingUiState
import com.parlee.app.ui.auth.AuthForm
import com.parlee.app.ui.auth.ErrorText
import com.parlee.app.ui.auth.FooterLink
import com.parlee.app.ui.components.BrandHeader
import com.parlee.app.ui.components.BrandPage
import com.parlee.app.ui.components.BrandSeal
import com.parlee.app.ui.components.IconCircle
import com.parlee.app.ui.components.OrDivider
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.PersonAvatar
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.Tag
import com.parlee.app.ui.components.color
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Spacing

private enum class Step { HOUSE, CODE }

/** Quem escolheu na lista de moradoras: uma moradora existente ou uma nova. */
private sealed interface Pick {
    data class Existing(val id: String) : Pick
    data object New : Pick
}

/**
 * "Sua casa": depois do cadastro (ou de um login sem casa), a pessoa cria uma casa
 * ou entra numa com o código de convite. Mesmo visual das telas de conta.
 */
@Composable
fun HouseOnboardingScreen(
    state: OnboardingUiState,
    onCreateHouse: (name: String) -> Unit,
    onFindHouse: (code: String) -> Unit,
    onJoin: (residentId: String?) -> Unit,
    onCancelJoin: () -> Unit,
    onClearError: () -> Unit,
    onSignOut: () -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(Step.HOUSE) }

    fun go(to: Step) {
        onClearError()
        step = to
    }

    if (step == Step.CODE || state.preview != null) {
        // Voltar com a casa encontrada também desfaz a entrada provisória.
        val back = {
            onCancelJoin()
            go(Step.HOUSE)
        }
        BackHandler(onBack = back)
        JoinHouse(state, onFindHouse, onJoin, onCancelJoin, onBack = back)
    } else {
        CreateOrJoin(state, onCreateHouse, onEnterCode = { go(Step.CODE) }, onSignOut = onSignOut)
    }
}

// region Sua casa: criar ou ir para o código

@Composable
private fun CreateOrJoin(
    state: OnboardingUiState,
    onCreate: (String) -> Unit,
    onEnterCode: () -> Unit,
    onSignOut: () -> Unit,
) {
    BrandPage(
        header = {
            BrandHeader(
                title = "Sua casa no Parlee.",
                subtitle = "Crie uma casa nova em segundos ou entre em uma que já existe com o código de convite.",
                badge = { BrandSeal("Conta criada · Passo 2 de 2", Icons.Outlined.WavingHand) },
            )
        },
    ) {
        AuthForm(
            footer = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Sincronizado entre os celulares da casa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    FooterLink("Entrou com a conta errada?", "Sair da conta", onSignOut)
                }
            },
        ) {
            CreateHouseCard(state, onCreate)
            OrDivider()
            EnterCodeCard(enabled = !state.isBusy, onClick = onEnterCode)
        }
    }
}

@Composable
private fun CreateHouseCard(state: OnboardingUiState, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    val colors = LocalParleeColors.current
    Surface(color = colors.brandPanelInset, shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(Icons.Rounded.AddHome, tint = scheme.onPrimary, container = scheme.primary)
                Spacer(Modifier.width(Spacing.sm))
                CardTitle("Criar nova casa", "Você recebe o código para convidar")
            }
            ParleeTextField(
                "Nome da casa", name, { name = it.take(32) }, "Ex.: Apartamento 42",
                imeAction = ImeAction.Done,
                capitalization = KeyboardCapitalization.Sentences,
                containerColor = colors.brandPanel,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                val perks = listOf(
                    "Você no placar",
                    "${StarterChores.all.size} tarefas sugeridas",
                    "Código ${InviteCode.PREFIX.trimEnd('-')}",
                )
                perks.forEach {
                    Tag(
                        it,
                        container = colors.brandPanel,
                        content = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        horizontalPadding = Spacing.sm,
                    )
                }
            }
            ErrorText(state.error)
            PrimaryButton(
                "Criar casa e começar", { onCreate(name) },
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                loading = state.isBusy,
                enabled = name.isNotBlank(),
            )
        }
    }
}

@Composable
private fun EnterCodeCard(enabled: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = Color.Transparent,
        contentColor = scheme.onSurface,
        shape = MaterialTheme.shapes.extraLarge,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
    ) {
        Row(Modifier.padding(Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Rounded.QrCode2, tint = scheme.onSecondaryContainer, container = scheme.secondaryContainer)
            Spacer(Modifier.width(Spacing.sm))
            CardTitle("Entrar com código", "Já recebi um convite (${InviteCode.PREFIX}…)", Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = scheme.primary)
        }
    }
}

@Composable
private fun CardTitle(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// endregion

// region Entrar com código: buscar a casa e escolher quem é

@Composable
private fun JoinHouse(
    state: OnboardingUiState,
    onFind: (String) -> Unit,
    onJoin: (String?) -> Unit,
    onCancelJoin: () -> Unit,
    onBack: () -> Unit,
) {
    val preview = state.preview
    var code by rememberSaveable { mutableStateOf("") }
    var pick by rememberSaveable(preview?.houseId, stateSaver = PickSaver) { mutableStateOf<Pick?>(null) }
    // Se a moradora escolhida sumiu da lista (outra pessoa pegou), desmarca.
    val current = pick
    if (current is Pick.Existing && preview?.unclaimedResidents.orEmpty().none { it.id == current.id }) pick = null

    // Achou a casa: mostra o código no formato certo e fecha o teclado para a lista aparecer.
    val focus = LocalFocusManager.current
    LaunchedEffect(preview?.houseId) {
        if (preview != null) {
            code = preview.code
            focus.clearFocus()
        }
    }

    BrandPage(
        header = {
            BrandHeader(
                title = "Entrar com código",
                subtitle = "Digite o código compartilhado por quem criou a casa e escolha seu perfil no placar.",
                onBack = onBack,
            )
        },
        bottomBar = preview?.let {
            {
                PrimaryButton(
                    "Entrar em ${it.houseName}",
                    { pick?.let { picked -> onJoin((picked as? Pick.Existing)?.id) } },
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    loading = state.isBusy,
                    enabled = pick != null,
                )
            }
        },
    ) {
        AuthForm(footer = { if (preview == null) FooterLink("Ainda não tem casa?", "Criar casa", onBack) }) {
            CodeField(
                code = code,
                onCodeChange = {
                    // Mudou o código depois de achar a casa: ela deixa de valer e a entrada provisória é desfeita.
                    if (preview != null && it != code) onCancelJoin()
                    code = it.take(16)
                },
                isSearching = state.isBusy && preview == null,
                readOnly = state.isBusy,
                canSearch = code.isNotBlank() && !state.isBusy && preview == null,
                onFind = { onFind(code) },
            )
            ErrorText(state.error)
            if (preview != null) FoundHouseCard(preview, pick, enabled = !state.isBusy, onPick = { pick = it })
        }
    }
}

@Composable
private fun CodeField(
    code: String,
    onCodeChange: (String) -> Unit,
    isSearching: Boolean,
    readOnly: Boolean,
    canSearch: Boolean,
    onFind: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        ParleeTextField(
            "Código de convite", code, onCodeChange, "${InviteCode.PREFIX}${"X".repeat(InviteCode.LENGTH)}",
            modifier = Modifier.weight(1f),
            imeAction = ImeAction.Search,
            onImeAction = { if (canSearch) onFind() },
            capitalization = KeyboardCapitalization.Characters,
            readOnly = readOnly,
            containerColor = LocalParleeColors.current.brandPanelInset,
            textStyle = MonoStyle.copy(fontSize = 16.sp, lineHeight = 24.sp),
        )
        Button(
            onClick = onFind,
            enabled = canSearch,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = Spacing.lg),
            colors = ButtonDefaults.buttonColors(
                containerColor = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                disabledContainerColor = scheme.secondaryContainer.copy(alpha = 0.6f),
                disabledContentColor = scheme.onSecondaryContainer.copy(alpha = 0.8f),
            ),
            modifier = Modifier.height(56.dp),
        ) {
            if (isSearching) {
                CircularProgressIndicator(
                    Modifier.size(20.dp).semantics { contentDescription = "Buscando" },
                    color = scheme.onSecondaryContainer,
                    strokeWidth = 2.dp,
                )
            } else {
                Text("Buscar", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun FoundHouseCard(preview: JoinPreview, pick: Pick?, enabled: Boolean, onPick: (Pick) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalParleeColors.current
    Surface(color = colors.brandPanelInset, shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.fillMaxWidth().padding(Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Casa encontrada",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.secondary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    Text(
                        preview.houseName,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Spacer(Modifier.width(Spacing.sm))
                Tag(
                    AccountTexts.residentCount(preview.residentCount),
                    container = colors.brandPanel,
                    content = scheme.onSurfaceVariant,
                    style = MonoStyle,
                )
            }
            Spacer(Modifier.height(Spacing.md))
            Text("Quem é você na casa?", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            Spacer(Modifier.height(Spacing.sm))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                preview.unclaimedResidents.forEach { resident ->
                    val selected = pick == Pick.Existing(resident.id)
                    PickRow(
                        text = "Sou ${resident.name}",
                        selected = selected,
                        enabled = enabled,
                        onSelect = { onPick(Pick.Existing(resident.id)) },
                        leading = { PersonAvatar(resident.color, ringColor = if (selected) scheme.onPrimary else null) },
                        trailing = {
                            Text(
                                "${resident.weeklyPoints} pts",
                                style = MonoStyle,
                                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                            )
                        },
                    )
                }
                val isNew = pick == Pick.New
                PickRow(
                    text = "Ainda não estou na lista",
                    selected = isNew,
                    enabled = enabled,
                    outlined = true,
                    onSelect = { onPick(Pick.New) },
                    leading = {
                        IconCircle(Icons.Outlined.PersonAddAlt, size = 32.dp, tint = scheme.primary, container = scheme.surfaceContainerHigh)
                    },
                    trailing = {
                        Text(
                            "Novo perfil",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isNew) scheme.onPrimary else scheme.primary,
                        )
                    },
                )
            }
        }
    }
}

/** Linha de escolha: a selecionada fica terracota e o TalkBack a anuncia como botão de opção. */
@Composable
private fun PickRow(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    outlined: Boolean = false,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = if (selected) scheme.primary else LocalParleeColors.current.brandPanel,
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        shape = MaterialTheme.shapes.large,
        border = if (outlined && !selected) BorderStroke(1.dp, scheme.outlineVariant) else null,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
                .heightIn(min = 56.dp)
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(Spacing.sm))
            Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(Spacing.sm))
            trailing()
        }
    }
}

// endregion

private val PickSaver = Saver<Pick?, String>(
    save = { pick ->
        when (pick) {
            is Pick.Existing -> "r:${pick.id}"
            Pick.New -> "new"
            null -> ""
        }
    },
    restore = { saved ->
        when {
            saved == "new" -> Pick.New
            saved.startsWith("r:") -> Pick.Existing(saved.removePrefix("r:"))
            else -> null
        }
    },
)
