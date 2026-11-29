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
  fun mergeIdenticalItems_upgradesTierAndCracksAdjacentSealedCrates() {
    val initial = GameCatalog.initialState(1_000L)
    // Tiles 14 & 15 have cof_1; tiles 9 and 16 are sealed crates adjacent to 15!
    assertTrue(initial.tiles[9].sealedCrate)
    assertTrue(initial.tiles[16].sealedCrate)

    val merged = GameEngine.moveOrMerge(initial, fromIndex = 14, toIndex = 15, random = Random(1))

    assertNull(merged.tiles[14].itemId)
    assertEquals("cof_2", merged.tiles[15].itemId)
    assertFalse(merged.tiles[9].sealedCrate)
    assertFalse(merged.tiles[16].sealedCrate)
    assertTrue("cof_2" in merged.discoveredItemIds)
  }

  @Test
  fun mergeTwoLv1Generators_createsLv2Generator() {
    var state = GameCatalog.initialState(1_000L)
    val tiles = state.tiles.toMutableList()
    tiles[18] = BoardTile(18, itemId = "gen_coffee_1")
    state = state.copy(tiles = tiles)

    val upgraded = GameEngine.moveOrMerge(state, 18, 19, Random(1))
    assertEquals("gen_coffee_2", upgraded.tiles[19].itemId)
    assertNull(upgraded.tiles[18].itemId)
  }

  @Test
  fun mergeOntoCobwebbedTile_unlocksCobweb() {
    val initial = GameCatalog.initialState(1_000L)
    // Tile 11 is cobwebbed cof_3; tile 9 starts sealed with cof_2.
    val afterFirstMerge = GameEngine.moveOrMerge(initial, 14, 15, Random(1))
    // Now 9 is unsealed cof_2 and 15 is cof_2 -> merge 15 onto 9 -> cof_3, then merge onto 11!
    val withCof3 = GameEngine.moveOrMerge(afterFirstMerge, 15, 9, Random(1))
    assertEquals("cof_3", withCof3.tiles[9].itemId)

    val unlocked = GameEngine.moveOrMerge(withCof3, 9, 11, Random(1))
    assertFalse(unlocked.tiles[11].cobwebbed)
    assertEquals("cof_4", unlocked.tiles[11].itemId)
  }

  @Test
  fun doubleTapGenerator_spawnsItemAndConsumesEnergy() {
    val initial = GameCatalog.initialState(1_000L)
    val genIndex = 19 // gen_coffee_1
    val selected = GameEngine.tapTile(initial, genIndex, Random(42))
    assertEquals(genIndex, selected.selectedTileIndex)
    assertEquals(60, selected.energy)

    val spawned = GameEngine.tapTile(selected, genIndex, Random(42))
    assertEquals(59, spawned.energy)
    val beforeCount = initial.tiles.count { it.itemId != null }
    val afterCount = spawned.tiles.count { it.itemId != null }
    assertEquals(beforeCount + 1, afterCount)
  }

  @Test
  fun backpack_stashesAndRetrievesItems() {
    val initial = GameCatalog.initialState(1_000L).copy(selectedTileIndex = 14)
    val stashed = GameEngine.stashSelectedToBackpack(initial)
    assertNull(stashed.tiles[14].itemId)
    assertEquals(listOf("cof_1"), stashed.backpack)

    val retrieved = GameEngine.retrieveFromBackpack(stashed, 0)
    assertTrue(retrieved.backpack.isEmpty())
    assertTrue(retrieved.tiles.any { !it.isLocked && it.itemId == "cof_1" })
  }

  @Test
  fun bubble_canBeUnlockedWithGemsOrPoppedToCoin() {
    val base = GameCatalog.initialState(1_000L)
    val tiles = base.tiles.toMutableList()
    tiles[1] = BoardTile(1, itemId = "cof_4", bubbleGemCost = 8)
    tiles[2] = BoardTile(2, itemId = "sea_3", bubbleGemCost = 5)
    val withBubbles = base.copy(tiles = tiles, gems = 20)

    val unlocked = GameEngine.unlockBubbleWithGems(withBubbles, 1)
    assertFalse(unlocked.tiles[1].isBubble)
    assertEquals("cof_4", unlocked.tiles[1].itemId)
    assertEquals(12, unlocked.gems)

    val popped = GameEngine.popBubbleToCoin(unlocked, 2)
    assertFalse(popped.tiles[2].isBubble)
    assertEquals("coin_1", popped.tiles[2].itemId)
  }

  @Test
  fun deliverOrder_consumesItemsAndRewardsPlayer() {
    val initial = GameCatalog.initialState(1_000L)
    val withEspresso = GameEngine.moveOrMerge(initial, 14, 15, Random(1))
    val order1 = withEspresso.activeOrders.first()
    assertTrue(GameEngine.canFulfillOrder(withEspresso, order1))

    val afterDelivery = GameEngine.deliverOrder(withEspresso, order1.id)
    assertEquals(withEspresso.coins + order1.rewardCoins, afterDelivery.coins)
    assertEquals(withEspresso.stars + order1.rewardStars, afterDelivery.stars)
    assertEquals(1, afterDelivery.completedOrderCount)
  }

  @Test
  fun completeStoryTask_opensCutsceneThenStylePicker() {
    val start = GameCatalog.initialState(1_000L).copy(stars = 10)
    val done = GameEngine.completeRestorationTask(start, "task_1_1")
    assertEquals("task_1_1", done.activeDialogueTaskId)
    assertNull(done.pendingStyleTaskId)

    val afterDialogue = GameEngine.dismissDialogue(done)
    assertNull(afterDialogue.activeDialogueTaskId)
    assertEquals("task_1_1", afterDialogue.pendingStyleTaskId)

    val afterStyle = GameEngine.selectDecorStyle(afterDialogue, "task_1_1", 2)
    assertNull(afterStyle.pendingStyleTaskId)
    assertEquals(2, afterStyle.decorChoices["task_1_1"])
  }

  @Test
  fun codecRoundTrip_preservesCratesBackpackGemsAndDecor() {
    var state = GameCatalog.initialState(10_000L)
    state = GameEngine.moveOrMerge(state, 14, 15, Random(1))
    state = state.copy(selectedTileIndex = 20)
    state = GameEngine.stashSelectedToBackpack(state)
    state = GameEngine.completeRestorationTask(state, "task_1_1")
    state = GameEngine.dismissDialogue(state)
    state = GameEngine.selectDecorStyle(state, "task_1_1", 1)

    val encoded = GameStateCodec.encode(state)
    val decoded = GameStateCodec.decode(encoded)

    assertNotNull(decoded)
    assertEquals(state.coins, decoded!!.coins)
    assertEquals(state.gems, decoded.gems)
    assertEquals(state.stars, decoded.stars)
    assertEquals(state.backpack, decoded.backpack)
    assertEquals(state.decorChoices, decoded.decorChoices)
    assertEquals(state.tiles, decoded.tiles)
  }
}
