package com.parlee.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.parlee.app.ParleeApp
import com.parlee.app.data.Account
import com.parlee.app.data.AccountRepository
import com.parlee.app.data.AuthRepository
import com.parlee.app.data.OfflineException
import com.parlee.app.data.ResidentHasAccountException
import com.parlee.app.data.SessionState
import com.parlee.app.data.LocalAuthResult
import com.parlee.app.data.ParleeRepository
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
import kotlinx.coroutines.Dispatchers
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
import kotlinx.coroutines.withContext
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

data class ParleeUiState(
    val account: Account? = null,
    val auth: AuthUiState = AuthUiState(),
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

    val houseName: String get() = account?.houseName?.ifBlank { null } ?: "Minha casa"

    /** Primeiro nome de quem está logado, para o cabeçalho; "Parlee" se não houver nome. */
    val userFirstName: String
        get() = account?.name?.trim()?.substringBefore(' ')?.ifBlank { null } ?: "Parlee"

    /**
     * Morador da conta, só quando o vínculo é confiável: exatamente um morador com o
     * mesmo nome da conta (o cadastro cria o morador com esse nome).
     */
    val accountResidentId: String?
        get() {
            val name = account?.name?.trim().orEmpty()
            if (name.isEmpty()) return null
            return residents.filter { it.name.trim().equals(name, ignoreCase = true) }.singleOrNull()?.id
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
    authRepository: AuthRepository,
    private val accounts: AccountRepository,
    private val settings: SettingsRepository,
    isGeminiConfigured: Boolean,
) : ViewModel() {

    private val local = MutableStateFlow(
        ParleeUiState(
            isGeminiConfigured = isGeminiConfigured,
            account = accounts.currentAccount,
            isDarkTheme = settings.isDarkTheme,
        ),
    )

    /** Alterna claro/escuro e guarda a escolha. */
    fun toggleDarkTheme() {
        val dark = !local.value.isDarkTheme
        settings.isDarkTheme = dark
        local.update { it.copy(isDarkTheme = dark) }
    }

    /**
     * Casa da sessão do Firebase. Até a Task 7 o login ainda é o local (AccountRepository):
     * sem sessão `Ready` no Firebase não há casa, e as listas ficam vazias.
     */
    private val repository: StateFlow<ParleeRepository?> = authRepository.session
        .map { (it as? SessionState.Ready)?.houseId }
        .distinctUntilChanged()
        .map { houseId -> houseId?.let(repositoryFor) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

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

    val uiState: StateFlow<ParleeUiState> = combine(houseData, local) { d, l ->
        l.copy(
            residents = d.residents,
            chores = d.chores,
            history = d.history,
            currentWeek = d.currentWeek,
            closedWeeks = d.closedWeeks,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), local.value)

    init {
        // Casa nova (ou outra casa): o filtro e a troca em andamento não valem mais.
        viewModelScope.launch {
            repository.drop(1).collect {
                local.update { it.copy(filterResidentId = null, judge = JudgeUiState(), weekResult = null) }
                refreshWeather()
            }
        }
        refreshWeather()
    }

    // region Conta

    fun signIn(email: String, password: String) = authenticate { accounts.signIn(email, password) }

    fun signUp(name: String, houseName: String, email: String, password: String) = authenticate {
        // A moradora da conta nasce com a casa no Firestore (HouseRepository.createHouse).
        accounts.signUp(name, houseName, email, password)
    }

    /** Sem backend ainda: a conta vive só neste aparelho, então não há e-mail a enviar. */
    fun requestPasswordReset(email: String): Boolean {
        val error = when {
            !AccountRepository.isValidEmail(email) -> "Esse e-mail não parece válido."
            !accounts.isRegisteredEmail(email) -> "Não há conta com esse e-mail neste aparelho."
            else -> null
        }
        local.update { it.copy(auth = AuthUiState(error = error)) }
        if (error == null) {
            notify("Recuperação por e-mail chega com a sincronização na nuvem. Por ora, crie a conta de novo neste aparelho.")
        }
        return error == null
    }

    fun clearAuthError() = local.update { it.copy(auth = it.auth.copy(error = null)) }

    fun signOut() {
        accounts.signOut()
        local.update { it.copy(account = null, auth = AuthUiState()) }
    }

    private fun authenticate(block: suspend () -> LocalAuthResult) {
        viewModelScope.launch {
            local.update { it.copy(auth = AuthUiState(isBusy = true)) }
            // PBKDF2 é propositalmente lento: fora da main thread.
            val result = withContext(Dispatchers.Default) { block() }
            local.update {
                when (result) {
                    is LocalAuthResult.Success -> it.copy(account = result.account, auth = AuthUiState())
                    is LocalAuthResult.Error -> it.copy(auth = AuthUiState(error = result.message))
                }
            }
        }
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
            } catch (e: OfflineException) {
                notify(e.message ?: "Conecte-se para fechar a semana.")
            } catch (e: ResidentHasAccountException) {
                notify(e.message ?: "Essa moradora tem conta.")
            } catch (e: NoHouseException) {
                notify(NO_HOUSE)
            } catch (e: Exception) {
                notify("Algo deu errado: ${e.message ?: "tente de novo"}")
            }
        }
    }

    companion object {
        private const val NO_HOUSE = "Sua casa ainda não está na nuvem. Crie ou entre numa casa para começar."

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as ParleeApp
                ParleeViewModel(
                    app.container::parleeRepository,
                    app.container.authRepository,
                    app.container.accounts,
                    app.container.settings,
                    app.container.isGeminiConfigured,
                )
            }
        }
    }
}
