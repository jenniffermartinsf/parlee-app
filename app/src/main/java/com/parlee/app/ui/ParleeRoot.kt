package com.parlee.app.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextAlign
import com.parlee.app.ui.components.PrimaryButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.parlee.app.data.SessionState
import com.parlee.app.ui.auth.ForgotPasswordScreen
import com.parlee.app.ui.auth.LoginScreen
import com.parlee.app.ui.auth.SignUpScreen
import com.parlee.app.ui.auth.SplashScreen
import com.parlee.app.ui.home.HomeScreen
import com.parlee.app.ui.week.WeekResultDialog
import com.parlee.app.ui.house.HouseSetupScreen
import com.parlee.app.ui.judge.AiJudgeScreen
import com.parlee.app.ui.onboarding.HouseOnboardingScreen
import com.parlee.app.ui.theme.Motion
import com.parlee.app.ui.components.TabBrand
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.components.SystemBarIcons

/** Telas de quem ainda não entrou; com sessão, a tela vem da [com.parlee.app.data.SessionState]. */
private enum class Destination { SPLASH, LOGIN, SIGN_UP, FORGOT }

/** O que está na tela: carregando, conta, "Sua casa" ou as abas. */
private enum class Screen { LOADING, OFFLINE, ACCOUNT, ONBOARDING, MAIN }

private enum class Tab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    TODAY("Hoje", Icons.Outlined.Today, Icons.Filled.Today),
    AGREEMENT("Acordo", Icons.Outlined.Balance, Icons.Filled.Balance),
    HOUSE("Casa", Icons.Outlined.Home, Icons.Filled.Home),
}

