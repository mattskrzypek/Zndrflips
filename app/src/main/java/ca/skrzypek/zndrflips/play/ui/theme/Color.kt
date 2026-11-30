package ca.skrzypek.zndrflips.play.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Web3 Spatial Izzet palette — deep obsidian-indigo void, frosted glass panels,
 * iridescent Aether Blue / Plasma Violet / Voltaic Coral / Mizzium Gold gradients.
 */
object IzzetColors {
    // Deep Web3 obsidian-indigo spatial canvas
    val CanvasDeep = Color(0xFF090F1C)
    val CanvasMid = Color(0xFF101D31)
    val CanvasHorizon = Color(0xFF101935)

    // Frosted dark glass surfaces
    val SurfacePanel = Color(0xCC0E182D)
    val SurfaceGlass = Color(0xA6111D36)
    val SurfaceElevated = Color(0xE0162544)
    val SurfacePressed = Color(0xFF1D3158)
    val GlassHighlightTop = Color(0x26FFFFFF)
    val GlassHighlightSoft = Color(0x0DFFFFFF)

    // Hairline borders
    val BorderMuted = Color(0x475A7BA3)
    val BorderGlass = Color(0x3393C5FD)
    val BorderActive = Color(0xFFF4B860)

    // Aether Blue (Wisdom / Zndrsplt / Krark's Thumb)
    val AetherBlue = Color(0xFF38BDF8)
    val AetherBlueDeep = Color(0xFF2B7FFF)
    val AetherBlueContainer = Color(0xB80E2744)

    // Plasma Violet (Web3 harmonic bridge between Izzet Blue & Red)
    val PlasmaViolet = Color(0xFF8B5CF6)
    val PlasmaGlow = Color(0xFFA78BFA)
    val PlasmaContainer = Color(0xB31E1842)

    // Voltaic Crimson-Orange (Chaos / Okaun / Streak Heat)
    val VoltaicOrange = Color(0xFFFF5A36)
    val VoltaicAmber = Color(0xFFF97316)
    val VoltaicContainer = Color(0xB83A181F)

    // Mizzium Copper-Gold (Primary CTA & Rim Highlights)
    val CopperGold = Color(0xFFF4B860)
    val CopperGoldBright = Color(0xFFFFD8A3)
    val OnCopperGold = Color(0xFF1B1006)

    // Typography
    val TextPrimary = Color(0xFFFFF2DC)
    val TextSecondary = Color(0xFFB4C8DA)
    val TextMuted = Color(0xFF96A7BE)

    // Semantic Outcomes
    val OutcomeWin = Color(0xFF34F5B5)
    val OutcomeWinContainer = Color(0xB80B332A)
    val OutcomeLoss = Color(0xFFFF5470)
    val OutcomeLossContainer = Color(0xB83D1322)

    // Signature Web3 iridescent brushes
    val IridescentBorder = Brush.linearGradient(
        colors = listOf(
            AetherBlue.copy(alpha = 0.85f),
            PlasmaViolet.copy(alpha = 0.85f),
            CopperGold.copy(alpha = 0.9f),
            VoltaicOrange.copy(alpha = 0.85f),
        )
    )

    val GlassBorderSubtle = Brush.verticalGradient(
        colors = listOf(
            Color(0x3D9AD8FF),
            Color(0x1A8B5CF6),
            Color(0x14FFFFFF),
        )
    )

    val GlassSurfaceSheen = Brush.verticalGradient(
        colors = listOf(
            Color(0x22FFFFFF),
            Color(0x06FFFFFF),
            Color(0x00000000),
        )
    )

    val PrimaryCtaGradient = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFFF5B759),
            Color(0xFFFF984F),
            Color(0xFFFFD494),
        )
    )

    val ChainCtaGradient = Brush.horizontalGradient(
        colors = listOf(
            AetherBlue,
            PlasmaViolet,
            VoltaicOrange,
        )
    )
}
