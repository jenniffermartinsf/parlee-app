package com.parlee.app.ui.components

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.R
import com.parlee.app.data.model.Effort
import com.parlee.app.data.model.ResidentEntity
import com.parlee.app.ui.theme.LocalParleeColors
import com.parlee.app.ui.theme.MonoStyle

/** Identidades dos moradores: Terracota, Teal e Cobalto primeiro, como no design system. */
val AvatarPalette: List<String> = com.parlee.app.data.house.HouseRules.PALETTE

fun parseHex(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFFC2410C))

val ResidentEntity.color: Color get() = parseHex(avatarColorHex)

/** Cor do morador para texto: no modo escuro clareia para manter o contraste. */
val ResidentEntity.textColor: Color
    @Composable get() = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) lerp(color, Color.White, 0.45f) else color

@Composable
fun Avatar(resident: ResidentEntity?, size: Dp = 36.dp) {
    val color = resident?.color ?: MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = resident?.name?.firstOrNull()?.uppercase() ?: "?",
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontSize = (size.value * 0.4f).sp,
        )
    }
}

@Composable
fun ColorDot(color: Color, size: Dp = 8.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

/** Logo do app em "squircle" com cantos de 12dp. */
@Composable
fun ParleeLogo(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.parlee_logo),
        contentDescription = "Parlee",
        modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.27f)),
    )
}

/**
 * Cabeçalho compartilhado e compacto das abas principais: marca à esquerda (leva a Hoje),
 * plaquinha com a casa e a semana e o botão de tema à direita.
 */
@Composable
fun ParleeTopBar(
    userName: String,
    houseName: String,
    weekNumber: Int,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBrandClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .background(scheme.background)
            .statusBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = "Ir para Hoje", onClick = onBrandClick)
                .semantics(mergeDescendants = true) { contentDescription = "$userName, ir para Hoje" }
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ParleeLogo(32.dp)
            Spacer(Modifier.width(7.dp))
            Text(
                userName,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 21.sp, letterSpacing = (-0.6).sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 150.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            HousePlaque(houseName, weekNumber)
        }
        Spacer(Modifier.width(8.dp))
        ThemeToggle(isDarkTheme, onToggleTheme)
    }
}

