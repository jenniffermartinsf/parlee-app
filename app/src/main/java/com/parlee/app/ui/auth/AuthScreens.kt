package com.parlee.app.ui.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.parlee.app.R
import com.parlee.app.data.AuthRepository
import com.parlee.app.ui.AuthUiState
import com.parlee.app.ui.components.AvatarPalette
import com.parlee.app.ui.components.AvatarStack
import com.parlee.app.ui.components.BrandHeader
import com.parlee.app.ui.components.BrandIconTile
import com.parlee.app.ui.components.BrandPage
import com.parlee.app.ui.components.BrandPill
import com.parlee.app.ui.components.BrandSeal
import com.parlee.app.ui.components.OrDivider
import com.parlee.app.ui.components.ParleeTextField
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.SecondaryButton
import com.parlee.app.ui.components.parseHex
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Spacing

// region Estrutura comum

/** Conteúdo do painel com espaço regular entre os blocos e o [footer] no pé da tela. */
@Composable
internal fun ColumnScope.AuthForm(footer: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg), content = content)
    Spacer(Modifier.weight(1f))
    Box(Modifier.fillMaxWidth().padding(top = Spacing.xxl), contentAlignment = Alignment.Center) { footer() }
}

/** Link do rodapé: texto neutro + ação em terracota. O TextButton já garante o alvo de 48dp. */
@Composable
internal fun FooterLink(prefix: String, action: String, onClick: () -> Unit, leadingIcon: ImageVector? = null) {
    val scheme = MaterialTheme.colorScheme
    TextButton(onClick = onClick) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            buildAnnotatedString {
                if (prefix.isNotEmpty()) append("$prefix ")
                withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Bold)) { append(action) }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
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

@Composable
private fun EmailField(label: String, value: String, onValueChange: (String) -> Unit, imeAction: ImeAction = ImeAction.Next) {
    ParleeTextField(
        label, value, onValueChange, "voce@exemplo.com",
        keyboardType = KeyboardType.Email,
        imeAction = imeAction,
        leadingIcon = Icons.Outlined.MailOutline,
        containerColor = LocalParleeColors.current.brandPanelInset,
    )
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
    val colors = LocalParleeColors.current
    BrandPage(
        header = {
            BrandHeader(
                title = "Sua casa em acordo.",
                subtitle = "Entre para acompanhar o placar da semana, o clima e as trocas combinadas.",
                trailing = { BrandPill("Acordo da casa") },
            )
            Spacer(Modifier.height(Spacing.lg))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AvatarStack(AvatarPalette.take(3).map(::parseHex), ringColor = colors.brandGradient[1])
                Spacer(Modifier.weight(1f))
                Text("Sincronizado na nuvem", style = MonoStyle, color = Color.White)
            }
        },
    ) {
        AuthForm(footer = { FooterLink("Ainda não tem conta?", "Criar conta", onCreateAccount) }) {
            // Sem espaço extra entre os dois: a linha "Senha" já tem 48dp por causa do link.
            Column {
                EmailField("E-mail", email, { email = it })
                ParleeTextField(
                    "Senha", password, { password = it }, "Sua senha",
                    isPassword = true, imeAction = ImeAction.Done,
                    leadingIcon = Icons.Outlined.Lock,
                    containerColor = colors.brandPanelInset,
                    labelTrailing = {
                        // Alvo de 48dp, com o texto na linha do rótulo.
                        Box(
                            Modifier
                                .clip(MaterialTheme.shapes.extraSmall)
                                .clickable(role = Role.Button, onClick = onForgot)
                                .height(48.dp)
                                .padding(start = Spacing.sm, bottom = 6.dp),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            Text(
                                "Esqueci minha senha",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
            }
            ErrorText(auth.error)
            PrimaryButton(
                "Entrar na Casa", { onSignIn(email, password) },
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                loading = auth.isBusy,
                enabled = email.isNotBlank() && password.isNotEmpty(),
            )
            OrDivider()
            SecondaryButton(
                "Continuar com Google",
                onGoogle,
                Modifier.fillMaxWidth(),
                leadingPainter = painterResource(R.drawable.ic_google),
            )
        }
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
    val inset = LocalParleeColors.current.brandPanelInset
    BrandPage(
        header = {
            BrandHeader(
                title = "Crie sua conta em 10s.",
                subtitle = "Depois você cria a casa, ou entra numa que já existe, e começa o placar justo.",
                onBack = onBack,
                badge = { BrandSeal("Sua conta · Passo 1 de 2", Icons.Outlined.Bolt) },
            )
        },
    ) {
        AuthForm(footer = { FooterLink("Já tem conta?", "Entrar", onBack) }) {
            ParleeTextField(
                "Seu nome", name, { name = it.take(24) }, "Ex.: Jenniffer",
                capitalization = KeyboardCapitalization.Words,
                leadingIcon = Icons.Outlined.PersonOutline,
                containerColor = inset,
            )
            EmailField("E-mail", email, { email = it })
            ParleeTextField(
                "Senha", password, { password = it },
                "Mínimo ${AuthRepository.MIN_PASSWORD} caracteres",
                isPassword = true, imeAction = ImeAction.Done,
                leadingIcon = Icons.Outlined.Lock,
                containerColor = inset,
            )
            ErrorText(auth.error)
            PrimaryButton(
                "Criar minha conta", { onSignUp(name, email, password) },
                trailingIcon = Icons.Rounded.Check,
                loading = auth.isBusy,
            )
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    auth: AuthUiState,
    onSend: (String) -> Unit,
    onBack: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    BrandPage(
        header = {
            BrandHeader(
                title = "Volte para o acordo.",
                subtitle = "Informe seu e-mail cadastrado para enviarmos um link seguro de redefinição.",
                onBack = onBack,
                badge = { BrandIconTile(Icons.Outlined.MarkEmailRead) },
            )
        },
    ) {
        AuthForm(
            footer = { FooterLink("", "Voltar para o login", onBack, leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack) },
        ) {
            EmailField("E-mail cadastrado", email, { email = it }, imeAction = ImeAction.Done)
            ErrorText(auth.error)
            PrimaryButton(
                "Enviar link de recuperação", { onSend(email) },
                leadingIcon = Icons.AutoMirrored.Outlined.Send,
                loading = auth.isBusy,
                enabled = email.isNotBlank(),
            )
        }
    }
}
