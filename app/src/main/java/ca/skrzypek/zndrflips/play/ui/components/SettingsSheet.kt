package ca.skrzypek.zndrflips.play.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ca.skrzypek.zndrflips.play.widget.CoinWidgetReceiver
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ca.skrzypek.zndrflips.play.BuildConfig
import ca.skrzypek.zndrflips.play.data.UserSettings
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetNumericStyles

@Composable
fun SettingsSheet(settings: UserSettings, okaunBasePower: Int, okaunBaseToughness: Int,
                  onToggleKeepScreenOn: () -> Unit, onToggleTabletopFlip180: () -> Unit,
                  onToggleOverclock: () -> Unit, onToggleSoundMuted: () -> Unit,
                  onToggleHapticsEnabled: () -> Unit,
                  onToggleBlueprintGrid: () -> Unit, onOpenOkaunBaseEditor: () -> Unit,
                  onResetAll: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val widgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    var confirmingResetAll by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = IzzetColors.CanvasMid, contentColor = IzzetColors.TextPrimary) {
        Column(Modifier.fillMaxWidth().semantics { testTagsAsResourceId = true }.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
            .padding(bottom = 20.dp)) {
            Text("Settings", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(12.dp))
            SettingsToggle("Keep screen on", "Keep the display awake during play.", settings.keepScreenOn, onToggleKeepScreenOn)
            SettingsToggle("Tabletop flip", "Turn the coin and result 180° toward your opponents.",
                settings.tabletopFlip180, onToggleTabletopFlip180)
            SettingsToggle("Overclock", "Shorten the toss animation.", settings.overclockMode, onToggleOverclock)
            SettingsToggle("Sound effects", "Play a sound for the toss and result.", !settings.soundMuted, onToggleSoundMuted)
            SettingsToggle("Haptic feedback", "Vibrate on tosses, wins, losses, and priority windows.", settings.hapticsEnabled, onToggleHapticsEnabled)
            SettingsToggle("Blueprint grid", "Show the grid and orbital paths.", settings.showBlueprintGrid, onToggleBlueprintGrid)
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onDismiss(); onOpenOkaunBaseEditor() }
                .heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Okaun P/T & Buffs", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("$okaunBasePower / $okaunBaseToughness", color = IzzetColors.VoltaicOrange, style = IzzetNumericStyles.CompactStat)
                Icon(Icons.Rounded.ChevronRight, null)
            }
            if (widgetManager.isRequestPinAppWidgetSupported) {
                HorizontalDivider(color = IzzetColors.BorderGlass)
                TextButton(modifier = Modifier.testTag("pin_widget"), onClick = {
                    widgetManager.requestPinAppWidget(ComponentName(context, CoinWidgetReceiver::class.java), null, null)
                }) { Text("Add home-screen widget") }
            }
            HorizontalDivider(color = IzzetColors.BorderGlass)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmingResetAll = true },
                modifier = Modifier.fillMaxWidth().testTag("settings_reset_all"),
            ) {
                Text("Reset Everything (New Game)", color = IzzetColors.OutcomeLoss)
            }
            Spacer(Modifier.height(16.dp))
            HorizontalDivider(color = IzzetColors.BorderGlass)
            Spacer(Modifier.height(12.dp))
            Text("About & Legal", style = MaterialTheme.typography.titleSmall, color = IzzetColors.CopperGoldBright)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Zndrflips v${BuildConfig.VERSION_NAME} · Offline coin-flip companion (no data collected).",
                style = MaterialTheme.typography.bodyMedium,
                color = IzzetColors.TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Zndrflips is unofficial Fan Content permitted under the Wizards of the Coast Fan Content Policy. Not approved/endorsed by Wizards. Portions of the materials used are property of Wizards of the Coast. ©Wizards of the Coast LLC.",
                style = MaterialTheme.typography.labelSmall,
                color = IzzetColors.TextMuted,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Display typography uses Instrument Serif (SIL Open Font License 1.1).",
                style = MaterialTheme.typography.labelSmall,
                color = IzzetColors.TextMuted,
            )
        }
    }
    if (confirmingResetAll) {
        AlertDialog(
            onDismissRequest = { confirmingResetAll = false },
            title = { Text("Reset everything to default?") },
            text = {
                Text("This clears the complete flip history and resets Turn to 01, Flip # to 000, Krark’s Thumb to 0, and Okaun P/T back to 3/3. Display and audio preferences are kept.")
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
private fun SettingsToggle(title: String, detail: String, checked: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = { toggle() })
        .heightIn(min = 64.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = IzzetColors.TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = null, colors = SwitchDefaults.colors(
            checkedTrackColor = IzzetColors.AetherBlue, checkedThumbColor = IzzetColors.CanvasDeep))
    }
    HorizontalDivider(color = IzzetColors.BorderGlass)
}
