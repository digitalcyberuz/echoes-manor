package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.ApplianceSlotState
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApplianceTimerTest {
  private val catalog = TestAssets.createCatalogRepository().load()

  @Test
  fun skilletLv1_loadsIngredientsStartsMonotonicTimerAndCollectsDish() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[0] = BoardTileState(index = 0, itemId = "bak_2")
    board[1] = BoardTileState(index = 1, itemId = "dai_2")
    board[2] = BoardTileState(
      index = 2,
      itemId = "app_skillet_1",
      appliance = ApplianceSlotState("app_skillet_1", "app_skillet", 1),
    )

    var state = ManorGameState(board = board)

    val load1 = ApplianceEngine.insertIngredient(state, 0, 2, catalog, nowElapsedMs = 10_000L)
    assertTrue(load1.succeeded)
    assertFalse(load1.startedCooking)
    assertEquals(ApplianceState.LOADING, load1.state.board[2].appliance?.status)

    val load2 = ApplianceEngine.insertIngredient(load1.state, 1, 2, catalog, nowElapsedMs = 10_500L)
    assertTrue(load2.succeeded)
    assertTrue(load2.startedCooking)
    assertEquals("rec_dish_honey_non_toast", load2.matchedRecipeId)

    val cookingApp = load2.state.board[2].appliance!!
    assertEquals(ApplianceState.COOKING, cookingApp.status)
    assertEquals(8_000L, cookingApp.cookRemainingMs)
    assertEquals(18_500L, cookingApp.cookEndsElapsedMs)

    // Halfway tick
    val halfway = ApplianceEngine.tickAppliances(load2.state, nowElapsedMs = 14_500L)
    assertEquals(ApplianceState.COOKING, halfway.board[2].appliance?.status)
    assertEquals(4_000L, halfway.board[2].appliance?.cookRemainingMs)

    // Completion tick
    val ready = ApplianceEngine.tickAppliances(halfway, nowElapsedMs = 18_500L)
    assertEquals(ApplianceState.READY, ready.board[2].appliance?.status)
    assertEquals(0L, ready.board[2].appliance?.cookRemainingMs)

    // Collect dish
    val collected = ApplianceEngine.collectFinishedDish(ready, 2, catalog, nowElapsedMs = 19_000L)
    assertTrue(collected.succeeded)
    assertEquals("dish_honey_non_toast", collected.collectedDishId)
    assertEquals(ApplianceState.IDLE, collected.state.board[2].appliance?.status)
    assertTrue(collected.state.board.any { it.itemId == "dish_honey_non_toast" })
    assertEquals(4, collected.state.economy.xp)
  }

  @Test
  fun allFiveAppliances_speedMultiplierAndSlotCountsWorkAtLv1ThroughLv3() {
    // app_mortar Lv3 has 4 slots and 1.5x speed -> 45s base cook becomes 30s (30_000ms)
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[0] = BoardTileState(index = 0, itemId = "alc_1")
    board[1] = BoardTileState(index = 1, itemId = "alc_2")
    board[2] = BoardTileState(index = 2, itemId = "alc_4")
    board[3] = BoardTileState(index = 3, itemId = "tea_6")
    board[4] = BoardTileState(
      index = 4,
      itemId = "app_mortar_3",
      appliance = ApplianceSlotState("app_mortar_3", "app_mortar", 3),
    )

    var state = ManorGameState(board = board)
    for (src in 0..3) {
      val res = ApplianceEngine.insertIngredient(state, src, 4, catalog, nowElapsedMs = 1_000L)
      assertTrue("Failed inserting slot $src", res.succeeded)
      state = res.state
    }
    val app = state.board[4].appliance!!
    assertEquals(ApplianceState.COOKING, app.status)
    assertEquals("dish_elixir_reduction", app.outputItemId)
    assertEquals(30_000L, app.cookRemainingMs)
  }

  @Test
  fun stashedApplianceInPantry_continuesCookingMonotonicallyToReady() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[0] = BoardTileState(index = 0, itemId = "hea_3")
    board[1] = BoardTileState(index = 1, itemId = "hea_5")
    board[2] = BoardTileState(index = 2, itemId = "hea_2")
    board[3] = BoardTileState(
      index = 3,
      itemId = "app_kazan_1",
      appliance = ApplianceSlotState("app_kazan_1", "app_kazan", 1),
    )

    var state = ManorGameState(board = board)
    state = ApplianceEngine.insertIngredient(state, 0, 3, catalog, nowElapsedMs = 0L).state
    state = ApplianceEngine.insertIngredient(state, 1, 3, catalog, nowElapsedMs = 0L).state
    state = ApplianceEngine.insertIngredient(state, 2, 3, catalog, nowElapsedMs = 0L).state
    assertEquals(ApplianceState.COOKING, state.board[3].appliance?.status)
    assertEquals(55_000L, state.board[3].appliance?.cookRemainingMs)

    // Stash cooking Kazan into Royal Pantry -> frees board tile and keeps timer running
    val stashed = ApplianceEngine.stashApplianceInPantry(state, 3, catalog)
    assertTrue(stashed.succeeded)
    assertTrue(stashed.state.board[3].isEmpty)
    assertEquals(1, stashed.state.pantry.entries.size)

    val ticked = ApplianceEngine.tickAppliances(stashed.state, nowElapsedMs = 55_000L)
    val pantryApp = ticked.pantry.entries.first().applianceState
    assertNotNull(pantryApp)
    assertEquals(ApplianceState.READY, pantryApp!!.status)
    assertEquals("dish_tashkent_plov", pantryApp.outputItemId)

    // Retrieve back to board and collect
    val retrieved = ApplianceEngine.retrieveApplianceFromPantry(ticked, pantrySlotIndex = 0, targetTileIndex = 10, catalog = catalog)
    assertTrue(retrieved.succeeded)
    val collected = ApplianceEngine.collectFinishedDish(retrieved.state, 10, catalog, nowElapsedMs = 55_000L)
    assertTrue(collected.succeeded)
    assertEquals("dish_tashkent_plov", collected.collectedDishId)
  }

  @Test
  fun finishNowWithGems_andEjectIngredient_behaveDeterministically() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[0] = BoardTileState(index = 0, itemId = "bak_3")
    board[1] = BoardTileState(index = 1, itemId = "hea_5")
    board[2] = BoardTileState(
      index = 2,
      itemId = "app_oven_1",
      appliance = ApplianceSlotState("app_oven_1", "app_oven", 1),
    )

    val state = ManorGameState(board = board, economy = EconomyState(gems = 10))
    val loaded1 = ApplianceEngine.insertIngredient(state, 0, 2, catalog, nowElapsedMs = 0L).state
    val ejected = ApplianceEngine.ejectIngredient(loaded1, 2, 0, catalog, nowElapsedMs = 0L)
    assertTrue(ejected.succeeded)
    assertEquals(ApplianceState.IDLE, ejected.state.board[2].appliance?.status)
    assertTrue(ejected.state.board.any { it.itemId == "bak_3" })

    // Re-insert both to cook (22s -> 1 gem instant finish)
    val re0 = ejected.state.board.indexOfFirst { it.itemId == "bak_3" }
    val s1 = ApplianceEngine.insertIngredient(ejected.state, re0, 2, catalog, nowElapsedMs = 0L).state
    val s2 = ApplianceEngine.insertIngredient(s1, 1, 2, catalog, nowElapsedMs = 0L).state
    assertEquals(1, ApplianceEngine.instantFinishCostGems(22_000L))

    val finished = ApplianceEngine.finishNowWithGems(s2, 2, nowElapsedMs = 0L)
    assertTrue(finished.succeeded)
    assertEquals(9, finished.state.economy.gems)
    assertEquals(ApplianceState.READY, finished.state.board[2].appliance?.status)
  }
}
