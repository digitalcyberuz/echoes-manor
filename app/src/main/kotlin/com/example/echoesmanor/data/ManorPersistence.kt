package com.example.echoesmanor.data

import android.content.Context
import android.content.SharedPreferences
import com.example.echoesmanor.core.model.ActiveOrder
import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.ClockAnchor
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.OrderType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.math.max

interface KeyValueStore {
  fun getString(key: String): String?
  fun putStringSync(key: String, value: String)
  fun removeSync(key: String)
}

class SharedPreferencesKeyValueStore(
  private val prefs: SharedPreferences,
) : KeyValueStore {
  override fun getString(key: String): String? = prefs.getString(key, null)

  override fun putStringSync(key: String, value: String) {
    prefs.edit().putString(key, value).commit()
  }

  override fun removeSync(key: String) {
    prefs.edit().remove(key).commit()
  }

  companion object {
    fun open(context: Context, name: String): SharedPreferencesKeyValueStore =
      SharedPreferencesKeyValueStore(context.getSharedPreferences(name, Context.MODE_PRIVATE))
  }
}

class InMemoryKeyValueStore(
  initialEntries: Map<String, String> = emptyMap(),
) : KeyValueStore {
  private val map = initialEntries.toMutableMap()

  override fun getString(key: String): String? = map[key]

  override fun putStringSync(key: String, value: String) {
    map[key] = value
  }

  override fun removeSync(key: String) {
    map.remove(key)
  }

  fun snapshot(): Map<String, String> = map.toMap()
}

data class LegacyV2Snapshot(
  val language: AppLanguage,
  val soundEnabled: Boolean,
  val coins: Int,
  val gems: Int,
  val completedTaskIds: Set<String>,
)

object V2ToV3Migration {
  const val LEGACY_PREFS_NAME = "echoes_harbor_save"
  const val LEGACY_KEY_V2 = "game_state_v2"
  const val KEY_V2_MIGRATED = "v2_migrated"

  const val V2_BONUS_COINS = 150
  const val V2_BONUS_GEMS = 25
  const val V2_BONUS_ENERGY = 30

  fun parseLegacyV2(raw: String): LegacyV2Snapshot? {
    val map = raw.lineSequence()
      .filter { it.contains("=") }
      .associate { line ->
        val idx = line.indexOf('=')
        line.substring(0, idx) to line.substring(idx + 1)
      }

    if (map["v"]?.toIntOrNull() != 2) return null

    val lang = map["lang"]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.UZ
    val sound = (map["sound"]?.toIntOrNull() ?: 1) == 1
    val coins = (map["coins"]?.toIntOrNull() ?: 60).coerceAtLeast(0)
    val gems = (map["gems"]?.toIntOrNull() ?: 25).coerceAtLeast(0)
    val tasks = map["tasks"]
      ?.split(",")
      ?.map { it.trim() }
      ?.filter { it.isNotEmpty() }
      ?.toSet()
      ?: emptySet()

    return LegacyV2Snapshot(
      language = lang,
      soundEnabled = sound,
      coins = coins,
      gems = gems,
      completedTaskIds = tasks,
    )
  }

  fun migrateIfPresent(
    legacyStore: KeyValueStore?,
    v3Store: KeyValueStore,
    starterStateProvider: () -> ManorGameState,
    json: Json = CatalogRepository.DefaultJson,
  ): ManorGameState? {
    if (legacyStore == null) return null
    if (v3Store.getString(KEY_V2_MIGRATED) == "true") return null

    val rawV2 = legacyStore.getString(LEGACY_KEY_V2) ?: return null
    val legacy = parseLegacyV2(rawV2) ?: return null

    val base = starterStateProvider()
    val hasLegacyProgress = legacy.completedTaskIds.isNotEmpty()
    val bonusCoins = if (hasLegacyProgress) V2_BONUS_COINS else 0
    val bonusGems = if (hasLegacyProgress) V2_BONUS_GEMS else 0
    val bonusEnergy = if (hasLegacyProgress) V2_BONUS_ENERGY else 0

    val migrated = base.copy(
      language = legacy.language,
      soundEnabled = legacy.soundEnabled,
      economy = base.economy.copy(
        coins = max(base.economy.coins, legacy.coins) + bonusCoins,
        gems = max(base.economy.gems, legacy.gems) + bonusGems,
        energy = (base.economy.energy + bonusEnergy).coerceAtMost(500),
      ),
      migratedFromV2 = true,
      v2BonusAwarded = hasLegacyProgress,
    )

    // Persist v3 state and migration flag BEFORE removing legacy key so crashes mid-migration remain retryable
    v3Store.putStringSync(ManorPersistence.KEY_STATE_V3, json.encodeToString(migrated))
    v3Store.putStringSync(KEY_V2_MIGRATED, "true")
    legacyStore.removeSync(LEGACY_KEY_V2)

    return migrated
  }
}

