package ca.skrzypek.zndrflips.play.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ca.skrzypek.zndrflips.play.R
import ca.skrzypek.zndrflips.play.domain.*
import ca.skrzypek.zndrflips.play.ui.components.*
import ca.skrzypek.zndrflips.play.ui.theme.IzzetColors
import ca.skrzypek.zndrflips.play.ui.theme.IzzetDisplayFont

@Composable
fun ZndrflipsScreen(
    uiState: CoinUiState,
    onSelectCalledSide: (CoinSide) -> Unit,
    onSelectFlipMode: (FlipMode) -> Unit,
    onSetChainAutoRun: (Boolean) -> Unit,
    onStartTwoXCombatTrigger: () -> Unit,
    onRunCombatTrigger2: () -> Unit,
    onDismissCombatTrigger: () -> Unit,
    onSetBatchCount: (Int) -> Unit,
    onToggleBatchExpanded: () -> Unit,
    onIncrementThumbs: () -> Unit,
    onDecrementThumbs: () -> Unit,
    onSetThumbResolutionMode: (ThumbResolutionMode) -> Unit,
    onPrimaryFlip: () -> Unit,
    onChooseManualIndex: (Int) -> Unit,
    onChooseManualSide: (CoinSide) -> Unit,
    onResetTurn: () -> Unit,
    onToggleHudExpanded: () -> Unit,
    onUpdateOkaunStats: (Int, Int, Int, Int, Boolean) -> Unit,
    onToggleSoundMuted: () -> Unit,
    onToggleHapticsEnabled: () -> Unit,
    onToggleOverclock: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleTabletopFlip180: () -> Unit,
    onToggleBlueprintGrid: () -> Unit,
    onUndoLast: () -> Unit,
    onClearHistory: () -> Unit,
    onResetAll: () -> Unit,
    onSetShowLabLog: (Boolean) -> Unit,
    onSetShowSettings: (Boolean) -> Unit,
    onSetShowOkaunEditor: (Boolean) -> Unit,
) {

    val persisted = uiState.persisted
    val settings = persisted.settings
    var setupOpen by rememberSaveable { mutableStateOf(false) }
    var choiceOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.pendingManualChoice) {
        choiceOpen = uiState.pendingManualChoice != null
        if (choiceOpen) setupOpen = false
    }
    val primary = {
        if (uiState.pendingManualChoice != null) choiceOpen = true else onPrimaryFlip()
    }
    val hud: @Composable () -> Unit = {
        if (uiState.combatTriggerState != CombatTriggerState.Idle) {
            CombatTriggerBanner(uiState.combatTriggerState, onRunCombatTrigger2, onDismissCombatTrigger,
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
        val batch = uiState.lastBatchSummary
        if (persisted.flipMode == FlipMode.BATCH && batch != null) {
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { setupOpen = true }
                .heightIn(min = 48.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Last batch · ${batch.winsCount}W / ${batch.lossesCount}L", Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge, color = IzzetColors.AetherBlue)
                Icon(Icons.Rounded.ChevronRight, "View batch breakdown", tint = IzzetColors.AetherBlue)
            }
        }
        TurnReadout(uiState, onToggleHudExpanded, onResetTurn) { onSetShowOkaunEditor(true) }
    }
    val dock: @Composable () -> Unit = {
        FlipDock(uiState, onSelectCalledSide, primary) { setupOpen = true }
    }
    IzzetBackdrop(settings.showBlueprintGrid) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
            .semantics { testTagsAsResourceId = true }) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val header: @Composable () -> Unit = {
                    PlayHeader(settings.soundMuted, settings.overclockMode, onToggleSoundMuted, onToggleOverclock,
                        { onSetShowLabLog(true) }, { onSetShowSettings(true) })
                }
                val modes: @Composable () -> Unit = {
                    ModeBar(persisted.flipMode, { mode ->
                        if (persisted.flipMode != mode) onSelectFlipMode(mode)
                        setupOpen = mode != FlipMode.QUICK
                    }, enabled = uiState.pendingManualChoice == null)
                }
                if (maxWidth >= 780.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1.1f)) { header() }
                        Box(Modifier.weight(1f)) { modes() }
                    }
                } else {
                    Column { header(); modes() }
                }
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (maxWidth >= 600.dp && maxWidth > maxHeight) {
                    val paneHeight = maxHeight
                    val typeHeight = 105.dp * LocalDensity.current.fontScale
                    val coinSize = minOf(maxWidth * .29f, (paneHeight - typeHeight - 16.dp) / 1.28f, 330.dp).coerceAtLeast(64.dp)
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1.1f).fillMaxHeight().verticalScroll(rememberScrollState())
                            .heightIn(min = paneHeight).padding(vertical = 8.dp), verticalArrangement = Arrangement.Center) {
                            CoinStage(persisted, coinSize, primary)
                        }
                        Column(Modifier.weight(1f).fillMaxHeight()) {
                            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                                    .heightIn(min = maxHeight), verticalArrangement = Arrangement.Bottom) { hud() }
                            }
                            dock()
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                            val coinSize = minOf(maxWidth * .61f, maxHeight * .52f, 350.dp).coerceAtLeast(104.dp)
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                                .heightIn(min = maxHeight), verticalArrangement = Arrangement.SpaceBetween) {
                                Spacer(Modifier.height(4.dp))
                                CoinStage(persisted, coinSize, primary)
                                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) { hud() }
                            }
                        }
                        dock()
                    }
                }
            }
        }
    }
    if (setupOpen) {
        PlaySheet(onDismiss = { setupOpen = false }) {
            Text(when (persisted.flipMode) {
                FlipMode.QUICK -> "Flip setup"
                FlipMode.CHAIN -> "Chain Reaction"
                FlipMode.BATCH -> "Batch flips"
            }, style = MaterialTheme.typography.displaySmall, color = IzzetColors.TextPrimary)
            when (persisted.flipMode) {
                FlipMode.QUICK -> Unit
                FlipMode.CHAIN -> ChainControlsSection(persisted.chainAutoRun, uiState.activeChainWins,
                    uiState.combatTriggerState, persisted.thumbs > 0 && persisted.thumbResolutionMode == ThumbResolutionMode.MANUAL_CHOICE,
                    onSetChainAutoRun, { setupOpen = false; onStartTwoXCombatTrigger() })
                FlipMode.BATCH -> BatchControlsSection(persisted.batchCount, uiState.lastBatchSummary,
                    onSetBatchCount, onToggleBatchExpanded)
            }
            KrarksThumbReactor(persisted.thumbs, uiState.coinsPerFlip, persisted.thumbResolutionMode,
                onIncrementThumbs, onDecrementThumbs, onSetThumbResolutionMode)
            Button(onClick = { setupOpen = false }, modifier = Modifier.fillMaxWidth().testTag("setup_done")) {
                Text("Done")
            }
        }
    }
    if (choiceOpen) {
        uiState.pendingManualChoice?.let { pending ->
            PlaySheet(onDismiss = { choiceOpen = false }) {
                uiState.batchChoiceNumber?.let { Text("Flip $it of ${persisted.batchCount}", style = MaterialTheme.typography.titleMedium) }
                ManualChoiceBar(pending, onChooseManualIndex, onChooseManualSide)
            }
        }
    }
    if (uiState.showLabLog) {
        LabLogSheet(
            history = persisted.history,
            stats = uiState.sessionStats,
            onUndoLast = onUndoLast,
            onClearHistory = onClearHistory,
            onResetAll = onResetAll,
            onDismiss = { onSetShowLabLog(false) },
        )
    }

    if (uiState.showSettings) {
        SettingsSheet(
            settings = settings,
            okaunBasePower = persisted.okaunBasePower,
            okaunBaseToughness = persisted.okaunBaseToughness,
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            onToggleTabletopFlip180 = onToggleTabletopFlip180,
            onToggleOverclock = onToggleOverclock,
            onToggleSoundMuted = onToggleSoundMuted,
            onToggleHapticsEnabled = onToggleHapticsEnabled,
            onToggleBlueprintGrid = onToggleBlueprintGrid,
            onOpenOkaunBaseEditor = { onSetShowOkaunEditor(true) },
            onResetAll = onResetAll,
            onDismiss = { onSetShowSettings(false) },
        )
    }

    if (uiState.showOkaunEditor) {
        OkaunBaseEditorDialog(
            initialPower = persisted.okaunBasePower,
            initialToughness = persisted.okaunBaseToughness,
            initialTurnPowerBuff = persisted.okaunTurnPowerBuff,
            initialTurnToughnessBuff = persisted.okaunTurnToughnessBuff,
            initialBuffBeforeDoubling = persisted.okaunBuffBeforeDoubling,
            turnWins = persisted.turnWins,
            onDismiss = { onSetShowOkaunEditor(false) },
            onConfirm = onUpdateOkaunStats,
        )
    }
}


