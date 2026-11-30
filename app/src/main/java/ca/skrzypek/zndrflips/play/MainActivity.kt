package ca.skrzypek.zndrflips.play

import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ca.skrzypek.zndrflips.play.ui.CoinViewModel
import ca.skrzypek.zndrflips.play.ui.FeedbackEvent
import ca.skrzypek.zndrflips.play.ui.ZndrflipsScreen
import ca.skrzypek.zndrflips.play.ui.feedback.HapticFeedbackManager
import ca.skrzypek.zndrflips.play.ui.feedback.IzzetSoundEngine
import ca.skrzypek.zndrflips.play.ui.theme.ZndrflipsTheme

class MainActivity : ComponentActivity() {
    private val viewModel: CoinViewModel by viewModels {
        val app = application as ZndrflipsApp
        CoinViewModel.Factory(
            repository = app.repository,
            engine = app.coinEngine,
        )
    }

    private lateinit var hapticManager: HapticFeedbackManager
    private lateinit var soundEngine: IzzetSoundEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        hapticManager = HapticFeedbackManager(applicationContext)
        soundEngine = IzzetSoundEngine()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val keepScreenOn = uiState.persisted.settings.keepScreenOn
            val soundMuted by rememberUpdatedState(uiState.persisted.settings.soundMuted)
            val hapticsEnabled by rememberUpdatedState(uiState.persisted.settings.hapticsEnabled)

            LaunchedEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.feedbackEvents.collect { event ->
                    when (event) {
                        FeedbackEvent.Toss -> {
                            if (hapticsEnabled) hapticManager.playToss()
                            soundEngine.playToss(muted = soundMuted)
                        }
                        is FeedbackEvent.Win -> {
                            if (hapticsEnabled) hapticManager.playWin(event.streak)
                            soundEngine.playWin(muted = soundMuted, streak = event.streak)
                        }
                        FeedbackEvent.Loss -> {
                            if (hapticsEnabled) hapticManager.playLoss()
                            soundEngine.playLoss(muted = soundMuted)
                        }
                        FeedbackEvent.PriorityWindow -> {
                            if (hapticsEnabled) hapticManager.playPriorityWindow()
                        }
                    }
                }
            }

            ZndrflipsTheme {
                if (!uiState.loaded) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Column(
                            Modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp, androidx.compose.ui.Alignment.CenterVertically),
                        ) {
                            uiState.readError?.let { reason ->
                                Text("Couldn’t read the saved game", style = MaterialTheme.typography.headlineMedium)
                                Text(reason, style = MaterialTheme.typography.bodyMedium)
                                Button(onClick = viewModel::recoverFromReadError) {
                                    Text("Reset Saved Data")
                                }
                            }
                        }
                    }
                } else ZndrflipsScreen(
                    uiState = uiState,
                    onSelectCalledSide = viewModel::selectCalledSide,
                    onSelectFlipMode = viewModel::selectFlipMode,
                    onSetChainAutoRun = viewModel::setChainAutoRun,
                    onStartTwoXCombatTrigger = viewModel::startTwoXCombatTrigger,
                    onRunCombatTrigger2 = viewModel::startCombatTrigger2,
                    onDismissCombatTrigger = viewModel::cancelCombatTrigger,
                    onSetBatchCount = viewModel::setBatchCount,
                    onToggleBatchExpanded = viewModel::toggleBatchExpanded,
                    onIncrementThumbs = viewModel::incrementThumbs,
                    onDecrementThumbs = viewModel::decrementThumbs,
                    onSetThumbResolutionMode = viewModel::setThumbResolutionMode,
                    onPrimaryFlip = viewModel::triggerPrimaryFlip,
                    onChooseManualIndex = viewModel::resolveManualChoiceByIndex,
                    onChooseManualSide = viewModel::resolveManualChoiceBySide,
                    onResetTurn = viewModel::resetTurn,
                    onToggleHudExpanded = viewModel::toggleHudExpanded,
                    onUpdateOkaunStats = viewModel::updateOkaunStats,
                    onToggleSoundMuted = viewModel::toggleSoundMuted,
                    onToggleHapticsEnabled = viewModel::toggleHapticsEnabled,
                    onToggleOverclock = viewModel::toggleOverclock,
                    onToggleKeepScreenOn = viewModel::toggleKeepScreenOn,
                    onToggleTabletopFlip180 = viewModel::toggleTabletopFlip180,
                    onToggleBlueprintGrid = viewModel::toggleBlueprintGrid,
                    onUndoLast = viewModel::undoLast,
                    onClearHistory = viewModel::clearHistory,
                    onResetAll = viewModel::resetAll,
                    onSetShowLabLog = viewModel::setShowLabLog,
                    onSetShowSettings = viewModel::setShowSettings,
                    onSetShowOkaunEditor = viewModel::setShowOkaunEditor,
                )
            }
        }
    }

    override fun onDestroy() {
        soundEngine.release()
        super.onDestroy()
    }
}
