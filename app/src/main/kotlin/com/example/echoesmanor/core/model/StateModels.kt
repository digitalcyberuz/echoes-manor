package com.example.echoesmanor.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ApplianceSlotState(
  val applianceItemId: String,
  val applianceId: String,
  val level: Int,
  val status: ApplianceState = ApplianceState.IDLE,
  val loadedInputIds: List<String> = emptyList(),
  val activeRecipeId: String? = null,
  val cookStartedElapsedMs: Long = 0L,
  val cookEndsElapsedMs: Long = 0L,
  val cookRemainingMs: Long = 0L,
  val outputItemId: String? = null,
)

@Serializable
data class BoardTileState(
  val index: Int,
  val itemId: String? = null,
  val crateHitsRemaining: Int = 0,
  val cobwebbed: Boolean = false,
  val bubbleGemCost: Int = 0,
  val bubbleExpiresElapsedMs: Long = 0L,
  val bubbleRemainingMs: Long = 0L,
  val genCharges: Int = 0,
  val genCooldownEndsElapsedMs: Long = 0L,
  val genCooldownRemainingMs: Long = 0L,
  val passiveQueuedDrops: Int = 0,
  val passiveNextDropElapsedMs: Long = 0L,
  val passiveNextDropRemainingMs: Long = 0L,
  val appliance: ApplianceSlotState? = null,
) {
  val isLocked: Boolean
    get() = crateHitsRemaining > 0 || cobwebbed

  val isBubble: Boolean
    get() = bubbleGemCost > 0 && itemId != null

  val isEmpty: Boolean
    get() = itemId == null && crateHitsRemaining == 0 && appliance == null

  fun resolveKind(catalogLookup: (String) -> ItemDef?): TileKind {
    if (crateHitsRemaining >= 2) return TileKind.CRATE_2
    if (crateHitsRemaining == 1) return TileKind.CRATE_1
    if (cobwebbed && itemId != null) return TileKind.COBWEBBED
    if (isBubble) return TileKind.TIMED_BUBBLE
    if (appliance != null) return TileKind.APPLIANCE
    val id = itemId ?: return TileKind.EMPTY
    val def = catalogLookup(id) ?: return TileKind.ITEM
    return when (def.category) {
      ItemCategory.GENERATOR -> TileKind.GENERATOR
      ItemCategory.PASSIVE_SPAWNER -> TileKind.PASSIVE_SPAWNER
      ItemCategory.APPLIANCE -> TileKind.APPLIANCE
      else -> TileKind.ITEM
    }
  }
}

@Serializable
data class PantryEntry(
  val slotIndex: Int,
  val itemId: String,
  val applianceState: ApplianceSlotState? = null,
)

@Serializable
data class PantryState(
  val unlockedPermanentSlots: Int = 5,
  val bonusWingPantrySlots: Int = 0,
  val temporarySeasonalSlots: Int = 0,
  val entries: List<PantryEntry> = emptyList(),
) {
  val totalCapacity: Int
    get() = (unlockedPermanentSlots + bonusWingPantrySlots).coerceAtMost(45) + temporarySeasonalSlots

  val freeSlots: Int
    get() = (totalCapacity - entries.size).coerceAtLeast(0)
}

@Serializable
data class WorkshopDrawerState(
  val capacity: Int = 12,
  val partItemIds: List<String> = emptyList(),
) {
  val freeSlots: Int
    get() = (capacity - partItemIds.size).coerceAtLeast(0)
}

@Serializable
data class ActiveOrder(
  val id: String,
  val slotIndex: Int,
  val orderType: OrderType,
  val characterId: String,
  val quoteKey: String,
  val requiredItemIds: List<String>,
  val rewardCoins: Int,
  val rewardStars: Int = 0,
  val rewardXp: Int = 15,
  val rewardClueId: String? = null,
  val rewardCardPackStars: Int = 0,
  val expiresElapsedMs: Long = 0L,
  val remainingMs: Long = 0L,
)

@Serializable
data class ClueProgressState(
  val discoveredClueIds: Set<String> = emptySet(),
  val pinnedClueIds: Set<String> = emptySet(),
  val claimedDeductionClueIds: Set<String> = emptySet(),
  val characterAffinity: Map<String, Int> = emptyMap(),
  val dialogueChoiceSelections: Map<String, Int> = emptyMap(),
)

