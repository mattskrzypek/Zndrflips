package ca.skrzypek.zndrflips.play.data

import ca.skrzypek.zndrflips.play.domain.CoinEngine
import ca.skrzypek.zndrflips.play.domain.CoinRollDetail
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.domain.FlipMode
import ca.skrzypek.zndrflips.play.domain.FlipRecord
import ca.skrzypek.zndrflips.play.domain.RecentFlipChip
import ca.skrzypek.zndrflips.play.domain.ThumbResolutionMode
import kotlinx.serialization.Serializable

@Serializable
data class UserSettings(
    val soundMuted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val overclockMode: Boolean = false,
    val keepScreenOn: Boolean = false,
    val tabletopFlip180: Boolean = false,
    val showBlueprintGrid: Boolean = true,
    val hudExpanded: Boolean = true,
)

@Serializable
data class ZndrflipsState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val calledSide: CoinSide = CoinSide.HEADS,
    val flipMode: FlipMode = FlipMode.QUICK,
    val chainAutoRun: Boolean = false,
    val batchCount: Int = 5,
    val thumbs: Int = 0,
    val thumbResolutionMode: ThumbResolutionMode = ThumbResolutionMode.AUTO_WIN,
    val turnWins: Int = 0,
    val okaunBasePower: Int = DEFAULT_OKAUN_BASE,
    val okaunBaseToughness: Int = DEFAULT_OKAUN_BASE,
    val okaunTurnPowerBuff: Int = 0,
    val okaunTurnToughnessBuff: Int = 0,
    val okaunBuffBeforeDoubling: Boolean = false,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val flipSequence: Long = 0L,
    val turnNumber: Int = 1,
    val lastResultSide: CoinSide? = null,
    val lastFlipWon: Boolean? = null,
    val lastStreakBroken: Boolean = false,
    val lastRollDetail: CoinRollDetail? = null,
    val history: List<FlipRecord> = emptyList(),
    val recentChips: List<RecentFlipChip> = emptyList(),
    val settings: UserSettings = UserSettings(),
) {
    val activeTurnGroupId: String
        get() = "turn-$turnNumber"

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
        const val DEFAULT_OKAUN_BASE = 3
        const val MAX_HISTORY_ITEMS = 250
        const val MAX_DETAILED_HISTORY_ITEMS = 30
        const val MAX_RECENT_CHIPS = 8
    }
}

/**
 * Pure state transitions shared between the Compose app (CoinViewModel)
 * and the Glance home-screen widget (CoinWidgetActions).
 */
object ZndrflipsStateReducer {
    fun recordSingleRoll(
        state: ZndrflipsState,
        detail: CoinRollDetail,
        mode: FlipMode,
        groupId: String = state.activeTurnGroupId,
        chainTriggerIndex: Int? = null,
        isCombatTrigger: Boolean = false,
        timestampEpochMs: Long = System.currentTimeMillis(),
    ): ZndrflipsState {
        val nextSeq = state.flipSequence + 1L
        val nextTurnWins = if (detail.won) state.turnWins + 1 else state.turnWins
        val nextStreak = if (detail.won) state.currentStreak + 1 else 0
        val streakBroken = !detail.won && state.currentStreak >= 2
        val nextLongest = maxOf(state.longestStreak, nextStreak)

        val record = FlipRecord(
            id = "flip-$nextSeq-$timestampEpochMs",
            groupId = groupId,
            timestampEpochMs = timestampEpochMs,
            mode = mode,
            calledSide = detail.calledSide,
            thumbs = detail.thumbs,
            resolutionMode = detail.resolutionMode,
            rolls = listOf(detail),
            keptOutcome = detail.keptSide,
            won = detail.won,
            winsCount = if (detail.won) 1 else 0,
            lossesCount = if (detail.won) 0 else 1,
            chainTriggerIndex = chainTriggerIndex,
            isCombatTrigger = isCombatTrigger,
            turnNumber = state.turnNumber,
            previousLongestStreak = state.longestStreak,
            previousStreak = state.currentStreak,
            previousLastSide = state.lastResultSide,
            previousLastWon = state.lastFlipWon,
            turnWinDelta = if (detail.won) 1 else 0,
        )

        val updatedHistory = trimHistory(listOf(record) + state.history)
        val updatedChips = (listOf(RecentFlipChip(detail.keptSide, detail.won)) + state.recentChips)
            .take(ZndrflipsState.MAX_RECENT_CHIPS)

        return state.copy(
            turnWins = nextTurnWins,
            currentStreak = nextStreak,
            longestStreak = nextLongest,
            flipSequence = nextSeq,
            lastResultSide = detail.keptSide,
            lastFlipWon = detail.won,
            lastStreakBroken = streakBroken,
            lastRollDetail = detail,
            history = updatedHistory,
            recentChips = updatedChips,
        )
    }

