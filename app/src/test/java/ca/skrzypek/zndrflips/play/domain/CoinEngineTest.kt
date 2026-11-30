package ca.skrzypek.zndrflips.play.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

internal class SequenceCoinRng(
    private val sides: List<CoinSide>,
    private val fallback: CoinSide = CoinSide.TAILS,
) : CoinRng {
    private var cursor = 0
    var invocations: Int = 0
        private set

    override fun nextCoinSide(): CoinSide {
        invocations++
        return if (cursor < sides.size) sides[cursor++] else fallback
    }
}

class CoinEngineTest {

    @Test
    fun `single flip with zero thumbs rolls exactly one coin and matches called side`() {
        val rng = SequenceCoinRng(listOf(CoinSide.HEADS, CoinSide.TAILS))
        val engine = CoinEngine(rng)

        val winOutcome = engine.flipSingle(
            calledSide = CoinSide.HEADS,
            thumbs = 0,
            resolutionMode = ThumbResolutionMode.AUTO_WIN,
        ) as CoinEngine.SingleFlipOutcome.Resolved

        assertEquals(1, winOutcome.detail.totalCoins)
        assertEquals(CoinSide.HEADS, winOutcome.detail.keptSide)
        assertTrue(winOutcome.detail.won)
        assertEquals(listOf(CoinSide.HEADS), winOutcome.detail.rolledCoins)
        assertEquals(0, winOutcome.detail.keptCoinIndex)

        val lossOutcome = engine.flipSingle(
            calledSide = CoinSide.HEADS,
            thumbs = 0,
            resolutionMode = ThumbResolutionMode.MANUAL_CHOICE,
        ) as CoinEngine.SingleFlipOutcome.Resolved

        // Zero thumbs always resolves immediately even if resolutionMode is MANUAL_CHOICE
        assertEquals(1, lossOutcome.detail.totalCoins)
        assertEquals(CoinSide.TAILS, lossOutcome.detail.keptSide)
        assertFalse(lossOutcome.detail.won)
        assertEquals(2, rng.invocations)
    }

    @Test
    fun `multi-thumb auto-win rolls 2^n coins and wins if any coin matches call`() {
        // 2 thumbs -> 4 coins: 3 tails + 1 head on the very last coin
        val rng = SequenceCoinRng(
            listOf(CoinSide.TAILS, CoinSide.TAILS, CoinSide.TAILS, CoinSide.HEADS)
        )
        val engine = CoinEngine(rng)

        val resolved = engine.flipSingle(
            calledSide = CoinSide.HEADS,
            thumbs = 2,
            resolutionMode = ThumbResolutionMode.AUTO_WIN,
        ) as CoinEngine.SingleFlipOutcome.Resolved

        assertEquals(4, rng.invocations)
        assertEquals(4, resolved.detail.totalCoins)
        assertEquals(1, resolved.detail.headsCount)
        assertEquals(3, resolved.detail.tailsCount)
        assertEquals(CoinSide.HEADS, resolved.detail.keptSide)
        assertEquals(3, resolved.detail.keptCoinIndex)
        assertTrue(resolved.detail.won)
    }

    @Test
    fun `multi-thumb auto-win loses only when all 2^n coins miss`() {
        // 3 thumbs -> 8 coins, all TAILS when HEADS is called
        val rng = SequenceCoinRng(List(8) { CoinSide.TAILS })
        val engine = CoinEngine(rng)

        val resolved = engine.flipSingle(
            calledSide = CoinSide.HEADS,
            thumbs = 3,
            resolutionMode = ThumbResolutionMode.AUTO_WIN,
        ) as CoinEngine.SingleFlipOutcome.Resolved

        assertEquals(8, rng.invocations)
        assertEquals(8, resolved.detail.totalCoins)
        assertEquals(8, resolved.detail.rolledCoins.size)
        assertEquals(0, resolved.detail.headsCount)
        assertEquals(8, resolved.detail.tailsCount)
        assertEquals(CoinSide.TAILS, resolved.detail.keptSide)
        assertFalse(resolved.detail.won)
    }

    @Test
    fun `four or more thumbs rolls 2^n coins and uses compact count summary above 8`() {
        // 4 thumbs -> 16 coins (15 tails, 1 head)
        val sequence = MutableList(15) { CoinSide.TAILS } + CoinSide.HEADS
        val rng = SequenceCoinRng(sequence)
        val engine = CoinEngine(rng)

        val resolved = engine.flipSingle(
            calledSide = CoinSide.HEADS,
            thumbs = 4,
            resolutionMode = ThumbResolutionMode.AUTO_WIN,
        ) as CoinEngine.SingleFlipOutcome.Resolved

        assertEquals(16, rng.invocations)
        assertEquals(16, resolved.detail.totalCoins)
        assertEquals(1, resolved.detail.headsCount)
        assertEquals(15, resolved.detail.tailsCount)
        assertTrue(resolved.detail.rolledCoins.isEmpty(), "Above 8 coins uses compact summary")
        assertNull(resolved.detail.keptCoinIndex)
        assertTrue(resolved.detail.won)
    }

