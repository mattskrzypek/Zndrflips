package ca.skrzypek.zndrflips.play.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.domain.*
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LabLogSheet(history: List<FlipRecord>, stats: SessionStats, onUndoLast: () -> Unit,
                onClearHistory: () -> Unit, onResetAll: () -> Unit, onDismiss: () -> Unit) {
    val groups = remember(history) { history.groupBy { it.groupId } }
    val time = remember { DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault()) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmingClear by rememberSaveable { mutableStateOf(false) }
    var confirmingResetAll by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = IzzetColors.CanvasMid, contentColor = IzzetColors.TextPrimary) {
        LazyColumn(Modifier.fillMaxWidth().semantics { testTagsAsResourceId = true },
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = 24.dp)) {
            item {
                Text("Lab Log", style = MaterialTheme.typography.displaySmall)
                FlowRow(Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LogStat("${stats.totalFlips}", "Flips")
                    LogStat(String.format(Locale.getDefault(), "%.0f%%", stats.winRatePercent), "Win rate")
                    LogStat("${stats.longestStreak}", "Best streak")
                }
                HorizontalDivider(color = IzzetColors.BorderGlass)
            }
            if (history.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your first flip will appear here.", color = IzzetColors.TextSecondary)
                        TextButton(onClick = { confirmingResetAll = true }, modifier = Modifier.testTag("lab_reset_all")) {
                            Text("Reset Everything (New Game)", color = IzzetColors.OutcomeLoss)
                        }
                    }
                }
            } else {
                item {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = onUndoLast, modifier = Modifier.testTag("undo_last")) { Text("Undo Last") }
                        TextButton(onClick = { confirmingClear = true }, modifier = Modifier.testTag("clear_log")) {
                            Text("Clear Log", color = IzzetColors.TextSecondary)
                        }
                        TextButton(onClick = { confirmingResetAll = true }, modifier = Modifier.testTag("lab_reset_all")) {
                            Text("Reset All", color = IzzetColors.OutcomeLoss)
                        }
                    }
                }
            }
            groups.forEach { (id, records) ->
                item(key = "heading-$id") {
                    val title = when {
                        id.startsWith("turn-") -> "Turn ${id.removePrefix("turn-")}"
                        id.startsWith("combat-") -> "2× Combat"
                        else -> "Chain Reaction"
                    }
                    Text(title, Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.titleMedium,
                        color = IzzetColors.CopperGoldBright)
                }
                records.forEach { record ->
                    val open = expanded == record.id
                    item(key = record.id) {
                        val label = when (record.mode) {
                            FlipMode.QUICK -> "Quick"
                            FlipMode.BATCH -> "Batch ×${record.rolls.size}"
                            FlipMode.CHAIN -> record.chainTriggerIndex?.let { "Trigger $it" } ?: "Chain"
                        }
                        val tally = if (record.rolls.size == 1) {
                            if (record.won) "Win" else "Loss"
                        } else "${record.winsCount}W / ${record.lossesCount}L"
                        Row(Modifier.fillMaxWidth().testTag("record_${record.id}")
                            .clickable(role = Role.Button) { expanded = if (open) null else record.id }
                            .heightIn(min = 62.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("$label · Called ${record.calledSide.displayName}", style = MaterialTheme.typography.titleSmall)
                                Text(time.format(Instant.ofEpochMilli(record.timestampEpochMs)), style = IzzetNumericStyles.MicroCounter,
                                    color = IzzetColors.TextSecondary)
                            }
                            Text(tally, color = when {
                                record.lossesCount == 0 -> IzzetColors.OutcomeWin
                                record.winsCount == 0 -> IzzetColors.OutcomeLoss
                                else -> IzzetColors.TextPrimary
                            }, style = IzzetNumericStyles.CompactStat)
                            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                if (open) "Hide roll details" else "Show roll details", tint = IzzetColors.TextMuted)
                        }
                        HorizontalDivider(color = IzzetColors.BorderGlass)
                    }
                    if (open) {
                        items(record.rolls.size, key = { index -> "${record.id}-roll-$index" }) { index ->
                            LogRoll(index + 1, record.rolls[index])
                        }
                    }
                }
            }
        }
    }
    if (confirmingClear) {
        AlertDialog(onDismissRequest = { confirmingClear = false }, title = { Text("Clear Lab Log?") },
            text = { Text("This clears recorded flips and session stats. Your turn wins are kept.") },
            confirmButton = { TextButton(onClick = { confirmingClear = false; onClearHistory() }) { Text("Clear Log") } },
            dismissButton = { TextButton(onClick = { confirmingClear = false }) { Text("Cancel") } })
    }
    if (confirmingResetAll) {
        AlertDialog(
            onDismissRequest = { confirmingResetAll = false },
            title = { Text("Reset everything to default?") },
            text = {
                Text("This clears the complete flip history and resets Turn to 01, Flip # to 000, Krark’s Thumb to 0, and Okaun P/T back to 3/3.")
            },
            confirmButton = {
                TextButton(onClick = { confirmingResetAll = false; onResetAll() }) {
                    Text("Reset All", color = IzzetColors.OutcomeLoss)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingResetAll = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun LogStat(value: String, label: String) {
    Column { Text(value, style = IzzetNumericStyles.HeroStat, color = IzzetColors.TextPrimary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = IzzetColors.TextSecondary) }
}

@Composable
private fun LogRoll(number: Int, roll: CoinRollDetail) {
    val detail = when {
        roll.thumbs == 0 -> roll.keptSide.displayName
        roll.rolledCoins.isNotEmpty() -> roll.rolledCoins.mapIndexed { index, side ->
            "${side.shortCode} ${if (index == roll.keptCoinIndex) "kept" else "ignored"}"
        }.joinToString(" · ")
        else -> "${roll.headsCount} Heads / ${roll.tailsCount} Tails · Kept ${roll.keptSide.displayName}"
    }
    Text("$number. $detail", Modifier.padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
        style = MaterialTheme.typography.bodyMedium, color = IzzetColors.TextSecondary)
}
