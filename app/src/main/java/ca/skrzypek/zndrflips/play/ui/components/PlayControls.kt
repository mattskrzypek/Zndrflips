package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.skrzypek.zndrflips.play.R
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.domain.CombatTriggerState
import ca.skrzypek.zndrflips.play.domain.FlipMode
import ca.skrzypek.zndrflips.play.ui.CoinUiState
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles

@Composable
fun ModeBar(mode: FlipMode, onSelect: (FlipMode) -> Unit, enabled: Boolean) {
    Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 20.dp)) {
        FlipMode.entries.forEach { item ->
            val selected = item == mode
            val (label, icon) = when (item) {
                FlipMode.QUICK -> "Quick" to Icons.Rounded.Bolt
                FlipMode.CHAIN -> "Chain" to Icons.Rounded.Link
                FlipMode.BATCH -> "Batch" to Icons.Rounded.GridView
            }
            val color = if (selected) IzzetColors.CopperGoldBright else IzzetColors.TextSecondary
            Column(Modifier.weight(1f).testTag("mode_${item.name}")
                .selectable(selected, enabled = enabled, role = Role.Tab, onClick = { onSelect(item) })) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    Icon(icon, null, Modifier.size(18.dp), tint = color)
                    Text(label, style = MaterialTheme.typography.labelLarge, color = color)
                }
                HorizontalDivider(thickness = if (selected) 2.dp else 1.dp,
                    color = if (selected) IzzetColors.CopperGold else IzzetColors.BorderGlass)
            }
        }
    }
}

@Composable
fun TurnReadout(ui: CoinUiState, onExpand: () -> Unit, onReset: () -> Unit, onEdit: () -> Unit) {
    val state = ui.persisted
    val expanded = state.settings.hudExpanded
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        HorizontalDivider(color = IzzetColors.BorderGlass)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onExpand),
                verticalAlignment = Alignment.CenterVertically) {
                Text("Turn ${state.turnNumber.toString().padStart(2, '0')}", style = IzzetNumericStyles.BadgeNumber,
                    color = IzzetColors.TextPrimary)
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    if (expanded) "Collapse turn stats" else "Expand turn stats",
                    Modifier.size(18.dp), tint = IzzetColors.TextMuted)
            }
            TextButton(onClick = onReset, modifier = Modifier.testTag("reset_turn")) {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp), tint = IzzetColors.TextSecondary)
                Spacer(Modifier.width(4.dp))
                Text("Reset turn", color = IzzetColors.TextSecondary)
            }
        }
        if (expanded) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TurnMetric("Turn wins", state.turnWins.toString(), IzzetColors.CopperGold, Modifier.weight(.88f))
                TurnMetric("Draws", "+${ui.zndrspltDraws}", IzzetColors.AetherBlue,
                    Modifier.weight(.8f).semantics { contentDescription = "Zndrsplt draws, ${ui.zndrspltDraws}" })
                val okaunLabel = if (state.okaunTurnPowerBuff != 0 || state.okaunTurnToughnessBuff != 0) {
                    val p = if (state.okaunTurnPowerBuff >= 0) "+${state.okaunTurnPowerBuff}" else "${state.okaunTurnPowerBuff}"
                    val t = if (state.okaunTurnToughnessBuff >= 0) "+${state.okaunTurnToughnessBuff}" else "${state.okaunTurnToughnessBuff}"
                    "Okaun P/T ($p/$t)"
                } else {
                    "Okaun P/T"
                }
                TurnMetric(okaunLabel, ui.okaunPtFormatted, IzzetColors.VoltaicOrange,
                    Modifier.weight(1.32f).testTag("edit_okaun").clickable(role = Role.Button, onClick = onEdit)
                        .semantics { onClick(label = "Edit Okaun power, toughness, and spell buffs", action = null) })
            }
        }
    }
}

@Composable
private fun TurnMetric(label: String, value: String, accent: Color, modifier: Modifier) {
    Column(modifier.heightIn(min = 48.dp), verticalArrangement = Arrangement.Center) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = accent)
        Text(value, style = IzzetNumericStyles.HeroStat.copy(fontSize = if (value.length > 11) 15.sp else 21.sp),
            color = IzzetColors.TextPrimary)
    }
}

@Composable
fun FlipDock(ui: CoinUiState, select: (CoinSide) -> Unit, onFlip: () -> Unit, onSetup: () -> Unit) {
    val state = ui.persisted
    val title = when {
        ui.pendingManualChoice != null -> "Choose a coin"
        ui.combatTriggerState is CombatTriggerState.PriorityWindow -> "Run trigger 2"
        ui.combatTriggerState is CombatTriggerState.Trigger1Active ||
            ui.combatTriggerState is CombatTriggerState.Trigger2Active -> "Next flip"
        state.flipMode == FlipMode.BATCH -> "Flip ${state.batchCount} coins"
        state.flipMode == FlipMode.CHAIN && ui.activeChainWins > 0 -> "Continue chain"
        state.flipMode == FlipMode.CHAIN -> "Start chain"
        else -> "Flip Coin"
    }
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.fillMaxWidth().background(Color(0xFF101E2D))) {
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(
            listOf(IzzetColors.AetherBlue.copy(.5f), IzzetColors.BorderGlass, IzzetColors.CopperGold.copy(.55f)))))
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.selectableGroup(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Call", style = MaterialTheme.typography.labelLarge, color = IzzetColors.TextSecondary,
                    modifier = Modifier.padding(end = 4.dp))
                CoinSide.entries.forEach { side ->
                    val selected = side == state.calledSide
                    val sideShape = RoundedCornerShape(10.dp)
                    Row(Modifier.weight(1f).clip(sideShape)
                        .background(if (selected) Color(0xFF342B25) else IzzetColors.CanvasDeep)
                        .border(1.dp, if (selected) IzzetColors.CopperGold else IzzetColors.BorderGlass, sideShape)
                        .testTag("call_${side.name}")
                        .selectable(selected, enabled = ui.pendingManualChoice == null, role = Role.RadioButton) { select(side) }
                        .semantics { contentDescription = if (side == CoinSide.HEADS) "Call Heads, Zndrsplt and Okaun" else "Call Tails, Izzet crest" }
                        .heightIn(min = 48.dp).padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(if (side == CoinSide.HEADS) R.drawable.heads else R.drawable.tails), null,
                            Modifier.size(22.dp))
                        Text(side.displayName, style = MaterialTheme.typography.labelLarge, color = IzzetColors.TextPrimary)
                        if (selected) Icon(Icons.Rounded.Check, null, Modifier.size(14.dp), tint = IzzetColors.CopperGold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(shape)
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFD6A0), Color(0xFFEAA758))))
                    .testTag("flip_coin").clickable(role = Role.Button, onClick = onFlip)
                    .heightIn(min = 56.dp).padding(horizontal = 15.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium, color = IzzetColors.OnCopperGold)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(21.dp), tint = IzzetColors.OnCopperGold)
                }
                Column(Modifier.clip(shape).background(Color(0xFF1B2D41)).border(1.dp, IzzetColors.BorderGlass, shape)
                    .testTag("flip_setup").clickable(enabled = ui.pendingManualChoice == null, role = Role.Button, onClick = onSetup)
                    .heightIn(min = 56.dp).widthIn(min = 82.dp).padding(horizontal = 9.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.Tune, null, Modifier.size(19.dp), tint = IzzetColors.AetherBlue)
                    Text(if (state.thumbs == 0) "Setup" else "Thumb ×${state.thumbs}",
                        style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = IzzetColors.TextPrimary)
                }
            }
        }
    }
}
