package ca.skrzypek.zndrflips.play.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ca.skrzypek.zndrflips.play.data.ZndrflipsRepository
import ca.skrzypek.zndrflips.play.data.ZndrflipsState
import ca.skrzypek.zndrflips.play.data.ZndrflipsStateReducer
import ca.skrzypek.zndrflips.play.domain.CoinEngine
import ca.skrzypek.zndrflips.play.domain.CoinRollDetail
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.domain.CombatTriggerState
import ca.skrzypek.zndrflips.play.domain.FlipMode
import ca.skrzypek.zndrflips.play.domain.OkaunCalculator
import ca.skrzypek.zndrflips.play.domain.PendingManualChoice
import ca.skrzypek.zndrflips.play.domain.SessionStats
import ca.skrzypek.zndrflips.play.domain.ThumbResolutionMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

sealed interface FeedbackEvent {
    data object Toss : FeedbackEvent
    data class Win(val streak: Int) : FeedbackEvent
    data object Loss : FeedbackEvent
    data object PriorityWindow : FeedbackEvent
}

data class BatchDisplaySummary(
    val calledSide: CoinSide,
    val thumbs: Int,
    val winsCount: Int,
    val lossesCount: Int,
    val rolls: List<CoinRollDetail>,
    val expanded: Boolean = false,
) {
    val totalFlips: Int get() = winsCount + lossesCount
}

private data class ManualBatch(val total: Int, val resolved: List<CoinRollDetail>)

private data class TransientUiState(
    val manualBatch: ManualBatch? = null,
    val pendingManualChoice: PendingManualChoice? = null,
    val activeChainWins: Int = 0,
    val activeChainGroupId: String? = null,
    val combatTriggerState: CombatTriggerState = CombatTriggerState.Idle,
    val lastBatchSummary: BatchDisplaySummary? = null,
    val showLabLog: Boolean = false,
    val showSettings: Boolean = false,
    val showOkaunEditor: Boolean = false,
)

data class CoinUiState(
    val loaded: Boolean = false,
    val readError: String? = null,
    val batchChoiceNumber: Int? = null,
    val persisted: ZndrflipsState = ZndrflipsState(),
    val pendingManualChoice: PendingManualChoice? = null,
    val activeChainWins: Int = 0,
    val combatTriggerState: CombatTriggerState = CombatTriggerState.Idle,
    val lastBatchSummary: BatchDisplaySummary? = null,
    val showLabLog: Boolean = false,
    val showSettings: Boolean = false,
    val showOkaunEditor: Boolean = false,
) {
    val okaunPtFormatted: String
        get() = OkaunCalculator.formatPair(
            basePower = persisted.okaunBasePower,
            baseToughness = persisted.okaunBaseToughness,
            wins = persisted.turnWins,
            turnPowerBuff = persisted.okaunTurnPowerBuff,
            turnToughnessBuff = persisted.okaunTurnToughnessBuff,
            buffBeforeDoubling = persisted.okaunBuffBeforeDoubling,
        )

    val zndrspltDraws: Int
        get() = persisted.turnWins

    val sessionStats: SessionStats
        get() = CoinEngine.computeSessionStats(
            history = persisted.history,
            currentStreak = persisted.currentStreak,
            longestStreak = persisted.longestStreak,
        )

    val coinsPerFlip: Int
        get() = 1 shl persisted.thumbs.coerceIn(0, CoinEngine.MAX_THUMBS)
}

