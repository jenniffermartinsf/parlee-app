package com.parlee.app.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.parlee.app.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.data.AuthRepository
import com.parlee.app.ui.AuthUiState
import com.parlee.app.ui.components.CircleIconButton
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.ParleeLogo
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.SecondaryButton

// region Splash

@Composable
fun SplashScreen(onStart: () -> Unit) {
    // Fundo terracota: ícones da status bar claros enquanto a splash estiver na tela.
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (previous != null) {
                controller.isAppearanceLightStatusBars = previous
                controller.isAppearanceLightNavigationBars = previous
            }
        }
    }
    // Splash é sempre terracota, inclusive no modo escuro (identidade da marca).
    val terracotta = Color(0xFF9B2F00)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFC2410C), Color(0xFFA83403), terracotta)))
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            ParleeLogo(
                size = 112.dp,
                modifier = Modifier.border(4.dp, Color.White, RoundedCornerShape(30.dp)),
            )
            Spacer(Modifier.height(16.dp))
            Text("Parlee", style = MaterialTheme.typography.displaySmall, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(
                "Menos briga pela louça, mais acordo na casa.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
            )
        }
        Button(
            onClick = onStart,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(54.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = terracotta),
        ) {
            Text("Começar acordo", style = MaterialTheme.typography.labelLarge, fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

// endregion

// region Estrutura comum

@Composable
internal fun AuthScaffold(
    onBack: (() -> Unit)?,
    centeredHeader: Boolean,
    title: String,
    subtitle: String,
    footer: @Composable () -> Unit,
    card: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(scheme.surfaceContainerLow, scheme.surface)))
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        if (centeredHeader) {
            Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ParleeLogo(64.dp)
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) CircleIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", onBack)
                Spacer(Modifier.weight(1f))
                ParleeLogo(40.dp)
            }
            Spacer(Modifier.height(16.dp))
            Text(title, style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(48.dp))
        ParleeCard(elevation = 8.dp, contentPadding = PaddingValues(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), content = card)
        }
        Spacer(Modifier.weight(1f).height(48.dp))
        Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) { footer() }
    }
}

@Composable
internal fun FooterLink(prefix: String, action: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(
            buildAnnotatedString {
                if (prefix.isNotEmpty()) append("$prefix ")
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) { append(action) }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun ErrorText(error: String?) {
    if (error != null) {
        // liveRegion: o TalkBack lê o erro assim que ele aparece.
        Text(
            error,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

// endregion

@Composable
fun LoginScreen(
    auth: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onForgot: () -> Unit,
    onCreateAccount: () -> Unit,
    onGoogle: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    AuthScaffold(
        onBack = null,
        centeredHeader = true,
        title = "Entrar no Parlee",
        subtitle = "Acesse o placar e a escala da sua casa.",
        footer = { FooterLink("Ainda não tem conta?", "Criar conta", onCreateAccount) },
    ) {
        ParleeTextField("E-mail", email, { email = it }, "voce@exemplo.com", keyboardType = KeyboardType.Email)
        ParleeTextField(
            "Senha", password, { password = it }, "Sua senha",
            isPassword = true, imeAction = ImeAction.Done,
            labelTrailing = {
                // TextButton garante o alvo de toque de 48dp.
                TextButton(onClick = onForgot, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text(
                        "Esqueci minha senha",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )
        ErrorText(auth.error)
        PrimaryButton(
            "Entrar na Casa", { onSignIn(email, password) },
            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
            loading = auth.isBusy,
            enabled = email.isNotBlank() && password.isNotEmpty(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
            Text("ou", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 12.dp))
            HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        }
        SecondaryButton(
            "Continuar com Google",
            onGoogle,
            Modifier.fillMaxWidth(),
            leadingPainter = painterResource(R.drawable.ic_google),
        )
    }
}

@Composable
fun SignUpScreen(
    auth: AuthUiState,
    onSignUp: (name: String, email: String, password: String) -> Unit,
    onBack: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    AuthScaffold(
        onBack = onBack,
        centeredHeader = false,
        title = "Criar conta",
        subtitle = "Crie sua conta e, em seguida, monte ou entre na sua casa.",
        footer = { FooterLink("Já tem conta?", "Entrar", onBack) },
    ) {
        ParleeTextField("Seu nome", name, { name = it.take(24) }, "Ex.: Jenniffer")
        ParleeTextField("E-mail", email, { email = it }, "voce@exemplo.com", keyboardType = KeyboardType.Email)
        ParleeTextField(
            "Senha", password, { password = it },
            "Mínimo ${AuthRepository.MIN_PASSWORD} caracteres",
            isPassword = true, imeAction = ImeAction.Done,
        )
        ErrorText(auth.error)
        PrimaryButton(
            "Criar conta", { onSignUp(name, email, password) },
            trailingIcon = Icons.Rounded.Check,
            loading = auth.isBusy,
        )
    }
}

@Composable
fun ForgotPasswordScreen(
    auth: AuthUiState,
    onSend: (String) -> Unit,
    onBack: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    AuthScaffold(
        onBack = onBack,
        centeredHeader = false,
        title = "Recuperar senha",
        subtitle = "Informe seu e-mail para enviarmos um link de redefinição e você voltar ao acordo da casa.",
        footer = { FooterLink("", "Voltar para o login", onBack) },
    ) {
        ParleeTextField("E-mail cadastrado", email, { email = it }, "voce@exemplo.com", keyboardType = KeyboardType.Email, imeAction = ImeAction.Done)
        ErrorText(auth.error)
        PrimaryButton(
            "Enviar link de recuperação", { onSend(email) },
            leadingIcon = Icons.Outlined.MailOutline,
            loading = auth.isBusy,
            enabled = email.isNotBlank(),
        )
    }
}
