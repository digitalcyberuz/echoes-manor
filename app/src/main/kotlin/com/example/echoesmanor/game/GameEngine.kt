package com.example.echoesmanor.game

import kotlin.random.Random

object GameEngine {
  fun tickEnergy(state: GameState, nowMs: Long): GameState {
    if (state.lastEnergyTickMs <= 0L) {
      return state.copy(lastEnergyTickMs = nowMs)
    }
    if (state.energy >= state.maxEnergy) {
      return state.copy(lastEnergyTickMs = nowMs)
    }
    val elapsed = nowMs - state.lastEnergyTickMs
    if (elapsed < GameState.ENERGY_REGEN_INTERVAL_MS) return state

    val gained = (elapsed / GameState.ENERGY_REGEN_INTERVAL_MS).toInt()
    val newEnergy = (state.energy + gained).coerceAtMost(state.maxEnergy)
    val remainder = elapsed % GameState.ENERGY_REGEN_INTERVAL_MS
    val nextTick = if (newEnergy >= state.maxEnergy) nowMs else nowMs - remainder
    return state.copy(energy = newEnergy, lastEnergyTickMs = nextTick)
  }

  fun unlockedGeneratorChains(state: GameState): Set<ItemChain> =
    state.tiles
      .asSequence()
      .filter { !it.cobwebbed }
      .mapNotNull { GameCatalog.findItemOrNull(it.itemId)?.spawnsChain }
      .toSet()

  fun tapTile(
    state: GameState,
    index: Int,
    random: Random = Random.Default,
  ): GameState {
    val tile = state.tiles.getOrNull(index) ?: return state
    val selected = state.selectedTileIndex

    // Tapping an already selected tile handles double-tap actions (spawn or collect)
    if (selected == index) {
      val item = GameCatalog.findItemOrNull(tile.itemId) ?: return state.copy(selectedTileIndex = null)
      return when {
        item.isGenerator && !tile.cobwebbed -> spawnFromGenerator(state, index, random)
        item.isCollectibleReward && !tile.cobwebbed -> collectReward(state, index)
        else -> state.copy(selectedTileIndex = null)
      }
    }

    // If another tile is selected and user taps another tile, try move/merge!
    if (selected != null) {
      val fromTile = state.tiles.getOrNull(selected)
      if (fromTile != null && !fromTile.cobwebbed && fromTile.itemId != null) {
        val fromItem = GameCatalog.findItemOrNull(fromTile.itemId)
        val toItem = GameCatalog.findItemOrNull(tile.itemId)
        // Only auto-move/merge on tap if target is empty OR exact merge match;
        // otherwise switch selection to the tapped tile so browsing feels snappy.
        val isExactMerge = toItem != null && fromItem != null &&
          fromItem.id == toItem.id && fromItem.nextItemId != null
        if (tile.itemId == null || isExactMerge) {
          return moveOrMerge(state, selected, index)
        }
      }
    }

    return if (tile.itemId != null) {
      state.copy(selectedTileIndex = index)
    } else {
      state.copy(selectedTileIndex = null)
    }
  }

  fun spawnFromGenerator(
    state: GameState,
    generatorIndex: Int,
    random: Random = Random.Default,
  ): GameState {
    val tile = state.tiles.getOrNull(generatorIndex) ?: return state
    val genItem = GameCatalog.findItemOrNull(tile.itemId) ?: return state
    val targetChain = genItem.spawnsChain ?: return state
    if (tile.cobwebbed) return state

    if (state.energy <= 0) {
      return state.copy(
        lastBanner = LocalizedText(
          "Quvvat tugadi! ⚡ + tugmasi bilan to'ldiring.",
          "Out of energy! Tap ⚡ + to refill.",
        ),
      )
    }

    val emptyIndices = state.tiles.indices.filter { state.tiles[it].itemId == null }
    if (emptyIndices.isEmpty()) {
      return state.copy(
        lastBanner = LocalizedText(
          "Doska to'ldi! Joy ochish uchun birlashtiring.",
          "Board is full! Merge items to make space.",
        ),
      )
    }

    // Spawn mostly Lv1, occasionally Lv2 (18% chance) or bonus Coin/Energy (8% chance)
    val roll = random.nextInt(100)
    val spawnedId = when {
      roll < 6 -> "coin_1"
      roll < 10 -> "energy_1"
      roll < 26 -> chainLevelId(targetChain, 2)
      else -> chainLevelId(targetChain, 1)
    }

    val chosenIndex = emptyIndices[random.nextInt(emptyIndices.size)]
    val newTiles = state.tiles.toMutableList()
    newTiles[chosenIndex] = newTiles[chosenIndex].copy(itemId = spawnedId, cobwebbed = false)

    val spawnedDef = GameCatalog.item(spawnedId)
    return state.copy(
      tiles = newTiles,
      selectedTileIndex = generatorIndex,
      energy = (state.energy - 1).coerceAtLeast(0),
      discoveredItemIds = state.discoveredItemIds + spawnedId,
      lastBanner = LocalizedText(
        "${spawnedDef.emoji} ${spawnedDef.name.uz} paydo bo'ldi!",
        "Spawned ${spawnedDef.emoji} ${spawnedDef.name.en}!",
      ),
    )
  }

