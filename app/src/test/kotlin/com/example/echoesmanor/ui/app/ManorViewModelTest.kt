package com.example.echoesmanor.ui.app

import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.InMemoryKeyValueStore
import com.example.echoesmanor.data.ManorPersistence
import com.example.echoesmanor.data.MonotonicTimeProvider
import com.example.echoesmanor.data.SystemClockSource
import com.example.echoesmanor.data.TestAssets
import com.example.echoesmanor.data.V2ToV3Migration
import com.example.echoesmanor.domain.ManorEffect
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ManorViewModelTest {

  private class FakeClockSource(
    var elapsedMs: Long = 10_000L,
    var wallUtcMs: Long = 1_760_000_000_000L,
    var bootCount: Long = 1L,
  ) : SystemClockSource {
    override fun elapsedRealtimeMs(): Long = elapsedMs
    override fun currentWallUtcMs(): Long = wallUtcMs
    override fun bootCount(): Long = bootCount
  }

  private fun createViewModel(
    clock: FakeClockSource = FakeClockSource(),
    v3Store: InMemoryKeyValueStore = InMemoryKeyValueStore(),
    clockStore: InMemoryKeyValueStore = InMemoryKeyValueStore(),
    legacyStore: InMemoryKeyValueStore? = null,
  ): Pair<ManorViewModel, ManorPersistence> {
    val catalogRepo = TestAssets.createCatalogRepository()
    val catalog = catalogRepo.load()
    val l10nRepo = TestAssets.createLocalizationRepository()
    val timeProvider = MonotonicTimeProvider(clock)
    val persistence = ManorPersistence(
      v3Store = v3Store,
      clockStore = clockStore,
      legacyStore = legacyStore,
      atomicFileDir = null,
      catalog = catalog,
    )
    val vm = ManorViewModel(
      catalogRepository = catalogRepo,
      localizationRepository = l10nRepo,
      timeProvider = timeProvider,
      persistence = persistence,
      random = Random(42),
      enableTicker = false,
    )
    return vm to persistence
  }

  @Test
  fun initialLoad_createsStarterBoardAndSyncsLocalization() {
    val (vm, persistence) = createViewModel()
    val ui = vm.uiState.value

    assertEquals(ManorGameState.BOARD_SIZE, ui.gameState.board.size)
    assertEquals("gen_pantry_1", ui.gameState.board[24].itemId)
    assertEquals(AppLanguage.UZ, ui.gameState.language)
    assertEquals(AppLanguage.UZ, vm.strings.value.language)
    assertEquals("Doska", vm.strings.value["nav.board"])
    assertNotNull(persistence.loadState())
  }

  @Test
  fun v2Migration_loadsLegacySaveWithBonusAndEmitsBanner() {
    val legacy = InMemoryKeyValueStore(
      mapOf(
        V2ToV3Migration.LEGACY_KEY_V2 to "v=2\nlang=EN\nsound=1\ncoins=120\ngems=40\ntasks=task_1",
      ),
    )
    val (vm, _) = createViewModel(legacyStore = legacy)
    val ui = vm.uiState.value

    assertTrue(ui.gameState.migratedFromV2)
    assertTrue(ui.gameState.v2BonusAwarded)
    assertEquals(AppLanguage.EN, ui.gameState.language)
    assertEquals(AppLanguage.EN, vm.strings.value.language)
    assertEquals(BannerEvent.V2Migrated, ui.bannerEvent)
    assertEquals(120 + V2ToV3Migration.V2_BONUS_COINS, ui.gameState.economy.coins)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun tileTapAndDragDrop_spawnsItemMergesAndEmitsEffects() = runTest(UnconfinedTestDispatcher()) {
    val (vm, _) = createViewModel()
    val collectedEffects = mutableListOf<ManorEffect>()
    val job = launch {
      vm.effects.collect { collectedEffects += it }
    }

    val initialEnergy = vm.uiState.value.gameState.economy.energy
    vm.onTileTap(24) // Tap starter gen_pantry_1

    assertEquals(initialEnergy - 1, vm.uiState.value.gameState.economy.energy)
    assertTrue(collectedEffects.any { it is ManorEffect.PlaySfx })

    // Merge starter bak_1 at 23 onto bak_1 at 25 -> bak_2
    vm.onTileDragDrop(23, 25)
    val afterMerge = vm.uiState.value
    assertNull(afterMerge.gameState.board[23].itemId)
    assertEquals("bak_2", afterMerge.gameState.board[25].itemId)
    assertEquals(1, afterMerge.mergeCounter)
    assertEquals(25, afterMerge.lastMergeTileIndex)

    job.cancel()
  }

  @Test
  fun tickerAndLifecyclePauseResume_regensEnergyMonotonically() {
    val clock = FakeClockSource(elapsedMs = 10_000L)
    val (vm, persistence) = createViewModel(clock = clock)

    // Spend 2 energy via 2 generator taps
    vm.onTileTap(24)
    vm.onTileTap(24)
    val afterTapEnergy = vm.uiState.value.gameState.economy.energy
    assertEquals(98, afterTapEnergy)

    // Advance clock by 120 seconds and tick
    clock.elapsedMs += 120_000L
    vm.onTick()
    assertEquals(99, vm.uiState.value.gameState.economy.energy)

    // Lifecycle stop -> background 120s -> lifecycle start
    vm.onLifecycleStop()
    clock.elapsedMs += 120_000L
    vm.onLifecycleStart()

    assertEquals(100, vm.uiState.value.gameState.economy.energy)
    assertEquals(100, persistence.loadState()?.economy?.energy)
  }

  @Test
  fun toggleLanguage_switchesInstantaneouslyWithoutRestart() {
    val (vm, _) = createViewModel()

    assertEquals(AppLanguage.UZ, vm.uiState.value.gameState.language)
    assertEquals("Doska", vm.strings.value["nav.board"])

    vm.toggleLanguage()
    assertEquals(AppLanguage.EN, vm.uiState.value.gameState.language)
    assertEquals("Board", vm.strings.value["nav.board"])

    vm.toggleLanguage()
    assertEquals(AppLanguage.UZ, vm.uiState.value.gameState.language)
    assertEquals("Doska", vm.strings.value["nav.board"])
  }

  @Test
  fun demoPurchaseAndRewardedAd_grantRewardsAndUpdateState() {
    val (vm, _) = createViewModel()
    val startGems = vm.uiState.value.gameState.economy.gems

    vm.onPurchaseSku("sku_gem_handful")
    assertEquals(startGems + 100, vm.uiState.value.gameState.economy.gems)
    assertNotNull(vm.uiState.value.statusBannerText)

    vm.onPurchaseSku("sku_pass_steward")
    assertTrue(vm.uiState.value.gameState.liveOps.royalPassPremium)

    vm.onWatchRewardedAd("SHOP_GIFT")
    assertEquals(1, vm.uiState.value.gameState.economy.dailyRvShopCount)
  }

  @Test
  fun resetProgress_restoresStarterStateAndPreservesLanguage() {
    val (vm, persistence) = createViewModel()

    vm.setLanguage(AppLanguage.EN)
    vm.onPurchaseSku("sku_gem_handful")
    assertTrue(vm.uiState.value.gameState.economy.gems > 25)

    vm.resetProgress()
    val reset = vm.uiState.value.gameState

    assertEquals(AppLanguage.EN, reset.language)
    assertEquals(25, reset.economy.gems)
    assertEquals(100, reset.economy.energy)
    assertFalse(reset.liveOps.royalPassPremium)
    assertEquals(25, persistence.loadState()?.economy?.gems)
  }

  @Test
  fun gemChestPurchase_deductsGemsPlacesChestAndRejectsWhenInsufficient() {
    val (vm, _) = createViewModel()
    vm.onPurchaseSku("sku_gem_handful") // +100 gems so we can test both chests
    val startGems = vm.uiState.value.gameState.economy.gems
    assertTrue(startGems >= 40)

    vm.onPurchaseSku("gem_chest_1")
    val afterChest1 = vm.uiState.value.gameState
    assertEquals(startGems - 40, afterChest1.economy.gems)
    val hasChest1 = afterChest1.board.any { it.itemId == "chest_1" } ||
      afterChest1.emergencyGraceBufferItemIds.any { it == "chest_1" }
    assertTrue(hasChest1)

    // Drain gems below 40 and verify rejection without negative balance
    var currentGems = afterChest1.economy.gems
    while (currentGems >= 95) {
      vm.onPurchaseSku("gem_chest_2")
      currentGems = vm.uiState.value.gameState.economy.gems
    }
    while (currentGems >= 40) {
      vm.onPurchaseSku("gem_chest_1")
      currentGems = vm.uiState.value.gameState.economy.gems
    }
    assertTrue(currentGems < 40)
    vm.onPurchaseSku("gem_chest_1")
    assertEquals(currentGems, vm.uiState.value.gameState.economy.gems)
  }

  @Test
  fun openChest_opensChestTileAndSpawnsGeneratorPart() {
    val (vm, _) = createViewModel()
    vm.onPurchaseSku("sku_gem_handful")
    vm.onPurchaseSku("gem_chest_1")

    val chestIdx = vm.uiState.value.gameState.board.indexOfFirst { it.itemId == "chest_1" }
    assertTrue(chestIdx >= 0)

    vm.selectTile(chestIdx)
    vm.onOpenChest(chestIdx)

    val after = vm.uiState.value.gameState
    assertEquals(null, vm.uiState.value.selectedTileIndex)
    assertFalse(after.board.any { it.itemId == "chest_1" })
    val hasDroppedGenPart = after.board.any { tile ->
      tile.itemId?.startsWith("gen_") == true && !tile.isLocked
    }
    assertTrue(hasDroppedGenPart)
  }
}