    @Test
    fun `manual choice pauses for player selection and allows intentionally keeping a loss`() {
        // 1 thumb -> 2 coins: HEADS and TAILS. Player called HEADS but chooses TAILS to avoid decking out!
        val rng = SequenceCoinRng(listOf(CoinSide.HEADS, CoinSide.TAILS))
        val engine = CoinEngine(rng)

        val awaiting = engine.flipSingle(
            calledSide = CoinSide.HEADS,
            thumbs = 1,
            resolutionMode = ThumbResolutionMode.MANUAL_CHOICE,
        ) as CoinEngine.SingleFlipOutcome.AwaitingManualChoice

        assertEquals(2, awaiting.pending.totalCoins)
        assertEquals(listOf(CoinSide.HEADS, CoinSide.TAILS), awaiting.pending.rolledCoins)
        assertTrue(awaiting.pending.canChoose(CoinSide.HEADS))
        assertTrue(awaiting.pending.canChoose(CoinSide.TAILS))

        val deliberatelyLost = engine.resolveManualChoiceByIndex(awaiting.pending, chosenIndex = 1)
        assertEquals(CoinSide.TAILS, deliberatelyLost.keptSide)
        assertEquals(1, deliberatelyLost.keptCoinIndex)
        assertFalse(deliberatelyLost.won)
        assertEquals(ThumbResolutionMode.MANUAL_CHOICE, deliberatelyLost.resolutionMode)
    }

    @Test
    fun `manual choice with 4+ thumbs resolves by side and rejects unavailable side`() {
        // 4 thumbs -> 16 coins, all HEADS
        val rng = SequenceCoinRng(List(16) { CoinSide.HEADS })
        val engine = CoinEngine(rng)

        val awaiting = engine.flipSingle(
            calledSide = CoinSide.HEADS,
            thumbs = 4,
            resolutionMode = ThumbResolutionMode.MANUAL_CHOICE,
        ) as CoinEngine.SingleFlipOutcome.AwaitingManualChoice

        assertTrue(awaiting.pending.canChoose(CoinSide.HEADS))
        assertFalse(awaiting.pending.canChoose(CoinSide.TAILS))

        assertThrows(IllegalArgumentException::class.java) {
            engine.resolveManualChoiceBySide(awaiting.pending, CoinSide.TAILS)
        }

        val resolved = engine.resolveManualChoiceBySide(awaiting.pending, CoinSide.HEADS)
        assertTrue(resolved.won)
        assertEquals(CoinSide.HEADS, resolved.keptSide)
    }

    @Test
    fun `auto chain terminates immediately on first losing flip`() {
        // 3 wins (HEADS), 1 loss (TAILS), followed by trailing HEADS that must NOT be consumed
        val rng = SequenceCoinRng(
            listOf(
                CoinSide.HEADS,
                CoinSide.HEADS,
                CoinSide.HEADS,
                CoinSide.TAILS,
                CoinSide.HEADS,
                CoinSide.HEADS,
            )
        )
        val engine = CoinEngine(rng)

        val chain = engine.runAutoChain(calledSide = CoinSide.HEADS, thumbs = 0)

        assertEquals(4, chain.rolls.size)
        assertEquals(3, chain.winsCount)
        assertTrue(chain.terminatedOnLoss)
        assertFalse(chain.lastRoll.won)
        assertEquals(4, rng.invocations, "Must stop rolling immediately upon first loss")
    }

    @Test
    fun `auto chain with Krark's Thumb continues while at least one coin wins and stops when all miss`() {
        // 1 thumb = 2 coins per flip:
        // Flip 1: T, H -> WIN
        // Flip 2: H, T -> WIN
        // Flip 3: T, T -> LOSS (stops here!)
        // Flip 4 (unreached): H, H
        val rng = SequenceCoinRng(
            listOf(
                CoinSide.TAILS, CoinSide.HEADS,
                CoinSide.HEADS, CoinSide.TAILS,
                CoinSide.TAILS, CoinSide.TAILS,
                CoinSide.HEADS, CoinSide.HEADS,
            )
        )
        val engine = CoinEngine(rng)

        val chain = engine.runAutoChain(calledSide = CoinSide.HEADS, thumbs = 1)

        assertEquals(3, chain.rolls.size)
        assertEquals(2, chain.winsCount)
        assertTrue(chain.terminatedOnLoss)
        assertEquals(6, rng.invocations)
    }

    @Test
    fun `batch mode runs requested count clamped to 1 through 200 and tallies wins and losses`() {
        val rng = SequenceCoinRng(
            listOf(CoinSide.HEADS, CoinSide.TAILS, CoinSide.HEADS, CoinSide.HEADS, CoinSide.TAILS)
        )
        val engine = CoinEngine(rng)

        val yusriBatch = engine.runBatch(count = 5, calledSide = CoinSide.HEADS, thumbs = 0)
        assertEquals(5, yusriBatch.rolls.size)
        assertEquals(3, yusriBatch.winsCount)
        assertEquals(2, yusriBatch.lossesCount)

        val clampedMax = CoinEngine(SequenceCoinRng(emptyList(), CoinSide.HEADS))
            .runBatch(count = 999, calledSide = CoinSide.HEADS, thumbs = 0)
        assertEquals(200, clampedMax.rolls.size)
        assertEquals(200, clampedMax.winsCount)

        val clampedMin = CoinEngine(SequenceCoinRng(emptyList(), CoinSide.TAILS))
            .runBatch(count = 0, calledSide = CoinSide.HEADS, thumbs = 0)
        assertEquals(1, clampedMin.rolls.size)
        assertEquals(1, clampedMin.lossesCount)
    }
}
