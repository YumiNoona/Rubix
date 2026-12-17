package com.cubeguide.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal object RubixTokens {
    val screenPadding = 20.dp
    val sectionGap = 24.dp
    val itemGap = 12.dp
    val controlShape = RoundedCornerShape(16.dp)
    val cardShape = RoundedCornerShape(24.dp)
    val modalShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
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
    surfaceVariant = Color(0xFF37362F),
    surfaceContainerLowest = Color(0xFF10100F),
    surfaceContainerLow = Color(0xFF1C1C19),
    surfaceContainer = Color(0xFF21211E),
    surfaceContainerHigh = Color(0xFF2B2B26),
    surfaceContainerHighest = Color(0xFF36352F),
    surfaceTint = RubixGold,
    outline = Color(0xFF969184),
    outlineVariant = Color(0xFF454239),
    onSurface = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFFD1D1CC),
)

internal fun rubixLightScheme() = lightColorScheme(
    primary = Color(0xFF985000),
    onPrimary = Color.White,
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
    surfaceVariant = Color(0xFFE8E2D6),
    surfaceContainerLowest = Color(0xFFFFFCF7),
    surfaceContainerLow = Color(0xFFF5F1E8),
    surfaceContainer = Color(0xFFF3F3EE),
    surfaceContainerHigh = Color(0xFFEBEBE6),
    surfaceContainerHighest = Color(0xFFE3DCCE),
    surfaceTint = Color(0xFF985000),
    outline = Color(0xFF81796B),
    outlineVariant = Color(0xFFD0C7B7),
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