  fun collectReward(state: GameState, index: Int): GameState {
    val tile = state.tiles.getOrNull(index) ?: return state
    if (tile.cobwebbed) return state
    val item = GameCatalog.findItemOrNull(tile.itemId) ?: return state
    val kind = item.rewardKind ?: return state

    val newTiles = state.tiles.toMutableList()
    newTiles[index] = tile.copy(itemId = null)

    return when (kind) {
      RewardKind.COINS -> state.copy(
        tiles = newTiles,
        selectedTileIndex = null,
        coins = state.coins + item.rewardAmount,
        lastBanner = LocalizedText(
          "+${item.rewardAmount} 🪙 tanga qo'shildi!",
          "Collected +${item.rewardAmount} 🪙 coins!",
        ),
      )

      RewardKind.ENERGY -> state.copy(
        tiles = newTiles,
        selectedTileIndex = null,
        energy = (state.energy + item.rewardAmount).coerceAtMost(state.maxEnergy + 50),
        lastBanner = LocalizedText(
          "+${item.rewardAmount} ⚡ quvvat qo'shildi!",
          "Collected +${item.rewardAmount} ⚡ energy!",
        ),
      )

      RewardKind.STARS -> state.copy(
        tiles = newTiles,
        selectedTileIndex = null,
        stars = state.stars + item.rewardAmount,
        lastBanner = LocalizedText(
          "+${item.rewardAmount} ⭐ yulduz qo'shildi!",
          "Collected +${item.rewardAmount} ⭐ stars!",
        ),
      )
    }
  }

  fun moveOrMerge(state: GameState, fromIndex: Int, toIndex: Int): GameState {
    if (fromIndex == toIndex) return state
    val fromTile = state.tiles.getOrNull(fromIndex) ?: return state
    val toTile = state.tiles.getOrNull(toIndex) ?: return state
    if (fromTile.cobwebbed || fromTile.itemId == null) return state

    val fromItem = GameCatalog.findItemOrNull(fromTile.itemId) ?: return state
    val toItem = GameCatalog.findItemOrNull(toTile.itemId)

    // 1. Target is empty -> move
    if (toItem == null && !toTile.cobwebbed) {
      val newTiles = state.tiles.toMutableList()
      newTiles[fromIndex] = fromTile.copy(itemId = null)
      newTiles[toIndex] = toTile.copy(itemId = fromTile.itemId)
      return state.copy(tiles = newTiles, selectedTileIndex = toIndex)
    }

    // 2. Identical mergeable items -> MERGE (also clears cobweb on target!)
    if (toItem != null && fromItem.id == toItem.id && fromItem.nextItemId != null) {
      val upgradedId = fromItem.nextItemId
      val upgradedDef = GameCatalog.item(upgradedId)
      val wasDiscovery = upgradedId !in state.discoveredItemIds
      val wasCobweb = toTile.cobwebbed

      val newTiles = state.tiles.toMutableList()
      newTiles[fromIndex] = fromTile.copy(itemId = null)
      newTiles[toIndex] = toTile.copy(itemId = upgradedId, cobwebbed = false)

      val xpGain = 2 + if (wasDiscovery) 5 else 0 + if (wasCobweb) 3 else 0
      val coinBonus = if (wasDiscovery) 3 else 0
      val totalXp = state.xp + xpGain
      val newLevel = 1 + (totalXp / 25)

      val banner = when {
        wasCobweb -> LocalizedText(
          "O'rgimchak to'ri ochildi! ${upgradedDef.emoji} ${upgradedDef.name.uz}",
          "Cobweb cleared! Created ${upgradedDef.emoji} ${upgradedDef.name.en}",
        )
        wasDiscovery -> LocalizedText(
          "Yangi kashfiyot: ${upgradedDef.emoji} ${upgradedDef.name.uz} (+3 🪙)",
          "New discovery: ${upgradedDef.emoji} ${upgradedDef.name.en} (+3 🪙)",
        )
        else -> LocalizedText(
          "Birlashtirildi: ${upgradedDef.emoji} ${upgradedDef.name.uz}",
          "Merged into ${upgradedDef.emoji} ${upgradedDef.name.en}",
        )
      }

      return state.copy(
        tiles = newTiles,
        selectedTileIndex = toIndex,
        xp = totalXp,
        playerLevel = newLevel,
        coins = state.coins + coinBonus,
        discoveredItemIds = state.discoveredItemIds + upgradedId,
        mergeCounter = state.mergeCounter + 1,
        lastBanner = banner,
      )
    }

    // 3. Different items, target not cobwebbed -> swap
    if (toItem != null && !toTile.cobwebbed) {
      val newTiles = state.tiles.toMutableList()
      newTiles[fromIndex] = fromTile.copy(itemId = toTile.itemId)
      newTiles[toIndex] = toTile.copy(itemId = fromTile.itemId)
      return state.copy(tiles = newTiles, selectedTileIndex = toIndex)
    }

    return state
  }

