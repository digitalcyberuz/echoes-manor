package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AntiDeadlockFuzzTest {
  private val catalog = TestAssets.createCatalogRepository().load()

  @Test
  fun fuzzSimulation_10000RandomizedValidSteps_zeroSoftLocks() {
    val random = Random(42_007L)
    var nowMs = 1_000L
    var state = ManorGameState(
      board = BoardEngine.createStarterBoard(catalog, nowMs),
      economy = EconomyState(
        energy = 100,
        maxEnergy = 100,
        coins = 500,
        gems = 500,
        stars = 20,
      ),
      activeOrders = listOf(
        OrderEngine.generateOrder(
          state = ManorGameState(board = BoardEngine.createStarterBoard(catalog, nowMs)),
          slotIndex = 0,
          orderType = com.example.echoesmanor.core.model.OrderType.NORMAL,
          catalog = catalog,
          nowElapsedMs = nowMs,
          random = random,
        ),
        OrderEngine.generateEvidenceOrder(
          state = ManorGameState(board = BoardEngine.createStarterBoard(catalog, nowMs)),
          slotIndex = 1,
          catalog = catalog,
          day = 1,
          nowElapsedMs = nowMs,
          random = random,
        ),
      ),
      unlockedGeneratorFamilies = setOf("gen_pantry", "gen_tea", "gen_orchard"),
      unlockedApplianceIds = setOf("app_skillet", "app_samovar"),
      applianceMaxTier = mapOf("app_skillet" to 1, "app_samovar" to 1),
    )

    var executedSteps = 0
    for (step in 1..10_000) {
      nowMs += 5_000L

      // Keep energy supplied via passive regen/refills if low so fuzz test exercises full 10k actions
      if (state.economy.energy < 10) {
        state = EconomyEngine.grantEnergy(state, 100, catalog, allowOverflow = true)
      }

      // Tick world
      state = GameReducer.tick(state, catalog, nowMs, random).state

      // Build valid candidate intents for current board state
      val candidates = mutableListOf<ManorIntent>()

      // 1. Valid merges (including cobweb clears)
      val unlockedItems = state.board.filter { !it.isEmpty && !it.isLocked && !it.isBubble && it.itemId != null }
      val cobwebItems = state.board.filter { it.cobwebbed && it.itemId != null }
      for (src in unlockedItems) {
        val def = catalog.findItem(src.itemId!!) ?: continue
        if (def.nextItemId == null) continue
        val partner = unlockedItems.firstOrNull { it.index != src.index && it.itemId == src.itemId }
        if (partner != null) {
          candidates += ManorIntent.MoveOrMergeTile(src.index, partner.index)
        }
        val cobwebTarget = cobwebItems.firstOrNull { it.itemId == src.itemId }
        if (cobwebTarget != null) {
          candidates += ManorIntent.MoveOrMergeTile(src.index, cobwebTarget.index)
        }
      }

      // 2. Claimable rewards
      for (tile in unlockedItems) {
        if (catalog.findItem(tile.itemId!!)?.rewardKind != null) {
          candidates += ManorIntent.ClaimRewardTile(tile.index)
        }
      }

      // 3. Deliverable orders
      for (order in state.activeOrders) {
        if (OrderEngine.canFulfillOrder(state, order)) {
          candidates += ManorIntent.DeliverOrder(order.id)
        }
      }

      // 4. Tap generators with charges when board has empty tile
      val emptyCount = state.board.count { it.isEmpty }
      if (emptyCount > 0) {
        for (tile in unlockedItems) {
          val gen = catalog.findGenerator(tile.itemId!!)
          if (gen != null && !gen.isPassiveSpawner && tile.genCharges > 0) {
            candidates += ManorIntent.TapGenerator(tile.index)
          }
        }
      }

      // 5. Collect ready dishes
      for (tile in unlockedItems) {
        if (tile.appliance?.status == com.example.echoesmanor.core.model.ApplianceState.READY && emptyCount > 0) {
          candidates += ManorIntent.CollectApplianceDish(tile.index)
        }
      }

      // 6. Pop or unlock bubbles
      for (tile in state.board) {
        if (tile.isBubble) {
          candidates += if (state.economy.gems >= tile.bubbleGemCost && random.nextBoolean()) {
            ManorIntent.UnlockBubble(tile.index)
          } else {
            ManorIntent.PopBubble(tile.index)
          }
        }
      }

      // 7. Stash / Retrieve Pantry & Sell excess low-tier items when board gets tight
      if (emptyCount <= 6) {
        for (tile in unlockedItems) {
          val def = catalog.findItem(tile.itemId!!) ?: continue
          if (def.isSellable && def.level <= 3) {
            candidates += ManorIntent.SellTile(tile.index)
          }
          if (!def.isGenerator && !def.isPassiveSpawner && state.pantry.freeSlots > 0) {
            candidates += ManorIntent.StashItemInPantry(tile.index)
          }
        }
      }
      if (emptyCount >= 10 && state.pantry.entries.isNotEmpty()) {
        candidates += ManorIntent.RetrieveItemFromPantry(state.pantry.entries.first().slotIndex)
      }

      // 8. Complete next available chore task if affordable
      StoryEngine.nextAvailableTask(state, catalog)?.let { task ->
        if (state.economy.coins >= task.coinCost && state.economy.stars >= task.starCost) {
          candidates += ManorIntent.CompleteTask(task.id)
        }
      }

      // 9. Rescue if needed
      if (AntiDeadlockGuard.isTrueDeadlock(state, catalog)) {
        candidates += ManorIntent.RescueBoardToGraceBuffer()
      }

      val chosen = if (candidates.isNotEmpty()) {
        candidates[random.nextInt(candidates.size)]
      } else {
        ManorIntent.Tick
      }

      val res = GameReducer.reduce(state, chosen, catalog, nowMs, random)
      state = res.state
      executedSteps += 1

      assertEquals("Board size invariant broken at step $step", ManorGameState.BOARD_SIZE, state.board.size)
      assertTrue(
        "Soft-lock detected at step $step: empty=${state.board.count { it.isEmpty }}, " +
          "merges=${AntiDeadlockGuard.countValidMerges(state.board, catalog)}, " +
          "pantryFree=${state.pantry.freeSlots}, sellables=${AntiDeadlockGuard.countSellableBoardItems(state.board, catalog)}",
        AntiDeadlockGuard.hasActionableBoardMove(state, catalog),
      )
      assertFalse("True deadlock persisted after reducer at step $step", AntiDeadlockGuard.isTrueDeadlock(state, catalog))
    }

    assertEquals(10_000, executedSteps)
  }

  @Test
  fun emergencyGraceBuffer_activatesAt49Of49DeadlockAndFlushesWhenSpaceOpens() {
    // Fill all 49 tiles with non-sellable, non-mergeable items/generators/crates & fill Pantry
    val tiles = MutableList(ManorGameState.BOARD_SIZE) { idx ->
      when {
        idx == 0 -> BoardTileState(index = 0, itemId = "gen_pantry_1", genCharges = 8)
        idx == 1 -> BoardTileState(index = 1, itemId = "gen_tea_1", genCharges = 8)
        idx == 2 -> BoardTileState(index = 2, itemId = "app_skillet_1")
        idx < 25 -> BoardTileState(index = idx, itemId = "bak_2", cobwebbed = true)
        else -> BoardTileState(index = idx, itemId = "dai_1", crateHitsRemaining = 1)
      }
    }
    val fullPantryEntries = (0 until 5).map {
      com.example.echoesmanor.core.model.PantryEntry(slotIndex = it, itemId = "bak_1")
    }
    val deadlockedState = ManorGameState(
      board = tiles,
      pantry = com.example.echoesmanor.core.model.PantryState(unlockedPermanentSlots = 5, entries = fullPantryEntries),
    )

    assertTrue(AntiDeadlockGuard.isTrueDeadlock(deadlockedState, catalog))
    assertEquals(2, AntiDeadlockGuard.emergencyGraceCapacity(deadlockedState, catalog))

    val rescue = AntiDeadlockGuard.ensureNoDeadlock(deadlockedState, catalog)
    assertTrue(rescue.triggeredRescue)
    assertEquals(1, rescue.state.emergencyGraceBufferItemIds.size)
    assertEquals(1, rescue.state.board.count { it.isEmpty })

    // When a board tile is cleared (e.g. via move or crate break), grace buffer flushes back automatically
    val flushed = AntiDeadlockGuard.flushGraceBufferToBoard(rescue.state, catalog, 1_000L)
    assertTrue(flushed.emergencyGraceBufferItemIds.isEmpty())
    assertEquals(0, flushed.board.count { it.isEmpty })
  }

  @Test
  fun emergencyGraceBuffer_scalesTo3SlotsForFutureLv3PlusCobwebs() {
    val tiles = MutableList(ManorGameState.BOARD_SIZE) { idx ->
      if (idx == 0) {
        BoardTileState(index = 0, itemId = "bak_3", cobwebbed = true)
      } else {
        BoardTileState(index = idx, itemId = "dai_1", crateHitsRemaining = 1)
      }
    }
    val state = ManorGameState(board = tiles)
    assertEquals(3, AntiDeadlockGuard.emergencyGraceCapacity(state, catalog))
  }
}