@Serializable
data class LiveOpsState(
  val decreeDayAnchorEpochDay: Long = 0L,
  val decreeProgress: Map<String, Int> = emptyMap(),
  val claimedDecreeIds: Set<String> = emptySet(),
  val decreeBonusClaimed: Boolean = false,
  val banquetStreakTier: Int = 0,
  val banquetStreakExpiresElapsedMs: Long = 0L,
  val banquetStreakRemainingMs: Long = 0L,
  val graceShieldAvailable: Boolean = true,
  val collectedCardIds: Set<String> = emptySet(),
  val claimedAlbumSetIds: Set<String> = emptySet(),
  val albumDuplicateStars: Int = 0,
  val royalPassSeals: Int = 0,
  val royalPassTier: Int = 1,
  val royalPassPremium: Boolean = false,
  val claimedFreePassTiers: Set<Int> = emptySet(),
  val claimedPremiumPassTiers: Set<Int> = emptySet(),
  val festivalTokens: Int = 0,
  val claimedFestivalTiers: Set<Int> = emptySet(),
)

@Serializable
data class EconomyState(
  val energy: Int = 100,
  val maxEnergy: Int = 100,
  val energyRegenEndsElapsedMs: Long = 0L,
  val energyRegenRemainingMs: Long = 0L,
  val coins: Int = 60,
  val gems: Int = 25,
  val stars: Int = 0,
  val xp: Int = 0,
  val playerLevel: Int = 1,
  val dailyDayAnchorEpochDay: Long = 0L,
  val dailyCoinEnergyPurchases: Int = 0,
  val dailyGemEnergyPurchases: Int = 0,
  val dailyFreeRerollsUsed: Int = 0,
  val dailyRvEnergyCount: Int = 0,
  val dailyRvSkipCount: Int = 0,
  val dailyRvOrderCount: Int = 0,
  val dailyRvShopCount: Int = 0,
  val completedOrderCount: Int = 0,
  val completedEvidenceOrdersToday: Int = 0,
) {
  val totalDailyRvUsed: Int
    get() = dailyRvEnergyCount + dailyRvSkipCount + dailyRvOrderCount + dailyRvShopCount
}

@Serializable
data class ClockAnchor(
  val lastBootCount: Long = 0L,
  val lastMonotonicMs: Long = 0L,
  val lastWallUtcMs: Long = 0L,
  val lastVerifiedServerUtcMs: Long = 0L,
)

@Serializable
data class ManorGameState(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val language: AppLanguage = AppLanguage.UZ,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val sfxVolume: Float = 1.0f,
  val bgmVolume: Float = 0.7f,
  val confirmHighGemSpend: Boolean = true,
  val board: List<BoardTileState> = emptyList(),
  val emergencyGraceBufferItemIds: List<String> = emptyList(),
  val pantry: PantryState = PantryState(),
  val workshopDrawer: WorkshopDrawerState = WorkshopDrawerState(),
  val economy: EconomyState = EconomyState(),
  val activeOrders: List<ActiveOrder> = emptyList(),
  val currentWingIndex: Int = 1,
  val currentDay: Int = 1,
  val completedTaskIds: Set<String> = emptySet(),
  val claimedDayChestDays: Set<Int> = emptySet(),
  val decorChoices: Map<Int, Int> = emptyMap(),
  val unlockedGeneratorFamilies: Set<String> = setOf("gen_pantry"),
  val unlockedApplianceIds: Set<String> = emptySet(),
  val applianceMaxTier: Map<String, Int> = emptyMap(),
  val discoveredItemIds: Set<String> = setOf("gen_pantry_1", "bak_1", "dai_1"),
  val clueState: ClueProgressState = ClueProgressState(),
  val liveOps: LiveOpsState = LiveOpsState(),
  val migratedFromV2: Boolean = false,
  val v2BonusAwarded: Boolean = false,
) {
  companion object {
    const val BOARD_ROWS = 7
    const val BOARD_COLS = 7
    const val BOARD_SIZE = BOARD_ROWS * BOARD_COLS
    const val CURRENT_SCHEMA_VERSION = 3
  }
}
