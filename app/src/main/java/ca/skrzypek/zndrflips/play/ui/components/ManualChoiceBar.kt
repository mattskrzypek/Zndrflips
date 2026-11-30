package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.R
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.domain.PendingManualChoice
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles

/**
 * Spatial glass Krark's Thumb Manual Choice overlay:
 * - Up to 8 coins: displays every rolled mini-coin side-by-side with neon win/loss halos.
 * - Above 8 coins: displays glowing Heads / Tails bucket cards.
 */
@Composable
fun ManualChoiceBar(
    pending: PendingManualChoice,
    onChooseIndex: (Int) -> Unit,
    onChooseSide: (CoinSide) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassPanel(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        containerColor = IzzetColors.AetherBlueContainer,
        borderBrush = Brush.horizontalGradient(listOf(IzzetColors.AetherBlue, IzzetColors.PlasmaViolet)),
        borderWidth = 1.5.dp,
        glowColor = IzzetColors.AetherBlue,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Choose a coin to keep",
                style = MaterialTheme.typography.headlineMedium,
                color = IzzetColors.AetherBlue,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${pending.totalCoins} coins · Called ${pending.calledSide.displayName}",
                style = MaterialTheme.typography.bodyMedium,
                color = IzzetColors.TextSecondary,
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (pending.rolledCoins.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    pending.rolledCoins.forEachIndexed { idx, side ->
                        val isWin = side == pending.calledSide
                        val border = if (isWin) IzzetColors.OutcomeWin else IzzetColors.OutcomeLoss
                        val bg = if (isWin) IzzetColors.OutcomeWinContainer else IzzetColors.OutcomeLossContainer
                        val cardShape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .testTag("keep_coin_$idx").clip(cardShape)
                                .background(bg)
                                .border(1.4.dp, border, cardShape)
                                .semantics {
                                    contentDescription =
                                        "Choose coin ${idx + 1}: ${side.displayName}, ${if (isWin) "win" else "loss"}"
                                }
                                .clickable(role = Role.Button) { onChooseIndex(idx) },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    painter = painterResource(
                                        id = if (side == CoinSide.HEADS) R.drawable.heads else R.drawable.tails
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(42.dp),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = side.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IzzetColors.TextPrimary,
                                )
                                Text(
                                    text = if (isWin) "WIN" else "LOSS",
                                    style = IzzetNumericStyles.MicroCounter.copy(fontWeight = FontWeight.Bold),
                                    color = border,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummarySideChoiceButton(
                        side = CoinSide.HEADS,
                        count = pending.headsCount,
                        calledSide = pending.calledSide,
                        onClick = { onChooseSide(CoinSide.HEADS) },
                        modifier = Modifier.weight(1f),
                    )
                    SummarySideChoiceButton(
                        side = CoinSide.TAILS,
                        count = pending.tailsCount,
                        calledSide = pending.calledSide,
                        onClick = { onChooseSide(CoinSide.TAILS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SummarySideChoiceButton(
    side: CoinSide,
    count: Int,
    calledSide: CoinSide,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = count > 0
    val isWin = side == calledSide
    val accent = when {
        !enabled -> IzzetColors.BorderMuted
        isWin -> IzzetColors.OutcomeWin
        else -> IzzetColors.OutcomeLoss
    }
    val bg = when {
        !enabled -> IzzetColors.SurfacePanel.copy(alpha = 0.5f)
        isWin -> IzzetColors.OutcomeWinContainer
        else -> IzzetColors.OutcomeLossContainer
    }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.4.dp, accent, shape)
            .testTag("keep_${side.name}").clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(
                    id = if (side == CoinSide.HEADS) R.drawable.heads else R.drawable.tails
                ),
                contentDescription = null,
                modifier = Modifier.size(34.dp),
            )
            Column {
                Text(
                    text = "${count}× ${side.displayName}",
                    style = IzzetNumericStyles.CompactStat,
                    color = if (enabled) IzzetColors.TextPrimary else IzzetColors.TextMuted,
                )
                Text(
                    text = if (!enabled) "None rolled" else if (isWin) "Keep Win" else "Keep Loss",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
        }
    }
}
