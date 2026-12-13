package com.parlee.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.parlee.app.ParleeApp
import android.app.Activity
import com.parlee.app.data.AuthRepository
import com.parlee.app.data.AuthResult
import com.parlee.app.data.SessionState
import com.parlee.app.data.ParleeRepository
import com.parlee.app.data.house.HouseRepository
import com.parlee.app.data.house.JoinPreview
import com.parlee.app.data.house.ResidentAlreadyClaimedException
import com.parlee.app.data.model.House
import com.parlee.app.data.model.UserProfile
import com.parlee.app.data.SettingsRepository
import com.parlee.app.data.model.ChoreEntity
import com.parlee.app.data.model.HistoryEntity
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.data.model.WeekEntity
import com.parlee.app.data.model.BalancePlan
import com.parlee.app.data.model.SwapOption
import com.parlee.app.data.model.SwapProposal
import com.parlee.app.data.model.WeatherState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class JudgeUiState(
    val isBalancing: Boolean = false,
    val plan: BalancePlan? = null,
    val swapChoreId: String? = null,
    val isSwapping: Boolean = false,
    val swap: SwapProposal? = null,
    val selectedSwapIndex: Int = 0,
)

data class AuthUiState(
    val isBusy: Boolean = false,
    val error: String? = null,
)

/** Tela "Sua casa": criar casa ou entrar com código. [preview] = código aceito, escolhendo quem é. */
data class OnboardingUiState(
    val isBusy: Boolean = false,
    val error: String? = null,
    val preview: JoinPreview? = null,
)

data class ParleeUiState(
    /** Sessão do Firebase: decide entre telas de conta, "Sua casa" e as abas. */
    val session: SessionState = SessionState.Loading,
    val auth: AuthUiState = AuthUiState(),
    val onboarding: OnboardingUiState = OnboardingUiState(),
    /** Casa atual (nome e código de convite); `null` até o primeiro snapshot. */
    val house: House? = null,
    val isDeletingAccount: Boolean = false,
    val residents: List<ResidentEntity> = emptyList(),
    val chores: List<ChoreEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val weather: WeatherState = WeatherState.Loading,
    val filterResidentId: String? = null,
    val judge: JudgeUiState = JudgeUiState(),
    val isGeminiConfigured: Boolean = false,
    val isDarkTheme: Boolean = false,
    val weekNumber: Int = Calendar.getInstance().get(Calendar.WEEK_OF_YEAR),
    val message: String? = null,
    /** Semana aberta do Acordo (prêmio combinado). */
    val currentWeek: WeekEntity? = null,
    /** Semanas já fechadas, mais recente primeiro. */
    val closedWeeks: List<WeekEntity> = emptyList(),
    val isClosingWeek: Boolean = false,
    /** Resultado recém-fechado, exibido na tela de resultado. */
    val weekResult: WeekEntity? = null,
) {
    /** Prêmios ainda não pagos, agrupados por quem deve. */
    val pendingDebts: List<WeekEntity>
        get() = closedWeeks.filter { it.payerNames != null && !it.isPaid }

    val residentsById: Map<String, ResidentEntity> get() = residents.associateBy { it.id }

    val visibleChores: List<ChoreEntity>
        get() = filterResidentId?.let { id -> chores.filter { it.assignedResidentId == id } } ?: chores

    /** Perfil de quem está logado (com ou sem casa). */
    val profile: UserProfile?
        get() = when (val session = session) {
            is SessionState.Ready -> session.profile
            is SessionState.NeedsHouse -> session.profile
            else -> null
        }

    val houseName: String get() = house?.name?.ifBlank { null } ?: "Minha casa"

    val inviteCode: String? get() = house?.inviteCode?.ifBlank { null }

    /** Quem está logado é a dona da casa (troca o código e tira pessoas da casa). */
    val isHouseOwner: Boolean
        get() {
            val uid = profile?.uid ?: return false
            return house?.ownerUid == uid
        }

    /** Moradoras com conta que a dona pode tirar da casa (todas menos ela). */
    val removableResidentIds: Set<String>
        get() {
            if (!isHouseOwner) return emptySet()
            return residents.filter { it.uid != null && it.uid != profile?.uid }.map { it.id }.toSet()
        }

    /** Primeiro nome de quem está logado, para o cabeçalho; "Parlee" se não houver nome. */
    val userFirstName: String
        get() = profile?.name?.trim()?.substringBefore(' ')?.ifBlank { null } ?: "Parlee"

    /** Moradora ligada à conta (`uid` igual ao da sessão). */
    val accountResidentId: String?
        get() {
            val uid = profile?.uid ?: return null
            return residents.firstOrNull { it.uid == uid }?.id
        }

    companion object {
        /** Meta semanal de pontos por morador. */
        const val WEEKLY_GOAL = 150
    }
}

