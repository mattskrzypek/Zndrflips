package ca.skrzypek.zndrflips.play.domain

import kotlinx.serialization.Serializable

@Serializable
enum class CoinSide {
    HEADS,
    TAILS;

    fun opposite(): CoinSide = if (this == HEADS) TAILS else HEADS

    val displayName: String
        get() = when (this) {
            HEADS -> "Heads"
            TAILS -> "Tails"
        }

    val shortCode: String
        get() = when (this) {
            HEADS -> "H"
            TAILS -> "T"
        }
}

@Serializable
enum class FlipMode {
    QUICK,
    CHAIN,
    BATCH
}

@Serializable
enum class ThumbResolutionMode {
    AUTO_WIN,
    MANUAL_CHOICE
}

/**
 * Outcome of one logical coin-flip event (rolling 2^thumbs physical coins).
 * When totalCoins <= 8, [rolledCoins] preserves every individual face so the UI and Lab Log
 * can show mini-coins with kept vs. ignored states. Above 8, [headsCount] and [tailsCount]
 * provide an exact compact breakdown.
 */
@Serializable
data class CoinRollDetail(
    val calledSide: CoinSide,
    val thumbs: Int,
    val totalCoins: Int,
    val headsCount: Int,
    val tailsCount: Int,
    val rolledCoins: List<CoinSide> = emptyList(),
    val keptSide: CoinSide,
    val keptCoinIndex: Int? = null,
    val won: Boolean,
    val resolutionMode: ThumbResolutionMode = ThumbResolutionMode.AUTO_WIN,
)

/**
 * In-flight Krark's Thumb manual-choice roll waiting for the player to select a face to keep
 * (for example, deliberately choosing a losing flip to avoid decking out from Zndrsplt).
 */
data class PendingManualChoice(
    val calledSide: CoinSide,
    val thumbs: Int,
    val totalCoins: Int,
    val headsCount: Int,
    val tailsCount: Int,
    val rolledCoins: List<CoinSide>,
    val forMode: FlipMode,
    val chainTriggerIndex: Int? = null,
) {
    fun canChoose(side: CoinSide): Boolean = when (side) {
        CoinSide.HEADS -> headsCount > 0
        CoinSide.TAILS -> tailsCount > 0
    }
}

@Serializable
data class FlipRecord(
    val id: String,
    val groupId: String,
    val timestampEpochMs: Long,
    val mode: FlipMode,
    val calledSide: CoinSide,
    val thumbs: Int,
    val resolutionMode: ThumbResolutionMode = ThumbResolutionMode.AUTO_WIN,
    val rolls: List<CoinRollDetail>,
    val keptOutcome: CoinSide,
    val won: Boolean,
    val winsCount: Int,
    val lossesCount: Int,
    val chainTriggerIndex: Int? = null,
    val isCombatTrigger: Boolean = false,
    val previousStreak: Int = 0,
    val previousLastSide: CoinSide? = null,
    val previousLastWon: Boolean? = null,
    val turnWinDelta: Int = winsCount,
    val turnNumber: Int? = null,
    val previousLongestStreak: Int? = null,
)

@Serializable
data class RecentFlipChip(
    val side: CoinSide,
    val won: Boolean,
)

/**
 * State machine for Zndrsplt & Okaun's simultaneous beginning-of-combat triggers.
 * Runs Trigger 1 until first loss, pauses in a Priority Window so players can resolve
 * draws/doublings and respond, then runs Trigger 2.
 */
sealed interface CombatTriggerState {
    data object Idle : CombatTriggerState

    data class Trigger1Active(
        val trigger1Wins: Int = 0,
        val rolls: List<CoinRollDetail> = emptyList(),
    ) : CombatTriggerState

    data class PriorityWindow(
        val trigger1Wins: Int,
        val turnWinsSoFar: Int,
    ) : CombatTriggerState

    data class Trigger2Active(
        val trigger1Wins: Int,
        val trigger2Wins: Int = 0,
        val rolls: List<CoinRollDetail> = emptyList(),
    ) : CombatTriggerState

    data class Completed(
        val trigger1Wins: Int,
        val trigger2Wins: Int,
    ) : CombatTriggerState {
        val totalWins: Int get() = trigger1Wins + trigger2Wins
    }
}

data class SessionStats(
    val totalFlips: Int,
    val totalWins: Int,
    val totalLosses: Int,
    val winRatePercent: Double,
    val currentStreak: Int,
    val longestStreak: Int,
)
