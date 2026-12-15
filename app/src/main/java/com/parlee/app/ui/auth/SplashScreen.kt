package com.parlee.app.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.ui.components.AvatarStack
import com.parlee.app.ui.components.BrandMark
import com.parlee.app.ui.components.ColorDot
import com.parlee.app.ui.components.ParleeCard
import com.parlee.app.ui.components.PrimaryButton
import com.parlee.app.ui.components.brandBrush
import com.parlee.app.ui.components.color
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle
import com.parlee.app.ui.theme.Motion
import com.parlee.app.ui.theme.Spacing

// Moradoras de exemplo da splash (fixas, só ilustram a ideia).
private val Jenniffer = ResidentEntity("j", "Jenniffer", "#C2410C")
private val Lucas = ResidentEntity("l", "Lucas", "#006A63")
private val Rafael = ResidentEntity("r", "Rafael", "#0051AF")

private data class SampleChore(val title: String, val resident: ResidentEntity, val points: Int)

private val LeftChore = SampleChore("Lavar louça", Jenniffer, 10)
private val RightChore = SampleChore("Banheiro", Rafael, 40)

@Composable
fun SplashScreen(onStart: () -> Unit) {
    // Splash é sempre terracota (identidade da marca); no escuro o degradê fica mais fundo.
    val surface = LocalParleeColors.current.brandPanel
    var balanced by rememberSaveable { mutableStateOf(false) }
    val toggle = { balanced = !balanced }

    Column(
        Modifier
            .fillMaxSize()
            .background(brandBrush())
            .statusBarsPadding(),
    ) {
        BrandMark(Modifier.padding(horizontal = Spacing.xl, vertical = Spacing.lg))

        Spacer(Modifier.weight(1f))

        Column(Modifier.padding(horizontal = Spacing.xl)) {
            Text(
                "Menos briga pela louça.",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(Spacing.xs))
            Text(
                "Mais acordo na casa.",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.92f),
            )
        }

        Spacer(Modifier.height(Spacing.xxl))

        ChoreBalance(balanced = balanced, cardColor = surface, onToggle = toggle)

        Spacer(Modifier.height(Spacing.lg))

        BalanceSeal(balanced = balanced, onToggle = toggle, modifier = Modifier.align(Alignment.CenterHorizontally))

        Spacer(Modifier.weight(1f))

        WelcomePanel(color = surface, onStart = onStart)
    }
}

/** Dois cartões de tarefa sobre o travessão, que pende para o lado com mais pontos até ser equilibrado. */
@Composable
private fun ChoreBalance(balanced: Boolean, cardColor: Color, onToggle: () -> Unit) {
    val target = if (balanced) 0f else BalanceScale.tiltDegrees(LeftChore.points, RightChore.points)
    val tilt by animateFloatAsState(target, Motion.surfaceEnter(), label = "inclinação da balança")
    val beamColor by animateColorAsState(
        if (balanced) MaterialTheme.colorScheme.secondaryContainer else Color.White.copy(alpha = 0.85f),
        Motion.surfaceEnter(),
        label = "cor do travessão",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg)
            // O conjunto gira em torno do próprio centro, como o braço de uma balança, e fica com a mesma folga dos dois lados.
            .graphicsLayer {
                rotationZ = tilt
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            ChoreCard(LeftChore, cardColor, onToggle, Modifier.weight(1f))
            ChoreCard(RightChore, cardColor, onToggle, Modifier.weight(1f))
        }
        Spacer(Modifier.height(Spacing.sm))
        Box(
            Modifier
                .fillMaxWidth(0.82f)
                .height(4.dp)
                .background(beamColor, CircleShape),
        )
    }
}

@Composable
private fun ChoreCard(chore: SampleChore, color: Color, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.background.luminance() < 0.5f
    val dot = if (dark) lerp(chore.resident.color, Color.White, 0.35f) else chore.resident.color
    ParleeCard(
        modifier = modifier,
        onClick = onToggle,
        elevation = 6.dp,
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.md),
        color = color,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorDot(dot, 8.dp)
            Spacer(Modifier.weight(1f))
            Text("${chore.points} pts", style = MonoStyle, color = scheme.primary)
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(chore.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(chore.resident.name, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Selo verde-água "Toque para equilibrar". O Surface clicável já garante o alvo de 48dp. */
@Composable
private fun BalanceSeal(balanced: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val label = if (balanced) "Acordo equilibrado" else "Toque para equilibrar"
    val action = if (balanced) "Desfazer o equilíbrio" else "Equilibrar a balança de tarefas"
    val state = if (balanced) {
        "Balança nivelada"
    } else {
        "Balança pendendo para ${RightChore.title}: ${LeftChore.points} contra ${RightChore.points} pontos"
    }
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        modifier = modifier.semantics {
            stateDescription = state
            onClick(label = action) { onToggle(); true }
        },
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (balanced) Icons.Rounded.Check else Icons.Outlined.Balance,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Painel do rodapé: moradoras de exemplo, promessa curta e o CTA para o login. */
@Composable
private fun WelcomePanel(color: Color, onStart: () -> Unit) {
    Surface(
        color = color,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.lg),
    ) {
        Column(Modifier.padding(Spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarStack(listOf(Jenniffer, Lucas, Rafael).map { it.color }, ringColor = color)
                Spacer(Modifier.weight(1f))
                Text(
                    "Divisão justa em 10s",
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.lg))
            PrimaryButton("Entrar no acordo", onStart, trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward)
        }
    }
}