  fun sellSelectedItem(state: GameState): GameState {
    val index = state.selectedTileIndex ?: return state
    val tile = state.tiles.getOrNull(index) ?: return state
    if (tile.cobwebbed) return state
    val item = GameCatalog.findItemOrNull(tile.itemId) ?: return state
    if (item.isGenerator || item.sellValue <= 0) return state

    val newTiles = state.tiles.toMutableList()
    newTiles[index] = tile.copy(itemId = null)

    return state.copy(
      tiles = newTiles,
      selectedTileIndex = null,
      coins = state.coins + item.sellValue,
      lastBanner = LocalizedText(
        "${item.emoji} ${item.name.uz} sotildi (+${item.sellValue} 🪙)",
        "Sold ${item.emoji} ${item.name.en} (+${item.sellValue} 🪙)",
      ),
    )
  }

  fun canFulfillOrder(state: GameState, order: StoryOrder): Boolean {
    val availableCounts = state.tiles
      .asSequence()
      .filter { !it.cobwebbed && it.itemId != null }
      .groupingBy { it.itemId!! }
      .eachCount()
      .toMutableMap()

    for (reqId in order.requiredItemIds) {
      val current = availableCounts[reqId] ?: 0
      if (current <= 0) return false
      availableCounts[reqId] = current - 1
    }
    return true
  }

  fun deliverOrder(state: GameState, orderId: String): GameState {
    val orderIndex = state.activeOrders.indexOfFirst { it.id == orderId }
    if (orderIndex < 0) return state
    val order = state.activeOrders[orderIndex]
    if (!canFulfillOrder(state, order)) return state

    val newTiles = state.tiles.toMutableList()
    for (reqId in order.requiredItemIds) {
      val matchIdx = newTiles.indexOfFirst { !it.cobwebbed && it.itemId == reqId }
      if (matchIdx < 0) return state
      newTiles[matchIdx] = newTiles[matchIdx].copy(itemId = null)
    }

    val nextOrderNumber = state.completedOrderCount + state.activeOrders.size + 1
    val updatedState = state.copy(tiles = newTiles)
    val replacementOrder = GameCatalog.createOrder(
      orderNumber = nextOrderNumber,
      unlockedChains = unlockedGeneratorChains(updatedState),
      completedTasks = state.completedTaskIds.size,
    )

    val newOrders = state.activeOrders.toMutableList()
    newOrders[orderIndex] = replacementOrder

    val totalXp = state.xp + 8
    return updatedState.copy(
      selectedTileIndex = null,
      coins = state.coins + order.rewardCoins,
      stars = state.stars + order.rewardStars,
      xp = totalXp,
      playerLevel = 1 + (totalXp / 25),
      activeOrders = newOrders,
      completedOrderCount = state.completedOrderCount + 1,
      lastBanner = LocalizedText(
        "Buyurtma topshirildi! +${order.rewardCoins} 🪙, +${order.rewardStars} ⭐",
        "Order delivered! +${order.rewardCoins} 🪙, +${order.rewardStars} ⭐",
      ),
    )
  }

