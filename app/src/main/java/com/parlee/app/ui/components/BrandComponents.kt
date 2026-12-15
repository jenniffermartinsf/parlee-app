package com.parlee.app.ui.components

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.Spacing

// Cabeçalho terracota da marca e o painel que sobe sobre ele.

/** Degradê terracota da marca, de cima para baixo. No tema escuro ele fica mais fundo. */
@Composable
fun brandBrush(): Brush = Brush.verticalGradient(LocalParleeColors.current.brandGradient)

/**
 * Ícones das barras do sistema. No tema claro eles são escuros; [brandStatusBar] e [brandNavigationBar]
 * avisam que há terracota atrás da barra, e aí os ícones ficam claros.
 * Use uma vez só, na raiz: duas telas decidindo isso ao mesmo tempo brigam durante a transição.
 */
@Composable
fun SystemBarIcons(brandStatusBar: Boolean, brandNavigationBar: Boolean) {
    val view = LocalView.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    DisposableEffect(view, dark, brandStatusBar, brandNavigationBar) {
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark && !brandStatusBar
                isAppearanceLightNavigationBars = !dark && !brandNavigationBar
            }
        }
        onDispose {}
    }
}

/**
 * Tela inteira no padrão da marca: [header] sobre o terracota e, por cima dele, o painel arredondado com
 * [panel], que ocupa o resto da tela. Os dois rolam juntos e o teclado empurra o conteúdo.
 * [bottomBar] fica fixo no rodapé, fora da rolagem (ex.: o CTA).
 */
@Composable
fun BrandPage(
    header: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: (@Composable () -> Unit)? = null,
    panel: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .background(brandBrush())
            // Fora da rolagem: atrás da barra de status fica sempre o terracota.
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .imePadding(),
    ) {
        HeaderOverPanel(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            header = {
                Column(
                    Modifier.padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.md, bottom = Spacing.xxl),
                    content = header,
                )
            },
            panel = {
                BrandPanel {
                    Column(
                        (if (bottomBar == null) Modifier.navigationBarsPadding() else Modifier).padding(Spacing.xl),
                        content = panel,
                    )
                }
            },
        )
        if (bottomBar != null) {
            Surface(color = LocalParleeColors.current.brandPanel, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.navigationBarsPadding().padding(horizontal = Spacing.xl, vertical = Spacing.lg)) { bottomBar() }
            }
        }
    }
}

/**
 * Cabeçalho e painel empilhados. O painel vai pelo menos até o fim da tela e cresce com o conteúdo
 * (um `weight` o prenderia no espaço que sobra e espremeria os campos com o teclado aberto).
 */
@Composable
private fun HeaderOverPanel(modifier: Modifier, header: @Composable () -> Unit, panel: @Composable () -> Unit) {
    Layout(
        content = {
            Box { header() }
            Box(propagateMinConstraints = true) { panel() }
        },
        modifier = modifier,
    ) { (headerMeasurable, panelMeasurable), constraints ->
        val top = headerMeasurable.measure(constraints.copy(minHeight = 0))
        val bottom = panelMeasurable.measure(
            constraints.copy(minHeight = (constraints.minHeight - top.height).coerceAtLeast(0)),
        )
        layout(constraints.maxWidth, top.height + bottom.height) {
            top.placeRelative(0, 0)
            bottom.placeRelative(0, top.height)
        }
    }
}

/** Painel branco (superfície escura no tema escuro) com os cantos de cima arredondados. */
@Composable
fun BrandPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        color = LocalParleeColors.current.brandPanel,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth(),
        content = content,
    )
}

/**
 * Conteúdo do cabeçalho terracota (sem o fundo, que vem de [BrandPage] ou de [brandBrush]): marca, selo
 * opcional, título grande e subtítulo. Com [onBack], o voltar fica à esquerda e a marca à direita;
 * sem ele, a marca fica à esquerda e [trailing] à direita.
 */
@Composable
fun BrandHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    badge: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                BrandBackButton(onBack)
                Spacer(Modifier.weight(1f))
                BrandMark()
            } else {
                BrandMark()
                Spacer(Modifier.weight(1f))
                trailing()
            }
        }
        Spacer(Modifier.size(Spacing.lg))
        if (badge != null) {
            badge()
            Spacer(Modifier.size(Spacing.sm))
        }
        Text(
            title,
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Spacer(Modifier.size(Spacing.xs))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
        }
    }
}

/** Logo + [name] em branco, para cima do terracota. Nas abas, [name] é o primeiro nome de quem está logada. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, logoSize: Dp = 36.dp, name: String = "Parlee") {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        ParleeLogo(logoSize)
        Spacer(Modifier.width(Spacing.sm))
        // O logo já diz "Parlee" para o TalkBack.
        Text(
            name,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** Voltar em círculo translúcido de 40dp, com alvo de toque de 48dp. */
@Composable
fun BrandBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .offset(x = (-4).dp) // alinha o círculo visível, não o alvo, com a margem da tela
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).background(Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

/** Pílula escura e discreta sobre o terracota (ex.: "Acordo da casa"). */
@Composable
fun BrandPill(text: String) {
    Tag(text, container = Color.Black.copy(alpha = 0.22f), content = Color.White)
}

/** Selo verde-água sobre o terracota (ex.: "Conta criada · Passo 2 de 2"). */
@Composable
fun BrandSeal(text: String, icon: ImageVector? = null) {
    val scheme = MaterialTheme.colorScheme
    Tag(text, container = scheme.secondaryContainer, content = scheme.onSecondaryContainer, icon = icon)
}

/** Ícone em quadrado translúcido sobre o terracota, no lugar do selo. Decorativo. */
@Composable
fun BrandIconTile(icon: ImageVector) {
    Box(
        Modifier.size(48.dp).background(Color.White.copy(alpha = 0.2f), MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
    }
}

/** Avatar com o ícone de pessoa na cor da moradora, sem a inicial. Decorativo: o nome vem no texto ao lado. */
@Composable
fun PersonAvatar(color: Color, modifier: Modifier = Modifier, size: Dp = 32.dp, ringColor: Color? = null) {
    // O anel é um círculo atrás do avatar: com `border`, um fio da cor vaza por fora dele.
    val ring = if (ringColor != null) Modifier.background(ringColor, CircleShape).padding(2.dp) else Modifier
    Box(
        modifier.size(size).then(ring).background(color, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.56f))
    }
}

/** Avatares sobrepostos, com um anel de [ringColor] (a cor do fundo) separando cada um. */
@Composable
fun AvatarStack(colors: List<Color>, ringColor: Color, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        colors.forEach { PersonAvatar(it, size = 32.dp, ringColor = ringColor) }
    }
}

/** Divisória "ou" entre duas opções. */
@Composable
fun OrDivider(modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = line)
        Text("ou", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = Spacing.md))
        HorizontalDivider(Modifier.weight(1f), color = line)
    }
}
