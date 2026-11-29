package com.example.echoesmanor.game

enum class AppLanguage {
  UZ,
  EN,
}

data class LocalizedText(
  val uz: String,
  val en: String,
) {
  fun get(language: AppLanguage): String =
    when (language) {
      AppLanguage.UZ -> uz
      AppLanguage.EN -> en
    }
}

enum class ItemChain {
  BOTANY,
  WORKSHOP,
  KITCHEN,
  REWARD,
  GENERATOR,
}

enum class RewardKind {
  COINS,
  ENERGY,
  STARS,
}

data class ItemDef(
  val id: String,
  val chain: ItemChain,
  val level: Int,
  val maxLevel: Int,
  val name: LocalizedText,
  val description: LocalizedText,
  val emoji: String,
  val sellValue: Int,
  val spawnsChain: ItemChain? = null,
  val rewardKind: RewardKind? = null,
  val rewardAmount: Int = 0,
  val nextItemId: String? = null,
) {
  val isGenerator: Boolean
    get() = spawnsChain != null

  val isCollectibleReward: Boolean
    get() = rewardKind != null
}

data class BoardTile(
  val index: Int,
  val itemId: String? = null,
  val cobwebbed: Boolean = false,
)

data class StoryOrder(
  val id: String,
  val characterName: LocalizedText,
  val characterEmoji: String,
  val quote: LocalizedText,
  val requiredItemIds: List<String>,
  val rewardCoins: Int,
  val rewardStars: Int,
)

data class StoryChapter(
  val index: Int,
  val title: LocalizedText,
  val subtitle: LocalizedText,
  val iconEmoji: String,
  val accentColorHex: Long,
)

data class RestorationTask(
  val id: String,
  val chapterIndex: Int,
  val orderInChapter: Int,
  val title: LocalizedText,
  val description: LocalizedText,
  val starCost: Int,
  val rewardCoins: Int,
  val rewardEnergy: Int,
  val unlockItemId: String? = null,
  val dialogueSpeaker: LocalizedText,
  val dialogueEmoji: String,
  val dialogueLines: List<LocalizedText>,
)

data class GameState(
  val tiles: List<BoardTile>,
  val selectedTileIndex: Int? = null,
  val energy: Int = 50,
  val maxEnergy: Int = 50,
  val lastEnergyTickMs: Long = 0L,
  val coins: Int = 40,
  val stars: Int = 1,
  val xp: Int = 0,
  val playerLevel: Int = 1,
  val activeOrders: List<StoryOrder> = emptyList(),
  val completedOrderCount: Int = 0,
  val completedTaskIds: Set<String> = emptySet(),
  val discoveredItemIds: Set<String> = emptySet(),
  val activeDialogueTaskId: String? = null,
  val lastBanner: LocalizedText? = null,
  val mergeCounter: Int = 0,
  val language: AppLanguage = AppLanguage.UZ,
) {
  companion object {
    const val BOARD_ROWS = 7
    const val BOARD_COLS = 6
    const val BOARD_SIZE = BOARD_ROWS * BOARD_COLS
    const val ENERGY_REGEN_INTERVAL_MS = 20_000L
    const val ENERGY_REFILL_COST_COINS = 20
    const val ENERGY_REFILL_AMOUNT = 20
  }
}
