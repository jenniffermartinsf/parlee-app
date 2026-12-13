package com.parlee.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AddHome
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.parlee.app.data.house.JoinPreview
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.ui.OnboardingUiState
import com.parlee.app.ui.auth.AuthScaffold
import com.parlee.app.ui.auth.ErrorText
import com.parlee.app.ui.auth.FooterLink
import com.parlee.app.ui.components.Avatar
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.SecondaryButton

private enum class Step { CHOOSE, CREATE, CODE }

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
    userFirstName: String,
    state: OnboardingUiState,
    onCreateHouse: (name: String) -> Unit,
    onFindHouse: (code: String) -> Unit,
    onJoin: (residentId: String?) -> Unit,
    onCancelJoin: () -> Unit,
    onClearError: () -> Unit,
    onSignOut: () -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(Step.CHOOSE) }
    val preview = state.preview

    fun go(to: Step) {
        onClearError()
        step = to
    }

    when {
        preview != null -> {
            BackHandler(onBack = onCancelJoin)
            PickResident(preview, state, onJoin, onBack = onCancelJoin)
        }
        step == Step.CREATE -> {
            BackHandler { go(Step.CHOOSE) }
            CreateHouse(state, onCreateHouse, onBack = { go(Step.CHOOSE) })
        }
        step == Step.CODE -> {
            BackHandler { go(Step.CHOOSE) }
            EnterCode(state, onFindHouse, onBack = { go(Step.CHOOSE) })
        }
        else -> AuthScaffold(
            onBack = null,
            centeredHeader = true,
            title = "Sua casa",
            subtitle = "Oi, $userFirstName! Crie a casa de vocês ou entre com o código que alguém da casa te mandou.",
            footer = { FooterLink("Entrou com a conta errada?", "Sair da conta", onSignOut) },
        ) {
            PrimaryButton("Criar casa", { go(Step.CREATE) }, leadingIcon = Icons.Outlined.AddHome)
            SecondaryButton(
                "Entrar com código",
                { go(Step.CODE) },
                Modifier.fillMaxWidth(),
                leadingIcon = Icons.Outlined.Key,
            )
        }
    }
}

@Composable
private fun CreateHouse(state: OnboardingUiState, onCreate: (String) -> Unit, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AuthScaffold(
        onBack = onBack,
        centeredHeader = false,
        title = "Criar casa",
        subtitle = "A casa já começa com você no placar, algumas tarefas sugeridas e um código para convidar quem mora junto.",
        footer = { FooterLink("Já existe uma casa?", "Entrar com código", onBack) },
    ) {
        ParleeTextField("Nome da casa", name, { name = it.take(32) }, "Ex.: Apartamento 42", imeAction = ImeAction.Done)
        ErrorText(state.error)
        PrimaryButton(
            "Criar casa", { onCreate(name) },
            trailingIcon = Icons.Rounded.Check,
            loading = state.isBusy,
            enabled = name.isNotBlank(),
        )
    }
}

@Composable
private fun EnterCode(state: OnboardingUiState, onFind: (String) -> Unit, onBack: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    AuthScaffold(
        onBack = onBack,
        centeredHeader = false,
        title = "Entrar com código",
        subtitle = "Peça o código a alguém da casa. Ele fica na aba Casa, em \"Convidar para a casa\".",
        footer = { FooterLink("Ainda não tem casa?", "Criar casa", onBack) },
    ) {
        ParleeTextField("Código de convite", code, { code = it.take(16) }, "PRL-XXXXXXXX", imeAction = ImeAction.Done)
        ErrorText(state.error)
        PrimaryButton(
            "Procurar casa", { onFind(code) },
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            loading = state.isBusy,
            enabled = code.isNotBlank(),
        )
    }
}

@Composable
private fun PickResident(
    preview: JoinPreview,
    state: OnboardingUiState,
    onJoin: (String?) -> Unit,
    onBack: () -> Unit,
) {
    var pick by rememberSaveable(preview.houseId, stateSaver = PickSaver) { mutableStateOf<Pick?>(null) }
    // Se a moradora escolhida sumiu da lista (outra pessoa pegou), desmarca.
    val current = pick
    if (current is Pick.Existing && preview.unclaimedResidents.none { it.id == current.id }) pick = null

    AuthScaffold(
        onBack = onBack,
        centeredHeader = false,
        title = preview.houseName,
        subtitle = "Quem é você nesta casa? Se o seu nome já está na lista, escolha para manter os seus pontos.",
        footer = { FooterLink("Código errado?", "Voltar", onBack) },
    ) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            preview.unclaimedResidents.forEach { resident ->
                ResidentOption(
                    resident = resident,
                    text = "Sou ${resident.name}",
                    selected = pick == Pick.Existing(resident.id),
                    onSelect = { pick = Pick.Existing(resident.id) },
                )
            }
            if (preview.unclaimedResidents.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            }
            ResidentOption(
                resident = null,
                text = "Ainda não estou na lista",
                selected = pick == Pick.New,
                onSelect = { pick = Pick.New },
            )
        }
        ErrorText(state.error)
        PrimaryButton(
            "Entrar na casa",
            { pick?.let { onJoin((it as? Pick.Existing)?.id) } },
            trailingIcon = Icons.Rounded.Check,
            loading = state.isBusy,
            enabled = pick != null,
        )
    }
}

@Composable
private fun ResidentOption(resident: ResidentEntity?, text: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (resident != null) {
            Avatar(resident, 36.dp)
        } else {
            androidx.compose.material3.Icon(
                Icons.Outlined.PersonAddAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        // O Row já é o alvo de toque e anuncia "selecionado"; o RadioButton é só visual.
        RadioButton(selected = selected, onClick = null)
    }
}

private val PickSaver = androidx.compose.runtime.saveable.Saver<Pick?, String>(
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