/** Plaquinha discreta com o nome da casa e a semana atual. */
@Composable
private fun HousePlaque(houseName: String, weekNumber: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    Column(
        modifier
            .clip(RoundedCornerShape(9.dp))
            .background(scheme.surfaceContainerLow)
            .drawBehind {
                val inset = 8.dp.toPx()
                drawRoundRect(accent, topLeft = Offset(0f, inset), size = Size(2.dp.toPx(), size.height - inset * 2), cornerRadius = CornerRadius(2.dp.toPx()))
            }
            .semantics(mergeDescendants = true) {}
            .padding(start = 12.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
    ) {
        Text(houseName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("Semana $weekNumber", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Lua no tema claro (ativa o escuro); sol no tema escuro (volta ao claro). Alvo de 48dp. */
@Composable
fun ThemeToggle(isDarkTheme: Boolean, onToggle: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val label = if (isDarkTheme) "Ativar modo claro" else "Ativar modo escuro"
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        modifier = Modifier.size(48.dp).semantics { contentDescription = label; role = Role.Button },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/** Título da tela, abaixo do cabeçalho, com descrição curta opcional. */
@Composable
fun ScreenHeading(title: String, description: String? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.semantics { heading() })
        description?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Título grande da tela (display-lg-mobile) com elemento opcional à direita. */
@Composable
fun ScreenTitle(text: String, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun SectionHeader(text: String, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Card elevado branco (surface-container-lowest), cantos de 20dp e sombra difusa. */
@Composable
fun ParleeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevation: Dp = 2.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    color: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val inner: @Composable () -> Unit = { Column(Modifier.padding(contentPadding), content = content) }
    val m = modifier.fillMaxWidth().shadow(elevation, shape, ambientColor = Color(0x33261814), spotColor = Color(0x22261814))
    if (onClick != null) {
        Surface(onClick = onClick, modifier = m, shape = shape, color = color, content = inner)
    } else {
        Surface(modifier = m, shape = shape, color = color, content = inner)
    }
}

/** Pílula/badge genérica. */
@Composable
fun Tag(
    text: String,
    container: Color,
    content: Color,
    icon: ImageVector? = null,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    border: BorderStroke? = null,
    horizontalPadding: Dp = 10.dp,
) {
    Surface(color = container, contentColor = content, shape = CircleShape, border = border) {
        Row(
            Modifier.padding(horizontal = horizontalPadding, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(text, style = style, maxLines = 1, softWrap = false)
        }
    }
}

/** "Média" ou "25 pts · Média" (com [withPoints]). */
@Composable
fun EffortTag(points: Int, withPoints: Boolean = false) {
    val effort = Effort.fromPoints(points)
    Tag(
        text = if (withPoints) "$points pts · ${effort.label}" else effort.label,
        container = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = MaterialTheme.colorScheme.onSurfaceVariant,
        style = if (withPoints) MonoStyle.copy(fontSize = 12.sp) else MaterialTheme.typography.labelMedium,
    )
}

@Composable
fun OutdoorTag(text: String = "Externa") {
    val c = LocalParleeColors.current
    Tag(text, c.sunAmberContainer, c.onSunAmberContainer, icon = Icons.Outlined.WbSunny)
}

/** Pílula branca com contorno fino: "Meta: 150 pts/sem", "4 pendentes". */
@Composable
fun OutlinePill(text: String, style: TextStyle = MaterialTheme.typography.labelMedium) {
    Tag(
        text = text,
        container = MaterialTheme.colorScheme.surfaceContainerLowest,
        content = MaterialTheme.colorScheme.onSurfaceVariant,
        style = style,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainerHigh),
    )
}

/** Ícone dentro de um círculo suave (cabeçalhos de card e ações). */
@Composable
fun IconCircle(icon: ImageVector, size: Dp = 40.dp, tint: Color = MaterialTheme.colorScheme.primary, container: Color = MaterialTheme.colorScheme.surfaceContainerLow) {
    Box(Modifier.size(size).clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** CTA principal: pílula terracota de 52dp. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().height(54.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (trailingIcon != null && !loading) {
            Spacer(Modifier.width(8.dp))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    /** Ícone de marca com as próprias cores (ex.: logo do Google), sem tint. */
    leadingPainter: Painter? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        if (leadingPainter != null) {
            Icon(leadingPainter, contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Campo do protótipo: rótulo acima, fundo rosado e borda fina em pílula. */
@Composable
fun ParleeTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    /** Ação do botão do teclado; nulo = o padrão de [imeAction]. */
    onImeAction: (() -> Unit)? = null,
    readOnly: Boolean = false,
    leadingIcon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    labelTrailing: @Composable RowScope.() -> Unit = {},
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(bottom = 6.dp),
            )
            labelTrailing()
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            // O rótulo fica fora do campo: repete aqui para o TalkBack dizer qual campo está em foco.
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            readOnly = readOnly,
            placeholder = { Text(placeholder, style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            textStyle = textStyle,
            shape = CircleShape,
            visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
                imeAction = imeAction,
                capitalization = capitalization,
            ),
            keyboardActions = if (onImeAction != null) KeyboardActions { onImeAction() } else KeyboardActions.Default,
            leadingIcon = leadingIcon?.let { icon ->
                { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) }
            },
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (visible) "Ocultar senha" else "Mostrar senha",
                        )
                    }
                }
            } else null,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = containerColor,
                focusedContainerColor = containerColor,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.outline,
                focusedPlaceholderColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

/** Botão redondo branco com sombra (voltar, no topo das telas de conta). */
@Composable
fun CircleIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.size(40.dp).shadow(2.dp, CircleShape),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription, modifier = Modifier.size(20.dp)) }
    }
}
