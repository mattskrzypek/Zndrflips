package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.domain.OkaunCalculator
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles

@Composable
fun OkaunBaseEditorDialog(
    initialPower: Int,
    initialToughness: Int,
    initialTurnPowerBuff: Int,
    initialTurnToughnessBuff: Int,
    initialBuffBeforeDoubling: Boolean,
    turnWins: Int,
    onDismiss: () -> Unit,
    onConfirm: (
        basePower: Int,
        baseToughness: Int,
        turnPowerBuff: Int,
        turnToughnessBuff: Int,
        buffBeforeDoubling: Boolean,
    ) -> Unit,
) {
    var basePower by remember(initialPower) { mutableIntStateOf(initialPower) }
    var baseToughness by remember(initialToughness) { mutableIntStateOf(initialToughness) }
    var turnPowerBuff by remember(initialTurnPowerBuff) { mutableIntStateOf(initialTurnPowerBuff) }
    var turnToughnessBuff by remember(initialTurnToughnessBuff) { mutableIntStateOf(initialTurnToughnessBuff) }
    var buffBeforeDoubling by remember(initialBuffBeforeDoubling) { mutableStateOf(initialBuffBeforeDoubling) }

    val livePt = OkaunCalculator.formatPair(
        basePower = basePower,
        baseToughness = baseToughness,
        wins = turnWins,
        turnPowerBuff = turnPowerBuff,
        turnToughnessBuff = turnToughnessBuff,
        buffBeforeDoubling = buffBeforeDoubling,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = IzzetColors.CanvasMid,
        contentColor = IzzetColors.TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Okaun P/T & Buffs", style = MaterialTheme.typography.displaySmall)
                    Text(
                        text = if (turnWins == 0) {
                            "0 wins this turn"
                        } else {
                            "$turnWins win${if (turnWins == 1) "" else "s"} this turn (×2^$turnWins)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = IzzetColors.TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("LIVE P/T", style = MaterialTheme.typography.labelSmall, color = IzzetColors.VoltaicOrange)
                    Text(livePt, style = IzzetNumericStyles.HeroStat, color = IzzetColors.TextPrimary)
                }
            }

            HorizontalDivider(color = IzzetColors.BorderGlass)

            // Temporary Spell Buffs (auto-reset on Reset turn)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Turn Spell Buffs", style = MaterialTheme.typography.titleMedium, color = IzzetColors.AetherBlue)
                    Text(
                        text = "Resets automatically when you tap Reset turn.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IzzetColors.TextSecondary,
                    )
                }
                if (turnPowerBuff != 0 || turnToughnessBuff != 0) {
                    TextButton(
                        onClick = {
                            turnPowerBuff = 0
                            turnToughnessBuff = 0
                        },
                        modifier = Modifier.testTag("clear_turn_buffs"),
                    ) {
                        Text("Clear", color = IzzetColors.OutcomeLoss)
                    }
                }
            }

            Text("Power only", style = MaterialTheme.typography.labelMedium, color = IzzetColors.TextSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1, 2, 3, 5).forEach { delta ->
                    OutlinedButton(
                        onClick = { turnPowerBuff = (turnPowerBuff + delta).coerceAtMost(999) },
                        modifier = Modifier.testTag("buff_p_$delta"),
                    ) {
                        Text("+$delta/+0", style = IzzetNumericStyles.BadgeNumber, color = IzzetColors.CopperGoldBright)
                    }
                }
            }

            Text("Power & Toughness", style = MaterialTheme.typography.labelMedium, color = IzzetColors.TextSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1, 2, 3, 5).forEach { delta ->
                    OutlinedButton(
                        onClick = {
                            turnPowerBuff = (turnPowerBuff + delta).coerceAtMost(999)
                            turnToughnessBuff = (turnToughnessBuff + delta).coerceAtMost(999)
                        },
                        modifier = Modifier.testTag("buff_pt_$delta"),
                    ) {
                        Text("+$delta/+$delta", style = IzzetNumericStyles.BadgeNumber, color = IzzetColors.AetherBlue)
                    }
                }
            }

            BaseStatStepperRow(
                label = "Turn Power Buff",
                displayValue = formatSigned(turnPowerBuff),
                onDecrement = { turnPowerBuff = (turnPowerBuff - 1).coerceAtLeast(-999) },
                onIncrement = { turnPowerBuff = (turnPowerBuff + 1).coerceAtMost(999) },
            )
            BaseStatStepperRow(
                label = "Turn Toughness Buff",
                displayValue = formatSigned(turnToughnessBuff),
                onDecrement = { turnToughnessBuff = (turnToughnessBuff - 1).coerceAtLeast(-999) },
                onIncrement = { turnToughnessBuff = (turnToughnessBuff + 1).coerceAtMost(999) },
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = !buffBeforeDoubling,
                    onClick = { buffBeforeDoubling = false },
                    label = { Text("Add after doubling") },
                    modifier = Modifier.testTag("buff_after_double"),
                )
                FilterChip(
                    selected = buffBeforeDoubling,
                    onClick = { buffBeforeDoubling = true },
                    label = { Text("Doubles with flips") },
                    modifier = Modifier.testTag("buff_before_double"),
                )
            }

            HorizontalDivider(color = IzzetColors.BorderGlass)

            // Permanent Base P/T (persists across turns)
            Text("Base P/T (Counters / Equipment)", style = MaterialTheme.typography.titleMedium, color = IzzetColors.CopperGoldBright)
            BaseStatStepperRow(
                label = "Base Power",
                displayValue = "$basePower",
                onDecrement = { basePower = (basePower - 1).coerceAtLeast(0) },
                onIncrement = { basePower = (basePower + 1).coerceAtMost(999) },
            )
            BaseStatStepperRow(
                label = "Base Toughness",
                displayValue = "$baseToughness",
                onDecrement = { baseToughness = (baseToughness - 1).coerceAtLeast(0) },
                onIncrement = { baseToughness = (baseToughness + 1).coerceAtMost(999) },
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = {
                        basePower = 3
                        baseToughness = 3
                        turnPowerBuff = 0
                        turnToughnessBuff = 0
                        buffBeforeDoubling = false
                    },
                    modifier = Modifier.weight(1f).testTag("reset_okaun"),
                ) {
                    Text("Reset 3/3", color = IzzetColors.AetherBlue)
                }
                Button(
                    onClick = {
                        onConfirm(
                            basePower,
                            baseToughness,
                            turnPowerBuff,
                            turnToughnessBuff,
                            buffBeforeDoubling,
                        )
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IzzetColors.CopperGold,
                        contentColor = IzzetColors.OnCopperGold,
                    ),
                    modifier = Modifier.weight(1.3f).testTag("apply_okaun"),
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun formatSigned(value: Int): String = when {
    value > 0 -> "+$value"
    else -> "$value"
}

@Composable
private fun BaseStatStepperRow(
    label: String,
    displayValue: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = IzzetColors.TextPrimary,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(IzzetColors.SurfaceElevated)
                    .border(1.dp, IzzetColors.BorderGlass, RoundedCornerShape(10.dp)),
            ) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(48.dp)) {
                    Text("−", style = IzzetNumericStyles.HeroStat, color = IzzetColors.TextPrimary)
                }
            }
            Text(
                text = displayValue,
                style = IzzetNumericStyles.HeroStat,
                color = IzzetColors.VoltaicOrange,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(IzzetColors.SurfaceElevated)
                    .border(1.dp, IzzetColors.BorderGlass, RoundedCornerShape(10.dp)),
            ) {
                IconButton(onClick = onIncrement, modifier = Modifier.size(48.dp)) {
                    Text("+", style = IzzetNumericStyles.HeroStat, color = IzzetColors.TextPrimary)
                }
            }
        }
    }
}
