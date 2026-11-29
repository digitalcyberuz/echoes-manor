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
  COFFEE,
  SEAFOOD,
  DECOR,
  REWARD,
  GENERATOR,
}

enum class RewardKind {
  COINS,
  ENERGY,
  GEMS,
  STARS,
}

data class ItemDef(
  val id: String,
  val chain: ItemChain,
  val level: Int,
  val maxLevel: Int,
  val name: LocalizedText,
  val description: LocalizedText,
  val sellValue: Int,
  val spawnsChain: ItemChain? = null,
  val rewardKind: RewardKind? = null,
  val rewardAmount: Int = 0,
  val nextItemId: String? = null,
  val bubbleGemCost: Int = 0,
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
  val sealedCrate: Boolean = false,
  val bubbleGemCost: Int = 0,
) {
  val isLocked: Boolean
    get() = cobwebbed || sealedCrate

  val isBubble: Boolean
    get() = bubbleGemCost > 0 && itemId != null
}

data class StoryOrder(
  val id: String,
  val characterName: LocalizedText,
  val characterId: String,
  val quote: LocalizedText,
  val requiredItemIds: List<String>,
  val rewardCoins: Int,
  val rewardStars: Int,
  val rewardGems: Int = 0,
)

data class StoryChapter(
  val index: Int,
  val title: LocalizedText,
  val subtitle: LocalizedText,
  val accentColorHex: Long,
)

data class StyleOption(
  val index: Int,
  val label: LocalizedText,
  val primaryHex: Long,
  val accentHex: Long,
)

data class DialogueLine(
  val speakerId: String,
  val speakerName: LocalizedText,
  val text: LocalizedText,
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
  val rewardGems: Int = 3,
  val unlockItemId: String? = null,
  val styleOptions: List<StyleOption> = emptyList(),
  val dialogueLines: List<DialogueLine>,
)

data class GameState(
  val tiles: List<BoardTile>,
  val backpack: List<String> = emptyList(),
  val selectedTileIndex: Int? = null,
  val energy: Int = 60,
  val maxEnergy: Int = 60,
  val lastEnergyTickMs: Long = 0L,
  val coins: Int = 60,
  val gems: Int = 25,
  val stars: Int = 1,
  val xp: Int = 0,
  val playerLevel: Int = 1,
  val activeOrders: List<StoryOrder> = emptyList(),
  val completedOrderCount: Int = 0,
  val completedTaskIds: Set<String> = emptySet(),
  val decorChoices: Map<String, Int> = emptyMap(),
  val discoveredItemIds: Set<String> = emptySet(),
  val activeDialogueTaskId: String? = null,
  val pendingStyleTaskId: String? = null,
  val lastBanner: LocalizedText? = null,
  val lastMergeTileIndex: Int? = null,
  val mergeCounter: Int = 0,
  val soundEnabled: Boolean = true,
  val language: AppLanguage = AppLanguage.UZ,
) {
  companion object {
    const val BOARD_ROWS = 7
    const val BOARD_COLS = 6
    const val BOARD_SIZE = BOARD_ROWS * BOARD_COLS
    const val BACKPACK_CAPACITY = 6
    const val ENERGY_REGEN_INTERVAL_MS = 20_000L
    const val ENERGY_REFILL_COST_COINS = 25
    const val ENERGY_REFILL_COST_GEMS = 10
    const val ENERGY_REFILL_AMOUNT = 25
  }
}