@Composable
fun ParleeRoot(viewModel: ParleeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var destination by rememberSaveable { mutableStateOf(Destination.SPLASH) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val activity = LocalActivity.current

    val screen = when {
        state.isDeletingAccount -> Screen.LOADING
        else -> when (state.session) {
            SessionState.Loading -> Screen.LOADING
            SessionState.SignedOut -> Screen.ACCOUNT
            SessionState.Offline -> Screen.OFFLINE
            is SessionState.NeedsHouse -> Screen.ONBOARDING
            is SessionState.Ready -> Screen.MAIN
        }
    }

    // Quem já entrou e depois sai da conta volta ao login (não à splash) e à primeira aba.
    LaunchedEffect(screen) {
        if (screen != Screen.MAIN) tab = 0
        if (screen == Screen.MAIN || screen == Screen.ONBOARDING) destination = Destination.LOGIN
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    fun go(to: Destination) {
        viewModel.clearAuthError()
        destination = to
    }

    BackHandler(enabled = screen == Screen.ACCOUNT && destination in setOf(Destination.SIGN_UP, Destination.FORGOT)) {
        go(Destination.LOGIN)
    }
    BackHandler(enabled = screen == Screen.MAIN && tab != 0) { tab = 0 }

    val brand = TabBrand(
        userName = state.userFirstName,
        houseName = state.houseName,
        weekNumber = state.weekNumber,
        isDarkTheme = state.isDarkTheme,
        onToggleTheme = viewModel::toggleDarkTheme,
        onBrandClick = { tab = Tab.TODAY.ordinal },
    )

    // Conta, "Sua casa" e as abas têm o cabeçalho terracota; a splash é terracota até o rodapé.
    SystemBarIcons(
        brandStatusBar = screen == Screen.ACCOUNT || screen == Screen.ONBOARDING || screen == Screen.MAIN,
        brandNavigationBar = screen == Screen.ACCOUNT && destination == Destination.SPLASH,
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (screen == Screen.MAIN) FloatingDock(Tab.entries[tab]) { tab = it.ordinal }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        AnimatedContent(
            targetState = if (screen == Screen.ACCOUNT) destination else screen,
            transitionSpec = { fadeIn(Motion.surfaceEnter()) togetherWith fadeOut(Motion.stateChange()) },
            label = "destination",
        ) { dest ->
            when (dest) {
                Screen.LOADING -> LoadingScreen()
                Screen.OFFLINE -> OfflineScreen(onRetry = viewModel::retrySession, onSignOut = viewModel::signOut)
                Destination.SPLASH -> SplashScreen(onStart = { go(Destination.LOGIN) })
                Destination.LOGIN -> LoginScreen(
                    auth = state.auth,
                    onSignIn = viewModel::signIn,
                    onForgot = { go(Destination.FORGOT) },
                    onCreateAccount = { go(Destination.SIGN_UP) },
                    onGoogle = { activity?.let(viewModel::signInWithGoogle) },
                )
                Destination.SIGN_UP -> SignUpScreen(state.auth, viewModel::signUp, onBack = { go(Destination.LOGIN) })
                Destination.FORGOT -> ForgotPasswordScreen(
                    auth = state.auth,
                    onSend = { email -> viewModel.requestPasswordReset(email) { go(Destination.LOGIN) } },
                    onBack = { go(Destination.LOGIN) },
                )
                Screen.ONBOARDING -> HouseOnboardingScreen(
                    state = state.onboarding,
                    onCreateHouse = viewModel::createHouse,
                    onFindHouse = viewModel::findHouse,
                    onJoin = viewModel::joinHouse,
                    onCancelJoin = viewModel::cancelJoin,
                    onClearError = viewModel::clearOnboardingError,
                    onSignOut = viewModel::signOut,
                )
                Screen.MAIN -> Box(Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = Tab.entries[tab],
                        // A aba antiga fica por baixo até o fim: o cabeçalho terracota não pisca na troca.
                        transitionSpec = { fadeIn(Motion.surfaceEnter()) togetherWith ExitTransition.KeepUntilTransitionsFinished },
                        label = "tab",
                    ) { t ->
                        when (t) {
                            Tab.TODAY -> HomeScreen(
                                state = state,
                                brand = brand,
                                onToggleChore = viewModel::toggleChore,
                                onFilter = viewModel::setFilter,
                                onRefreshWeather = viewModel::refreshWeather,
                                onSetPrize = viewModel::setPrize,
                                onCloseWeek = viewModel::closeWeek,
                                onOpenAgreement = { tab = Tab.AGREEMENT.ordinal },
                                contentPadding = padding,
                            )
                            Tab.AGREEMENT -> AiJudgeScreen(
                                state = state,
                                brand = brand,
                                onBalance = viewModel::balanceWeek,
                                onApplyPlan = viewModel::applyPlan,
                                onDismissPlan = viewModel::dismissPlan,
                                onSelectSwapChore = viewModel::selectSwapChore,
                                onSelectSwapOption = viewModel::selectSwapOption,
                                onProposeSwap = viewModel::proposeSwap,
                                onSetPrize = viewModel::setPrize,
                                onMarkPaid = { viewModel.setWeekPaid(it, true) },
                                contentPadding = padding,
                            )
                            Tab.HOUSE -> HouseSetupScreen(
                                state = state,
                                brand = brand,
                                onSaveResident = viewModel::saveResident,
                                onDeleteResident = viewModel::deleteResident,
                                onSaveChore = viewModel::saveChore,
                                onDeleteChore = viewModel::deleteChore,
                                onSignOut = viewModel::signOut,
                                onDeleteAccount = viewModel::deleteAccount,
                                onCopied = { viewModel.notifyUser("Código copiado.") },
                                onRotateCode = viewModel::rotateInviteCode,
                                onRemoveFromHouse = viewModel::removeFromHouse,
                                contentPadding = padding,
                            )
                        }
                    }
                    state.weekResult?.let { WeekResultDialog(it, onDismiss = viewModel::dismissWeekResult) }
                }
            }
        }
    }
}

/** Enquanto a sessão carrega (ou a conta está sendo excluída). */
@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = "Carregando" })
    }
}

/**
 * Com conta, mas sem o perfil confirmado pelo servidor e sem cache (primeiro acesso offline ou
 * escrita pendente): a casa não abre antes da confirmação. Quando a rede volta, abre sozinha.
 */
@Composable
private fun OfflineScreen(onRetry: () -> Unit, onSignOut: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(16.dp))
        Text("Sem internet", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(8.dp))
        Text(
            "Para abrir a sua casa, o Parlee precisa confirmar a sua conta com o servidor. Confira a conexão e tente de novo.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Tentar de novo", onRetry)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSignOut) { Text("Sair da conta") }
    }
}

/** Dock de navegação em pílula flutuante (Hoje, Acordo, Casa), acima da barra de gestos. */
@Composable
private fun FloatingDock(selected: Tab, onSelect: (Tab) -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    val panel = LocalParleeColors.current.brandPanel
    Box(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to bg.copy(alpha = 0f), 0.35f to bg, 1f to bg))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = panel,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().shadow(10.dp, CircleShape),
        ) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Tab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    val bg by animateColorAsState(
                        if (isSelected) MaterialTheme.colorScheme.primary else panel,
                        Motion.stateChange(), label = "dock",
                    )
                    val fg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    Surface(
                        onClick = { onSelect(tab) },
                        shape = CircleShape,
                        color = bg,
                        contentColor = fg,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .semantics { role = Role.Tab; this.selected = isSelected },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(if (isSelected) tab.selectedIcon else tab.icon, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(tab.label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}
