package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.skrzypek.zndrflips.play.R
import ca.skrzypek.zndrflips.play.data.ZndrflipsState
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetDisplayFont
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CoinStage(state: ZndrflipsState, coinSize: Dp, onCoinTap: () -> Unit) {
    val side = state.lastResultSide ?: state.calledSide
    val landingAngle = if (side == CoinSide.HEADS) 0f else 180f
    val angle = remember { Animatable(landingAngle) }
    val landingPulse = remember { Animatable(1f) }
    var tossStart by remember { mutableFloatStateOf(landingAngle) }
    var tossDistance by remember { mutableFloatStateOf(360f) }
    var lastSequence by remember { mutableLongStateOf(state.flipSequence) }
    LaunchedEffect(state.flipSequence, side) {
        if (lastSequence == state.flipSequence) {
            angle.snapTo(landingAngle)
            landingPulse.snapTo(1f)
        } else {
            lastSequence = state.flipSequence
            tossStart = angle.value % 360f
            tossDistance = (if (state.settings.overclockMode) 360f else 720f) +
                (landingAngle - tossStart + 360f) % 360f
            landingPulse.snapTo(1f)
            angle.snapTo(tossStart)
            angle.animateTo(tossStart + tossDistance,
                tween(if (state.settings.overclockMode) 160 else 550, easing = FastOutSlowInEasing))
            landingPulse.snapTo(0f)
            landingPulse.animateTo(1f, tween(if (state.settings.overclockMode) 120 else 260))
        }
    }
    val displayedAngle = angle.value
    val phase = if (angle.isRunning) ((displayedAngle - tossStart) / tossDistance).coerceIn(0f, 1f) else 1f
    val density = LocalDensity.current.density
    val resultColor = when (state.lastFlipWon) {
        true -> IzzetColors.OutcomeWin
        false -> IzzetColors.OutcomeLoss
        null -> IzzetColors.TextSecondary
    }
    val status = when {
        state.lastResultSide == null -> "Calling ${state.calledSide.displayName}"
        state.currentStreak >= 3 -> "Aether Surge · ${state.currentStreak} in a row"
        state.currentStreak == 2 -> "Won · 2 in a row"
        state.lastFlipWon == true -> "Won the flip"
        state.lastStreakBroken -> "Short-circuited · Streak broken"
        else -> "Lost the flip"
    }
    Column(Modifier.fillMaxWidth().graphicsLayer { rotationZ = if (state.settings.tabletopFlip180) 180f else 0f },
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Flip ${state.flipSequence.toString().padStart(3, '0')}", style = IzzetNumericStyles.BadgeNumber,
                color = IzzetColors.TextSecondary)
            Spacer(Modifier.weight(1f))
            state.recentChips.take(5).asReversed().forEach { chip ->
                Text(chip.side.shortCode, Modifier.padding(start = 9.dp).semantics {
                    contentDescription = "${chip.side.displayName}, ${if (chip.won) "win" else "loss"}"
                }, style = IzzetNumericStyles.BadgeNumber,
                    color = if (chip.won) IzzetColors.OutcomeWin else IzzetColors.OutcomeLoss)
            }
        }
        Box(Modifier.fillMaxWidth().height(coinSize * 1.28f), contentAlignment = Alignment.Center) {
            OrbitalField(coinSize, state.currentStreak, phase, landingPulse.value, state.lastFlipWon, state.settings.showBlueprintGrid)
            val lift = sin(PI * phase).toFloat()
            Box(Modifier.size(coinSize).clip(CircleShape).clickable(role = Role.Button, onClick = onCoinTap)
                .semantics { contentDescription = "Flip coin showing ${side.displayName}" },
                contentAlignment = Alignment.Center) {
                val reverse = (displayedAngle % 360f) in 90f..270f
                Image(painterResource(if (reverse) R.drawable.tails else R.drawable.heads), null,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        rotationY = displayedAngle + if (reverse) 180f else 0f
                        cameraDistance = density * 16f
                        scaleX = 1f - lift * 0.04f
                        scaleY = 1f - lift * 0.04f
                        translationY = -lift * 5.dp.toPx()
                    })
            }
        }
        Text(state.lastResultSide?.let { "${it.displayName}!" } ?: "Ready",
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            fontFamily = IzzetDisplayFont, fontStyle = FontStyle.Italic, fontSize = 50.sp,
            lineHeight = 54.sp, color = IzzetColors.TextPrimary, textAlign = TextAlign.Center)
        Text(status, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyMedium,
            color = resultColor, textAlign = TextAlign.Center)
        state.lastRollDetail?.takeIf { it.thumbs > 0 }?.let { roll ->
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (roll.rolledCoins.isEmpty()) {
                    Text("${roll.headsCount} Heads · ${roll.tailsCount} Tails · Kept ${roll.keptSide.displayName}",
                        style = IzzetNumericStyles.MicroCounter, color = IzzetColors.TextSecondary)
                } else {
                    roll.rolledCoins.forEachIndexed { index, face ->
                        val kept = index == roll.keptCoinIndex
                        Image(painterResource(if (face == CoinSide.HEADS) R.drawable.heads else R.drawable.tails),
                            "${face.displayName}, ${if (kept) "kept" else "ignored"}",
                            modifier = Modifier.size(23.dp).then(if (kept) Modifier.border(1.dp, IzzetColors.CopperGold, CircleShape)
                                else Modifier).padding(2.dp), alpha = if (kept) 1f else .55f)
                    }
                }
            }
        }
    }
}

