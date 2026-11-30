package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.domain.CombatTriggerState
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles

/**
 * Spatial glass status & Priority Window banner for Zndrsplt + Okaun's 2× Combat Triggers.
 */
@Composable
fun CombatTriggerBanner(
    state: CombatTriggerState,
    onRunTrigger2: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        CombatTriggerState.Idle -> Unit

        is CombatTriggerState.Trigger1Active -> {
            GlassPanel(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                containerColor = IzzetColors.AetherBlueContainer,
                borderBrush = Brush.horizontalGradient(listOf(IzzetColors.AetherBlue, IzzetColors.PlasmaViolet)),
                borderWidth = 1.4.dp,
                glowColor = IzzetColors.AetherBlue,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2× COMBAT · TRIGGER 1 LIVE",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IzzetColors.AetherBlue,
                        )
                        Text(
                            text = "Trigger 1 wins: ${state.trigger1Wins} · Flip until loss",
                            style = IzzetNumericStyles.CompactStat,
                            color = IzzetColors.TextPrimary,
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, IzzetColors.BorderGlass),
                    ) {
                        Text("Stop", color = IzzetColors.TextSecondary)
                    }
                }
            }
        }

        is CombatTriggerState.PriorityWindow -> {
            GlassPanel(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                containerColor = IzzetColors.SurfaceElevated,
                borderBrush = IzzetColors.IridescentBorder,
                borderWidth = 1.8.dp,
                glowColor = IzzetColors.CopperGold,
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Priority Window · Resolve Triggers",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = IzzetColors.CopperGoldBright,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Trigger 1: ${state.trigger1Wins} win${if (state.trigger1Wins == 1) "" else "s"}  ·  Turn total: ${state.turnWinsSoFar} win${if (state.turnWinsSoFar == 1) "" else "s"}",
                        style = IzzetNumericStyles.CompactStat,
                        color = IzzetColors.TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Resolve Zndrsplt draws, Okaun doublings, and stack responses before Trigger 2.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IzzetColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ShimmerActionButton(
                            onClick = onRunTrigger2,
                            enabled = true,
                            gradientBrush = IzzetColors.PrimaryCtaGradient,
                            glowColor = IzzetColors.CopperGold,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Run Trigger 2",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = IzzetColors.OnCopperGold,
                            )
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, IzzetColors.BorderGlass),
                        ) {
                            Text("End", color = IzzetColors.TextSecondary)
                        }
                    }
                }
            }
        }

        is CombatTriggerState.Trigger2Active -> {
            GlassPanel(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                containerColor = IzzetColors.VoltaicContainer,
                borderBrush = Brush.horizontalGradient(listOf(IzzetColors.VoltaicOrange, IzzetColors.CopperGold)),
                borderWidth = 1.4.dp,
                glowColor = IzzetColors.VoltaicOrange,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2× COMBAT · TRIGGER 2 LIVE",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IzzetColors.VoltaicOrange,
                        )
                        Text(
                            text = "T1: ${state.trigger1Wins}W  ·  T2: ${state.trigger2Wins}W  ·  Flip until loss",
                            style = IzzetNumericStyles.CompactStat,
                            color = IzzetColors.TextPrimary,
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, IzzetColors.BorderGlass),
                    ) {
                        Text("Stop", color = IzzetColors.TextSecondary)
                    }
                }
            }
        }

        is CombatTriggerState.Completed -> {
            GlassPanel(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                containerColor = IzzetColors.OutcomeWinContainer,
                borderBrush = Brush.horizontalGradient(listOf(IzzetColors.OutcomeWin, IzzetColors.AetherBlue)),
                borderWidth = 1.4.dp,
                glowColor = IzzetColors.OutcomeWin,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2× COMBAT TRIGGERS RESOLVED",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = IzzetColors.OutcomeWin,
                        )
                        Text(
                            text = "T1: ${state.trigger1Wins}W  ·  T2: ${state.trigger2Wins}W  ·  Total: ${state.totalWins}W",
                            style = IzzetNumericStyles.CompactStat,
                            color = IzzetColors.TextPrimary,
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, IzzetColors.OutcomeWin.copy(alpha = 0.5f)),
                    ) {
                        Text("Done", color = IzzetColors.OutcomeWin)
                    }
                }
            }
        }
    }
}