@Composable
private fun PlayHeader(muted: Boolean, fast: Boolean, onSound: () -> Unit, onSpeed: () -> Unit,
                       onLog: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.icon_mono), null, Modifier.size(37.dp), tint = IzzetColors.CopperGoldBright)
        Text("Zndrflips", Modifier.weight(1f), fontFamily = IzzetDisplayFont, fontStyle = FontStyle.Italic,
            fontSize = 31.sp, color = IzzetColors.TextPrimary)
        IconButton(onClick = onSound) {
            Icon(if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                if (muted) "Unmute sound" else "Mute sound", Modifier.size(20.dp), tint = IzzetColors.TextSecondary)
        }
        IconButton(onClick = onSpeed) {
            Icon(Icons.Rounded.Bolt, if (fast) "Disable Overclock" else "Enable Overclock", Modifier.size(21.dp),
                tint = if (fast) IzzetColors.CopperGold else IzzetColors.TextSecondary)
        }
        IconButton(onClick = onLog, modifier = Modifier.testTag("lab_log")) {
            Icon(Icons.Rounded.History, "Open Lab Log", Modifier.size(21.dp), tint = IzzetColors.TextPrimary)
        }
        IconButton(onClick = onSettings, modifier = Modifier.testTag("settings")) {
            Icon(Icons.Rounded.Settings, "Open settings", Modifier.size(20.dp), tint = IzzetColors.TextPrimary)
        }
    }
}

@Composable
private fun PlaySheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = IzzetColors.CanvasMid, contentColor = IzzetColors.TextPrimary) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).semantics { testTagsAsResourceId = true }
            .imePadding().padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}
