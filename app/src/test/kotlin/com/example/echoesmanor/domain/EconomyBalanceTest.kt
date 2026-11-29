package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EconomyBalanceTest {
  private val catalog = TestAssets.createCatalogRepository().load()
  private val ecoConfig = catalog.economyConfig

  @Test
  fun xpCurveAndMaxEnergy_matchGddFormulaThroughLevel16() {
    assertEquals(100, EconomyEngine.maxEnergyForLevel(1, ecoConfig))
    assertEquals(102, EconomyEngine.maxEnergyForLevel(2, ecoConfig))
    assertEquals(130, EconomyEngine.maxEnergyForLevel(16, ecoConfig))
    assertEquals(130, EconomyEngine.maxEnergyForLevel(20, ecoConfig))

    assertEquals(100, EconomyEngine.xpRequiredForLevel(1, ecoConfig))
    assertEquals(238, EconomyEngine.xpRequiredForLevel(2, ecoConfig))
    assertEquals(395, EconomyEngine.xpRequiredForLevel(3, ecoConfig))
    assertEquals(2952, EconomyEngine.xpRequiredForLevel(15, ecoConfig))
    assertEquals(3200, EconomyEngine.xpRequiredForLevel(16, ecoConfig))
  }

  @Test
  fun levelUp_refillsEnergyAndGrantsRoyalLevelChestRewards() {
    val startState = ManorGameState(
      board = BoardEngine.createStarterBoard(catalog, 0L),
      economy = EconomyState(energy = 20, maxEnergy = 100, gems = 25, xp = 0, playerLevel = 1),
    )

    val leveled = EconomyEngine.addXp(startState, 100, catalog, nowElapsedMs = 1_000L)
    assertTrue(leveled.succeeded)
    assertEquals(2, leveled.state.economy.playerLevel)
    assertEquals(102, leveled.state.economy.maxEnergy)
    assertEquals(102, leveled.state.economy.energy)
    // Level 2 Royal Chest grants +5 gems and 1x gen_pantry_1
    assertEquals(30, leveled.state.economy.gems)
    assertEquals(1, leveled.levelChestItems.size)
    assertEquals("gen_pantry_1", leveled.levelChestItems.first())
  }

  @Test
  fun passiveEnergyRegen_recovers1Per120SecondsUpToCap() {
    val state = ManorGameState(
      board = BoardEngine.createStarterBoard(catalog, 0L),
      economy = EconomyState(energy = 90, maxEnergy = 100),
    )
    // Spend 1 energy at t=0 to anchor regen timer
    val afterSpend = EconomyEngine.spendEnergy(state, 1, catalog, nowElapsedMs = 0L).state
    assertEquals(89, afterSpend.economy.energy)
    assertEquals(120_000L, afterSpend.economy.energyRegenEndsElapsedMs)

    // Advance 600 seconds (5 regen ticks)
    val after10Min = EconomyEngine.tickEnergy(afterSpend, catalog, nowElapsedMs = 600_000L)
    assertEquals(94, after10Min.economy.energy)

    // Advance 2 hours -> capped at maxEnergy (100), timer clears
    val after2Hours = EconomyEngine.tickEnergy(afterSpend, catalog, nowElapsedMs = 7_200_000L)
    assertEquals(100, after2Hours.economy.energy)
    assertEquals(0L, after2Hours.economy.energyRegenEndsElapsedMs)
  }

  @Test
  fun coinToEnergyBooster_isCappedAt2PerDayAndBlockedWhenFull() {
    // Blocked when energy >= maxEnergy
    val fullState = ManorGameState(
      economy = EconomyState(energy = 100, maxEnergy = 100, coins = 500),
    )
    val blockedFull = EconomyEngine.buyEnergyWithCoins(fullState, catalog)
    assertFalse(blockedFull.succeeded)

    // Allowed twice per day when energy < maxEnergy
    val lowState = ManorGameState(
      economy = EconomyState(energy = 40, maxEnergy = 100, coins = 500),
    )
    val buy1 = EconomyEngine.buyEnergyWithCoins(lowState, catalog)
    assertTrue(buy1.succeeded)
    assertEquals(65, buy1.state.economy.energy)
    assertEquals(450, buy1.state.economy.coins)
    assertEquals(1, buy1.state.economy.dailyCoinEnergyPurchases)

    val buy2 = EconomyEngine.buyEnergyWithCoins(buy1.state, catalog)
    assertTrue(buy2.succeeded)
    assertEquals(90, buy2.state.economy.energy)
    assertEquals(400, buy2.state.economy.coins)
    assertEquals(2, buy2.state.economy.dailyCoinEnergyPurchases)

    // 3rd purchase on same day blocked
    val buy3 = EconomyEngine.buyEnergyWithCoins(buy2.state, catalog)
    assertFalse(buy3.succeeded)

    // Next epoch day resets daily counter
    val nextDay = EconomyEngine.ensureDailyReset(buy2.state, currentEpochDay = 1L)
    val buyAfterReset = EconomyEngine.buyEnergyWithCoins(nextDay, catalog)
    assertTrue(buyAfterReset.succeeded)
  }

  @Test
  fun gemEnergyRefill_escalates10_20_40_80_andWorksRegardlessOfCoins() {
    var state = ManorGameState(
      economy = EconomyState(energy = 10, maxEnergy = 100, coins = 9_999, gems = 300),
    )
    val expectedCosts = listOf(10, 20, 40, 80, 80)
    for ((idx, cost) in expectedCosts.withIndex()) {
      assertEquals(cost, EconomyEngine.currentGemEnergyCost(state, ecoConfig))
      val gemsBefore = state.economy.gems
      val res = EconomyEngine.buyEnergyWithGems(state, catalog)
      assertTrue("Purchase $idx should succeed", res.succeeded)
      assertEquals(gemsBefore - cost, res.state.economy.gems)
      state = res.state
    }
    // 500 overflow cap respected
    assertEquals(500, state.economy.energy)
  }

  @Test
  fun rewardPickups_claimSuperLinearAmountsAndRespect500EnergyCap() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[0] = BoardTileState(index = 0, itemId = "coin_5") // 95 coins
    board[1] = BoardTileState(index = 1, itemId = "energy_4") // 50 energy
    board[2] = BoardTileState(index = 2, itemId = "gem_4") // 22 gems
    board[3] = BoardTileState(index = 3, itemId = "chest_1") // 4 drops

    var state = ManorGameState(
      board = board,
      economy = EconomyState(energy = 100, maxEnergy = 100, coins = 0, gems = 0),
    )
    state = EconomyEngine.claimRewardTile(state, 0, catalog, 0L).state
    assertEquals(95, state.economy.coins)

    state = EconomyEngine.claimRewardTile(state, 1, catalog, 0L).state
    assertEquals(150, state.economy.energy)

    state = EconomyEngine.claimRewardTile(state, 2, catalog, 0L).state
    assertEquals(22, state.economy.gems)

    val chestRes = EconomyEngine.claimRewardTile(state, 3, catalog, 0L)
    assertTrue(chestRes.succeeded)
    assertEquals(4, chestRes.spawnedItems.size)

    // Energy flask blocked when already at 500 hard cap
    val cappedBoard = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    cappedBoard[0] = BoardTileState(index = 0, itemId = "energy_1")
    val cappedState = ManorGameState(board = cappedBoard, economy = EconomyState(energy = 500))
    val blocked = EconomyEngine.claimRewardTile(cappedState, 0, catalog, 0L)
    assertFalse(blocked.succeeded)
  }

  @Test
  fun pantryExpansion_scalesFrom5To45UsingCatalogCosts() {
    var state = ManorGameState(
      economy = EconomyState(gems = 50_000),
    )
    assertEquals(5, state.pantry.unlockedPermanentSlots)
    assertEquals(50, EconomyEngine.nextPantrySlotCost(state, ecoConfig))

    for (expectedCost in ecoConfig.pantrySlotGemCosts) {
      val gemsBefore = state.economy.gems
      val res = EconomyEngine.expandPantrySlot(state, catalog)
      assertTrue(res.succeeded)
      assertEquals(gemsBefore - expectedCost, res.state.economy.gems)
      state = res.state
    }
    assertEquals(45, state.pantry.unlockedPermanentSlots)
    assertEquals(45, state.pantry.totalCapacity)
    assertFalse(EconomyEngine.expandPantrySlot(state, catalog).succeeded)
  }
}
