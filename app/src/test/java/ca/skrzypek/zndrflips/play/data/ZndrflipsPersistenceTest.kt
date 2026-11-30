package ca.skrzypek.zndrflips.play.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import ca.skrzypek.zndrflips.play.domain.CoinEngine
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.domain.FlipMode
import ca.skrzypek.zndrflips.play.domain.SequenceCoinRng
import ca.skrzypek.zndrflips.play.domain.ThumbResolutionMode
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ZndrflipsPersistenceTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `json serialization round-trips full state with history, thumbs, and settings`() {
        val engine = CoinEngine(
            SequenceCoinRng(
                listOf(
                    CoinSide.TAILS, CoinSide.HEADS, // 1-thumb win
                    CoinSide.HEADS, CoinSide.HEADS, // 1-thumb win
                    CoinSide.TAILS, CoinSide.TAILS, // 1-thumb loss
                )
            )
        )

        var state = ZndrflipsState(
            calledSide = CoinSide.HEADS,
            flipMode = FlipMode.CHAIN,
            chainAutoRun = true,
            batchCount = 10,
            thumbs = 1,
            thumbResolutionMode = ThumbResolutionMode.MANUAL_CHOICE,
            okaunBasePower = 5,
            okaunBaseToughness = 4,
            settings = UserSettings(
                soundMuted = true,
                overclockMode = true,
                keepScreenOn = true,
                tabletopFlip180 = true,
                showBlueprintGrid = false,
                hudExpanded = false,
            ),
        )

        val chain = engine.runAutoChain(calledSide = CoinSide.HEADS, thumbs = 1)
        state = ZndrflipsStateReducer.recordAutoChain(
            state = state,
            result = chain,
            calledSide = CoinSide.HEADS,
            thumbs = 1,
            chainTriggerIndex = 1,
            isCombatTrigger = true,
            timestampEpochMs = 1_735_000_000_000L,
        )

        val encoded = ZndrflipsJson.encode(state)
        val decoded = ZndrflipsJson.decodeOrDefault(encoded)

        assertEquals(state, decoded)
        assertEquals(2, decoded.turnWins)
        assertEquals(2, decoded.longestStreak)
        assertEquals(0, decoded.currentStreak)
        assertTrue(decoded.lastStreakBroken)
        assertEquals(1, decoded.history.size)
        assertEquals(3, decoded.history.first().rolls.size)
        assertEquals(1, decoded.history.first().chainTriggerIndex)
    }

    @Test
    fun `only an absent preference starts a new game`() {
        assertEquals(ZndrflipsState(), ZndrflipsJson.decodeOrDefault(null))
        for (invalid in listOf("", "{broken", """{"schemaVersion":99}""")) {
            org.junit.jupiter.api.assertThrows<kotlinx.serialization.SerializationException> {
                ZndrflipsJson.decodeOrDefault(invalid)
            }
        }
    }

    @Test
    fun `upgrading a saved batch counts its individual flips exactly once`() {
        val engine = CoinEngine(SequenceCoinRng(listOf(CoinSide.HEADS, CoinSide.TAILS)))
        val batch = engine.runBatch(2, CoinSide.HEADS, 0)
        val recorded = ZndrflipsStateReducer.recordBatch(ZndrflipsState(), batch, CoinSide.HEADS, 0)
        val old = recorded.copy(schemaVersion = 1, flipSequence = 1L,
            history = recorded.history.map { it.copy(turnNumber = null, previousLongestStreak = null) })
        val migrated = ZndrflipsJson.decodeOrDefault(ZndrflipsJson.encode(old))
        assertEquals(2L, migrated.flipSequence)
        assertEquals(old.history, migrated.history)
        assertEquals(migrated, ZndrflipsJson.decodeOrDefault(ZndrflipsJson.encode(migrated)))
    }

    @Test
    fun `DataStore repository persists state, notifies widget sync hook, and supports undo`() = runTest {
        val prefsFile = File(tempDir, "zndrflips_test.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { prefsFile },
        )

        var widgetSyncCount = 0
        val repo = ZndrflipsRepository(
            dataStore = dataStore,
            onStatePersisted = { widgetSyncCount++ },
        )

        val engine = CoinEngine(SequenceCoinRng(listOf(CoinSide.HEADS, CoinSide.HEADS)))

        val roll1 = (engine.flipSingle(CoinSide.HEADS, 0, ThumbResolutionMode.AUTO_WIN)
            as CoinEngine.SingleFlipOutcome.Resolved).detail
        repo.updateState { current ->
            ZndrflipsStateReducer.recordSingleRoll(current, roll1, FlipMode.QUICK, timestampEpochMs = 100L)
        }

        val roll2 = (engine.flipSingle(CoinSide.HEADS, 0, ThumbResolutionMode.AUTO_WIN)
            as CoinEngine.SingleFlipOutcome.Resolved).detail
        repo.updateState { current ->
            ZndrflipsStateReducer.recordSingleRoll(current, roll2, FlipMode.QUICK, timestampEpochMs = 200L)
        }

        val afterTwo = repo.currentState()
        assertEquals(2, afterTwo.turnWins)
        assertEquals(2, afterTwo.currentStreak)
        assertEquals(2L, afterTwo.flipSequence)
        assertEquals(2, afterTwo.history.size)
        assertEquals(2, widgetSyncCount)

        val afterUndo = repo.updateState { ZndrflipsStateReducer.undoLast(it) }
        assertEquals(1, afterUndo.turnWins)
        assertEquals(1, afterUndo.currentStreak)
        assertEquals(1, afterUndo.history.size)
        assertEquals(CoinSide.HEADS, afterUndo.lastResultSide)
        assertEquals(3, widgetSyncCount)

        val stats = CoinEngine.computeSessionStats(
            history = afterUndo.history,
            currentStreak = afterUndo.currentStreak,
            longestStreak = afterUndo.longestStreak,
        )
        assertEquals(1, stats.totalFlips)
        assertEquals(1, stats.totalWins)
        assertEquals(100.0, stats.winRatePercent, 0.01)

        val afterClear = repo.updateState { ZndrflipsStateReducer.clearHistory(it) }
        assertTrue(afterClear.history.isEmpty())
        assertFalse(afterClear.lastStreakBroken)
    }
}
