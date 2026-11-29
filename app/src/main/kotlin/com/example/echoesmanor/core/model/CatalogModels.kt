package com.example.echoesmanor.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ItemDef(
  val id: String,
  val category: ItemCategory,
  val chain: ItemChain,
  val level: Int,
  val maxLevel: Int,
  val nextItemId: String? = null,
  val sellValue: Int = 0,
  val bubbleGemCost: Int = 0,
  val rewardKind: RewardKind? = null,
  val rewardAmount: Int = 0,
  val chestDropCount: Int = 0,
  val chestUnlockSec: Int = 0,
  val eebCost: Int = 1,
  val spriteAtlas: String,
  val spriteKey: String,
  val nameKey: String,
  val descKey: String,
  val sourceGeneratorIds: List<String> = emptyList(),
  val sourceApplianceId: String? = null,
) {
  val isGenerator: Boolean
    get() = category == ItemCategory.GENERATOR

  val isPassiveSpawner: Boolean
    get() = category == ItemCategory.PASSIVE_SPAWNER

  val isAppliance: Boolean
    get() = category == ItemCategory.APPLIANCE

  val isCollectibleReward: Boolean
    get() = rewardKind != null && rewardKind != RewardKind.CHEST

  val isSellable: Boolean
    get() = !isGenerator && !isPassiveSpawner && !isAppliance && sellValue > 0
}

@Serializable
data class GeneratorDef(
  val itemId: String,
  val familyId: String,
  val level: Int,
  val maxLevel: Int,
  val nextItemId: String? = null,
  val isPassiveSpawner: Boolean = false,
  val maxCharges: Int = 0,
  val cooldownSec: Int,
  val energyCost: Int = 1,
  val doubleDropChance: Double = 0.0,
  val maxQueuedDrops: Int = 0,
  val unlockWing: Int,
  val unlockTaskId: String,
  val dropWeights: Map<String, Double>,
)

@Serializable
data class ApplianceTierDef(
  val itemId: String,
  val applianceId: String,
  val level: Int,
  val maxLevel: Int,
  val nextTierId: String? = null,
  val slotCount: Int,
  val speedMultiplier: Double,
  val bonusDropChance: Double = 0.0,
  val bonusItemId: String? = null,
  val unlockWing: Int,
  val unlockTaskId: String,
  val nameKey: String,
  val descKey: String,
  val spriteKey: String,
)

@Serializable
data class ApplianceDef(
  val id: String,
  val unlockWing: Int,
  val unlockTaskId: String,
  val nameKey: String,
  val spriteKey: String,
  val tiers: List<ApplianceTierDef>,
) {
  fun tier(level: Int): ApplianceTierDef? = tiers.firstOrNull { it.level == level }
}

@Serializable
data class RecipeDef(
  val id: String,
  val applianceId: String,
  val minApplianceLevel: Int,
  val inputItemIds: List<String>,
  val outputItemId: String,
  val cookDurationSec: Int,
  val sellValue: Int,
  val claimXp: Int,
  val orderBenchmarkCoins: Int,
  val unlockWing: Int,
  val unlockTaskId: String,
  val nameKey: String,
)

@Serializable
data class StyleOptionDef(
  val index: Int,
  val themeId: String,
  val labelKey: String,
  val primaryHex: String,
  val accentHex: String,
)

@Serializable
data class DialogueChoiceOptionDef(
  val index: Int,
  val tone: String,
  val labelKey: String,
  val responseKey: String,
  val affinityDelta: Int,
)

@Serializable
data class DialogueBeatDef(
  val speakerId: String,
  val emotion: PortraitEmotion,
  val lineKey: String,
  val choices: List<DialogueChoiceOptionDef> = emptyList(),
)

@Serializable
data class ChoreTaskDef(
  val id: String,
  val wingIndex: Int,
  val day: Int,
  val orderInDay: Int,
  val type: TaskType,
  val titleKey: String,
  val descKey: String,
  val coinCost: Int = 0,
  val starCost: Int = 0,
  val rewardXp: Int,
  val rewardStars: Int = 0,
  val rewardCoins: Int = 0,
  val rewardEnergy: Int = 0,
  val rewardGems: Int = 0,
  val rewardCardPackStars: Int = 0,
  val unlocksItemId: String? = null,
  val unlocksPantrySlots: Int = 0,
  val unlocksClueBoard: Boolean = false,
  val clueId: String? = null,
  val hasStyleChoice: Boolean = false,
  val styleOptions: List<StyleOptionDef> = emptyList(),
  val dialogueBeats: List<DialogueBeatDef>,
)

@Serializable
data class DayDef(
  val day: Int,
  val wingIndex: Int,
  val titleKey: String,
  val completionChestStars: Int = 2,
  val evidenceOrderCount: Int = 2,
  val evidenceOrderStarsEach: Int = 2,
  val taskIds: List<String>,
)