class ManorPersistence(
  private val v3Store: KeyValueStore,
  private val clockStore: KeyValueStore,
  private val legacyStore: KeyValueStore? = null,
  private val atomicFileDir: File? = null,
  private val catalog: CatalogBundle,
  private val json: Json = CatalogRepository.DefaultJson,
) {
  fun createInitialDay1State(): ManorGameState {
    val tiles = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }

    // Center Open Zone (rows 2..4, cols 2..4) -> 5 starter items + 4 free tiles (16, 18, 30, 32)
    tiles[24] = BoardTileState(index = 24, itemId = "gen_pantry_1", genCharges = 8)
    tiles[23] = BoardTileState(index = 23, itemId = "bak_1")
    tiles[25] = BoardTileState(index = 25, itemId = "bak_1")
    tiles[17] = BoardTileState(index = 17, itemId = "dai_1")
    tiles[31] = BoardTileState(index = 31, itemId = "dai_1")

    // Cobwebbed Ring (10 tiles on outer perimeter, all <= Lv2)
    val cobwebs = mapOf(
      0 to "bak_1",
      6 to "bak_2",
      7 to "dai_1",
      13 to "tea_1",
      21 to "bak_1",
      27 to "dai_1",
      35 to "tea_1",
      41 to "bak_2",
      42 to "gen_pantry_1",
      48 to "bak_1",
    )
    for ((idx, item) in cobwebs) {
      tiles[idx] = BoardTileState(index = idx, itemId = item, cobwebbed = true)
    }

    // Sealed Crates (14 tiles: 10 CRATE_1 + 4 CRATE_2, never inside center 3x3 rows 2..4, cols 2..4)
    val crates1 = mapOf(
      1 to "bak_1",
      5 to "coin_1",
      8 to "dai_1",
      12 to "energy_1",
      14 to "bak_2",
      20 to "coin_1",
      28 to "tea_1",
      34 to "energy_1",
      43 to "bak_1",
      47 to "dai_1",
    )
    for ((idx, item) in crates1) {
      tiles[idx] = BoardTileState(index = idx, itemId = item, crateHitsRemaining = 1)
    }

    val crates2 = mapOf(
      3 to "gen_tea_1",
      10 to "app_skillet_1",
      38 to "coin_2",
      45 to "energy_2",
    )
    for ((idx, item) in crates2) {
      tiles[idx] = BoardTileState(index = idx, itemId = item, crateHitsRemaining = 2)
    }

    val starterOrders = listOf(
      ActiveOrder(
        id = "ord_ftue_1",
        slotIndex = 0,
        orderType = OrderType.NORMAL,
        characterId = "farhod",
        quoteKey = "orders.quote.guild_1",
        requiredItemIds = listOf("bak_2", "dai_2"),
        rewardCoins = 22,
        rewardStars = 0,
        rewardXp = 15,
      ),
      ActiveOrder(
        id = "ord_ftue_2",
        slotIndex = 1,
        orderType = OrderType.EVIDENCE,
        characterId = "kamila",
        quoteKey = "orders.quote.evidence_kamila",
        requiredItemIds = listOf("dish_honey_non_toast"),
        rewardCoins = 24,
        rewardStars = 2,
        rewardXp = 20,
        rewardClueId = "clue_seal",
      ),
    )

    val eco = catalog.economyConfig
    return ManorGameState(
      schemaVersion = ManorGameState.CURRENT_SCHEMA_VERSION,
      board = tiles,
      economy = EconomyState(
        energy = eco.startingEnergy,
        maxEnergy = eco.baseEnergyCap,
        coins = eco.startingCoins,
        gems = eco.startingGems,
        stars = eco.startingStars,
      ),
      activeOrders = starterOrders,
    )
  }

  fun loadState(): ManorGameState? {
    // Prefer atomic file if present and valid
    val file = atomicFileDir?.let { File(it, STATE_FILE_NAME) }
    if (file != null && file.exists()) {
      val parsed = runCatching {
        json.decodeFromString<ManorGameState>(file.readText(Charsets.UTF_8))
      }.getOrNull()
      if (parsed != null && parsed.board.size == ManorGameState.BOARD_SIZE) {
        return parsed
      }
    }

    val rawPref = v3Store.getString(KEY_STATE_V3) ?: return null
    val parsed = runCatching {
      json.decodeFromString<ManorGameState>(rawPref)
    }.getOrNull()
    return parsed?.takeIf { it.board.size == ManorGameState.BOARD_SIZE }
  }

  fun loadAnchor(): ClockAnchor? {
    val raw = clockStore.getString(KEY_CLOCK_ANCHOR) ?: return null
    return runCatching { json.decodeFromString<ClockAnchor>(raw) }.getOrNull()
  }

  fun loadOrInitialize(timeProvider: MonotonicTimeProvider): ManorGameState {
    val existing = loadState()
    if (existing != null) {
      val prevAnchor = loadAnchor() ?: timeProvider.createAnchor()
      val reconciliation = timeProvider.reconcile(prevAnchor)
      val advanced = timeProvider.advanceStateTimers(existing, reconciliation, catalog.economyConfig)
      saveStateAtomic(advanced, reconciliation.updatedAnchor)
      return advanced
    }

    val migrated = V2ToV3Migration.migrateIfPresent(
      legacyStore = legacyStore,
      v3Store = v3Store,
      starterStateProvider = { createInitialDay1State() },
      json = json,
    )
    if (migrated != null) {
      val anchor = timeProvider.createAnchor()
      saveStateAtomic(migrated, anchor)
      return migrated
    }

    val initial = createInitialDay1State()
    saveStateAtomic(initial, timeProvider.createAnchor())
    return initial
  }

  fun saveStateAtomic(state: ManorGameState, anchor: ClockAnchor) {
    val encodedState = json.encodeToString(state)
    val encodedAnchor = json.encodeToString(anchor)

    if (atomicFileDir != null) {
      atomicFileDir.mkdirs()
      val tmpFile = File(atomicFileDir, "$STATE_FILE_NAME.tmp")
      val targetFile = File(atomicFileDir, STATE_FILE_NAME)
      tmpFile.writeText(encodedState, Charsets.UTF_8)
      Files.move(tmpFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    v3Store.putStringSync(KEY_STATE_V3, encodedState)
    clockStore.putStringSync(KEY_CLOCK_ANCHOR, encodedAnchor)
  }

  companion object {
    const val PREFS_V3_NAME = "echoes_manor_save_v3"
    const val PREFS_CLOCK_ANCHOR_NAME = "echoes_manor_clock_anchor"
    const val KEY_STATE_V3 = "game_state_v3"
    const val KEY_CLOCK_ANCHOR = "clock_anchor_v3"
    const val STATE_FILE_NAME = "echoes_manor_state_v3.json"

    fun createAndroid(context: Context, catalog: CatalogBundle): ManorPersistence = ManorPersistence(
      v3Store = SharedPreferencesKeyValueStore.open(context, PREFS_V3_NAME),
      clockStore = SharedPreferencesKeyValueStore.open(context, PREFS_CLOCK_ANCHOR_NAME),
      legacyStore = SharedPreferencesKeyValueStore.open(context, V2ToV3Migration.LEGACY_PREFS_NAME),
      atomicFileDir = context.filesDir,
      catalog = catalog,
    )
  }
}
