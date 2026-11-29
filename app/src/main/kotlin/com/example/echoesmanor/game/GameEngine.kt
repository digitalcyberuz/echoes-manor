package com.example.echoesmanor.game

import kotlin.random.Random

object GameEngine {
  fun tickEnergy(state: GameState, nowMs: Long): GameState {
    if (state.lastEnergyTickMs <= 0L) return state.copy(lastEnergyTickMs = nowMs)
    if (state.energy >= state.maxEnergy) return state.copy(lastEnergyTickMs = nowMs)

    val elapsed = nowMs - state.lastEnergyTickMs
    if (elapsed < GameState.ENERGY_REGEN_INTERVAL_MS) return state

    val gained = (elapsed / GameState.ENERGY_REGEN_INTERVAL_MS).toInt()
    val newEnergy = (state.energy + gained).coerceAtMost(state.maxEnergy)
    val remainder = elapsed % GameState.ENERGY_REGEN_INTERVAL_MS
    val nextTick = if (newEnergy >= state.maxEnergy) nowMs else nowMs - remainder
    return state.copy(energy = newEnergy, lastEnergyTickMs = nextTick)
  }

  fun unlockedGeneratorChains(state: GameState): Set<ItemChain> {
    val boardChains = state.tiles
      .asSequence()
      .filter { !it.isLocked && !it.isBubble }
      .mapNotNull { GameCatalog.findItemOrNull(it.itemId)?.spawnsChain }
    val bagChains = state.backpack
      .asSequence()
      .mapNotNull { GameCatalog.findItemOrNull(it)?.spawnsChain }
    return (boardChains + bagChains).toSet()
  }

