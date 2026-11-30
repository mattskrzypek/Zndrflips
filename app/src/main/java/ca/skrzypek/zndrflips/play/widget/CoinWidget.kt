package ca.skrzypek.zndrflips.play.widget

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ca.skrzypek.zndrflips.play.MainActivity
import ca.skrzypek.zndrflips.play.R
import ca.skrzypek.zndrflips.play.ZndrflipsApp
import ca.skrzypek.zndrflips.play.data.ZndrflipsState
import ca.skrzypek.zndrflips.play.domain.ThumbResolutionMode
import kotlinx.coroutines.flow.catch
import kotlinx.serialization.SerializationException
import java.io.IOException
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors

private val WidgetSurfaceOuter = IzzetColors.CanvasDeep
private val WidgetSurfacePod = Color(0xFF152536)
private val WidgetSurfaceSelected = Color(0xFF342B25)
private val WidgetThumbActive = IzzetColors.AetherBlueContainer

class CoinWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = ZndrflipsApp.getRepository(context)
        val initial = runCatching { repository.currentState() }.getOrElse { ZndrflipsState() }
        val safeFlow = repository.stateFlow.catch { cause ->
            if (cause is IOException || cause is SerializationException) {
                emit(ZndrflipsState())
            } else {
                throw cause
            }
        }

        provideContent {
            val state by safeFlow.collectAsState(initial = initial)
            CoinWidgetContent(state = state)
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
private fun CoinWidgetContent(state: ZndrflipsState) {
    val widgetSize = LocalSize.current
    val compact = widgetSize.height < 210.dp || widgetSize.width < 210.dp
    val displaySide = state.lastResultSide ?: state.calledSide
    val coinDrawable = if (displaySide == CoinSide.HEADS) R.drawable.heads else R.drawable.tails
    val tall = widgetSize.height >= 290.dp && widgetSize.width >= 200.dp
    val coinDimen = if (tall) minOf(widgetSize.width * .61f, widgetSize.height * .38f, 190.dp)
        else if (compact) 60.dp else 84.dp

    val headline = when (state.lastResultSide) {
        null -> "Ready"
        CoinSide.HEADS -> "Heads!"
        CoinSide.TAILS -> "Tails!"
    }
    val headlineColor = when {
        state.lastResultSide == null -> IzzetColors.TextPrimary
        state.lastFlipWon == true -> IzzetColors.OutcomeWin
        else -> IzzetColors.OutcomeLoss
    }
    val streakLabel = when {
        state.currentStreak >= 3 -> "SURGE · ${state.currentStreak}W"
        state.currentStreak >= 1 -> "STREAK ${state.currentStreak}"
        state.lastStreakBroken -> "SHORT-CIRCUITED"
        state.lastFlipWon == false -> "LOST FLIP"
        else -> "CALL: ${state.calledSide.displayName.uppercase()}"
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(WidgetSurfaceOuter))
            .cornerRadius(24.dp)
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.Top,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
    ) {
        // Header pill bar: Brand + Plasma Krark's Thumb toggle
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(ColorProvider(WidgetSurfacePod))
                .cornerRadius(14.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            Text(
                text = "Zndrflips",
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    color = ColorProvider(IzzetColors.CopperGoldBright),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity<MainActivity>()),
            )

            Box(
                modifier = GlanceModifier
                    .background(
                        ColorProvider(
                            if (state.thumbs > 0) WidgetThumbActive else WidgetSurfaceOuter
                        )
                    )
                    .cornerRadius(10.dp)
                    .clickable(actionRunCallback<CycleThumbsWidgetAction>())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                val thumbText = if (state.thumbs == 0) {
                    "Thumb: Off"
                } else {
                    val coins = 1 shl state.thumbs
                    "Thumb ${state.thumbs} (${coins}×)"
                }
                Text(
                    text = thumbText,
                    style = TextStyle(
                        color = ColorProvider(
                            if (state.thumbs > 0) IzzetColors.AetherBlue else IzzetColors.TextSecondary
                        ),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        val coin: @Composable () -> Unit = {
            Box(modifier = GlanceModifier.size(coinDimen).clickable(actionRunCallback<FlipCoinWidgetAction>()),
                contentAlignment = Alignment.Center) {
                Image(ImageProvider(R.drawable.widget_dial), null, modifier = GlanceModifier.fillMaxSize())
                Image(ImageProvider(coinDrawable), displaySide.displayName, modifier = GlanceModifier.size(coinDimen * .81f))
            }
        }
        val readout: @Composable () -> Unit = {
            Column(horizontalAlignment = if (tall) Alignment.Horizontal.CenterHorizontally else Alignment.Horizontal.Start) {
                Text(
                    text = headline,
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        color = ColorProvider(headlineColor),
                        fontSize = if (tall) 30.sp else if (compact) 19.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = streakLabel,
                    style = TextStyle(
                        color = ColorProvider(
                            if (state.currentStreak >= 3) IzzetColors.VoltaicOrange else IzzetColors.AetherBlue
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                if (state.flipSequence > 0L) {
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = "#${state.flipSequence} · Turn ${state.turnWins}W",
                        style = TextStyle(
                            color = ColorProvider(IzzetColors.TextMuted),
                            fontSize = 10.sp,
                        ),
                    )
                }

                val recentFive = state.recentChips.take(5).asReversed()
                if (recentFive.isNotEmpty()) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        recentFive.forEachIndexed { idx, chip ->
                            if (idx > 0) Spacer(modifier = GlanceModifier.width(4.dp))
                            Box(
                                modifier = GlanceModifier
                                    .background(
                                        ColorProvider(
                                            if (chip.won) Color(0xFF0E3A2F) else Color(0xFF421526)
                                        )
                                    )
                                    .cornerRadius(8.dp)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = chip.side.shortCode,
                                    style = TextStyle(
                                        color = ColorProvider(
                                            if (chip.won) IzzetColors.OutcomeWin else IzzetColors.OutcomeLoss
                                        ),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (tall) {
            Column(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                coin()
                Spacer(GlanceModifier.height(6.dp))
                readout()
            }
        } else {
            Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                coin()
                Spacer(GlanceModifier.width(6.dp))
                readout()
            }
        }
        Spacer(GlanceModifier.height(8.dp))

        // Bottom dock: Heads / Tails + Radiant Copper-Gold Flip
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            WidgetCallButton(
                label = "Heads",
                selected = state.calledSide == CoinSide.HEADS,
                onClick = actionRunCallback<SelectHeadsWidgetAction>(),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetCallButton(
                label = "Tails",
                selected = state.calledSide == CoinSide.TAILS,
                onClick = actionRunCallback<SelectTailsWidgetAction>(),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(ColorProvider(IzzetColors.CopperGold))
                    .cornerRadius(14.dp)
                    .clickable(actionRunCallback<FlipCoinWidgetAction>())
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (state.thumbs > 0 && state.thumbResolutionMode == ThumbResolutionMode.MANUAL_CHOICE) "Auto-flip" else "Flip",
                    style = TextStyle(
                        color = ColorProvider(IzzetColors.OnCopperGold),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }
    }
}

@SuppressLint("RestrictedApi")
@Composable
private fun WidgetCallButton(
    label: String,
    selected: Boolean,
    onClick: androidx.glance.action.Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    Box(
        modifier = modifier
            .background(
                ColorProvider(
                    if (selected) WidgetSurfaceSelected else WidgetSurfacePod
                )
            )
            .cornerRadius(12.dp)
            .clickable(onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (selected) "✓ $label" else label,
            style = TextStyle(
                color = ColorProvider(
                    if (selected) IzzetColors.CopperGoldBright else IzzetColors.TextSecondary
                ),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
        )
    }
}