  fun buyEnergyRefill(state: GameState): GameState {
    if (state.coins < GameState.ENERGY_REFILL_COST_COINS) {
      return state.copy(
        lastBanner = LocalizedText(
          "Tangalar yetarli emas (${GameState.ENERGY_REFILL_COST_COINS} 🪙 kerak).",
          "Not enough coins (need ${GameState.ENERGY_REFILL_COST_COINS} 🪙).",
        ),
      )
    }
    return state.copy(
      coins = state.coins - GameState.ENERGY_REFILL_COST_COINS,
      energy = state.energy + GameState.ENERGY_REFILL_AMOUNT,
      lastBanner = LocalizedText(
        "+${GameState.ENERGY_REFILL_AMOUNT} ⚡ quvvat to'ldirildi!",
        "Refilled +${GameState.ENERGY_REFILL_AMOUNT} ⚡ energy!",
      ),
    )
  }

  fun isTaskUnlocked(state: GameState, task: RestorationTask): Boolean {
    if (task.id in state.completedTaskIds) return false
    val chapterTasks = GameCatalog.restorationTasks.filter { it.chapterIndex == task.chapterIndex }
    val previousInChapter = chapterTasks.filter { it.orderInChapter < task.orderInChapter }
    if (previousInChapter.any { it.id !in state.completedTaskIds }) return false

    if (task.chapterIndex == 0) return true
    val prevChapterTasks = GameCatalog.restorationTasks.filter { it.chapterIndex == task.chapterIndex - 1 }
    return prevChapterTasks.all { it.id in state.completedTaskIds }
  }

  fun completeRestorationTask(
    state: GameState,
    taskId: String,
    random: Random = Random.Default,
  ): GameState {
    val task = GameCatalog.task(taskId) ?: return state
    if (!isTaskUnlocked(state, task)) return state
    if (state.stars < task.starCost) {
      return state.copy(
        lastBanner = LocalizedText(
          "Yulduzlar yetarli emas (${task.starCost} ⭐ kerak).",
          "Need ${task.starCost} ⭐ stars to restore this!",
        ),
      )
    }

    val newTiles = state.tiles.toMutableList()
    var discovered = state.discoveredItemIds
    if (task.unlockItemId != null) {
      val emptyIndices = newTiles.indices.filter { newTiles[it].itemId == null }
      val targetSlot = if (emptyIndices.isNotEmpty()) {
        emptyIndices[random.nextInt(emptyIndices.size)]
      } else {
        // Replace a lowest-level non-generator item if board is completely full
        newTiles.indices.firstOrNull {
          val def = GameCatalog.findItemOrNull(newTiles[it].itemId)
          def != null && !def.isGenerator && !newTiles[it].cobwebbed
        } ?: -1
      }
      if (targetSlot >= 0) {
        newTiles[targetSlot] = newTiles[targetSlot].copy(itemId = task.unlockItemId, cobwebbed = false)
        discovered = discovered + task.unlockItemId
      }
    }

    val totalXp = state.xp + 15
    return state.copy(
      tiles = newTiles,
      stars = state.stars - task.starCost,
      coins = state.coins + task.rewardCoins,
      energy = state.energy + task.rewardEnergy,
      xp = totalXp,
      playerLevel = 1 + (totalXp / 25),
      completedTaskIds = state.completedTaskIds + task.id,
      discoveredItemIds = discovered,
      activeDialogueTaskId = task.id,
      lastBanner = LocalizedText(
        "Tiklandi: ${task.title.uz}! (+${task.rewardCoins} 🪙, +${task.rewardEnergy} ⚡)",
        "Restored: ${task.title.en}! (+${task.rewardCoins} 🪙, +${task.rewardEnergy} ⚡)",
      ),
    )
  }

  fun dismissDialogue(state: GameState): GameState =
    state.copy(activeDialogueTaskId = null)

  fun toggleLanguage(state: GameState): GameState =
    state.copy(
      language = if (state.language == AppLanguage.UZ) AppLanguage.EN else AppLanguage.UZ,
    )

  private fun chainLevelId(chain: ItemChain, level: Int): String =
    when (chain) {
      ItemChain.BOTANY -> "bot_$level"
      ItemChain.WORKSHOP -> "work_$level"
      ItemChain.KITCHEN -> "kit_$level"
      else -> "bot_1"
    }
}