/** Dados da casa vindos do Firestore. */
private data class HouseData(
    val residents: List<ResidentEntity> = emptyList(),
    val chores: List<ChoreEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val currentWeek: WeekEntity? = null,
    val closedWeeks: List<WeekEntity> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ParleeViewModel(
    private val repositoryFor: (houseId: String) -> ParleeRepository,
    private val authRepository: AuthRepository,
    private val houses: HouseRepository,
    private val settings: SettingsRepository,
    isGeminiConfigured: Boolean,
) : ViewModel() {

    private val local = MutableStateFlow(
        ParleeUiState(
            isGeminiConfigured = isGeminiConfigured,
            isDarkTheme = settings.isDarkTheme,
        ),
    )

    /** Alterna claro/escuro e guarda a escolha. */
    fun toggleDarkTheme() {
        val dark = !local.value.isDarkTheme
        settings.isDarkTheme = dark
        local.update { it.copy(isDarkTheme = dark) }
    }

    private val session: StateFlow<SessionState> = authRepository.session
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionState.Loading)

    private val houseId = session
        .map { (it as? SessionState.Ready)?.houseId }
        .distinctUntilChanged()

    /** Repositório da casa da sessão `Ready`; `null` sem conta ou sem casa. */
    private val repository: StateFlow<ParleeRepository?> = houseId
        .map { id -> id?.let(repositoryFor) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val house = houseId.flatMapLatest { id -> if (id == null) flowOf(null) else houses.observeHouse(id) }

    private val houseData = repository.flatMapLatest { repo ->
        if (repo == null) {
            flowOf(HouseData())
        } else {
            val weeks = combine(repo.currentWeek, repo.closedWeeks, ::Pair)
            combine(repo.residents, repo.chores, repo.history, weeks) { residents, chores, history, (current, closed) ->
                HouseData(residents, chores, history, current, closed)
            }
        }
    }

    val uiState: StateFlow<ParleeUiState> = combine(houseData, local, session, house) { d, l, session, house ->
        l.copy(
            session = session,
            house = house,
            residents = d.residents,
            chores = d.chores,
            history = d.history,
            currentWeek = d.currentWeek,
            closedWeeks = d.closedWeeks,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), local.value)

    init {
        // Saiu do "Sua casa" (entrou, saiu da conta): o formulário recomeça limpo.
        viewModelScope.launch {
            session.collect { s ->
                if (s !is SessionState.NeedsHouse) local.update { it.copy(onboarding = OnboardingUiState()) }
            }
        }
        // Casa nova (ou outra casa): o filtro e a troca em andamento não valem mais.
        viewModelScope.launch {
            repository.drop(1).collect {
                local.update { it.copy(filterResidentId = null, judge = JudgeUiState(), weekResult = null) }
                refreshWeather()
            }
        }
        // A dona tirou esta pessoa da casa: o listener da casa perde o acesso e o app volta para "Sua casa".
        viewModelScope.launch {
            combine(session, house) { s, h -> (s as? SessionState.Ready)?.takeIf { h == null } }
                .distinctUntilChanged()
                .collect { ready ->
                    if (ready == null) return@collect
                    try {
                        houses.clearHouseIfRemoved(ready.profile.uid, ready.houseId)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.w("ParleeViewModel", "Conferir acesso à casa falhou", e)
                    }
                }
        }
        refreshWeather()
    }

    // region Conta

    fun signIn(email: String, password: String) = authenticate { authRepository.signIn(email, password) }

    /** O nome da casa fica para a tela "Sua casa" (criar casa). */
    fun signUp(name: String, email: String, password: String) = authenticate {
        authRepository.signUp(name, email, password)
    }

    /** Usa a Activity só durante a chamada (o Credential Manager precisa dela para a folha do Google). */
    fun signInWithGoogle(activity: Activity) = authenticate { authRepository.signInWithGoogle(activity) }

    /** Envia o link de redefinição; devolve pelo [onSent] para a tela voltar ao login. */
    fun requestPasswordReset(email: String, onSent: () -> Unit) {
        authenticate(onSuccess = {
            notify(AccountTexts.resetSent(email))
            onSent()
        }) { authRepository.sendPasswordReset(email) }
    }

    fun clearAuthError() = local.update { it.copy(auth = it.auth.copy(error = null)) }

    /** "Tentar de novo" na tela Sem internet: espera o perfil do servidor outra vez. */
    fun retrySession() = authRepository.retrySession()

    fun signOut() {
        local.update { it.copy(auth = AuthUiState(), onboarding = OnboardingUiState()) }
        authRepository.signOut()
    }

    /** Sai da casa (apaga a casa se for a última pessoa) e apaga a conta. */
    fun deleteAccount() {
        if (local.value.isDeletingAccount) return
        viewModelScope.launch {
            local.update { it.copy(isDeletingAccount = true) }
            val result = try {
                authRepository.deleteAccount()
            } finally {
                local.update { it.copy(isDeletingAccount = false) }
            }
            when (result) {
                is AuthResult.Success -> local.update { it.copy(auth = AuthUiState(), onboarding = OnboardingUiState()) }
                is AuthResult.Error -> notify(result.message)
            }
        }
    }

    private fun authenticate(onSuccess: () -> Unit = {}, block: suspend () -> AuthResult) {
        if (local.value.auth.isBusy) return
        viewModelScope.launch {
            local.update { it.copy(auth = AuthUiState(isBusy = true)) }
            val result = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AuthResult.Error(UiErrors.message(e))
            }
            // O perfil chega pela sessão; aqui só o estado do formulário.
            local.update {
                when (result) {
                    is AuthResult.Success -> it.copy(auth = AuthUiState())
                    is AuthResult.Error -> it.copy(auth = AuthUiState(error = result.message))
                }
            }
            if (result is AuthResult.Success) onSuccess()
        }
    }

    // endregion

    // region Sua casa (onboarding)

    fun createHouse(name: String) {
        AccountTexts.houseNameError(name)?.let { error ->
            local.update { it.copy(onboarding = it.onboarding.copy(error = error)) }
            return
        }
        onboardingAction { profile -> houses.createHouse(profile, name) }
    }

    /** Valida o código e mostra quem ainda não tem conta na casa. */
    fun findHouse(rawCode: String) {
        if (AccountTexts.normalizedCode(rawCode) == null) {
            local.update { it.copy(onboarding = it.onboarding.copy(error = AccountTexts.CODE_NOT_FOUND)) }
            return
        }
        onboardingAction { profile ->
            val preview = houses.findHouseByCode(profile, rawCode)
            local.update {
                it.copy(onboarding = it.onboarding.copy(preview = preview, error = if (preview == null) AccountTexts.CODE_NOT_FOUND else null))
            }
        }
    }

    /** [residentId] = moradora escolhida ("Sou a …"); `null` = moradora nova. */
    fun joinHouse(residentId: String?) {
        val preview = local.value.onboarding.preview ?: return
        onboardingAction { profile ->
            try {
                houses.joinHouse(profile, preview, residentId)
            } catch (e: ResidentAlreadyClaimedException) {
                // Outra pessoa pegou essa moradora: atualiza a lista e avisa.
                val fresh = houses.findHouseByCode(profile, preview.code)
                local.update { it.copy(onboarding = it.onboarding.copy(preview = fresh)) }
                throw e
            }
            // A sessão vira Ready pelo users/{uid}; a tela some sozinha.
            local.update { it.copy(onboarding = OnboardingUiState()) }
        }
    }

    /** Voltar da lista de moradoras desfaz o vínculo provisório criado pelo código. */
    fun cancelJoin() {
        val preview = local.value.onboarding.preview ?: return
        val uid = local.value.profile?.uid
        local.update { it.copy(onboarding = OnboardingUiState()) }
        if (uid == null) return
        viewModelScope.launch {
            try {
                houses.cancelJoin(uid, preview)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A exclusão fica na fila do SDK e vai quando a rede voltar (ver HouseRepository.cancelJoin).
                android.util.Log.w("ParleeViewModel", "cancelJoin falhou", e)
            }
        }
    }

    fun clearOnboardingError() = local.update { it.copy(onboarding = it.onboarding.copy(error = null)) }

    private fun onboardingAction(block: suspend (UserProfile) -> Unit) {
        if (local.value.onboarding.isBusy) return
        val profile = (session.value as? SessionState.NeedsHouse)?.profile ?: return
        viewModelScope.launch {
            local.update { it.copy(onboarding = it.onboarding.copy(isBusy = true, error = null)) }
            try {
                block(profile)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update { it.copy(onboarding = it.onboarding.copy(error = UiErrors.message(e))) }
            } finally {
                local.update { it.copy(onboarding = it.onboarding.copy(isBusy = false)) }
            }
        }
    }

    // endregion

    // region Dona da casa

    /** Troca o código de convite; o antigo para de funcionar. */
    fun rotateInviteCode() = launchSafely {
        val houseId = (session.value as? SessionState.Ready)?.houseId ?: throw NoHouseException()
        houses.rotateInviteCode(houseId)
        notify("Código trocado. O antigo não funciona mais.")
    }

    /** Tira da casa quem tem a moradora [resident] (só a dona). */
    fun removeFromHouse(resident: ResidentEntity) = launchSafely {
        val houseId = (session.value as? SessionState.Ready)?.houseId ?: throw NoHouseException()
        houses.removeFromHouse(houseId, resident.id)
        notify("${resident.name} saiu da casa.")
    }

    // endregion

    // region Placar & Hoje

    fun refreshWeather() {
        viewModelScope.launch {
            val repo = repository.value ?: run {
                local.update { it.copy(weather = WeatherState.Unavailable(NO_HOUSE)) }
                return@launch
            }
            local.update { it.copy(weather = WeatherState.Loading) }
            val weather = repo.fetchWeather()
            local.update { it.copy(weather = weather) }
        }
    }

    fun setFilter(residentId: String?) = local.update { it.copy(filterResidentId = residentId) }

    fun toggleChore(chore: ChoreEntity) = launchSafely {
        if (!chore.isCompleted && chore.assignedResidentId == null) {
            notify("\"${chore.title}\" ainda não tem responsável. Peça ao Juiz IA para distribuir.")
            return@launchSafely
        }
        repo().setChoreCompleted(chore.id, !chore.isCompleted)
    }

    // endregion

    // region Acordo da Semana

    fun setPrize(prize: String) = launchSafely { repo().setPrize(prize) }

    /** Fecha a semana, mostra o resultado e já abre a próxima com o mesmo prêmio. */
    fun closeWeek() = launchSafely {
        if (local.value.isClosingWeek) return@launchSafely
        local.update { it.copy(isClosingWeek = true) }
        try {
            val closed = repo().closeWeek()
            local.update { it.copy(judge = JudgeUiState(), weekResult = closed) }
        } finally {
            local.update { it.copy(isClosingWeek = false) }
        }
    }

    fun dismissWeekResult() = local.update { it.copy(weekResult = null) }

    fun setWeekPaid(week: WeekEntity, paid: Boolean) = launchSafely {
        repo().setWeekPaid(week.id, paid)
        if (paid) notify("Prêmio pago! Dívida quitada. 🍫")
    }

    // endregion

    // region Juiz IA

    fun balanceWeek() = launchSafely {
        local.update { it.copy(judge = it.judge.copy(isBalancing = true, plan = null)) }
        try {
            val plan = repo().balanceWeek()
            local.update { it.copy(judge = it.judge.copy(plan = plan)) }
        } finally {
            local.update { it.copy(judge = it.judge.copy(isBalancing = false)) }
        }
    }

    /** Descarta a prévia sem mudar a escala. */
    fun dismissPlan() = local.update { it.copy(judge = it.judge.copy(plan = null)) }

    fun applyPlan() = launchSafely {
        val plan = local.value.judge.plan ?: return@launchSafely
        repo().applyPlan(plan)
        local.update { it.copy(judge = it.judge.copy(plan = null)) }
        notify("Divisão aplicada na escala.")
    }

    /** Escolher a tarefa já pede a sugestão ao Juiz. */
    fun selectSwapChore(choreId: String?) {
        local.update { it.copy(judge = it.judge.copy(swapChoreId = choreId, swap = null, selectedSwapIndex = 0)) }
        if (choreId == null) return
        launchSafely {
            local.update { it.copy(judge = it.judge.copy(isSwapping = true)) }
            try {
                val swap = repo().suggestSwap(choreId)
                if (local.value.judge.swapChoreId != choreId) return@launchSafely
                if (swap == null) notify("Essa tarefa precisa ter um responsável para trocar.")
                local.update { it.copy(judge = it.judge.copy(swap = swap)) }
            } finally {
                local.update { it.copy(judge = it.judge.copy(isSwapping = false)) }
            }
        }
    }

    fun selectSwapOption(index: Int) = local.update { it.copy(judge = it.judge.copy(selectedSwapIndex = index)) }

    fun proposeSwap() = launchSafely {
        val judge = local.value.judge
        val option: SwapOption = judge.swap?.options?.getOrNull(judge.selectedSwapIndex) ?: return@launchSafely
        repo().applySwap(option)
        local.update { it.copy(judge = it.judge.copy(swap = null, swapChoreId = null, selectedSwapIndex = 0)) }
        notify("Troca feita. Acordo selado! 🤝")
    }

    // endregion

    // region Casa

    fun saveResident(resident: ResidentEntity) = launchSafely { repo().saveResident(resident) }

    fun deleteResident(resident: ResidentEntity) = launchSafely {
        repo().deleteResident(resident)
        if (local.value.filterResidentId == resident.id) setFilter(null)
    }

    fun saveChore(chore: ChoreEntity) = launchSafely { repo().saveChore(chore) }

    fun deleteChore(chore: ChoreEntity) = launchSafely { repo().deleteChore(chore) }

    // endregion

    fun messageShown() = local.update { it.copy(message = null) }

    fun notifyUser(message: String) = notify(message)

    private fun notify(message: String) = local.update { it.copy(message = message) }

    /** Repositório da casa atual; sem casa, a ação não roda e a pessoa é avisada. */
    private fun repo(): ParleeRepository = repository.value ?: throw NoHouseException()

    private class NoHouseException : IllegalStateException(NO_HOUSE)

    private fun launchSafely(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: NoHouseException) {
                notify(NO_HOUSE)
            } catch (e: Exception) {
                notify(UiErrors.message(e))
            }
        }
    }

    companion object {
        private const val NO_HOUSE = "Crie ou entre numa casa para começar."

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ParleeApp
                ParleeViewModel(
                    app.container::parleeRepository,
                    app.container.authRepository,
                    app.container.houses,
                    app.container.settings,
                    app.container.isAiAvailable,
                )
            }
        }
    }
}
