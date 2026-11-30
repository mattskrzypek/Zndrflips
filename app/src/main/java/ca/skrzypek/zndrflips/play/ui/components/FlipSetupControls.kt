package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.domain.*
import ca.skrzypek.zndrflips.play.ui.BatchDisplaySummary
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles

@Composable
internal fun ChainControlsSection(chainAutoRun: Boolean, activeChainWins: Int, combatTriggerState: CombatTriggerState,
                                 manualThumbActive: Boolean, onSetChainAutoRun: (Boolean) -> Unit,
                                 onStartTwoXCombatTrigger: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!chainAutoRun, { onSetChainAutoRun(false) }, { Text("Step-by-step") }, Modifier.testTag("step_chain"))
            FilterChip(chainAutoRun, { onSetChainAutoRun(true) }, { Text("Auto-chain") }, Modifier.testTag("auto_chain"))
        }
        Text(when {
            activeChainWins > 0 -> "$activeChainWins wins so far. Continue until the first loss."
            chainAutoRun && manualThumbActive -> "Choose a coin to keep on each flip."
            chainAutoRun -> "Resolve up to ${CoinEngine.AUTO_CHAIN_SAFETY_CAP} flips per tap, stopping at the first loss."
            else -> "Tap for each flip until you lose."
        }, color = IzzetColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onStartTwoXCombatTrigger,
            enabled = combatTriggerState is CombatTriggerState.Idle || combatTriggerState is CombatTriggerState.Completed,
            modifier = Modifier.testTag("start_combat")) {
            Icon(Icons.Rounded.Link, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("2× Combat Trigger")
        }
    }
}

@Composable
internal fun BatchControlsSection(batchCount: Int, lastBatchSummary: BatchDisplaySummary?,
                                 onSetBatchCount: (Int) -> Unit, onToggleBatchExpanded: () -> Unit) {
    val presets = listOf(5, 10, 25)
    var custom by rememberSaveable { mutableStateOf(batchCount !in presets) }
    var draft by rememberSaveable { mutableStateOf(batchCount.toString()) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            presets.forEach { count ->
                FilterChip(!custom && batchCount == count, { custom = false; onSetBatchCount(count) },
                    { Text(if (count == 5) "5 · Yusri" else count.toString()) }, Modifier.testTag("batch_$count"))
            }
            FilterChip(custom, { draft = batchCount.toString(); custom = true }, { Text("Custom") }, Modifier.testTag("batch_custom"))
        }
        if (custom) {
            val valid = draft.toIntOrNull() in CoinEngine.MIN_BATCH_COUNT..CoinEngine.MAX_BATCH_COUNT
            OutlinedTextField(draft, { input ->
                draft = input
                input.toIntOrNull()?.takeIf { it in CoinEngine.MIN_BATCH_COUNT..CoinEngine.MAX_BATCH_COUNT }?.let(onSetBatchCount)
            }, Modifier.fillMaxWidth().testTag("batch_count"), label = { Text("Number of flips") },
                supportingText = { Text(if (valid) "1–200 flips" else "Enter 1–200. The current batch is $batchCount.") },
                isError = !valid, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        lastBatchSummary?.let { summary ->
            HorizontalDivider(color = IzzetColors.BorderGlass)
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggleBatchExpanded)
                .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Last batch · ${summary.winsCount}W / ${summary.lossesCount}L", Modifier.weight(1f))
                Icon(if (summary.expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, "Toggle roll breakdown")
            }
            if (summary.expanded) FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                summary.rolls.forEachIndexed { i, roll ->
                    Text("${i + 1}·${roll.keptSide.shortCode}", style = IzzetNumericStyles.BadgeNumber,
                        color = if (roll.won) IzzetColors.OutcomeWin else IzzetColors.OutcomeLoss)
                }
            }
        }
    }
}

@Composable
internal fun KrarksThumbReactor(thumbs: Int, coinsPerFlip: Int, resolutionMode: ThumbResolutionMode,
                               onIncrement: () -> Unit, onDecrement: () -> Unit,
                               onSetResolutionMode: (ThumbResolutionMode) -> Unit) {
    Column {
        HorizontalDivider(color = IzzetColors.BorderGlass)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Krark’s Thumb", style = MaterialTheme.typography.titleMedium)
                Text(if (coinsPerFlip == 1) "One coin per flip" else "$coinsPerFlip coins per flip",
                    style = MaterialTheme.typography.bodyMedium, color = IzzetColors.AetherBlue)
            }
            IconButton(onClick = onDecrement, enabled = thumbs > 0, modifier = Modifier.testTag("thumb_minus")) {
                Icon(Icons.Rounded.Remove, "Decrease Thumb count")
            }
            Text(thumbs.toString(), style = IzzetNumericStyles.HeroStat)
            IconButton(onClick = onIncrement, enabled = thumbs < CoinEngine.MAX_THUMBS, modifier = Modifier.testTag("thumb_plus")) {
                Icon(Icons.Rounded.Add, "Increase Thumb count")
            }
        }
        if (thumbs > 0) FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThumbResolutionMode.entries.forEach { mode ->
                FilterChip(resolutionMode == mode, { onSetResolutionMode(mode) },
                    { Text(if (mode == ThumbResolutionMode.AUTO_WIN) "Auto-Win" else "Manual Choice") },
                    Modifier.testTag("thumb_${mode.name}"))
            }
        }
    }
}
