package com.parlee.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.Spacing

// Estrutura das abas (Hoje, Acordo e Casa): cabeçalho terracota que rola junto com o conteúdo.

/** O que se repete na primeira linha do cabeçalho de todas as abas. Montado uma vez, na raiz. */
@Immutable
data class TabBrand(
    val userName: String,
    val houseName: String,
    val weekNumber: Int,
    val isDarkTheme: Boolean,
    val onToggleTheme: () -> Unit,
    /** Toque na marca: volta para Hoje. */
    val onBrandClick: () -> Unit,
)

/**
 * Página de uma aba: [header] (um [TabHeader]) de ponta a ponta e, abaixo, o [content] com margem de 16dp.
 * Tudo rola junto; atrás da barra de status fica sempre o terracota.
 */
@Composable
fun TabPage(
    contentPadding: PaddingValues,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    itemSpacing: Dp = Spacing.md,
    content: LazyListScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(contentPadding.calculateTopPadding())
                .background(LocalParleeColors.current.brandGradient.first()),
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = PageMargin,
                end = PageMargin,
                bottom = contentPadding.calculateBottomPadding() + Spacing.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            item(key = "tab-header") { Box(Modifier.ignoreHorizontalPadding(PageMargin)) { header() } }
            content()
        }
    }
}

private val PageMargin = Spacing.lg

/** Ocupa também a margem lateral da lista. */
private fun Modifier.ignoreHorizontalPadding(margin: Dp) = layout { measurable, constraints ->
    val extra = margin.roundToPx() * 2
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

/**
 * Cabeçalho das abas: marca com o nome de quem está logada, plaquinha da casa, tema, título, linha de apoio,
 * [action] à direita (um [TabHeaderAction]) e o cartão [card], apoiado no fim do bloco terracota.
 */
@Composable
fun TabHeader(
    brand: TabBrand,
    title: String,
    support: AnnotatedString,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
    card: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(3.dp, shape)
            .background(brandBrush(), shape)
            .padding(start = PageMargin, end = PageMargin, top = Spacing.xs, bottom = Spacing.xl),
    ) {
        BrandRow(brand)
        Spacer(Modifier.height(Spacing.sm))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            // O alvo de 48dp da ação é mais alto que a pílula: o recuo alinha a pílula com a linha de apoio.
            Column(Modifier.weight(1f).padding(bottom = if (action != null) Spacing.sm else 0.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    support,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (action != null) {
                Spacer(Modifier.width(Spacing.sm))
                action()
            }
        }
        if (card != null) {
            Spacer(Modifier.height(if (action != null) Spacing.sm else Spacing.lg))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = LocalParleeColors.current.brandPanel,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(Spacing.lg), content = card)
            }
        }
    }
}

/** Marca com o nome (volta para Hoje), plaquinha "{casa} · Sem {n}" e o botão de tema. */
@Composable
private fun BrandRow(brand: TabBrand) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .widthIn(max = 160.dp)
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(onClickLabel = "Ir para Hoje", role = Role.Button, onClick = brand.onBrandClick)
                .semantics(mergeDescendants = true) { contentDescription = brand.userName },
            contentAlignment = Alignment.CenterStart,
        ) { BrandMark(name = brand.userName) }
        Spacer(Modifier.width(Spacing.sm))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            HousePill(brand.houseName, brand.weekNumber)
        }
        HeaderThemeToggle(brand.isDarkTheme, brand.onToggleTheme)
    }
}

/** Como a `BrandPill`, mas só o nome da casa encurta: a semana fica sempre visível. */
@Composable
private fun HousePill(houseName: String, weekNumber: Int) {
    Surface(color = Color.Black.copy(alpha = 0.22f), contentColor = Color.White, shape = CircleShape) {
        Row(
            Modifier
                .padding(horizontal = 10.dp, vertical = Spacing.xs)
                .semantics(mergeDescendants = true) { contentDescription = "$houseName, semana $weekNumber" },
        ) {
            Text(
                houseName,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(" · Sem $weekNumber", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
    }
}

/** Lua no tema claro (ativa o escuro); sol no escuro. Ícone discreto com alvo de 48dp. */
@Composable
private fun HeaderThemeToggle(isDarkTheme: Boolean, onToggle: () -> Unit) {
    Box(
        Modifier
            .offset(x = 12.dp) // alinha o ícone visível, não o alvo, com a margem da tela
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = if (isDarkTheme) "Ativar modo claro" else "Ativar modo escuro",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Ação do cabeçalho das abas: pílula verde-água com alvo de 48dp (ex.: "Ver regras"). */
@Composable
fun TabHeaderAction(text: String, icon: ImageVector, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = scheme.secondaryContainer,
        contentColor = scheme.onSecondaryContainer,
        modifier = Modifier.semantics { role = Role.Button },
    ) {
        Row(
            Modifier.padding(horizontal = Spacing.md, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
        }
    }
}
