package com.example.echoesmanor.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {
  @Test
  fun mergeIdenticalItems_upgradesTierAndDiscoversItem() {
    val initial = GameCatalog.initialState(1_000L)
    // Tiles 14 and 15 both start with "bot_1"
    val merged = GameEngine.moveOrMerge(initial, fromIndex = 14, toIndex = 15)

    assertNull(merged.tiles[14].itemId)
    assertEquals("bot_2", merged.tiles[15].itemId)
    assertTrue("bot_2" in merged.discoveredItemIds)
    assertEquals(1, merged.mergeCounter)
  }

  @Test
  fun mergeOntoCobwebbedTile_unlocksCobweb() {
    val initial = GameCatalog.initialState(1_000L)
    // Tile 7 is cobwebbed "bot_2". Merge 14+15 -> bot_2 at 15, then merge 15 -> 7!
    val step1 = GameEngine.moveOrMerge(initial, 14, 15)
    assertTrue(step1.tiles[7].cobwebbed)

    val step2 = GameEngine.moveOrMerge(step1, 15, 7)
    assertFalse(step2.tiles[7].cobwebbed)
    assertEquals("bot_3", step2.tiles[7].itemId)
  }

  @Test
  fun cannotMoveCobwebbedTileDirectly() {
    val initial = GameCatalog.initialState(1_000L)
    val unchanged = GameEngine.moveOrMerge(initial, fromIndex = 7, toIndex = 8)
    assertTrue(unchanged.tiles[7].cobwebbed)
    assertEquals("bot_2", unchanged.tiles[7].itemId)
    assertNull(unchanged.tiles[8].itemId)
  }

  @Test
  fun doubleTapGenerator_spawnsItemAndConsumesEnergy() {
    val initial = GameCatalog.initialState(1_000L)
    val genIndex = 19 // gen_botany
    val selected = GameEngine.tapTile(initial, genIndex, Random(42))
    assertEquals(genIndex, selected.selectedTileIndex)
    assertEquals(50, selected.energy)

    val spawned = GameEngine.tapTile(selected, genIndex, Random(42))
    assertEquals(49, spawned.energy)
    val nonEmptyBefore = initial.tiles.count { it.itemId != null }
    val nonEmptyAfter = spawned.tiles.count { it.itemId != null }
    assertEquals(nonEmptyBefore + 1, nonEmptyAfter)
  }

  @Test
  fun deliverOrder_consumesItemsAwardsCoinsStarsAndReplacesOrder() {
    val initial = GameCatalog.initialState(1_000L)
    // Order 1 requires "bot_2". Merge 14 + 15 -> bot_2 at 15.
    val withBot2 = GameEngine.moveOrMerge(initial, 14, 15)
    val order1 = withBot2.activeOrders.first()
    assertTrue(GameEngine.canFulfillOrder(withBot2, order1))

    val afterDelivery = GameEngine.deliverOrder(withBot2, order1.id)
    assertNull(afterDelivery.tiles[15].itemId)
    assertEquals(withBot2.coins + order1.rewardCoins, afterDelivery.coins)
    assertEquals(withBot2.stars + order1.rewardStars, afterDelivery.stars)
    assertEquals(1, afterDelivery.completedOrderCount)
    assertTrue(afterDelivery.activeOrders.none { it.id == order1.id })
  }

  @Test
  fun completeStoryChapter1_unlocksKitchenGenerator() {
    var state = GameCatalog.initialState(1_000L).copy(stars = 10)
    state = GameEngine.completeRestorationTask(state, "task_1_1")
    assertEquals("task_1_1", state.activeDialogueTaskId)
    state = GameEngine.dismissDialogue(state)

    state = GameEngine.completeRestorationTask(state, "task_1_2")
    state = GameEngine.dismissDialogue(state)

    state = GameEngine.completeRestorationTask(state, "task_1_3", Random(1))
    assertTrue("task_1_3" in state.completedTaskIds)
    assertTrue(state.tiles.any { it.itemId == "gen_kitchen" })
  }

  @Test
  fun codecRoundTrip_preservesBoardResourcesAndTasks() {
    var state = GameCatalog.initialState(10_000L)
    state = GameEngine.moveOrMerge(state, 14, 15)
    state = GameEngine.completeRestorationTask(state, "task_1_1")
    state = GameEngine.toggleLanguage(state)

    val encoded = GameStateCodec.encode(state)
    val decoded = GameStateCodec.decode(encoded)

    assertNotNull(decoded)
    assertEquals(state.coins, decoded!!.coins)
    assertEquals(state.stars, decoded.stars)
    assertEquals(state.energy, decoded.energy)
    assertEquals(state.completedTaskIds, decoded.completedTaskIds)
    assertEquals(state.tiles, decoded.tiles)
    assertEquals(state.language, decoded.language)
  }

  @Test
  fun energyRegen_regeneratesOnePerInterval() {
    val initial = GameCatalog.initialState(1_000L).copy(energy = 10, lastEnergyTickMs = 1_000L)
    val later = GameEngine.tickEnergy(initial, 1_000L + 3 * GameState.ENERGY_REGEN_INTERVAL_MS + 5_000L)
    assertEquals(13, later.energy)
  }
}
