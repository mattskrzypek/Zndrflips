package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors

/**
 * Frosted Web3 spatial glass panel with top-lip specular bevel sheen
 * and optional iridescent gradient hairline border.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = IzzetColors.SurfacePanel,
    borderBrush: Brush = IzzetColors.GlassBorderSubtle,
    borderWidth: Dp = 1.dp,
    glowColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val glowModifier = if (glowColor != null) {
        Modifier.drawBehind {
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                    radius = maxOf(size.width, size.height) * 0.72f,
                ),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(glowModifier)
            .clip(shape)
            .background(containerColor)
            .background(IzzetColors.GlassSurfaceSheen)
            .border(width = borderWidth, brush = borderBrush, shape = shape),
        content = content,
    )
}

/**
 * Tactile Web3 iridescent gradient CTA with press-scale spring bounce,
 * soft under-glow, and a sweeping specular light glint.
 */
@Composable
fun ShimmerActionButton(
    onClick: () -> Unit,
    enabled: Boolean,
    gradientBrush: Brush,
    glowColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    contentPadding: PaddingValues = PaddingValues(vertical = 16.dp, horizontal = 20.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.65f),
        label = "ctaScale",
    )

    val shimmerTransition = rememberInfiniteTransition(label = "ctaShimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerX",
    )

    val activeBrush = if (enabled) {
        gradientBrush
    } else {
        Brush.horizontalGradient(listOf(IzzetColors.SurfaceElevated, IzzetColors.SurfacePanel))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.36f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.62f),
                            radius = size.width * 0.65f,
                        ),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    )
                }
            }
            .clip(shape)
            .background(activeBrush)
            .drawWithContent {
                drawContent()
                if (enabled) {
                    val startX = size.width * shimmerOffset
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            start = Offset(startX - size.width * 0.25f, 0f),
                            end = Offset(startX + size.width * 0.12f, size.height),
                        )
                    )
                }
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.42f else 0.1f),
                        Color.White.copy(alpha = 0.05f),
                    )
                ),
                shape = shape,
            )
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .defaultMinSize(minHeight = 54.dp)
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