/** Tilted orbital paths and a graduated brass dial keep the coin centered at any aspect ratio. */
@Composable
private fun OrbitalField(coinSize: Dp, streak: Int, phase: Float, pulse: Float, won: Boolean?, grid: Boolean) {
    val aether = IzzetColors.AetherBlue
    val ember = IzzetColors.VoltaicOrange
    val copper = IzzetColors.CopperGold
    val energy = when {
        streak >= 3 -> ember
        streak == 2 -> copper
        won == false && pulse < 1f -> IzzetColors.OutcomeLoss
        else -> aether
    }
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val drawCenter = Offset(size.width / 2f, size.height / 2f)
            val radius = coinSize.toPx() / 2f
            val rim = radius * 1.095f
            val leftGlow = Brush.radialGradient(
                listOf(aether.copy(.28f), aether.copy(.09f), Color.Transparent),
                center = drawCenter - Offset(radius * .55f, 0f),
                radius = radius * 1.25f,
            )
            val rightGlow = Brush.radialGradient(
                listOf(energy.copy(.19f), Color.Transparent),
                center = drawCenter + Offset(radius * .62f, 0f),
                radius = radius * 1.25f,
            )
            val orbitBrush = Brush.horizontalGradient(
                listOf(aether.copy(.65f), copper.copy(.15f), energy.copy(.66f))
            )
            val gridPaths = if (grid) {
                (-6..6).map { lane ->
                    val y = drawCenter.y + lane * radius * .065f
                    val path = Path().apply {
                        moveTo(-size.width * .05f, y + radius * .45f)
                        cubicTo(
                            size.width * .28f, y + radius * .8f,
                            size.width * .68f, y - radius * .78f,
                            size.width * 1.05f, y - radius * .37f,
                        )
                    }
                    path to (lane % 3 == 0)
                }
            } else {
                emptyList()
            }
            val orbitSize = Size(radius * 3.15f, radius * 1.64f)
            val orbitTopLeft = Offset(drawCenter.x - orbitSize.width / 2, drawCenter.y - orbitSize.height / 2)
            val outer = Size(rim * 2, rim * 2)
            val outerTopLeft = drawCenter - Offset(rim, rim)

            onDrawBehind {
                drawRect(leftGlow)
                drawRect(rightGlow)
                if (pulse < 1f) {
                    val color = if (won == true) energy else IzzetColors.OutcomeLoss
                    drawCircle(
                        color.copy(alpha = .54f * (1f - pulse)),
                        rim * (1f + .13f * pulse),
                        style = Stroke((1f + 1.3f * (1f - pulse)).dp.toPx()),
                    )
                }
                for ((path, majorLane) in gridPaths) {
                    drawPath(path, aether.copy(if (majorLane) .14f else .065f), style = Stroke(.7.dp.toPx()))
                }
                rotate(-17f) {
                    drawOval(orbitBrush, orbitTopLeft, orbitSize, style = Stroke(1.dp.toPx()))
                    listOf(-1f, 1f).forEach { axis ->
                        val p = center + Offset(axis * orbitSize.width / 2, 0f)
                        drawCircle(aether.copy(.16f), 5.dp.toPx(), p)
                        drawCircle(if (axis < 0) aether else copper, 2.dp.toPx(), p)
                    }
                }
                drawCircle(copper.copy(.36f), rim, style = Stroke(.8.dp.toPx()))
                repeat(96) { tick ->
                    val theta = 2 * PI * tick / 96
                    val vector = Offset(cos(theta).toFloat(), sin(theta).toFloat())
                    val major = tick % 8 == 0
                    drawLine(
                        if (major) copper.copy(.85f) else aether.copy(.32f),
                        center + vector * (rim + 2.dp.toPx()),
                        center + vector * (rim + (if (major) 8.dp else 4.dp).toPx()),
                        .85.dp.toPx(),
                    )
                }
                drawArc(
                    energy, -65f + phase * 360f, if (streak > 0) 76f else 31f, false,
                    outerTopLeft, outer, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
                )
                if (streak >= 2) {
                    drawArc(
                        aether, 115f - phase * 360f, 76f, false,
                        outerTopLeft, outer, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
    )
}
