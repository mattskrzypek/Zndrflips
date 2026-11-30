package ca.skrzypek.zndrflips.play.ui

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import ca.skrzypek.zndrflips.play.data.ZndrflipsRepository
import ca.skrzypek.zndrflips.play.domain.FlipMode
import ca.skrzypek.zndrflips.play.domain.CoinEngine
import ca.skrzypek.zndrflips.play.domain.CoinSide
import ca.skrzypek.zndrflips.play.domain.CombatTriggerState
import ca.skrzypek.zndrflips.play.domain.SequenceCoinRng
import ca.skrzypek.zndrflips.play.domain.ThumbResolutionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class CoinViewModelTest {

    @TempDir
    lateinit var tempDir: File

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private suspend fun CoinViewModel.awaitState(predicate: (CoinUiState) -> Boolean): CoinUiState =
        withTimeout(5_000L) {
            uiState.first(predicate)
        }

    @Test
    fun `2x combat trigger in auto-chain pauses at priority window between Trigger 1 and Trigger 2`() =
        runTest(testDispatcher) {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { File(tempDir, "combat_auto.preferences_pb") },
            )
            val repo = ZndrflipsRepository(dataStore)
            // Trigger 1: H, H, T (2 wins then loss)
            // Trigger 2: H, H, H, T (3 wins then loss)
            val rng = SequenceCoinRng(
                listOf(
                    CoinSide.HEADS, CoinSide.HEADS, CoinSide.TAILS,
                    CoinSide.HEADS, CoinSide.HEADS, CoinSide.HEADS, CoinSide.TAILS,
                )
            )
            val vm = CoinViewModel(repo, CoinEngine(rng), testDispatcher, clock = { 10_000L })

            vm.setChainAutoRun(true)
            vm.awaitState { it.persisted.chainAutoRun }

            // Start 2x Combat Trigger -> Trigger 1 runs and MUST pause on PriorityWindow
            vm.startTwoXCombatTrigger()
            val stateAfterT1 = vm.awaitState { it.combatTriggerState is CombatTriggerState.PriorityWindow }

            val priority = stateAfterT1.combatTriggerState as CombatTriggerState.PriorityWindow
            assertEquals(2, priority.trigger1Wins)
            assertEquals(2, priority.turnWinsSoFar)
            assertEquals(2, stateAfterT1.persisted.turnWins)
            assertEquals(3, rng.invocations, "Trigger 2 must NOT run until player passes priority")

            // Player taps Run Trigger 2
            vm.startCombatTrigger2()
            val stateAfterT2 = vm.awaitState { it.combatTriggerState is CombatTriggerState.Completed }

            val completed = stateAfterT2.combatTriggerState as CombatTriggerState.Completed
            assertEquals(2, completed.trigger1Wins)
            assertEquals(3, completed.trigger2Wins)
            assertEquals(5, stateAfterT2.persisted.turnWins)
            assertEquals(5, stateAfterT2.zndrspltDraws)
            // Base 3/3 with 5 wins -> 3 * 32 = 96 / 96
            assertEquals("96 / 96", stateAfterT2.okaunPtFormatted)
            assertEquals(7, rng.invocations)

            // Both triggers recorded with distinct trigger indices under same groupId
            val history = stateAfterT2.persisted.history
            assertEquals(2, history.size)
            assertEquals(2, history[0].chainTriggerIndex)
            assertEquals(1, history[1].chainTriggerIndex)
            assertEquals(history[0].groupId, history[1].groupId)
        }

    @Test
    fun `2x combat trigger in step-by-step manual choice lets player deliberately stop Trigger 1`() =
        runTest(testDispatcher) {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { File(tempDir, "combat_manual.preferences_pb") },
            )
            val repo = ZndrflipsRepository(dataStore)
            // 1 Thumb (2 coins per flip):
            // Trigger 1 Flip 1: H, T -> player picks H (win)
            // Trigger 1 Flip 2: H, T -> player deliberately picks T (loss) to avoid decking out -> Priority Window!
            // Trigger 2 Flip 1: T, T -> player picks T (loss) -> Completed!
            val rng = SequenceCoinRng(
                listOf(
                    CoinSide.HEADS, CoinSide.TAILS,
                    CoinSide.HEADS, CoinSide.TAILS,
                    CoinSide.TAILS, CoinSide.TAILS,
                )
            )
            val vm = CoinViewModel(repo, CoinEngine(rng), testDispatcher, clock = { 20_000L })

            vm.setThumbs(1)
            vm.setThumbResolutionMode(ThumbResolutionMode.MANUAL_CHOICE)
            vm.setChainAutoRun(false)
            vm.awaitState {
                it.persisted.thumbs == 1 &&
                    it.persisted.thumbResolutionMode == ThumbResolutionMode.MANUAL_CHOICE
            }

            vm.startTwoXCombatTrigger()
            val firstPause = vm.awaitState { it.pendingManualChoice != null }
            assertNotNull(firstPause.pendingManualChoice)
            assertTrue(firstPause.combatTriggerState is CombatTriggerState.Trigger1Active)

            // Pick index 0 (HEADS = win)
            vm.resolveManualChoiceByIndex(0)
            val afterWin = vm.awaitState {
                it.pendingManualChoice == null &&
                    (it.combatTriggerState as? CombatTriggerState.Trigger1Active)?.trigger1Wins == 1
            }
            assertNull(afterWin.pendingManualChoice)

            // Flip again in Trigger 1
            vm.triggerPrimaryFlip()
            vm.awaitState { it.pendingManualChoice != null }

            // Deliberately pick index 1 (TAILS = loss) to stop Trigger 1 and enter Priority Window
            vm.resolveManualChoiceByIndex(1)
            val afterIntentionalLoss = vm.awaitState {
                it.combatTriggerState is CombatTriggerState.PriorityWindow
            }
            val priority = afterIntentionalLoss.combatTriggerState as CombatTriggerState.PriorityWindow
            assertEquals(1, priority.trigger1Wins)
            assertEquals(1, afterIntentionalLoss.persisted.turnWins)

            // Advance into Trigger 2
            vm.triggerPrimaryFlip()
            vm.awaitState { it.pendingManualChoice != null }
            vm.resolveManualChoiceByIndex(0)
            val finished = vm.awaitState { it.combatTriggerState is CombatTriggerState.Completed }

            val done = finished.combatTriggerState as CombatTriggerState.Completed
            assertEquals(1, done.trigger1Wins)
            assertEquals(0, done.trigger2Wins)
        }

    @Test
    fun `manual batch keeps each selected coin then records the batch once`() = runTest(testDispatcher) {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(tempDir, "manual_batch.preferences_pb") })
        val repo = ZndrflipsRepository(store)
        repo.updateState { it.copy(flipMode = FlipMode.BATCH, batchCount = 2, thumbs = 1,
            thumbResolutionMode = ThumbResolutionMode.MANUAL_CHOICE) }
        val rng = SequenceCoinRng(listOf(CoinSide.HEADS, CoinSide.TAILS, CoinSide.HEADS, CoinSide.TAILS))
        val vm = CoinViewModel(repo, CoinEngine(rng), testDispatcher) { 300L }
        vm.triggerPrimaryFlip()
        vm.awaitState { it.batchChoiceNumber == 1 }
        vm.resolveManualChoiceByIndex(1)
        vm.awaitState { it.batchChoiceNumber == 2 }
        assertTrue(repo.currentState().history.isEmpty())
        vm.resolveManualChoiceByIndex(0)
        val done = vm.awaitState { it.lastBatchSummary != null && it.persisted.flipSequence == 2L }
        val record = done.persisted.history.single()
        assertEquals(ThumbResolutionMode.MANUAL_CHOICE, record.resolutionMode)
        assertEquals(listOf(false, true), record.rolls.map { it.won })
        assertEquals(1, done.persisted.turnWins)
        vm.undoLast()
        val undone = vm.awaitState { it.persisted.history.isEmpty() && it.lastBatchSummary == null }
        assertEquals(0, undone.persisted.longestStreak)
    }

    @Test
    fun `combat stays in the first trigger when an auto-chain page has no loss`() = runTest(testDispatcher) {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope,
            produceFile = { File(tempDir, "long_combat.preferences_pb") })
        val repo = ZndrflipsRepository(store)
        repo.updateState { it.copy(chainAutoRun = true) }
        val limit = CoinEngine.AUTO_CHAIN_SAFETY_CAP
        val rng = SequenceCoinRng(List(limit) { CoinSide.HEADS } + CoinSide.TAILS)
        val vm = CoinViewModel(repo, CoinEngine(rng), testDispatcher) { 450L }
        vm.startTwoXCombatTrigger()
        vm.awaitState { (it.combatTriggerState as? CombatTriggerState.Trigger1Active)?.trigger1Wins == limit }
        assertEquals(limit, rng.invocations)
        vm.triggerPrimaryFlip()
        val paused = vm.awaitState { it.combatTriggerState is CombatTriggerState.PriorityWindow }
        assertEquals(limit + 1L, paused.persisted.flipSequence)
        assertEquals(1, paused.persisted.history.map { it.groupId }.distinct().size)
        vm.undoLast()
        vm.awaitState { it.persisted.history.size == 1 }
        vm.undoLast()
        val empty = vm.awaitState { it.persisted.history.isEmpty() }
        assertEquals(0, empty.persisted.turnWins)
        assertEquals(0, empty.persisted.longestStreak)
    }

    @Test
    fun `resetTurn clears Okaun turn buffs and resetAll restores defaults while keeping settings`() =
        runTest(testDispatcher) {
            val store = PreferenceDataStoreFactory.create(
                scope = backgroundScope,
                produceFile = { File(tempDir, "reset_all.preferences_pb") },
            )
            val repo = ZndrflipsRepository(store)
            val rng = SequenceCoinRng(listOf(CoinSide.HEADS, CoinSide.HEADS))
            val vm = CoinViewModel(repo, CoinEngine(rng), testDispatcher) { 500L }

            vm.toggleSoundMuted()
            vm.setThumbs(2)
            vm.triggerPrimaryFlip()
            vm.awaitState { it.persisted.turnWins == 1 && it.persisted.flipSequence == 1L }

            vm.updateOkaunStats(
                basePower = 4,
                baseToughness = 4,
                turnPowerBuff = 3,
                turnToughnessBuff = 0,
                buffBeforeDoubling = false,
            )
            val buffed = vm.awaitState { it.persisted.okaunTurnPowerBuff == 3 }
            // Base 4/4 doubled once = 8/8, plus +3/+0 = 11 / 8
            assertEquals("11 / 8", buffed.okaunPtFormatted)

            vm.resetTurn()
            val afterTurn = vm.awaitState { it.persisted.turnNumber == 2 }
            assertEquals(0, afterTurn.persisted.turnWins)
            assertEquals(0, afterTurn.persisted.okaunTurnPowerBuff)
            assertEquals(0, afterTurn.persisted.okaunTurnToughnessBuff)
            assertEquals("4 / 4", afterTurn.okaunPtFormatted)

            vm.resetAll()
            val reset = vm.awaitState { it.persisted.turnNumber == 1 && it.persisted.flipSequence == 0L }
            assertTrue(reset.persisted.history.isEmpty())
            assertEquals(0, reset.persisted.thumbs)
            assertEquals(3, reset.persisted.okaunBasePower)
            assertEquals(3, reset.persisted.okaunBaseToughness)
            assertEquals("3 / 3", reset.okaunPtFormatted)
            assertTrue(reset.persisted.settings.soundMuted, "Display & audio settings should be preserved")
        }
}
