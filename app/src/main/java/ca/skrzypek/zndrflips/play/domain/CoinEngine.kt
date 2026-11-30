package ca.skrzypek.zndrflips.play.domain

/**
 * Pure Kotlin MTG coin-flip rules engine supporting single flips, Krark's Thumb (2^n coins)
 * in both Auto-Win and Manual Choice modes, Chain Reaction (flip-until-loss), 2× Combat
 * Triggers, Batch rolls (1..200), and session analytics.
 */
class CoinEngine(
    private val rng: CoinRng,
) {
    sealed interface SingleFlipOutcome {
        data class Resolved(val detail: CoinRollDetail) : SingleFlipOutcome
        data class AwaitingManualChoice(val pending: PendingManualChoice) : SingleFlipOutcome
    }

    data class ChainRunResult(
        val rolls: List<CoinRollDetail>,
        val winsCount: Int,
        val terminatedOnLoss: Boolean,
    ) {
        val lastRoll: CoinRollDetail get() = rolls.last()
    }

    data class BatchRunResult(
        val rolls: List<CoinRollDetail>,
        val winsCount: Int,
        val lossesCount: Int,
    ) {
        val lastRoll: CoinRollDetail get() = rolls.last()
    }

    fun coinsPerFlip(thumbs: Int): Int = 1 shl thumbs.coerceIn(0, MAX_THUMBS)

    fun flipSingle(
        calledSide: CoinSide,
        thumbs: Int,
        resolutionMode: ThumbResolutionMode,
        forMode: FlipMode = FlipMode.QUICK,
        chainTriggerIndex: Int? = null,
    ): SingleFlipOutcome {
        val clampedThumbs = thumbs.coerceIn(0, MAX_THUMBS)
        val totalCoins = coinsPerFlip(clampedThumbs)

        var headsCount = 0
        var tailsCount = 0
        val previewCoins = if (totalCoins <= INDIVIDUAL_COIN_DISPLAY_LIMIT) {
            ArrayList<CoinSide>(totalCoins)
        } else {
            null
        }

        repeat(totalCoins) {
            val side = rng.nextCoinSide()
            if (side == CoinSide.HEADS) headsCount++ else tailsCount++
            previewCoins?.add(side)
        }

        val coinsList = previewCoins ?: emptyList()

        if (clampedThumbs == 0 || resolutionMode == ThumbResolutionMode.AUTO_WIN) {
            val hasWin = when (calledSide) {
                CoinSide.HEADS -> headsCount > 0
                CoinSide.TAILS -> tailsCount > 0
            }
            val keptSide = if (hasWin) calledSide else calledSide.opposite()
            val keptIndex = coinsList.indexOfFirst { it == keptSide }.takeIf { it >= 0 }
            return SingleFlipOutcome.Resolved(
                CoinRollDetail(
                    calledSide = calledSide,
                    thumbs = clampedThumbs,
                    totalCoins = totalCoins,
                    headsCount = headsCount,
                    tailsCount = tailsCount,
                    rolledCoins = coinsList,
                    keptSide = keptSide,
                    keptCoinIndex = keptIndex,
                    won = keptSide == calledSide,
                    resolutionMode = if (clampedThumbs == 0) ThumbResolutionMode.AUTO_WIN else resolutionMode,
                )
            )
        }

        return SingleFlipOutcome.AwaitingManualChoice(
            PendingManualChoice(
                calledSide = calledSide,
                thumbs = clampedThumbs,
                totalCoins = totalCoins,
                headsCount = headsCount,
                tailsCount = tailsCount,
                rolledCoins = coinsList,
                forMode = forMode,
                chainTriggerIndex = chainTriggerIndex,
            )
        )
    }

    fun resolveManualChoiceByIndex(
        pending: PendingManualChoice,
        chosenIndex: Int,
    ): CoinRollDetail {
        require(chosenIndex in pending.rolledCoins.indices) {
            "Chosen index $chosenIndex is out of bounds for ${pending.rolledCoins.size} coins"
        }
        val keptSide = pending.rolledCoins[chosenIndex]
        return CoinRollDetail(
            calledSide = pending.calledSide,
            thumbs = pending.thumbs,
            totalCoins = pending.totalCoins,
            headsCount = pending.headsCount,
            tailsCount = pending.tailsCount,
            rolledCoins = pending.rolledCoins,
            keptSide = keptSide,
            keptCoinIndex = chosenIndex,
            won = keptSide == pending.calledSide,
            resolutionMode = ThumbResolutionMode.MANUAL_CHOICE,
        )
    }

    fun resolveManualChoiceBySide(
        pending: PendingManualChoice,
        chosenSide: CoinSide,
    ): CoinRollDetail {
        require(pending.canChoose(chosenSide)) {
            "Cannot choose $chosenSide when roll had ${pending.headsCount}H / ${pending.tailsCount}T"
        }
        val keptIndex = pending.rolledCoins.indexOfFirst { it == chosenSide }.takeIf { it >= 0 }
        return CoinRollDetail(
            calledSide = pending.calledSide,
            thumbs = pending.thumbs,
            totalCoins = pending.totalCoins,
            headsCount = pending.headsCount,
            tailsCount = pending.tailsCount,
            rolledCoins = pending.rolledCoins,
            keptSide = chosenSide,
            keptCoinIndex = keptIndex,
            won = chosenSide == pending.calledSide,
            resolutionMode = ThumbResolutionMode.MANUAL_CHOICE,
        )
    }

    /**
     * Runs a "Flip Until Loss" chain reaction (Zndrsplt / Okaun beginning-of-combat trigger).
     * Automatically keeps any winning Thumb coin and stops immediately on the first lost flip.
     */
    fun runAutoChain(
        calledSide: CoinSide,
        thumbs: Int,
        maxFlips: Int = AUTO_CHAIN_SAFETY_CAP,
    ): ChainRunResult {
        val safeMax = maxFlips.coerceAtLeast(1)
        val rolls = mutableListOf<CoinRollDetail>()
        var wins = 0
        var terminatedOnLoss = false

        while (rolls.size < safeMax) {
            val outcome = flipSingle(
                calledSide = calledSide,
                thumbs = thumbs,
                resolutionMode = ThumbResolutionMode.AUTO_WIN,
                forMode = FlipMode.CHAIN,
            ) as SingleFlipOutcome.Resolved
            rolls.add(outcome.detail)
            if (outcome.detail.won) {
                wins++
            } else {
                terminatedOnLoss = true
                break
            }
        }

        return ChainRunResult(
            rolls = rolls,
            winsCount = wins,
            terminatedOnLoss = terminatedOnLoss,
        )
    }

    /**
     * Runs [count] independent flips (clamped to 1..200, e.g. 5 for Yusri, Fortune's Flame).
     */
    fun runBatch(
        count: Int,
        calledSide: CoinSide,
        thumbs: Int,
    ): BatchRunResult {
        val safeCount = count.coerceIn(MIN_BATCH_COUNT, MAX_BATCH_COUNT)
        val rolls = ArrayList<CoinRollDetail>(safeCount)
        var wins = 0
        var losses = 0

        repeat(safeCount) {
            val outcome = flipSingle(
                calledSide = calledSide,
                thumbs = thumbs,
                resolutionMode = ThumbResolutionMode.AUTO_WIN,
                forMode = FlipMode.BATCH,
            ) as SingleFlipOutcome.Resolved
            rolls.add(outcome.detail)
            if (outcome.detail.won) wins++ else losses++
        }

        return BatchRunResult(
            rolls = rolls,
            winsCount = wins,
            lossesCount = losses,
        )
    }

    companion object {
        const val MAX_THUMBS = 10
        const val INDIVIDUAL_COIN_DISPLAY_LIMIT = 8
        const val MIN_BATCH_COUNT = 1
        const val MAX_BATCH_COUNT = 200
        const val AUTO_CHAIN_SAFETY_CAP = 200

        fun computeSessionStats(
            history: List<FlipRecord>,
            currentStreak: Int,
            longestStreak: Int,
        ): SessionStats {
            var totalWins = 0
            var totalLosses = 0
            for (record in history) {
                totalWins += record.winsCount
                totalLosses += record.lossesCount
            }
            val totalFlips = totalWins + totalLosses
            val winRate = if (totalFlips > 0) {
                (totalWins.toDouble() / totalFlips.toDouble()) * 100.0
            } else {
                0.0
            }
            return SessionStats(
                totalFlips = totalFlips,
                totalWins = totalWins,
                totalLosses = totalLosses,
                winRatePercent = winRate,
                currentStreak = currentStreak,
                longestStreak = longestStreak,
            )
        }
    }
}
