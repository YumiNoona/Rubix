package com.cubeguide.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp

internal object RubixTokens {
    val screenPadding = 14.dp
    val sectionGap = 24.dp
    val itemGap = 12.dp
    val controlShape = CircleShape
    val cardShape = RoundedCornerShape(24.dp)
    val modalShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
}

/** Fill the viewport, allowing short screens and large text to scroll. */
@Composable
internal fun AdaptiveScreen(minHeight: Dp, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .height(maxHeight.coerceAtLeast(minHeight)),
            content = content,
        )
    }
}

@Composable
internal fun RubixSegmented(
    first: String,
    second: String,
    selected: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    firstIcon: ImageVector? = null,
    secondIcon: ImageVector? = null,
    iconOnly: Boolean = false,
    enabled: Boolean = true,
) {
    val preferences = LocalAppPreferences.current
    val feedback = rememberTouchFeedback()
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier.height(44.dp).clip(CircleShape).background(colors.surfaceContainer)
            .padding(4.dp).selectableGroup(),
    ) {
        val width = maxWidth / 2
        val slide by animateDpAsState(
            if (selected) width else 0.dp,
            if (preferences.reduceMotion) tween(0) else spring(stiffness = 520f, dampingRatio = .82f),
            label = "Selection",
        )
        Box(Modifier.offset(x = slide).width(width).fillMaxHeight().background(colors.primary, CircleShape))
        Row(Modifier.fillMaxSize()) {
            listOf(first to firstIcon, second to secondIcon).forEachIndexed { index, (label, icon) ->
                val active = selected == (index == 1)
                val ink by animateColorAsState(
                    if (active) colors.onPrimary else colors.onSurfaceVariant,
                    tween(if (preferences.reduceMotion) 0 else 180), label = "Selection text",
                )
                Row(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .selectable(active, enabled, Role.RadioButton) { if (!active) { feedback(); onSelect(index == 1) } }
                        .semantics { if (iconOnly) contentDescription = label },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    icon?.let { Icon(it, null, Modifier.size(19.dp), tint = ink) }
                    if (!iconOnly) {
                        if (icon != null) Spacer(Modifier.width(6.dp))
                        Text(label, color = ink, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun RubixToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val reduced = LocalAppPreferences.current.reduceMotion
    val colors = MaterialTheme.colorScheme
    val offset by animateDpAsState(if (checked) 24.dp else 2.dp,
        if (reduced) tween(0) else spring(stiffness = 550f, dampingRatio = .8f), label = "Switch thumb")
    val track by animateColorAsState(if (checked) colors.primary else colors.surfaceContainerHighest,
        tween(if (reduced) 0 else 180), label = "Switch track")
    Box(Modifier.size(54.dp, 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(50.dp, 28.dp).background(track, CircleShape)) {
            Box(Modifier.offset(x = offset, y = 2.dp).size(24.dp)
                .background(if (checked) colors.onPrimary else colors.onSurfaceVariant, CircleShape))
        }
    }
}

@Composable
internal fun RubixChoice(label: String, selected: Boolean, onClick: () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true) {
    val duration = if (LocalAppPreferences.current.reduceMotion) 0 else 180
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHigh,
        tween(duration), label = "Choice fill")
    val ink by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant,
        tween(duration), label = "Choice text")
    Box(modifier.heightIn(min = 44.dp).clip(CircleShape).background(fill)
        .selectable(selected, enabled, Role.RadioButton, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(label, color = ink.copy(alpha = if (enabled) 1f else .5f),
            style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

internal val RubixGold = Color(0xFFFFB000)
internal val RubixSage = Color(0xFF46D698)

internal fun rubixDarkScheme() = darkColorScheme(
    primary = RubixGold,
    onPrimary = Color(0xFF281C0C),
    primaryContainer = Color(0xFF463522),
    onPrimaryContainer = Color(0xFFFFDDB0),
    secondary = Color(0xFFF3C26B),
    onSecondary = Color(0xFF292319),
    secondaryContainer = Color(0xFF3E372D),
    onSecondaryContainer = Color(0xFFF1E2CD),
    tertiary = RubixSage,
    onTertiary = Color(0xFF152A1D),
    tertiaryContainer = Color(0xFF2D4133),
    onTertiaryContainer = Color(0xFFD2EBD7),
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF652B26),
    onErrorContainer = Color(0xFFFFDAD4),
    background = Color(0xFF0D0E10),
    onBackground = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFFEAE4D8),
    inverseOnSurface = Color(0xFF24241F),
    inversePrimary = Color(0xFF985000),
    surface = Color(0xFF0D0E10),
    surfaceDim = Color(0xFF0D0E10),
    surfaceBright = Color(0xFF3B3A35),
    surfaceVariant = Color(0xFF343539),
    surfaceContainerLowest = Color(0xFF10100F),
    surfaceContainerLow = Color(0xFF191A1D),
    surfaceContainer = Color(0xFF202124),
    surfaceContainerHigh = Color(0xFF2B2C30),
    surfaceContainerHighest = Color(0xFF37383D),
    surfaceTint = RubixGold,
    outline = Color(0xFF969184),
    outlineVariant = Color(0xFF414247),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFD1D1CC),
)

internal fun rubixLightScheme() = lightColorScheme(
    primary = RubixGold,
    onPrimary = Color(0xFF241A08),
    primaryContainer = Color(0xFFF3DFC1),
    onPrimaryContainer = Color(0xFF32210D),
    secondary = Color(0xFF675B48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECE0CC),
    onSecondaryContainer = Color(0xFF2B2417),
    tertiary = Color(0xFF466A50),
    onTertiary = Color.White,
    error = Color(0xFFBA1A1A),
    tertiaryContainer = Color(0xFFD4E8D5),
    onTertiaryContainer = Color(0xFF152A1D),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF24241F),
    inverseSurface = Color(0xFF2B2B26),
    inverseOnSurface = Color(0xFFFFFFFF),
    inversePrimary = RubixGold,
    surface = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDED9CE),
    surfaceBright = Color(0xFFFFFCF5),
    surfaceVariant = Color(0xFFE2E4E7),
    surfaceContainerLowest = Color(0xFFFFFCF7),
    surfaceContainerLow = Color(0xFFF7F7F8),
    surfaceContainer = Color(0xFFF2F3F4),
    surfaceContainerHigh = Color(0xFFE8EAED),
    surfaceContainerHighest = Color(0xFFDDE0E4),
    surfaceTint = RubixGold,
    outline = Color(0xFF81796B),
    outlineVariant = Color(0xFFCFD2D7),
    onSurface = Color(0xFF24241F),
    onSurfaceVariant = Color(0xFF494943),
)

@Composable
internal fun rubixTypography() = Typography(
    displaySmall = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
internal fun PageIntro(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun RubixPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val feedback = rememberTouchFeedback()
    Button(
        onClick = { feedback(); onClick() },
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        enabled = enabled,
        shape = RubixTokens.controlShape,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun RubixActionCard(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    trailing: Boolean = true,
) {
    val feedback = rememberTouchFeedback()
    Card(
        onClick = { feedback(); onClick() },
        modifier = modifier.fillMaxWidth(),
        shape = RubixTokens.cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .72f)),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = accent.copy(alpha = .14f)) {
                Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(28.dp), tint = accent)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if(!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing) {
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Open", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
    )
}
