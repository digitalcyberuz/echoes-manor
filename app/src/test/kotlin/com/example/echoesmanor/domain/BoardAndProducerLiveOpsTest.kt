package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.LiveOpsState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BoardAndProducerLiveOpsTest {
  private val catalog = TestAssets.createCatalogRepository().load()

  @Test
  fun starterBoard_matchesCanonicalLayoutAndSupportsMergeCrackCobwebBubbleSell() {
    val starter = BoardEngine.createStarterBoard(catalog, 0L)
    assertEquals(49, starter.size)
    assertEquals(20, starter.count { it.isEmpty })
    assertEquals(10, starter.count { it.cobwebbed })
    assertEquals(10, starter.count { it.crateHitsRemaining == 1 })
    assertEquals(4, starter.count { it.crateHitsRemaining == 2 })

    var state = ManorGameState(board = starter, economy = EconomyState(gems = 50))
    // Merge bak_1 (23) onto bak_1 (25) -> bak_2 at 25
    val merge1 = BoardEngine.moveOrMerge(state, 23, 25, catalog, nowElapsedMs = 1_000L, random = Random(1L))
    assertTrue(merge1.succeeded)
    assertEquals("bak_2", merge1.mergedResultItemId)
    state = merge1.state

    // Merge bak_2 (25) onto cobwebbed bak_2 (41) -> clears cobweb + merges to bak_3 + cracks adjacent crate at 34!
    val cobwebMerge = BoardEngine.moveOrMerge(state, 25, 41, catalog, nowElapsedMs = 2_000L, random = Random(1L))
    assertTrue(cobwebMerge.succeeded)
    assertTrue(cobwebMerge.wasCobwebCleared)
    assertEquals("bak_3", cobwebMerge.mergedResultItemId)
    assertFalse(cobwebMerge.state.board[41].cobwebbed)
    assertEquals(0, cobwebMerge.state.board[34].crateHitsRemaining) // CRATE_1 cracked open

    // Protected generator cannot be sold, regular item can be sold
    assertFalse(BoardEngine.sellItem(cobwebMerge.state, 24, catalog).succeeded)
    val sellBak3 = BoardEngine.sellItem(cobwebMerge.state, 41, catalog)
    assertTrue(sellBak3.succeeded)
    assertEquals(5, sellBak3.soldCoins)
    assertEquals(65, sellBak3.state.economy.coins)
  }

  @Test
  fun timedBubble_unlocksWithGemsOrAutoPopsToCoin1After90Seconds() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[10] = BoardTileState(
      index = 10,
      itemId = "bak_4",
      bubbleGemCost = 8,
      bubbleExpiresElapsedMs = 91_000L,
      bubbleRemainingMs = 90_000L,
    )
    board[11] = BoardTileState(
      index = 11,
      itemId = "bak_4",
      bubbleGemCost = 8,
      bubbleExpiresElapsedMs = 91_000L,
      bubbleRemainingMs = 90_000L,
    )
    val state = ManorGameState(board = board, economy = EconomyState(gems = 20))

    // Unlock tile 10 with gems
    val unlocked = BoardEngine.unlockBubbleWithGems(state, 10, catalog)
    assertTrue(unlocked.succeeded)
    assertFalse(unlocked.state.board[10].isBubble)
    assertEquals("bak_4", unlocked.state.board[10].itemId)
    assertEquals(12, unlocked.state.economy.gems)

    // Let tile 11 expire at t = 91_000L -> auto-pops to coin_1
    val ticked = BoardEngine.tickBubbles(unlocked.state, nowElapsedMs = 91_000L)
    assertFalse(ticked.board[11].isBubble)
    assertEquals("coin_1", ticked.board[11].itemId)
  }

  @Test
  fun producerChargePoolCooldownPassiveSpawnerAndWorkshopDrawer_workCorrectly() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[24] = BoardTileState(index = 24, itemId = "gen_pantry_1", genCharges = 1)
    board[25] = BoardTileState(index = 25, itemId = "gen_pantry_1", genCharges = 8)
    board[26] = BoardTileState(index = 26, itemId = "gen_pantry_1", genCharges = 8)
    board[0] = BoardEngine.createUnlockedTile(0, "pass_pomegranate_1", catalog, nowElapsedMs = 0L)

    var state = ManorGameState(board = board, economy = EconomyState(energy = 100, gems = 20))

    // Tap depleted-last-charge generator -> starts 720s cooldown
    val tap = ProducerEngine.tapGenerator(state, 24, catalog, nowElapsedMs = 1_000L, random = Random(5L))
    assertTrue(tap.succeeded)
    assertEquals(0, tap.state.board[24].genCharges)
    assertEquals(721_000L, tap.state.board[24].genCooldownEndsElapsedMs)

    // Cannot tap while recharging
    assertFalse(ProducerEngine.tapGenerator(tap.state, 24, catalog, nowElapsedMs = 2_000L).succeeded)

    // Gem skip restores full charges (720s / 180s = 4 gems)
    val skipped = ProducerEngine.skipGeneratorCooldownWithGems(tap.state, 24, catalog, nowElapsedMs = 1_000L)
    assertTrue(skipped.succeeded)
    assertEquals(8, skipped.state.board[24].genCharges)
    assertEquals(16, skipped.state.economy.gems)

    // Passive spawner ticks 25 minutes (1,500,000ms) -> auto-ejects into adjacent 8-neighbor tile
    val afterPassive = ProducerEngine.tickProducers(skipped.state, catalog, nowElapsedMs = 1_500_000L, random = Random(7L))
    val adjacentDrop = BoardEngine.allNeighbors8(0).firstOrNull { afterPassive.board[it].itemId != null }
    assertNotNull(adjacentDrop)

    // Workshop Drawer stash + merge Lv1 parts into Lv2
    val s1 = ProducerEngine.stashPartInDrawer(afterPassive, 25, catalog).state
    val s2 = ProducerEngine.stashPartInDrawer(s1, 26, catalog).state
    assertEquals(listOf("gen_pantry_1", "gen_pantry_1"), s2.workshopDrawer.partItemIds)
    val merged = ProducerEngine.mergePartsInDrawer(s2, 0, 1, catalog)
    assertTrue(merged.succeeded)
    assertEquals(listOf("gen_pantry_2"), merged.state.workshopDrawer.partItemIds)
  }

  @Test
  fun liveOps_decreesAlbumDuplicateVaultAndRoyalPass_functionCleanly() {
    var state = ManorGameState(
      board = BoardEngine.createStarterBoard(catalog, 0L),
      liveOps = LiveOpsState(
        decreeProgress = mapOf(
          "decree_merge" to 25,
          "decree_cook" to 3,
          "decree_orders" to 5,
          "decree_treasury" to 2,
          "decree_tasks" to 2,
        ),
        albumDuplicateStars = 150,
      ),
    )

    // Claim all 5 daily decrees and the bonus chest
    for (decree in catalog.albumLiveOps.dailyDecrees) {
      val res = LiveOpsEngine.claimDailyDecree(state, decree.id, catalog, 0L, Random(1L))
      assertTrue("Decree ${decree.id} should be claimable", res.succeeded)
      state = res.state
    }
    val bonusRes = LiveOpsEngine.claimDailyDecreeBonusChest(state, catalog, Random(1L))
    assertTrue(bonusRes.succeeded)
    state = bonusRes.state
    assertTrue(state.liveOps.royalPassSeals >= 350) // 5*50 + 100

    // Claim Free Royal Pass Tier 1
    val passClaim = LiveOpsEngine.claimPassReward(state, tier = 1, isPremium = false, catalog = catalog, nowElapsedMs = 0L)
    assertTrue(passClaim.succeeded)
    state = passClaim.state

    // Activate Premium Royal Pass -> +2 temporary seasonal pantry slots
    state = LiveOpsEngine.activateRoyalPassPremium(state, catalog)
    assertEquals(7, state.pantry.totalCapacity) // 5 base + 2 seasonal

    // Exchange 150 duplicate stars in Card Album Vault
    val vaultRes = LiveOpsEngine.exchangeDuplicateStars(state, 150, catalog, Random(2L))
    assertTrue(vaultRes.succeeded)
    assertEquals(0, vaultRes.state.liveOps.albumDuplicateStars)
    assertTrue(vaultRes.drawnCardIds.isNotEmpty())
  }
}