    fun recordAutoChain(
        state: ZndrflipsState,
        result: CoinEngine.ChainRunResult,
        calledSide: CoinSide,
        thumbs: Int,
        groupId: String = state.activeTurnGroupId,
        chainTriggerIndex: Int? = null,
        isCombatTrigger: Boolean = false,
        timestampEpochMs: Long = System.currentTimeMillis(),
    ): ZndrflipsState {
        val nextSeq = state.flipSequence + result.rolls.size
        val lossesCount = result.rolls.size - result.winsCount
        val peakStreak = maxOf(
            state.longestStreak,
            state.currentStreak + result.winsCount,
        )
        val nextStreak = if (result.terminatedOnLoss) 0 else state.currentStreak + result.winsCount
        val streakBroken = result.terminatedOnLoss && (state.currentStreak + result.winsCount >= 2)
        val lastRoll = result.lastRoll

        val record = FlipRecord(
            id = "chain-$nextSeq-$timestampEpochMs",
            groupId = groupId,
            timestampEpochMs = timestampEpochMs,
            mode = FlipMode.CHAIN,
            calledSide = calledSide,
            thumbs = thumbs,
            resolutionMode = ThumbResolutionMode.AUTO_WIN,
            rolls = result.rolls,
            keptOutcome = lastRoll.keptSide,
            won = result.winsCount > 0,
            winsCount = result.winsCount,
            lossesCount = lossesCount,
            chainTriggerIndex = chainTriggerIndex,
            isCombatTrigger = isCombatTrigger,
            turnNumber = state.turnNumber,
            previousLongestStreak = state.longestStreak,
            previousStreak = state.currentStreak,
            previousLastSide = state.lastResultSide,
            previousLastWon = state.lastFlipWon,
            turnWinDelta = result.winsCount,
        )

        val newChips = result.rolls.asReversed().map { RecentFlipChip(it.keptSide, it.won) }
        val updatedChips = (newChips + state.recentChips).take(ZndrflipsState.MAX_RECENT_CHIPS)
        val updatedHistory = trimHistory(listOf(record) + state.history)

        return state.copy(
            turnWins = state.turnWins + result.winsCount,
            currentStreak = nextStreak,
            longestStreak = peakStreak,
            flipSequence = nextSeq,
            lastResultSide = lastRoll.keptSide,
            lastFlipWon = lastRoll.won,
            lastStreakBroken = streakBroken,
            lastRollDetail = lastRoll,
            history = updatedHistory,
            recentChips = updatedChips,
        )
    }

    fun recordBatch(
        state: ZndrflipsState,
        result: CoinEngine.BatchRunResult,
        calledSide: CoinSide,
        thumbs: Int,
        timestampEpochMs: Long = System.currentTimeMillis(),
    ): ZndrflipsState {
        val nextSeq = state.flipSequence + result.rolls.size
        var runningStreak = state.currentStreak
        var peakStreak = state.longestStreak
        var endedOnBrokenStreak = false

        for (roll in result.rolls) {
            if (roll.won) {
                runningStreak++
                if (runningStreak > peakStreak) peakStreak = runningStreak
                endedOnBrokenStreak = false
            } else {
                endedOnBrokenStreak = runningStreak >= 2
                runningStreak = 0
            }
        }

        val lastRoll = result.lastRoll
        val record = FlipRecord(
            id = "batch-$nextSeq-$timestampEpochMs",
            groupId = state.activeTurnGroupId,
            timestampEpochMs = timestampEpochMs,
            mode = FlipMode.BATCH,
            calledSide = calledSide,
            thumbs = thumbs,
            resolutionMode = lastRoll.resolutionMode,
            rolls = result.rolls,
            keptOutcome = lastRoll.keptSide,
            won = result.winsCount > 0,
            winsCount = result.winsCount,
            lossesCount = result.lossesCount,
            turnNumber = state.turnNumber,
            previousLongestStreak = state.longestStreak,
            previousStreak = state.currentStreak,
            previousLastSide = state.lastResultSide,
            previousLastWon = state.lastFlipWon,
            turnWinDelta = result.winsCount,
        )

        val newChips = result.rolls.takeLast(ZndrflipsState.MAX_RECENT_CHIPS)
            .asReversed()
            .map { RecentFlipChip(it.keptSide, it.won) }
        val updatedChips = (newChips + state.recentChips).take(ZndrflipsState.MAX_RECENT_CHIPS)
        val updatedHistory = trimHistory(listOf(record) + state.history)

        return state.copy(
            turnWins = state.turnWins + result.winsCount,
            currentStreak = runningStreak,
            longestStreak = peakStreak,
            flipSequence = nextSeq,
            lastResultSide = lastRoll.keptSide,
            lastFlipWon = lastRoll.won,
            lastStreakBroken = endedOnBrokenStreak,
            lastRollDetail = lastRoll,
            history = updatedHistory,
            recentChips = updatedChips,
        )
    }

