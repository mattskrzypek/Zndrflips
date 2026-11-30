package ca.skrzypek.zndrflips.play.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val IzzetDarkColorScheme = darkColorScheme(
    primary = IzzetColors.CopperGold,
    onPrimary = IzzetColors.OnCopperGold,
    primaryContainer = IzzetColors.SurfaceElevated,
    onPrimaryContainer = IzzetColors.CopperGoldBright,
    secondary = IzzetColors.AetherBlue,
    onSecondary = IzzetColors.CanvasDeep,
    secondaryContainer = IzzetColors.AetherBlueContainer,
    onSecondaryContainer = IzzetColors.AetherBlue,
    tertiary = IzzetColors.VoltaicOrange,
    onTertiary = IzzetColors.TextPrimary,
    tertiaryContainer = IzzetColors.VoltaicContainer,
    onTertiaryContainer = IzzetColors.VoltaicOrange,
    background = IzzetColors.CanvasDeep,
    onBackground = IzzetColors.TextPrimary,
    surface = IzzetColors.SurfacePanel,
    onSurface = IzzetColors.TextPrimary,
    surfaceVariant = IzzetColors.SurfaceElevated,
    onSurfaceVariant = IzzetColors.TextSecondary,
    outline = IzzetColors.BorderMuted,
    outlineVariant = IzzetColors.BorderActive,
    error = IzzetColors.OutcomeLoss,
    onError = IzzetColors.TextPrimary,
    errorContainer = IzzetColors.OutcomeLossContainer,
    onErrorContainer = IzzetColors.OutcomeLoss,
)

@Composable
fun ZndrflipsTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = IzzetDarkColorScheme,
        typography = ZndrflipsTypography,
        content = content,
    )
}