class CoinViewModel(
    private val repository: ZndrflipsRepository,
    private val engine: CoinEngine,
    private val worker: CoroutineDispatcher,
    private val clock: () -> Long,
) : ViewModel() {

    private val transientState = MutableStateFlow(TransientUiState())

    private val _feedbackEvents = MutableSharedFlow<FeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents: SharedFlow<FeedbackEvent> = _feedbackEvents.asSharedFlow()

    val uiState: StateFlow<CoinUiState> = combine(
        repository.stateResultFlow,
        transientState,
    ) { result, transient ->
        result.fold(
            onSuccess = { persisted ->
                CoinUiState(
                    loaded = true,
                    persisted = persisted,
                    batchChoiceNumber = transient.manualBatch?.let { it.resolved.size + 1 },
                    pendingManualChoice = transient.pendingManualChoice,
                    activeChainWins = transient.activeChainWins,
                    combatTriggerState = transient.combatTriggerState,
                    lastBatchSummary = transient.lastBatchSummary,
                    showLabLog = transient.showLabLog,
                    showSettings = transient.showSettings,
                    showOkaunEditor = transient.showOkaunEditor,
                )
            },
            onFailure = { cause ->
                if (cause !is IOException && cause !is SerializationException) throw cause
                CoinUiState(readError = cause.localizedMessage ?: cause.javaClass.simpleName)
            },
        )
    }.catch { cause ->
        if (cause !is IOException && cause !is SerializationException) throw cause
        emit(CoinUiState(readError = cause.localizedMessage ?: cause.javaClass.simpleName))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CoinUiState(),
    )

    fun selectCalledSide(side: CoinSide) {
        viewModelScope.launch {
            repository.updateState { it.copy(calledSide = side) }
        }
    }

    fun selectFlipMode(mode: FlipMode) {
        transientState.update {
            it.copy(
                activeChainWins = if (mode == FlipMode.CHAIN) it.activeChainWins else 0,
                activeChainGroupId = if (mode == FlipMode.CHAIN) it.activeChainGroupId else null,
                combatTriggerState = if (mode == FlipMode.CHAIN) it.combatTriggerState else CombatTriggerState.Idle,
                pendingManualChoice = null,
                manualBatch = null,
            )
        }
        viewModelScope.launch {
            repository.updateState { it.copy(flipMode = mode) }
        }
    }

    fun setChainAutoRun(autoRun: Boolean) {
        viewModelScope.launch {
            repository.updateState { it.copy(chainAutoRun = autoRun) }
        }
    }

    fun setBatchCount(count: Int) {
        val clamped = count.coerceIn(CoinEngine.MIN_BATCH_COUNT, CoinEngine.MAX_BATCH_COUNT)
        viewModelScope.launch {
            repository.updateState { it.copy(batchCount = clamped) }
        }
    }

    fun incrementThumbs() {
        viewModelScope.launch {
            repository.updateState { state ->
                state.copy(thumbs = (state.thumbs + 1).coerceAtMost(CoinEngine.MAX_THUMBS))
            }
        }
    }

    fun decrementThumbs() {
        viewModelScope.launch {
            repository.updateState { state ->
                state.copy(thumbs = (state.thumbs - 1).coerceAtLeast(0))
            }
        }
    }

    fun setThumbs(count: Int) {
        val clamped = count.coerceIn(0, CoinEngine.MAX_THUMBS)
        viewModelScope.launch {
            repository.updateState { it.copy(thumbs = clamped) }
        }
    }

    fun setThumbResolutionMode(mode: ThumbResolutionMode) {
        viewModelScope.launch {
            repository.updateState { it.copy(thumbResolutionMode = mode) }
        }
    }

    private var rollJob: Job? = null

    private fun launchRoll(resolve: suspend () -> Unit) {
        if (rollJob?.isActive != true) rollJob = viewModelScope.launch { resolve() }
    }

    fun triggerPrimaryFlip() {
        if (transientState.value.pendingManualChoice != null) return

        when (transientState.value.combatTriggerState) {
            is CombatTriggerState.PriorityWindow -> {
                startCombatTrigger2()
                return
            }
            is CombatTriggerState.Trigger1Active -> {
                executeCombatTriggerStep(triggerIndex = 1)
                return
            }
            is CombatTriggerState.Trigger2Active -> {
                executeCombatTriggerStep(triggerIndex = 2)
                return
            }
            is CombatTriggerState.Completed -> {
                transientState.update { it.copy(combatTriggerState = CombatTriggerState.Idle) }
            }
            CombatTriggerState.Idle -> Unit
        }

        launchRoll {
            val current = repository.currentState()
            when (current.flipMode) {
                FlipMode.QUICK -> executeQuickFlip(current)
                FlipMode.CHAIN -> {
                    if (current.chainAutoRun && (current.thumbs == 0 || current.thumbResolutionMode == ThumbResolutionMode.AUTO_WIN)) {
                        executeAutoChain(
                            current = current,
                            groupId = transientState.value.activeChainGroupId ?: "chain-${clock()}",
                            chainTriggerIndex = null,
                            isCombatTrigger = false,
                        )
                    } else {
                        executeStepChainFlip(current)
                    }
                }
                FlipMode.BATCH -> executeBatch(current)
            }
        }
    }

    /**
     * Starts a 2× Combat Trigger sequence for Zndrsplt + Okaun:
     * runs Trigger 1 until first loss, pauses cleanly on PriorityWindow so players
     * can resolve draws/doublings, then waits for [startCombatTrigger2].
     */
    fun startTwoXCombatTrigger() {
        if (transientState.value.pendingManualChoice != null) return

        launchRoll {
            val current = repository.updateState { it.copy(flipMode = FlipMode.CHAIN) }
            val sharedGroupId = "combat-${clock()}"
            transientState.update {
                it.copy(
                    activeChainGroupId = sharedGroupId,
                    activeChainWins = 0,
                    lastBatchSummary = null,
                )
            }

            transientState.update { it.copy(combatTriggerState = CombatTriggerState.Trigger1Active()) }
            runCombatStep(current, 1, sharedGroupId)
        }
    }

    fun startCombatTrigger2() {
        val priority = transientState.value.combatTriggerState as? CombatTriggerState.PriorityWindow ?: return
        if (transientState.value.pendingManualChoice != null) return

        launchRoll {
            val current = repository.currentState()
            val groupId = transientState.value.activeChainGroupId ?: "combat-${clock()}"

            transientState.update { it.copy(combatTriggerState = CombatTriggerState.Trigger2Active(priority.trigger1Wins)) }
            runCombatStep(current, 2, groupId)
        }
    }

    fun cancelCombatTrigger() {
        transientState.update {
            it.copy(
                combatTriggerState = CombatTriggerState.Idle,
                lastBatchSummary = null,
                activeChainWins = 0,
                activeChainGroupId = null,
                pendingManualChoice = null,
                manualBatch = null,
            )
        }
    }

    fun resolveManualChoiceByIndex(index: Int) {
        val pending = transientState.value.pendingManualChoice ?: return
        val detail = engine.resolveManualChoiceByIndex(pending, index)
        completeManualChoice(pending, detail)
    }

    fun resolveManualChoiceBySide(side: CoinSide) {
        val pending = transientState.value.pendingManualChoice ?: return
        if (!pending.canChoose(side)) return
        val detail = engine.resolveManualChoiceBySide(pending, side)
        completeManualChoice(pending, detail)
    }

    private fun completeManualChoice(pending: PendingManualChoice, detail: CoinRollDetail) {
        if (pending.forMode == FlipMode.BATCH) {
            val batch = transientState.value.manualBatch ?: return
            val resolved = batch.resolved + detail
            if (resolved.size < batch.total) {
                viewModelScope.launch {
                    promptBatchChoice(batch.copy(resolved = resolved), pending.calledSide, pending.thumbs)
                }
            } else {
                transientState.update { it.copy(manualBatch = null, pendingManualChoice = null) }
                val wins = resolved.count { it.won }
                viewModelScope.launch {
                    saveBatch(CoinEngine.BatchRunResult(resolved, wins, resolved.size - wins), pending.calledSide, pending.thumbs)
                }
            }
            return
        }
        transientState.update { it.copy(pendingManualChoice = null) }
        viewModelScope.launch {
            val triggerIdx = pending.chainTriggerIndex
            val groupId = transientState.value.activeChainGroupId ?: repository.currentState().activeTurnGroupId
            val updated = repository.updateState { state ->
                ZndrflipsStateReducer.recordSingleRoll(
                    state = state,
                    detail = detail,
                    mode = pending.forMode,
                    groupId = groupId,
                    chainTriggerIndex = triggerIdx,
                    isCombatTrigger = triggerIdx != null,
                    timestampEpochMs = clock(),
                )
            }
            applyPostStepTransition(
                detail = detail,
                mode = pending.forMode,
                triggerIndex = triggerIdx,
                updatedState = updated,
            )
        }
    }

    private suspend fun executeQuickFlip(current: ZndrflipsState) {
        _feedbackEvents.tryEmit(FeedbackEvent.Toss)
        val outcome = withContext(worker) {
            engine.flipSingle(current.calledSide, current.thumbs, current.thumbResolutionMode, FlipMode.QUICK)
        }
        when (outcome) {
            is CoinEngine.SingleFlipOutcome.Resolved -> {
                val updated = repository.updateState { state ->
                    ZndrflipsStateReducer.recordSingleRoll(
                        state = state,
                        detail = outcome.detail,
                        mode = FlipMode.QUICK,
                        timestampEpochMs = clock(),
                    )
                }
                emitOutcomeFeedback(outcome.detail.won, updated.currentStreak)
            }
            is CoinEngine.SingleFlipOutcome.AwaitingManualChoice -> {
                transientState.update { it.copy(pendingManualChoice = outcome.pending) }
            }
        }
    }

    private suspend fun executeStepChainFlip(current: ZndrflipsState) {
        _feedbackEvents.tryEmit(FeedbackEvent.Toss)
        val groupId = transientState.value.activeChainGroupId ?: "chain-${clock()}".also { id ->
            transientState.update { it.copy(activeChainGroupId = id) }
        }
        val outcome = withContext(worker) {
            engine.flipSingle(current.calledSide, current.thumbs, current.thumbResolutionMode, FlipMode.CHAIN)
        }
        when (outcome) {
            is CoinEngine.SingleFlipOutcome.Resolved -> {
                val updated = repository.updateState { state ->
                    ZndrflipsStateReducer.recordSingleRoll(
                        state = state,
                        detail = outcome.detail,
                        mode = FlipMode.CHAIN,
                        groupId = groupId,
                        timestampEpochMs = clock(),
                    )
                }
                applyPostStepTransition(
                    detail = outcome.detail,
                    mode = FlipMode.CHAIN,
                    triggerIndex = null,
                    updatedState = updated,
                )
            }
            is CoinEngine.SingleFlipOutcome.AwaitingManualChoice -> {
                transientState.update { it.copy(pendingManualChoice = outcome.pending) }
            }
        }
    }

    private fun executeCombatTriggerStep(triggerIndex: Int) {
        launchRoll {
            val current = repository.currentState()
            val groupId = transientState.value.activeChainGroupId ?: "combat-${clock()}"
            runCombatStep(current, triggerIndex, groupId)
        }
    }

    private suspend fun runCombatStep(current: ZndrflipsState, trigger: Int, group: String) {
        if (current.chainAutoRun && (current.thumbs == 0 || current.thumbResolutionMode == ThumbResolutionMode.AUTO_WIN)) {
            executeAutoChain(current, group, trigger, true)
        } else {
            executeCombatTriggerStepInternal(current, trigger, group)
        }
    }

    private suspend fun executeCombatTriggerStepInternal(
        current: ZndrflipsState,
        triggerIndex: Int,
        groupId: String,
    ) {
        _feedbackEvents.tryEmit(FeedbackEvent.Toss)
        val outcome = withContext(worker) {
            engine.flipSingle(
                calledSide = current.calledSide,
                thumbs = current.thumbs,
                resolutionMode = current.thumbResolutionMode,
                forMode = FlipMode.CHAIN,
                chainTriggerIndex = triggerIndex,
            )
        }
        when (outcome) {
            is CoinEngine.SingleFlipOutcome.Resolved -> {
                val updated = repository.updateState { state ->
                    ZndrflipsStateReducer.recordSingleRoll(
                        state = state,
                        detail = outcome.detail,
                        mode = FlipMode.CHAIN,
                        groupId = groupId,
                        chainTriggerIndex = triggerIndex,
                        isCombatTrigger = true,
                        timestampEpochMs = clock(),
                    )
                }
                applyPostStepTransition(
                    detail = outcome.detail,
                    mode = FlipMode.CHAIN,
                    triggerIndex = triggerIndex,
                    updatedState = updated,
                )
            }
            is CoinEngine.SingleFlipOutcome.AwaitingManualChoice -> {
                transientState.update { it.copy(pendingManualChoice = outcome.pending) }
            }
        }
    }

    private fun applyPostStepTransition(
        detail: CoinRollDetail,
        mode: FlipMode,
        triggerIndex: Int?,
        updatedState: ZndrflipsState,
    ) {
        if (triggerIndex == 1) {
            val active = transientState.value.combatTriggerState as? CombatTriggerState.Trigger1Active
            val priorWins = active?.trigger1Wins ?: 0
            val priorRolls = active?.rolls ?: emptyList()
            if (detail.won) {
                transientState.update {
                    it.copy(
                        combatTriggerState = CombatTriggerState.Trigger1Active(
                            trigger1Wins = priorWins + 1,
                            rolls = priorRolls + detail,
                        )
                    )
                }
                emitOutcomeFeedback(won = true, streak = updatedState.currentStreak)
            } else {
                transientState.update {
                    it.copy(
                        combatTriggerState = CombatTriggerState.PriorityWindow(
                            trigger1Wins = priorWins,
                            turnWinsSoFar = updatedState.turnWins,
                        )
                    )
                }
                _feedbackEvents.tryEmit(FeedbackEvent.PriorityWindow)
            }
            return
        }

        if (triggerIndex == 2) {
            val active = transientState.value.combatTriggerState as? CombatTriggerState.Trigger2Active
            val t1Wins = active?.trigger1Wins ?: 0
            val t2Wins = active?.trigger2Wins ?: 0
            val priorRolls = active?.rolls ?: emptyList()
            if (detail.won) {
                transientState.update {
                    it.copy(
                        combatTriggerState = CombatTriggerState.Trigger2Active(
                            trigger1Wins = t1Wins,
                            trigger2Wins = t2Wins + 1,
                            rolls = priorRolls + detail,
                        )
                    )
                }
                emitOutcomeFeedback(won = true, streak = updatedState.currentStreak)
            } else {
                transientState.update {
                    it.copy(
                        combatTriggerState = CombatTriggerState.Completed(
                            trigger1Wins = t1Wins,
                            trigger2Wins = t2Wins,
                        ),
                        activeChainGroupId = null,
                    )
                }
                emitOutcomeFeedback(won = false, streak = updatedState.currentStreak)
            }
            return
        }

        if (mode == FlipMode.CHAIN) {
            if (detail.won) {
                transientState.update { it.copy(activeChainWins = it.activeChainWins + 1) }
            } else {
                transientState.update { it.copy(activeChainWins = 0, activeChainGroupId = null) }
            }
        }
        emitOutcomeFeedback(won = detail.won, streak = updatedState.currentStreak)
    }

    private suspend fun executeAutoChain(
        current: ZndrflipsState,
        groupId: String,
        chainTriggerIndex: Int?,
        isCombatTrigger: Boolean,
    ) {
        _feedbackEvents.tryEmit(FeedbackEvent.Toss)
        val chain = withContext(worker) { engine.runAutoChain(current.calledSide, current.thumbs) }
        val updated = repository.updateState { state ->
            ZndrflipsStateReducer.recordAutoChain(
                state = state,
                result = chain,
                calledSide = current.calledSide,
                thumbs = current.thumbs,
                groupId = groupId,
                chainTriggerIndex = chainTriggerIndex,
                isCombatTrigger = isCombatTrigger,
                timestampEpochMs = clock(),
            )
        }
        transientState.update { previous ->
            val phase = previous.combatTriggerState
            val nextPhase = when (phase) {
                is CombatTriggerState.Trigger1Active -> {
                    val wins = phase.trigger1Wins + chain.winsCount
                    if (chain.terminatedOnLoss) CombatTriggerState.PriorityWindow(wins, updated.turnWins)
                    else CombatTriggerState.Trigger1Active(wins)
                }
                is CombatTriggerState.Trigger2Active -> {
                    val wins = phase.trigger2Wins + chain.winsCount
                    if (chain.terminatedOnLoss) CombatTriggerState.Completed(phase.trigger1Wins, wins)
                    else CombatTriggerState.Trigger2Active(phase.trigger1Wins, wins)
                }
                else -> phase
            }
            previous.copy(
                combatTriggerState = nextPhase,
                activeChainWins = if (chain.terminatedOnLoss) 0 else previous.activeChainWins + chain.winsCount,
                activeChainGroupId = groupId.takeIf { !chain.terminatedOnLoss || nextPhase is CombatTriggerState.PriorityWindow },
            )
        }
        if (transientState.value.combatTriggerState is CombatTriggerState.PriorityWindow) {
            _feedbackEvents.tryEmit(FeedbackEvent.PriorityWindow)
        } else {
            emitOutcomeFeedback(chain.lastRoll.won, updated.currentStreak)
        }
    }

    private suspend fun executeBatch(current: ZndrflipsState) {
        _feedbackEvents.tryEmit(FeedbackEvent.Toss)
        if (current.thumbs > 0 && current.thumbResolutionMode == ThumbResolutionMode.MANUAL_CHOICE) {
            promptBatchChoice(ManualBatch(current.batchCount, emptyList()), current.calledSide, current.thumbs)
            return
        }
        val result = withContext(worker) { engine.runBatch(current.batchCount, current.calledSide, current.thumbs) }
        saveBatch(result, current.calledSide, current.thumbs)
    }

    private suspend fun promptBatchChoice(batch: ManualBatch, call: CoinSide, thumbs: Int) {
        val roll = withContext(worker) {
            engine.flipSingle(call, thumbs, ThumbResolutionMode.MANUAL_CHOICE, FlipMode.BATCH)
        } as CoinEngine.SingleFlipOutcome.AwaitingManualChoice
        transientState.update { it.copy(manualBatch = batch, pendingManualChoice = roll.pending) }
    }

    private suspend fun saveBatch(batch: CoinEngine.BatchRunResult, call: CoinSide, thumbs: Int) {
        val updated = repository.updateState { state ->
            ZndrflipsStateReducer.recordBatch(
                state = state,
                result = batch,
                calledSide = call,
                thumbs = thumbs,
                timestampEpochMs = clock(),
            )
        }
        transientState.update {
            it.copy(
                lastBatchSummary = BatchDisplaySummary(
                    calledSide = call,
                    thumbs = thumbs,
                    winsCount = batch.winsCount,
                    lossesCount = batch.lossesCount,
                    rolls = batch.rolls,
                    expanded = false,
                )
            )
        }
        emitOutcomeFeedback(won = batch.lastRoll.won, streak = updated.currentStreak)
    }

    private fun emitOutcomeFeedback(won: Boolean, streak: Int) {
        if (won) {
            _feedbackEvents.tryEmit(FeedbackEvent.Win(streak.coerceAtLeast(1)))
        } else {
            _feedbackEvents.tryEmit(FeedbackEvent.Loss)
        }
    }

    fun resetTurn() {
        transientState.update {
            it.copy(
                pendingManualChoice = null,
                manualBatch = null,
                activeChainWins = 0,
                activeChainGroupId = null,
                combatTriggerState = CombatTriggerState.Idle,
                lastBatchSummary = null,
            )
        }
        viewModelScope.launch {
            repository.updateState { ZndrflipsStateReducer.resetTurn(it) }
        }
    }

    fun undoLast() {
        transientState.update {
            it.copy(
                pendingManualChoice = null,
                manualBatch = null,
                combatTriggerState = CombatTriggerState.Idle,
                lastBatchSummary = null,
                activeChainWins = 0,
                activeChainGroupId = null,
            )
        }
        viewModelScope.launch {
            repository.updateState { ZndrflipsStateReducer.undoLast(it) }
        }
    }

    fun clearHistory() {
        transientState.update {
            it.copy(
                pendingManualChoice = null,
                manualBatch = null,
                lastBatchSummary = null,
                combatTriggerState = CombatTriggerState.Idle,
                activeChainWins = 0,
                activeChainGroupId = null,
            )
        }
        viewModelScope.launch {
            repository.updateState { ZndrflipsStateReducer.clearHistory(it) }
        }
    }

    fun resetAll() {
        transientState.update {
            it.copy(
                pendingManualChoice = null,
                manualBatch = null,
                lastBatchSummary = null,
                combatTriggerState = CombatTriggerState.Idle,
                activeChainWins = 0,
                activeChainGroupId = null,
                showLabLog = false,
                showSettings = false,
                showOkaunEditor = false,
            )
        }
        viewModelScope.launch {
            repository.updateState { ZndrflipsStateReducer.resetAll(it) }
        }
    }

    fun updateOkaunBase(power: Int, toughness: Int) {
        val safePower = power.coerceIn(0, 999)
        val safeToughness = toughness.coerceIn(0, 999)
        viewModelScope.launch {
            repository.updateState {
                it.copy(okaunBasePower = safePower, okaunBaseToughness = safeToughness)
            }
        }
    }

    fun updateOkaunStats(
        basePower: Int,
        baseToughness: Int,
        turnPowerBuff: Int,
        turnToughnessBuff: Int,
        buffBeforeDoubling: Boolean,
    ) {
        val safeBasePower = basePower.coerceIn(0, 999)
        val safeBaseToughness = baseToughness.coerceIn(0, 999)
        val safeTurnPower = turnPowerBuff.coerceIn(-999, 999)
        val safeTurnToughness = turnToughnessBuff.coerceIn(-999, 999)
        viewModelScope.launch {
            repository.updateState {
                it.copy(
                    okaunBasePower = safeBasePower,
                    okaunBaseToughness = safeBaseToughness,
                    okaunTurnPowerBuff = safeTurnPower,
                    okaunTurnToughnessBuff = safeTurnToughness,
                    okaunBuffBeforeDoubling = buffBeforeDoubling,
                )
            }
        }
    }

    fun resetOkaun() {
        viewModelScope.launch {
            repository.updateState { ZndrflipsStateReducer.resetOkaun(it) }
        }
    }

    fun toggleSoundMuted() {
        viewModelScope.launch {
            repository.updateState {
                it.copy(settings = it.settings.copy(soundMuted = !it.settings.soundMuted))
            }
        }
    }

    fun toggleHapticsEnabled() {
        viewModelScope.launch {
            repository.updateState {
                it.copy(settings = it.settings.copy(hapticsEnabled = !it.settings.hapticsEnabled))
            }
        }
    }

    fun recoverFromReadError() {
        viewModelScope.launch {
            repository.resetCorruptedState()
        }
    }

    fun toggleOverclock() {
        viewModelScope.launch {
            repository.updateState {
                it.copy(settings = it.settings.copy(overclockMode = !it.settings.overclockMode))
            }
        }
    }

    fun toggleKeepScreenOn() {
        viewModelScope.launch {
            repository.updateState {
                it.copy(settings = it.settings.copy(keepScreenOn = !it.settings.keepScreenOn))
            }
        }
    }

    fun toggleTabletopFlip180() {
        viewModelScope.launch {
            repository.updateState {
                it.copy(settings = it.settings.copy(tabletopFlip180 = !it.settings.tabletopFlip180))
            }
        }
    }

    fun toggleBlueprintGrid() {
        viewModelScope.launch {
            repository.updateState {
                it.copy(settings = it.settings.copy(showBlueprintGrid = !it.settings.showBlueprintGrid))
            }
        }
    }

    fun toggleHudExpanded() {
        viewModelScope.launch {
            repository.updateState {
                it.copy(settings = it.settings.copy(hudExpanded = !it.settings.hudExpanded))
            }
        }
    }

    fun toggleBatchExpanded() {
        transientState.update { state ->
            state.copy(
                lastBatchSummary = state.lastBatchSummary?.copy(
                    expanded = !state.lastBatchSummary.expanded
                )
            )
        }
    }

    fun setShowLabLog(show: Boolean) {
        transientState.update { it.copy(showLabLog = show) }
    }

    fun setShowSettings(show: Boolean) {
        transientState.update { it.copy(showSettings = show) }
    }

    fun setShowOkaunEditor(show: Boolean) {
        transientState.update { it.copy(showOkaunEditor = show) }
    }

    class Factory(
        private val repository: ZndrflipsRepository,
        private val engine: CoinEngine,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(CoinViewModel::class.java)) {
                "Unknown ViewModel class ${modelClass.name}"
            }
            return CoinViewModel(repository, engine, Dispatchers.Default, System::currentTimeMillis) as T
        }
    }
}
