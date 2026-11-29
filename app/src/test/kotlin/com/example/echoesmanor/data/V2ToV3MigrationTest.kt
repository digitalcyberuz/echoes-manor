package com.example.echoesmanor.data

import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.game.GameStateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class V2ToV3MigrationTest {
  @get:Rule
  val tempFolder = TemporaryFolder()

  private val catalog = TestAssets.createCatalogRepository().load()

  @Test
  fun legacyV2WithCompletedTasks_migratesCurrenciesLanguageAndWelcomeBonus() {
    val legacyState = GameCatalog.initialState(1_000L).copy(
      language = com.example.echoesmanor.game.AppLanguage.EN,
      soundEnabled = false,
      coins = 210,
      gems = 45,
      completedTaskIds = setOf("task_1_1", "task_1_2"),
    )
    val rawV2 = GameStateCodec.encode(legacyState)

    val legacyStore = InMemoryKeyValueStore(mapOf(V2ToV3Migration.LEGACY_KEY_V2 to rawV2))
    val v3Store = InMemoryKeyValueStore()
    val clockStore = InMemoryKeyValueStore()
    val persistence = ManorPersistence(
      v3Store = v3Store,
      clockStore = clockStore,
      legacyStore = legacyStore,
      atomicFileDir = tempFolder.newFolder("atomic"),
      catalog = catalog,
    )

    val timeProvider = MonotonicTimeProvider(
      object : SystemClockSource {
        override fun elapsedRealtimeMs(): Long = 10_000L
        override fun currentWallUtcMs(): Long = 1_700_000_000_000L
        override fun bootCount(): Long = 1L
      },
    )

    val migrated = persistence.loadOrInitialize(timeProvider)
    assertTrue(migrated.migratedFromV2)
    assertTrue(migrated.v2BonusAwarded)
    assertEquals(AppLanguage.EN, migrated.language)
    assertFalse(migrated.soundEnabled)
    assertEquals(210 + V2ToV3Migration.V2_BONUS_COINS, migrated.economy.coins)
    assertEquals(45 + V2ToV3Migration.V2_BONUS_GEMS, migrated.economy.gems)
    assertEquals(100 + V2ToV3Migration.V2_BONUS_ENERGY, migrated.economy.energy)
    assertEquals(ManorGameState.BOARD_SIZE, migrated.board.size)

    // Legacy key is cleared only after v3 save & flag are written
    assertNull(legacyStore.getString(V2ToV3Migration.LEGACY_KEY_V2))
    assertEquals("true", v3Store.getString(V2ToV3Migration.KEY_V2_MIGRATED))

    // Reloading does not re-apply migration bonus
    val reloaded = persistence.loadOrInitialize(timeProvider)
    assertEquals(migrated.economy.coins, reloaded.economy.coins)
    assertEquals(migrated.economy.gems, reloaded.economy.gems)
  }

  @Test
  fun legacyV2WithZeroCompletedTasks_migratesWithoutWelcomeBonus() {
    val legacyState = GameCatalog.initialState(1_000L).copy(
      language = com.example.echoesmanor.game.AppLanguage.UZ,
      coins = 80,
      gems = 30,
      completedTaskIds = emptySet(),
    )
    val rawV2 = GameStateCodec.encode(legacyState)

    val legacyStore = InMemoryKeyValueStore(mapOf(V2ToV3Migration.LEGACY_KEY_V2 to rawV2))
    val v3Store = InMemoryKeyValueStore()
    val clockStore = InMemoryKeyValueStore()
    val persistence = ManorPersistence(
      v3Store = v3Store,
      clockStore = clockStore,
      legacyStore = legacyStore,
      atomicFileDir = tempFolder.newFolder("atomic_nobonus"),
      catalog = catalog,
    )

    val migrated = persistence.loadOrInitialize(
      MonotonicTimeProvider(
        object : SystemClockSource {
          override fun elapsedRealtimeMs(): Long = 1_000L
          override fun currentWallUtcMs(): Long = 1_700_000_000_000L
          override fun bootCount(): Long = 1L
        },
      ),
    )

    assertTrue(migrated.migratedFromV2)
    assertFalse(migrated.v2BonusAwarded)
    assertEquals(80, migrated.economy.coins)
    assertEquals(30, migrated.economy.gems)
    assertEquals(100, migrated.economy.energy)
  }

  @Test
  fun day1StarterBoard_has49TilesWithExactCenterAndObstacleCounts() {
    val persistence = ManorPersistence(
      v3Store = InMemoryKeyValueStore(),
      clockStore = InMemoryKeyValueStore(),
      atomicFileDir = tempFolder.newFolder("starter"),
      catalog = catalog,
    )

    val initial = persistence.createInitialDay1State()
    assertEquals(49, initial.board.size)
    assertEquals(10, initial.board.count { it.cobwebbed })
    assertEquals(10, initial.board.count { it.crateHitsRemaining == 1 })
    assertEquals(4, initial.board.count { it.crateHitsRemaining == 2 })
    assertEquals(20, initial.board.count { it.isEmpty })

    // Center 3x3 (rows 2..4, cols 2..4) has zero crates or cobwebs
    for (r in 2..4) {
      for (c in 2..4) {
        val tile = initial.board[r * 7 + c]
        assertFalse("Center tile ($r,$c) must not be locked", tile.isLocked)
      }
    }

    // All cobwebbed items are <= Lv2
    for (tile in initial.board.filter { it.cobwebbed }) {
      val def = catalog.findItem(tile.itemId!!)
      assertNotNull(def)
      assertTrue("Starter cobweb ${tile.itemId} exceeds Lv2", def!!.level <= 2)
    }

    // Atomic file persistence round-trip
    val anchor = MonotonicTimeProvider(
      object : SystemClockSource {
        override fun elapsedRealtimeMs(): Long = 4_200L
        override fun currentWallUtcMs(): Long = 1_700_000_000_000L
        override fun bootCount(): Long = 2L
      },
    ).createAnchor()
    persistence.saveStateAtomic(initial, anchor)
    val loaded = persistence.loadState()
    assertEquals(initial, loaded)
  }
}
