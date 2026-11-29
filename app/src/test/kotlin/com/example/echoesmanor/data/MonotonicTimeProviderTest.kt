package com.example.echoesmanor.data

import com.example.echoesmanor.core.model.ApplianceSlotState
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.ClockAnchor
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.PantryEntry
import com.example.echoesmanor.core.model.PantryState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSystemClockSource(
  var elapsedMs: Long = 10_000L,
  var wallUtcMs: Long = 1_700_000_000_000L,
  var bootCount: Long = 1L,
) : SystemClockSource {
  override fun elapsedRealtimeMs(): Long = elapsedMs
  override fun currentWallUtcMs(): Long = wallUtcMs
  override fun bootCount(): Long = bootCount
}

class MonotonicTimeProviderTest {
  private val catalog = TestAssets.createCatalogRepository().load()
  private val ecoConfig = catalog.economyConfig

  @Test
  fun sameBoot_wallClockTamperingForwardDoesNotGrantEnergyOrSkipTimers() {
    val clock = FakeSystemClockSource(elapsedMs = 10_000L, wallUtcMs = 1_000_000L, bootCount = 5L)
    val provider = MonotonicTimeProvider(clock)
    val anchor = provider.createAnchor()

    val state = ManorGameState(
      board = List(ManorGameState.BOARD_SIZE) { idx ->
        when (idx) {
          0 -> BoardTileState(
            index = 0,
            itemId = "bak_4",
            bubbleGemCost = 8,
            bubbleRemainingMs = 90_000L,
            bubbleExpiresElapsedMs = 100_000L,
          )
          1 -> BoardTileState(
            index = 1,
            appliance = ApplianceSlotState(
              applianceItemId = "app_skillet_1",
              applianceId = "app_skillet",
              level = 1,
              status = ApplianceState.COOKING,
              cookRemainingMs = 20_000L,
              cookEndsElapsedMs = 30_000L,
              outputItemId = "dish_honey_non_toast",
            ),
          )
          else -> BoardTileState(index = idx)
        }
      },
      economy = EconomyState(
        energy = 50,
        maxEnergy = 100,
        energyRegenRemainingMs = 120_000L,
        energyRegenEndsElapsedMs = 130_000L,
      ),
    )

    // Player advances wall clock +5 hours, but only 5 seconds pass on elapsedRealtime
    clock.wallUtcMs += 5 * 3_600_000L
    clock.elapsedMs += 5_000L

    val rec = provider.reconcile(anchor)
    assertFalse(rec.wasReboot)
    assertEquals(5_000L, rec.deltaMs)

    val advanced = provider.advanceStateTimers(state, rec, ecoConfig)
    assertEquals(50, advanced.economy.energy)
    assertEquals(115_000L, advanced.economy.energyRegenRemainingMs)
    assertEquals(85_000L, advanced.board[0].bubbleRemainingMs)
    assertEquals(ApplianceState.COOKING, advanced.board[1].appliance?.status)
    assertEquals(15_000L, advanced.board[1].appliance?.cookRemainingMs)
  }