    fun undoLast(state: ZndrflipsState): ZndrflipsState {
        val latest = state.history.firstOrNull() ?: return state
        val remainingHistory = state.history.drop(1)
        val sameTurn = latest.turnNumber == state.turnNumber || latest.groupId == state.activeTurnGroupId
        val restoredTurnWins = if (sameTurn) {
            (state.turnWins - latest.turnWinDelta).coerceAtLeast(0)
        } else {
            state.turnWins
        }

        val rebuiltChips = buildList {
            for (record in remainingHistory) {
                for (roll in record.rolls.asReversed()) {
                    add(RecentFlipChip(roll.keptSide, roll.won))
                    if (size >= ZndrflipsState.MAX_RECENT_CHIPS) return@buildList
                }
            }
        }

        return state.copy(
            turnWins = restoredTurnWins,
            currentStreak = if (sameTurn) latest.previousStreak else state.currentStreak,
            longestStreak = latest.previousLongestStreak ?: state.longestStreak,
            lastResultSide = latest.previousLastSide,
            lastFlipWon = latest.previousLastWon,
            lastStreakBroken = false,
            lastRollDetail = remainingHistory.firstOrNull()?.rolls?.lastOrNull(),
            history = remainingHistory,
            recentChips = rebuiltChips,
        )
    }

    fun resetTurn(state: ZndrflipsState): ZndrflipsState =
        state.copy(
            turnWins = 0,
            currentStreak = 0,
            turnNumber = state.turnNumber + 1,
            lastStreakBroken = false,
            okaunTurnPowerBuff = 0,
            okaunTurnToughnessBuff = 0,
        )

    fun resetOkaun(state: ZndrflipsState): ZndrflipsState =
        state.copy(
            okaunBasePower = ZndrflipsState.DEFAULT_OKAUN_BASE,
            okaunBaseToughness = ZndrflipsState.DEFAULT_OKAUN_BASE,
            okaunTurnPowerBuff = 0,
            okaunTurnToughnessBuff = 0,
            okaunBuffBeforeDoubling = false,
        )

    fun resetAll(state: ZndrflipsState): ZndrflipsState =
        ZndrflipsState(settings = state.settings)

    fun clearHistory(state: ZndrflipsState): ZndrflipsState =
        state.copy(
            history = emptyList(),
            recentChips = emptyList(),
            currentStreak = 0,
            longestStreak = 0,
            lastResultSide = null,
            lastFlipWon = null,
            lastStreakBroken = false,
            lastRollDetail = null,
        )

    /**
     * Bounds stored history to [ZndrflipsState.MAX_HISTORY_ITEMS] and strips verbose
     * per-roll arrays from older multi-roll records beyond [ZndrflipsState.MAX_DETAILED_HISTORY_ITEMS]
     * so DataStore JSON stays compact and fast to serialize even after many 200-coin batches.
     */
    private fun trimHistory(records: List<FlipRecord>): List<FlipRecord> =
        records.take(ZndrflipsState.MAX_HISTORY_ITEMS).mapIndexed { index, record ->
            if (index >= ZndrflipsState.MAX_DETAILED_HISTORY_ITEMS && record.rolls.size > 1) {
                record.copy(rolls = emptyList())
            } else {
                record
            }
        }
}