  fun tapTile(
    state: GameState,
    index: Int,
    random: Random = Random.Default,
  ): GameState {
    val tile = state.tiles.getOrNull(index) ?: return state
    val selected = state.selectedTileIndex

    if (tile.sealedCrate) {
      return state.copy(
        selectedTileIndex = index,
        lastBanner = LocalizedText(
          "Quti muhrlangan! Yonidagi katakda birlashtirish bajarsangiz ochiladi.",
          "Sealed crate! Merge items in an adjacent tile to crack it open.",
        ),
      )
    }

    if (selected == index) {
      if (tile.isBubble) {
        return state
      }
      val item = GameCatalog.findItemOrNull(tile.itemId) ?: return state.copy(selectedTileIndex = null)
      return when {
        item.isGenerator && !tile.isLocked -> spawnFromGenerator(state, index, random)
        item.isCollectibleReward && !tile.isLocked -> collectReward(state, index)
        else -> state.copy(selectedTileIndex = null)
      }
    }

    if (selected != null) {
      val fromTile = state.tiles.getOrNull(selected)
      if (fromTile != null && !fromTile.isLocked && !fromTile.isBubble && fromTile.itemId != null) {
        val fromItem = GameCatalog.findItemOrNull(fromTile.itemId)
        val toItem = GameCatalog.findItemOrNull(tile.itemId)
        val isExactMerge = !tile.isBubble && !tile.sealedCrate &&
          toItem != null && fromItem != null &&
          fromItem.id == toItem.id && fromItem.nextItemId != null
        if ((tile.itemId == null && !tile.sealedCrate) || isExactMerge) {
          return moveOrMerge(state, selected, index, random)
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
    if (tile.isLocked || tile.isBubble) return state

    if (state.energy <= 0) {
      return state.copy(
        lastBanner = LocalizedText(
          "Quvvat tugadi! ⚡ + tugmasini bosib to'ldiring.",
          "Out of energy! Tap ⚡ + to refill.",
        ),
      )
    }

    val emptyIndices = state.tiles.indices.filter {
      state.tiles[it].itemId == null && !state.tiles[it].sealedCrate
    }
    if (emptyIndices.isEmpty()) {
      return state.copy(
        lastBanner = LocalizedText(
          "Doska to'ldi! Joy ochish uchun birlashtiring yoki Sumkaga soling.",
          "Board full! Merge items or stash one in your Backpack.",
        ),
      )
    }

    val roll = random.nextInt(100)
    val lv2Chance = if (genItem.level >= 2) 32 else 18
    val lv3Chance = if (genItem.level >= 2) 8 else 0
    val spawnedId = when {
      roll < 5 -> "coin_1"
      roll < 8 -> "energy_1"
      roll < 8 + lv3Chance -> chainLevelId(targetChain, 3)
      roll < 8 + lv3Chance + lv2Chance -> chainLevelId(targetChain, 2)
      else -> chainLevelId(targetChain, 1)
    }

    val chosenIndex = emptyIndices[random.nextInt(emptyIndices.size)]
    val newTiles = state.tiles.toMutableList()
    newTiles[chosenIndex] = BoardTile(index = chosenIndex, itemId = spawnedId)

    val spawnedDef = GameCatalog.item(spawnedId)
    return state.copy(
      tiles = newTiles,
      selectedTileIndex = generatorIndex,
      energy = (state.energy - 1).coerceAtLeast(0),
      discoveredItemIds = state.discoveredItemIds + spawnedId,
      lastBanner = LocalizedText(
        "${spawnedDef.name.uz} tayyor bo'ldi!",
        "Spawned ${spawnedDef.name.en}!",
      ),
    )
  }

  fun collectReward(state: GameState, index: Int): GameState {
    val tile = state.tiles.getOrNull(index) ?: return state
    if (tile.isLocked || tile.isBubble) return state
    val item = GameCatalog.findItemOrNull(tile.itemId) ?: return state
    val kind = item.rewardKind ?: return state

    val newTiles = state.tiles.toMutableList()
    newTiles[index] = BoardTile(index = index)

    return when (kind) {
      RewardKind.COINS -> state.copy(
        tiles = newTiles,
        selectedTileIndex = null,
        coins = state.coins + item.rewardAmount,
        lastBanner = LocalizedText("+${item.rewardAmount} 🪙 olindi!", "Collected +${item.rewardAmount} 🪙!"),
      )
      RewardKind.ENERGY -> state.copy(
        tiles = newTiles,
        selectedTileIndex = null,
        energy = (state.energy + item.rewardAmount).coerceAtMost(state.maxEnergy + 60),
        lastBanner = LocalizedText("+${item.rewardAmount} ⚡ qo'shildi!", "Collected +${item.rewardAmount} ⚡!"),
      )
      RewardKind.GEMS -> state.copy(
        tiles = newTiles,
        selectedTileIndex = null,
        gems = state.gems + item.rewardAmount,
        lastBanner = LocalizedText("+${item.rewardAmount} 💎 olindi!", "Collected +${item.rewardAmount} 💎!"),
      )
      RewardKind.STARS -> state.copy(
        tiles = newTiles,
        selectedTileIndex = null,
        stars = state.stars + item.rewardAmount,
        lastBanner = LocalizedText("+${item.rewardAmount} ⭐ olindi!", "Collected +${item.rewardAmount} ⭐!"),
      )
    }
  }

  fun moveOrMerge(
    state: GameState,
    fromIndex: Int,
    toIndex: Int,
    random: Random = Random.Default,
  ): GameState {
    if (fromIndex == toIndex) return state
    val fromTile = state.tiles.getOrNull(fromIndex) ?: return state
    val toTile = state.tiles.getOrNull(toIndex) ?: return state
    if (fromTile.isLocked || fromTile.isBubble || fromTile.itemId == null) return state
    if (toTile.sealedCrate || toTile.isBubble) return state

    val fromItem = GameCatalog.findItemOrNull(fromTile.itemId) ?: return state
    val toItem = GameCatalog.findItemOrNull(toTile.itemId)

    // 1. Move to empty cell
    if (toItem == null && !toTile.cobwebbed) {
      val newTiles = state.tiles.toMutableList()
      newTiles[fromIndex] = BoardTile(index = fromIndex)
      newTiles[toIndex] = BoardTile(index = toIndex, itemId = fromTile.itemId)
      return state.copy(tiles = newTiles, selectedTileIndex = toIndex)
    }

    // 2. Identical mergeable items -> MERGE (+ crack adjacent sealed crates + optional bubble!)
    if (toItem != null && fromItem.id == toItem.id && fromItem.nextItemId != null) {
      val upgradedId = fromItem.nextItemId
      val upgradedDef = GameCatalog.item(upgradedId)
      val wasDiscovery = upgradedId !in state.discoveredItemIds
      val wasCobweb = toTile.cobwebbed

      val newTiles = state.tiles.toMutableList()
      newTiles[fromIndex] = BoardTile(index = fromIndex)
      newTiles[toIndex] = BoardTile(index = toIndex, itemId = upgradedId)

      // Crack adjacent sealed crates around the merge site (Microfun/Happibits signature!)
      var crackedCount = 0
      val newlyDiscovered = mutableSetOf(upgradedId)
      for (adj in adjacentIndices(toIndex)) {
        val adjTile = newTiles[adj]
        if (adjTile.sealedCrate) {
          newTiles[adj] = adjTile.copy(sealedCrate = false)
          adjTile.itemId?.let { newlyDiscovered += it }
          crackedCount++
        }
      }

      // Chance to spawn a Bonus Merge Bubble on Lv3+ merges
      var spawnedBubble = false
      if (upgradedDef.bubbleGemCost > 0 && random.nextInt(100) < 22) {
        val emptySlots = newTiles.indices.filter {
          newTiles[it].itemId == null && !newTiles[it].sealedCrate
        }
        if (emptySlots.isNotEmpty()) {
          val bubbleIdx = emptySlots[random.nextInt(emptySlots.size)]
          newTiles[bubbleIdx] = BoardTile(
            index = bubbleIdx,
            itemId = upgradedId,
            bubbleGemCost = upgradedDef.bubbleGemCost,
          )
          spawnedBubble = true
        }
      }

      val xpGain = 2 + (if (wasDiscovery) 5 else 0) + (if (wasCobweb) 3 else 0) + crackedCount * 2
      val coinBonus = if (wasDiscovery) 4 else 0
      val totalXp = state.xp + xpGain
      val newLevel = 1 + (totalXp / 30)

      val banner = when {
        crackedCount > 0 -> LocalizedText(
          "Quti ochildi! ${upgradedDef.name.uz} hosil bo'ldi.",
          "Cracked $crackedCount crate(s)! Merged ${upgradedDef.name.en}.",
        )
        wasCobweb -> LocalizedText(
          "To'r ochildi: ${upgradedDef.name.uz}!",
          "Cobweb cleared: ${upgradedDef.name.en}!",
        )
        spawnedBubble -> LocalizedText(
          "Pufakcha paydo bo'ldi! 🫧 ${upgradedDef.name.uz}",
          "Bonus Bubble appeared! 🫧 ${upgradedDef.name.en}",
        )
        wasDiscovery -> LocalizedText(
          "Yangi kashfiyot: ${upgradedDef.name.uz} (+4 🪙)!",
          "New recipe discovered: ${upgradedDef.name.en} (+4 🪙)!",
        )
        else -> LocalizedText(
          "Birlashtirildi: ${upgradedDef.name.uz}",
          "Merged into ${upgradedDef.name.en}",
        )
      }

      return state.copy(
        tiles = newTiles,
        selectedTileIndex = toIndex,
        xp = totalXp,
        playerLevel = newLevel,
        coins = state.coins + coinBonus,
        discoveredItemIds = state.discoveredItemIds + newlyDiscovered,
        lastMergeTileIndex = toIndex,
        mergeCounter = state.mergeCounter + 1,
        lastBanner = banner,
      )
    }

    // 3. Swap two non-locked items
    if (toItem != null && !toTile.cobwebbed) {
      val newTiles = state.tiles.toMutableList()
      newTiles[fromIndex] = fromTile.copy(itemId = toTile.itemId)
      newTiles[toIndex] = toTile.copy(itemId = fromTile.itemId)
      return state.copy(tiles = newTiles, selectedTileIndex = toIndex)
    }

    return state
  }

  fun unlockBubbleWithGems(state: GameState, index: Int): GameState {
    val tile = state.tiles.getOrNull(index) ?: return state
    if (!tile.isBubble) return state
    if (state.gems < tile.bubbleGemCost) {
      return state.copy(
        lastBanner = LocalizedText(
          "Olmoslar yetarli emas (${tile.bubbleGemCost} 💎 kerak).",
          "Not enough gems (need ${tile.bubbleGemCost} 💎).",
        ),
      )
    }
    val item = GameCatalog.findItemOrNull(tile.itemId) ?: return state
    val newTiles = state.tiles.toMutableList()
    newTiles[index] = BoardTile(index = index, itemId = item.id)
    return state.copy(
      tiles = newTiles,
      gems = state.gems - tile.bubbleGemCost,
      selectedTileIndex = index,
      lastBanner = LocalizedText(
        "Pufakcha ochildi: ${item.name.uz}!",
        "Unlocked bubble: ${item.name.en}!",
      ),
    )
  }

  fun popBubbleToCoin(state: GameState, index: Int): GameState {
    val tile = state.tiles.getOrNull(index) ?: return state
    if (!tile.isBubble) return state
    val newTiles = state.tiles.toMutableList()
    newTiles[index] = BoardTile(index = index, itemId = "coin_1")
    return state.copy(
      tiles = newTiles,
      selectedTileIndex = index,
      lastBanner = LocalizedText(
        "Pufakcha mis tangaga aylandi! 🪙",
        "Popped bubble into a Bronze Coin! 🪙",
      ),
    )
  }

  fun stashSelectedToBackpack(state: GameState): GameState {
    val index = state.selectedTileIndex ?: return state
    val tile = state.tiles.getOrNull(index) ?: return state
    val itemId = tile.itemId ?: return state
    if (tile.isLocked || tile.isBubble) return state
    if (state.backpack.size >= GameState.BACKPACK_CAPACITY) {
      return state.copy(
        lastBanner = LocalizedText(
          "Sumka to'lgan (${GameState.BACKPACK_CAPACITY}/${GameState.BACKPACK_CAPACITY}).",
          "Backpack is full (${GameState.BACKPACK_CAPACITY}/${GameState.BACKPACK_CAPACITY}).",
        ),
      )
    }

    val item = GameCatalog.item(itemId)
    val newTiles = state.tiles.toMutableList()
    newTiles[index] = BoardTile(index = index)
    return state.copy(
      tiles = newTiles,
      backpack = state.backpack + itemId,
      selectedTileIndex = null,
      lastBanner = LocalizedText(
        "${item.name.uz} sumkaga joylandi 🎒",
        "Stored ${item.name.en} in Backpack 🎒",
      ),
    )
  }

  fun retrieveFromBackpack(state: GameState, bagIndex: Int): GameState {
    val itemId = state.backpack.getOrNull(bagIndex) ?: return state
    val emptySlot = state.tiles.indices.firstOrNull {
      state.tiles[it].itemId == null && !state.tiles[it].sealedCrate
    } ?: return state.copy(
      lastBanner = LocalizedText(
        "Doskada bo'sh joy yo'q!",
        "No empty board space to place item!",
      ),
    )

    val newTiles = state.tiles.toMutableList()
    newTiles[emptySlot] = BoardTile(index = emptySlot, itemId = itemId)
    val newBag = state.backpack.toMutableList().apply { removeAt(bagIndex) }
    val item = GameCatalog.item(itemId)
    return state.copy(
      tiles = newTiles,
      backpack = newBag,
      selectedTileIndex = emptySlot,
      lastBanner = LocalizedText(
        "${item.name.uz} doskaga qaytarildi.",
        "Placed ${item.name.en} on the board.",
      ),
    )
  }

  fun sellSelectedItem(state: GameState): GameState {
    val index = state.selectedTileIndex ?: return state
    val tile = state.tiles.getOrNull(index) ?: return state
    if (tile.isLocked || tile.isBubble) return state
    val item = GameCatalog.findItemOrNull(tile.itemId) ?: return state
    if (item.isGenerator || item.sellValue <= 0) return state

    val newTiles = state.tiles.toMutableList()
    newTiles[index] = BoardTile(index = index)

    return state.copy(
      tiles = newTiles,
      selectedTileIndex = null,
      coins = state.coins + item.sellValue,
      lastBanner = LocalizedText(
        "${item.name.uz} sotildi (+${item.sellValue} 🪙)",
        "Sold ${item.name.en} (+${item.sellValue} 🪙)",
      ),
    )
  }

  fun canFulfillOrder(state: GameState, order: StoryOrder): Boolean {
    val availableCounts = state.tiles
      .asSequence()
      .filter { !it.isLocked && !it.isBubble && it.itemId != null }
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
      val matchIdx = newTiles.indexOfFirst { !it.isLocked && !it.isBubble && it.itemId == reqId }
      if (matchIdx < 0) return state
      newTiles[matchIdx] = BoardTile(index = matchIdx)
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

    val totalXp = state.xp + 10
    val gemText = if (order.rewardGems > 0) ", +${order.rewardGems} 💎" else ""
    return updatedState.copy(
      selectedTileIndex = null,
      coins = state.coins + order.rewardCoins,
      stars = state.stars + order.rewardStars,
      gems = state.gems + order.rewardGems,
      xp = totalXp,
      playerLevel = 1 + (totalXp / 30),
      activeOrders = newOrders,
      completedOrderCount = state.completedOrderCount + 1,
      lastBanner = LocalizedText(
        "Buyurtma berildi! +${order.rewardCoins} 🪙, +${order.rewardStars} ⭐$gemText",
        "Served! +${order.rewardCoins} 🪙, +${order.rewardStars} ⭐$gemText",
      ),
    )
  }

  fun buyEnergyWithCoins(state: GameState): GameState {
    if (state.coins < GameState.ENERGY_REFILL_COST_COINS) {
      return buyEnergyWithGems(state)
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

  fun buyEnergyWithGems(state: GameState): GameState {
    if (state.gems < GameState.ENERGY_REFILL_COST_GEMS) {
      return state.copy(
        lastBanner = LocalizedText(
          "Tanga (${GameState.ENERGY_REFILL_COST_COINS} 🪙) yoki Olmos (${GameState.ENERGY_REFILL_COST_GEMS} 💎) kerak.",
          "Need ${GameState.ENERGY_REFILL_COST_COINS} 🪙 or ${GameState.ENERGY_REFILL_COST_GEMS} 💎 to refill.",
        ),
      )
    }
    return state.copy(
      gems = state.gems - GameState.ENERGY_REFILL_COST_GEMS,
      energy = state.energy + 50,
      lastBanner = LocalizedText(
        "+50 ⚡ quvvat olindi!",
        "Refilled +50 ⚡ energy!",
      ),
    )
  }

  fun isTaskUnlocked(state: GameState, task: RestorationTask): Boolean {
    if (task.id in state.completedTaskIds) return false
    val chapterTasks = GameCatalog.restorationTasks.filter { it.chapterIndex == task.chapterIndex }
    if (chapterTasks.any { it.orderInChapter < task.orderInChapter && it.id !in state.completedTaskIds }) {
      return false
    }
    if (task.chapterIndex == 0) return true
    return GameCatalog.restorationTasks
      .filter { it.chapterIndex == task.chapterIndex - 1 }
      .all { it.id in state.completedTaskIds }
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
          "Yulduz yetarli emas (${task.starCost} ⭐ kerak).",
          "Need ${task.starCost} ⭐ stars to renovate!",
        ),
      )
    }

    val newTiles = state.tiles.toMutableList()
    var discovered = state.discoveredItemIds
    var newBackpack = state.backpack
    if (task.unlockItemId != null) {
      val emptyIndices = newTiles.indices.filter {
        newTiles[it].itemId == null && !newTiles[it].sealedCrate
      }
      if (emptyIndices.isNotEmpty()) {
        val slot = emptyIndices[random.nextInt(emptyIndices.size)]
        newTiles[slot] = BoardTile(index = slot, itemId = task.unlockItemId)
      } else if (newBackpack.size < GameState.BACKPACK_CAPACITY) {
        newBackpack = newBackpack + task.unlockItemId
      }
      discovered = discovered + task.unlockItemId
    }

    val totalXp = state.xp + 20
    return state.copy(
      tiles = newTiles,
      backpack = newBackpack,
      stars = state.stars - task.starCost,
      coins = state.coins + task.rewardCoins,
      energy = state.energy + task.rewardEnergy,
      gems = state.gems + task.rewardGems,
      xp = totalXp,
      playerLevel = 1 + (totalXp / 30),
      completedTaskIds = state.completedTaskIds + task.id,
      discoveredItemIds = discovered,
      activeDialogueTaskId = task.id,
      lastBanner = LocalizedText(
        "Ta'mirlandi: ${task.title.uz}!",
        "Renovated: ${task.title.en}!",
      ),
    )
  }

  fun dismissDialogue(state: GameState): GameState {
    val task = state.activeDialogueTaskId?.let(GameCatalog::task)
    val nextStylePrompt = if (task != null && task.styleOptions.isNotEmpty()) task.id else null
    return state.copy(
      activeDialogueTaskId = null,
      pendingStyleTaskId = nextStylePrompt,
    )
  }

  fun selectDecorStyle(state: GameState, taskId: String, styleIndex: Int): GameState {
    val task = GameCatalog.task(taskId) ?: return state.copy(pendingStyleTaskId = null)
    if (task.id !in state.completedTaskIds) return state.copy(pendingStyleTaskId = null)
    val validIdx = styleIndex.coerceIn(0, (task.styleOptions.size - 1).coerceAtLeast(0))
    return state.copy(
      decorChoices = state.decorChoices + (taskId to validIdx),
      pendingStyleTaskId = null,
    )
  }

  fun openStylePicker(state: GameState, taskId: String): GameState {
    val task = GameCatalog.task(taskId) ?: return state
    if (task.id !in state.completedTaskIds || task.styleOptions.isEmpty()) return state
    return state.copy(pendingStyleTaskId = taskId)
  }

  fun toggleSound(state: GameState): GameState =
    state.copy(soundEnabled = !state.soundEnabled)

  fun toggleLanguage(state: GameState): GameState =
    state.copy(
      language = if (state.language == AppLanguage.UZ) AppLanguage.EN else AppLanguage.UZ,
    )

  private fun adjacentIndices(index: Int): List<Int> {
    val row = index / GameState.BOARD_COLS
    val col = index % GameState.BOARD_COLS
    val result = mutableListOf<Int>()
    if (row > 0) result += (row - 1) * GameState.BOARD_COLS + col
    if (row < GameState.BOARD_ROWS - 1) result += (row + 1) * GameState.BOARD_COLS + col
    if (col > 0) result += row * GameState.BOARD_COLS + (col - 1)
    if (col < GameState.BOARD_COLS - 1) result += row * GameState.BOARD_COLS + (col + 1)
    return result
  }

  private fun chainLevelId(chain: ItemChain, level: Int): String =
    when (chain) {
      ItemChain.COFFEE -> "cof_$level"
      ItemChain.SEAFOOD -> "sea_$level"
      ItemChain.DECOR -> "dec_$level"
      else -> "cof_1"
    }
}