  @Test
  fun deviceReboot_capsOfflineDeltaAt24HoursAndReAnchorsPantryApplianceAndBubble() {
    val clock = FakeSystemClockSource(elapsedMs = 500_000L, wallUtcMs = 1_000_000_000L, bootCount = 1L)
    val provider = MonotonicTimeProvider(clock)
    val anchor = provider.createAnchor()

    val state = ManorGameState(
      board = List(ManorGameState.BOARD_SIZE) { idx ->
        if (idx == 2) {
          BoardTileState(
            index = 2,
            itemId = "bak_4",
            bubbleGemCost = 8,
            bubbleRemainingMs = 90_000L,
            bubbleExpiresElapsedMs = 590_000L,
          )
        } else {
          BoardTileState(index = idx)
        }
      },
      pantry = PantryState(
        entries = listOf(
          PantryEntry(
            slotIndex = 0,
            itemId = "app_oven_1",
            applianceState = ApplianceSlotState(
              applianceItemId = "app_oven_1",
              applianceId = "app_oven",
              level = 1,
              status = ApplianceState.COOKING,
              cookRemainingMs = 30_000L,
              cookEndsElapsedMs = 530_000L,
              outputItemId = "dish_tandir_samsa",
            ),
          ),
        ),
      ),
      economy = EconomyState(
        energy = 0,
        maxEnergy = 100,
        energyRegenRemainingMs = 120_000L,
        energyRegenEndsElapsedMs = 620_000L,
      ),
    )

    // Device reboots 48 hours later -> capped to 24h (86_400_000ms), elapsedRealtime resets to 12_000ms
    clock.bootCount = 2L
    clock.elapsedMs = 12_000L
    clock.wallUtcMs += 48 * 3_600_000L

    val rec = provider.reconcile(anchor)
    assertTrue(rec.wasReboot)
    assertEquals(MonotonicTimeProvider.MAX_REBOOT_OFFLINE_MS, rec.deltaMs)

    val advanced = provider.advanceStateTimers(state, rec, ecoConfig)
    assertEquals(100, advanced.economy.energy)
    assertEquals("coin_1", advanced.board[2].itemId)
    assertFalse(advanced.board[2].isBubble)
    assertEquals(ApplianceState.READY, advanced.pantry.entries[0].applianceState?.status)
    assertEquals(0L, advanced.pantry.entries[0].applianceState?.cookRemainingMs)
  }

  @Test
  fun backwardWallClockOnReboot_clampsOnlyRebootDeltaToZeroWithoutFreezingSubsequentTicks() {
    val clock = FakeSystemClockSource(elapsedMs = 200_000L, wallUtcMs = 2_000_000_000L, bootCount = 3L)
    val provider = MonotonicTimeProvider(clock)
    val anchor = provider.createAnchor()

    val state = ManorGameState(
      board = List(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) },
      economy = EconomyState(
        energy = 40,
        maxEnergy = 100,
        energyRegenRemainingMs = 120_000L,
        energyRegenEndsElapsedMs = 320_000L,
      ),
    )

    // Reboot with NTP backward adjustment (-1 hour)
    clock.bootCount = 4L
    clock.elapsedMs = 5_000L
    clock.wallUtcMs -= 3_600_000L

    val rebootRec = provider.reconcile(anchor)
    assertTrue(rebootRec.wasReboot)
    assertEquals(0L, rebootRec.deltaMs)

    val afterReboot = provider.advanceStateTimers(state, rebootRec, ecoConfig)
    assertEquals(40, afterReboot.economy.energy)
    assertEquals(125_000L, afterReboot.economy.energyRegenEndsElapsedMs)

    // Subsequent same-boot monotonic tick (+240s) MUST advance normally
    clock.elapsedMs += 240_000L
    val nextRec = provider.reconcile(rebootRec.updatedAnchor)
    assertFalse(nextRec.wasReboot)
    assertEquals(240_000L, nextRec.deltaMs)

    val afterTick = provider.advanceStateTimers(afterReboot, nextRec, ecoConfig)
    assertEquals(42, afterTick.economy.energy)
  }

  @Test
  fun sameBootMonotonicRegression_grantsZeroSkip() {
    val clock = FakeSystemClockSource(elapsedMs = 50_000L, wallUtcMs = 1_000_000L, bootCount = 7L)
    val provider = MonotonicTimeProvider(clock)
    val anchor = ClockAnchor(lastBootCount = 7L, lastMonotonicMs = 100_000L, lastWallUtcMs = 900_000L)

    val rec = provider.reconcile(anchor)
    assertTrue(rec.wasAnomalousRegression)
    assertEquals(0L, rec.deltaMs)
    assertEquals(50_000L, rec.updatedAnchor.lastMonotonicMs)
  }
}