@Serializable
data class WingDef(
  val index: Int,
  val id: String,
  val titleKey: String,
  val subtitleKey: String,
  val cliffhangerKey: String,
  val days: List<Int>,
  val totalStarSpend: Int,
  val styleOptions: List<StyleOptionDef>,
)

@Serializable
data class WingsCatalog(
  val wings: List<WingDef>,
  val days: List<DayDef>,
  val tasks: List<ChoreTaskDef>,
)

@Serializable
data class ClueDef(
  val id: String,
  val wingIndex: Int,
  val suspectId: String,
  val sourceTaskId: String,
  val evidenceOrderTriggerDay: Int,
  val titleKey: String,
  val summaryKey: String,
  val deductionKey: String,
  val spriteKey: String,
  val linksToClueIds: List<String> = emptyList(),
  val deductionRewardGems: Int = 10,
  val deductionRewardItemId: String = "energy_3",
)

@Serializable
data class AlbumCardDef(
  val id: String,
  val setId: String,
  val indexInSet: Int,
  val rarityStars: Int,
  val nameKey: String,
  val spriteKey: String,
)

@Serializable
data class AlbumSetDef(
  val id: String,
  val index: Int,
  val titleKey: String,
  val rewardGems: Int,
  val rewardEnergy: Int,
  val cards: List<AlbumCardDef>,
)

@Serializable
data class DailyDecreeDef(
  val id: String,
  val metric: String,
  val targetCount: Int,
  val titleKey: String,
  val rewardEnergy: Int = 0,
  val rewardCoins: Int = 0,
  val rewardGems: Int = 0,
  val rewardXp: Int = 0,
  val rewardCardPackStars: Int = 0,
)

@Serializable
data class RoyalPassTierDef(
  val tier: Int,
  val requiredSeals: Int,
  val freeRewardType: String,
  val freeRewardAmount: Int,
  val freeRewardItemId: String? = null,
  val premiumRewardType: String,
  val premiumRewardAmount: Int,
  val premiumRewardItemId: String? = null,
)

@Serializable
data class SilkRoadFestivalTierDef(
  val tier: Int,
  val tokensRequired: Int,
  val rewardType: String,
  val rewardAmount: Int,
  val rewardItemId: String? = null,
)

@Serializable
data class AlbumLiveOpsCatalog(
  val albumSeasonDays: Int,
  val grandAlbumRewardGems: Int,
  val grandAlbumRewardEnergy: Int,
  val duplicateValuesByRarity: Map<Int, Int>,
  val duplicateVaultTiers: Map<Int, String>,
  val albumSets: List<AlbumSetDef>,
  val dailyDecreeBonusChestGems: Int,
  val dailyDecreeBonusChestEnergy: Int,
  val dailyDecreeBonusChestCardStars: Int,
  val dailyDecreeBonusChestPassSeals: Int,
  val dailyDecrees: List<DailyDecreeDef>,
  val banquetStreakWindowSec: Int,
  val royalPassTiers: List<RoyalPassTierDef>,
  val festivalTiers: List<SilkRoadFestivalTierDef>,
)

@Serializable
data class LevelRewardDef(
  val level: Int,
  val maxEnergy: Int,
  val xpToNextLevel: Int,
  val cumulativeXp: Int,
  val rewardGems: Int,
  val rewardItemIds: List<String> = emptyList(),
  val rewardCardPackStars: Int = 0,
)

@Serializable
data class EconomyConfig(
  val schemaVersion: Int,
  val baseEnergyCap: Int,
  val energyPerLevel: Int,
  val maxLevelEnergyBonus: Int,
  val maxEnergyCap: Int,
  val energyOverflowHardCap: Int,
  val regenIntervalSec: Int,
  val startingEnergy: Int,
  val startingCoins: Int,
  val startingGems: Int,
  val startingStars: Int,
  val season1StarsEarned: Int,
  val season1StarsSpent: Int,
  val season1ChoreCoinTotal: Int,
  val bubbleDurationSec: Int,
  val bubbleSpawnChance: Double,
  val pantryStartSlots: Int,
  val pantryMaxSlots: Int,
  val pantrySlotGemCosts: List<Int>,
  val workshopDrawerSlots: Int,
  val dailyCoinBoosterCost: Int,
  val dailyCoinBoosterEnergy: Int,
  val dailyCoinBoosterMax: Int,
  val gemEnergyRefillAmount: Int,
  val gemEnergyRefillCosts: List<Int>,
  val dailyRvCap: Int,
  val dailyFreeRerolls: Int,
  val extraRerollGemCost: Int,
  val emergencyGraceBufferMaxSlotsSeason1: Int,
  val emergencyGraceBufferMaxSlotsFuture: Int,
  val levelCurve: List<LevelRewardDef>,
)
