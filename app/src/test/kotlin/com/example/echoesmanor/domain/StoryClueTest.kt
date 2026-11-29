package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryClueTest {
  private val catalog = TestAssets.createCatalogRepository().load()

  @Test
  fun fullSeason1Simulation_all90TasksCompleteWithZeroDeadlocksAnd2CarryOverStars() {
    var state = ManorGameState(
      board = BoardEngine.createStarterBoard(catalog, 0L),
      economy = EconomyState(coins = 19_700, stars = 0, energy = 100, maxEnergy = 100),
    )

    val days = catalog.wingsCatalog.days.sortedBy { it.day }
    for (dayDef in days) {
      // Simulate earning the day's 2 Evidence Orders (2 * 2 = 4 Stars)
      state = state.copy(
        economy = state.economy.copy(
          stars = state.economy.stars + (dayDef.evidenceOrderCount * dayDef.evidenceOrderStarsEach),
        ),
      )

      val dayTasks = dayDef.taskIds.map { catalog.tasksById.getValue(it) }
      for (task in dayTasks) {
        assertTrue("Task ${task.id} should be available", StoryEngine.isTaskAvailable(state, task.id, catalog))
        val res = StoryEngine.completeTask(state, task.id, catalog, nowElapsedMs = 1_000L)
        assertTrue("Task ${task.id} failed: ${res.failureReason}", res.succeeded)
        state = res.state
      }
      assertTrue("Day ${dayDef.day} chest should be claimed", dayDef.day in state.claimedDayChestDays)
    }

    assertEquals(90, state.completedTaskIds.size)
    // 180 stars earned - 178 spent = 2 carry-over stars
    assertEquals(2, state.economy.stars)
    // Wing 3 T54 grants +1 permanent bonus pantry slot (5 base + 1 = 6)
    assertEquals(6, state.pantry.totalCapacity)
    // All 12 clues unlocked across Season 1 tasks + evidence
    assertTrue("clue_seal" in state.clueState.discoveredClueIds)
    assertTrue("clue_will_seal" in state.clueState.discoveredClueIds)
  }

  @Test
  fun decorSelectionDialogueAffinityAndClueDeductions_workEndToEnd() {
    var state = ManorGameState(
      board = BoardEngine.createStarterBoard(catalog, 0L),
      economy = EconomyState(coins = 1_000, stars = 20, gems = 0),
    )

    // Select Wing 1 decor style
    val styleRes = StoryEngine.selectDecorStyle(state, wingIndex = 1, styleIndex = 1, catalog = catalog)
    assertTrue(styleRes.succeeded)
    assertEquals(1, styleRes.state.decorChoices[1])
    state = styleRes.state

    // Complete T02 (discovers clue_seal) and T04 (discovers clue_samovar_shard, which links to clue_seal)
    state = StoryEngine.completeTask(state, "T01", catalog, 0L).state
    state = StoryEngine.completeTask(state, "T02", catalog, 0L).state
    state = StoryEngine.completeTask(state, "T03", catalog, 0L).state
    state = StoryEngine.completeTask(state, "T04", catalog, 0L).state

    assertTrue("clue_seal" in state.clueState.discoveredClueIds)
    assertTrue("clue_samovar_shard" in state.clueState.discoveredClueIds)

    // Cannot claim deduction before pinning
    assertFalse(StoryEngine.claimClueDeduction(state, "clue_seal", catalog, 0L).succeeded)

    val pinned = StoryEngine.pinClue(state, "clue_seal", catalog)
    assertTrue(pinned.succeeded)
    val deduction = StoryEngine.claimClueDeduction(pinned.state, "clue_seal", catalog, 0L)
    assertTrue(deduction.succeeded)
    // 5 gems from Lv2 Royal Chest (105 XP across T01..T04) + 10 gems from clue deduction
    assertEquals(15, deduction.state.economy.gems)
    assertTrue(deduction.state.board.any { it.itemId == "energy_3" })

    // Advance to T08 (dialogue choices on beat 1)
    state = deduction.state
    state = StoryEngine.completeTask(state, "T05", catalog, 0L).state
    state = StoryEngine.completeTask(state, "T06", catalog, 0L).state
    state = StoryEngine.completeTask(state, "T07", catalog, 0L).state
    state = StoryEngine.completeTask(state, "T08", catalog, 0L).state

    val choiceRes = StoryEngine.chooseDialogueOption(state, "T08", beatIndex = 1, choiceIndex = 1, catalog = catalog)
    assertTrue(choiceRes.succeeded)
    assertEquals(1, choiceRes.state.clueState.dialogueChoiceSelections["T08:1"])
    assertEquals(15, choiceRes.state.clueState.characterAffinity["nigora"])
  }
}
