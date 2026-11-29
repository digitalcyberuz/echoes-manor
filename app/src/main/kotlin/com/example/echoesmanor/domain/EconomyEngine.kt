package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.CurrencyType
import com.example.echoesmanor.core.model.EconomyConfig
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.PantryEntry
import com.example.echoesmanor.core.model.RewardKind
import com.example.echoesmanor.data.CatalogBundle
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure domain engine for currencies, energy regeneration (1/120s, cap 100->130),
 * XP leveling + Royal Level Chests, super-linear mergeable reward pickups,
 * Coin/Gem -> Energy purchases, and Royal Pantry storage (5 -> 45 slots).
 */
object EconomyEngine {

  data class EconomyOutcome(
    val state: ManorGameState,
    val succeeded: Boolean,
    val leveledUpTo: Int? = null,
    val levelChestGems: Int = 0,
    val levelChestItems: List<String> = emptyList(),
    val spawnedItems: List<String> = emptyList(),
    val bannerEvents: List<BannerEvent> = emptyList(),
    val failureReason: String? = null,
  )

  fun maxEnergyForLevel(level: Int, config: EconomyConfig): Int {
    val bonusLevels = (level - 1).coerceIn(0, config.maxLevelEnergyBonus)
    return (config.baseEnergyCap + bonusLevels * config.energyPerLevel).coerceAtMost(config.maxEnergyCap)
  }

  fun xpRequiredForLevel(level: Int, config: EconomyConfig): Int {
    val fromCurve = config.levelCurve.firstOrNull { it.level == level }?.xpToNextLevel
    if (fromCurve != null) return fromCurve
    return if (level <= 15) {
      (100.0 * level.toDouble().pow(1.25)).roundToInt()
    } else {
      3200 + 250 * (level - 16)
    }
  }

  fun tickEnergy(
    state: ManorGameState,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ManorGameState {
    val eco = state.economy
    val config = catalog.economyConfig
    val regenMs = config.regenIntervalSec * 1_000L
    if (eco.energy >= eco.maxEnergy) {
      return if (eco.energyRegenEndsElapsedMs != 0L || eco.energyRegenRemainingMs != 0L) {
        state.copy(economy = eco.copy(energyRegenEndsElapsedMs = 0L, energyRegenRemainingMs = 0L))
      } else {
        state
      }
    }

    if (eco.energyRegenEndsElapsedMs == 0L) {
      val rem = eco.energyRegenRemainingMs.takeIf { it > 0L } ?: regenMs
      return state.copy(
        economy = eco.copy(
          energyRegenRemainingMs = rem,
          energyRegenEndsElapsedMs = nowElapsedMs + rem,
        ),
      )
    }

    if (nowElapsedMs < eco.energyRegenEndsElapsedMs) {
      val rem = eco.energyRegenEndsElapsedMs - nowElapsedMs
      return if (rem != eco.energyRegenRemainingMs) {
        state.copy(economy = eco.copy(energyRegenRemainingMs = rem))
      } else {
        state
      }
    }

    // One or more ticks elapsed
    val elapsedPastFirst = nowElapsedMs - eco.energyRegenEndsElapsedMs
    val totalTicks = 1 + (elapsedPastFirst / regenMs).toInt()
    val gained = totalTicks.coerceAtMost(eco.maxEnergy - eco.energy)
    val newEnergy = eco.energy + gained
    val leftoverMs = elapsedPastFirst % regenMs
    return if (newEnergy >= eco.maxEnergy) {
      state.copy(
        economy = eco.copy(
          energy = newEnergy,
          energyRegenEndsElapsedMs = 0L,
          energyRegenRemainingMs = 0L,
        ),
      )
    } else {
      val nextRem = (regenMs - leftoverMs).coerceAtLeast(1L)
      state.copy(
        economy = eco.copy(
          energy = newEnergy,
          energyRegenRemainingMs = nextRem,
          energyRegenEndsElapsedMs = nowElapsedMs + nextRem,
        ),
      )
    }
  }

  fun spendEnergy(
    state: ManorGameState,
    amount: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): EconomyOutcome {
    if (amount <= 0) return EconomyOutcome(state, succeeded = true)
    val eco = state.economy
    if (eco.energy < amount) {
      return EconomyOutcome(
        state = state,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientEnergy),
        failureReason = "insufficient_energy",
      )
    }
    val newEnergy = eco.energy - amount
    val regenMs = catalog.economyConfig.regenIntervalSec * 1_000L
    val shouldStartRegen = newEnergy < eco.maxEnergy && eco.energyRegenEndsElapsedMs == 0L
    val nextEco = eco.copy(
      energy = newEnergy,
      energyRegenRemainingMs = if (shouldStartRegen) regenMs else eco.energyRegenRemainingMs,
      energyRegenEndsElapsedMs = if (shouldStartRegen) nowElapsedMs + regenMs else eco.energyRegenEndsElapsedMs,
    )
    var nextState = state.copy(economy = nextEco)
    nextState = LiveOpsEngine.recordEnergySpentForFestival(nextState, amount)
    return EconomyOutcome(state = nextState, succeeded = true)
  }

  fun grantEnergy(
    state: ManorGameState,
    amount: Int,
    catalog: CatalogBundle,
    allowOverflow: Boolean = true,
  ): ManorGameState {
    if (amount <= 0) return state
    val eco = state.economy
    val cap = if (allowOverflow) catalog.economyConfig.energyOverflowHardCap else eco.maxEnergy
    val newEnergy = (eco.energy + amount).coerceAtMost(cap)
    val clearTimer = newEnergy >= eco.maxEnergy
    return state.copy(
      economy = eco.copy(
        energy = newEnergy,
        energyRegenEndsElapsedMs = if (clearTimer) 0L else eco.energyRegenEndsElapsedMs,
        energyRegenRemainingMs = if (clearTimer) 0L else eco.energyRegenRemainingMs,
      ),
    )
  }

  fun addXp(
    state: ManorGameState,
    amount: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): EconomyOutcome {
    if (amount <= 0) return EconomyOutcome(state, succeeded = true)
    val config = catalog.economyConfig
    var current = state.copy(economy = state.economy.copy(xp = state.economy.xp + amount))
    var highestNewLevel: Int? = null
    var totalChestGems = 0
    val allChestItems = mutableListOf<String>()

    while (true) {
      val lvl = current.economy.playerLevel
      val req = xpRequiredForLevel(lvl, config)
      if (current.economy.xp < req) break

      val nextLevel = lvl + 1
      val nextMaxEnergy = maxEnergyForLevel(nextLevel, config)
      val currentEnergy = current.economy.energy
      val refilledEnergy = if (currentEnergy < nextMaxEnergy) {
        nextMaxEnergy
      } else {
        (currentEnergy + 25).coerceAtMost(config.energyOverflowHardCap)
      }

      val levelReward = config.levelCurve.firstOrNull { it.level == nextLevel }
      val chestGems = levelReward?.rewardGems ?: 25
      val chestItems = levelReward?.rewardItemIds ?: listOf("chest_3")
      val packStars = levelReward?.rewardCardPackStars ?: 0

      totalChestGems += chestGems
      allChestItems += chestItems
      highestNewLevel = nextLevel

      current = current.copy(
        economy = current.economy.copy(
          xp = current.economy.xp - req,
          playerLevel = nextLevel,
          maxEnergy = nextMaxEnergy,
          energy = refilledEnergy,
          gems = current.economy.gems + chestGems,
          energyRegenEndsElapsedMs = 0L,
          energyRegenRemainingMs = 0L,
        ),
      )

      for (itemId in chestItems) {
        current = placeRewardItemOnBoardOrGrace(current, itemId, catalog, nowElapsedMs)
      }
      if (packStars > 0) {
        current = LiveOpsEngine.openCardPack(current, packStars, catalog, random).state
      }
    }

    return EconomyOutcome(
      state = current,
      succeeded = true,
      leveledUpTo = highestNewLevel,
      levelChestGems = totalChestGems,
      levelChestItems = allChestItems,
    )
  }

  fun placeRewardItemOnBoardOrGrace(
    state: ManorGameState,
    itemId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    nearIndex: Int = 24,
  ): ManorGameState {
    val emptyIdx = BoardEngine.findNearestEmptyTile(state.board, nearIndex)
    return if (emptyIdx != null) {
      val updatedBoard = state.board.toMutableList()
      updatedBoard[emptyIdx] = BoardEngine.createUnlockedTile(emptyIdx, itemId, catalog, nowElapsedMs)
      val newGens = state.unlockedGeneratorFamilies + listOfNotNull(catalog.findGenerator(itemId)?.familyId)
      val newApps = state.unlockedApplianceIds + listOfNotNull(catalog.findApplianceTier(itemId)?.applianceId)
      state.copy(
        board = updatedBoard,
        discoveredItemIds = state.discoveredItemIds + itemId,
        unlockedGeneratorFamilies = newGens,
        unlockedApplianceIds = newApps,
      )
    } else {
      val cap = AntiDeadlockGuard.emergencyGraceCapacity(state, catalog)
      if (state.emergencyGraceBufferItemIds.size < cap) {
        state.copy(
          emergencyGraceBufferItemIds = state.emergencyGraceBufferItemIds + itemId,
          discoveredItemIds = state.discoveredItemIds + itemId,
        )
      } else if (state.pantry.freeSlots > 0) {
        val nextSlot = firstFreePantrySlotIndex(state)
        state.copy(
          pantry = state.pantry.copy(
            entries = state.pantry.entries + PantryEntry(slotIndex = nextSlot, itemId = itemId),
          ),
          discoveredItemIds = state.discoveredItemIds + itemId,
        )
      } else {
        state
      }
    }
  }

  fun claimRewardTile(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): EconomyOutcome {
    if (!BoardEngine.isValidIndex(tileIndex)) {
      return EconomyOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[tileIndex]
    if (tile.isEmpty || tile.isLocked || tile.isBubble) {
      return EconomyOutcome(state, succeeded = false, failureReason = "tile_not_claimable")
    }
    val itemId = tile.itemId ?: return EconomyOutcome(state, succeeded = false, failureReason = "tile_empty")
    val itemDef = catalog.findItem(itemId) ?: return EconomyOutcome(state, succeeded = false, failureReason = "unknown_item")
    val rewardKind = itemDef.rewardKind ?: return EconomyOutcome(state, succeeded = false, failureReason = "not_a_reward")

    val config = catalog.economyConfig
    val updatedBoard = state.board.toMutableList()

    return when (rewardKind) {
      RewardKind.COINS -> {
        updatedBoard[tileIndex] = BoardTileState(index = tileIndex)
        var next = state.copy(
          board = updatedBoard,
          economy = state.economy.copy(coins = state.economy.coins + itemDef.rewardAmount),
        )
        if (itemDef.level >= 2) {
          next = LiveOpsEngine.recordDecreeMetric(next, "COINS_OR_CRATES", 1, catalog)
        }
        next = AntiDeadlockGuard.flushGraceBufferToBoard(next, catalog, nowElapsedMs)
        EconomyOutcome(state = next, succeeded = true)
      }
      RewardKind.ENERGY -> {
        if (state.economy.energy >= config.energyOverflowHardCap) {
          return EconomyOutcome(
            state = state,
            succeeded = false,
            failureReason = "energy_overflow_cap_reached",
          )
        }
        updatedBoard[tileIndex] = BoardTileState(index = tileIndex)
        var next = grantEnergy(state.copy(board = updatedBoard), itemDef.rewardAmount, catalog, allowOverflow = true)
        next = AntiDeadlockGuard.flushGraceBufferToBoard(next, catalog, nowElapsedMs)
        EconomyOutcome(state = next, succeeded = true)
      }
      RewardKind.GEMS -> {
        updatedBoard[tileIndex] = BoardTileState(index = tileIndex)
        var next = state.copy(
          board = updatedBoard,
          economy = state.economy.copy(gems = state.economy.gems + itemDef.rewardAmount),
        )
        next = AntiDeadlockGuard.flushGraceBufferToBoard(next, catalog, nowElapsedMs)
        EconomyOutcome(state = next, succeeded = true)
      }
      RewardKind.CHEST -> {
        updatedBoard[tileIndex] = BoardTileState(index = tileIndex)
        val drops = rollChestDrops(itemDef.level, itemDef.chestDropCount, state, random)
        var next = state.copy(board = updatedBoard)
        val spawned = mutableListOf<String>()
        for (dropId in drops) {
          val emptyIdx = BoardEngine.findNearestEmptyTile(next.board, tileIndex)
          if (emptyIdx != null) {
            val mut = next.board.toMutableList()
            mut[emptyIdx] = BoardEngine.createUnlockedTile(emptyIdx, dropId, catalog, nowElapsedMs)
            next = next.copy(
              board = mut,
              discoveredItemIds = next.discoveredItemIds + dropId,
            )
            spawned += dropId
          } else {
            val dropDef = catalog.findItem(dropId)
            if (dropDef?.rewardKind == RewardKind.COINS) {
              next = next.copy(economy = next.economy.copy(coins = next.economy.coins + dropDef.rewardAmount))
            } else if (dropDef?.rewardKind == RewardKind.ENERGY) {
              next = grantEnergy(next, dropDef.rewardAmount, catalog, allowOverflow = true)
            } else if (dropDef?.rewardKind == RewardKind.GEMS) {
              next = next.copy(economy = next.economy.copy(gems = next.economy.gems + dropDef.rewardAmount))
            }
          }
        }
        EconomyOutcome(state = next, succeeded = true, spawnedItems = spawned)
      }
    }
  }

  private fun rollChestDrops(
    chestLevel: Int,
    dropCount: Int,
    state: ManorGameState,
    random: Random,
  ): List<String> {
    val unlockedParts = state.unlockedGeneratorFamilies.map { "${it}_1" }.ifEmpty { listOf("gen_pantry_1") }
    val pool = when (chestLevel) {
      1 -> listOf("coin_1", "coin_2", "energy_1", "energy_2", "gem_1")
      2 -> listOf("coin_2", "coin_3", "energy_2", "energy_3", "gem_1", "gem_2")
      else -> listOf("coin_3", "energy_3", "gem_2", "gem_3")
    }
    return List(dropCount) { idx ->
      if (idx == 0) {
        unlockedParts[random.nextInt(unlockedParts.size)]
      } else if (idx == 1 && chestLevel >= 2) {
        "gem_${(chestLevel - 1).coerceIn(1, 2)}"
      } else {
        pool[random.nextInt(pool.size)]
      }
    }
  }

  fun buyEnergyWithCoins(
    state: ManorGameState,
    catalog: CatalogBundle,
  ): EconomyOutcome {
    val config = catalog.economyConfig
    val eco = state.economy
    if (eco.dailyCoinEnergyPurchases >= config.dailyCoinBoosterMax) {
      return EconomyOutcome(state, succeeded = false, failureReason = "daily_coin_energy_limit_reached")
    }
    if (eco.energy >= eco.maxEnergy) {
      return EconomyOutcome(state, succeeded = false, failureReason = "energy_already_at_or_above_max")
    }
    if (eco.coins < config.dailyCoinBoosterCost) {
      return EconomyOutcome(
        state = state,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.COINS, config.dailyCoinBoosterCost)),
        failureReason = "insufficient_coins",
      )
    }

    val deducted = state.copy(
      economy = eco.copy(
        coins = eco.coins - config.dailyCoinBoosterCost,
        dailyCoinEnergyPurchases = eco.dailyCoinEnergyPurchases + 1,
      ),
    )
    val granted = grantEnergy(deducted, config.dailyCoinBoosterEnergy, catalog, allowOverflow = true)
    return EconomyOutcome(state = granted, succeeded = true)
  }

  fun currentGemEnergyCost(state: ManorGameState, config: EconomyConfig): Int {
    val costs = config.gemEnergyRefillCosts
    if (costs.isEmpty()) return 10
    val idx = state.economy.dailyGemEnergyPurchases.coerceIn(0, costs.lastIndex)
    return costs[idx]
  }

  fun buyEnergyWithGems(
    state: ManorGameState,
    catalog: CatalogBundle,
  ): EconomyOutcome {
    val config = catalog.economyConfig
    val eco = state.economy
    if (eco.energy >= config.energyOverflowHardCap) {
      return EconomyOutcome(state, succeeded = false, failureReason = "energy_overflow_cap_reached")
    }
    val cost = currentGemEnergyCost(state, config)
    if (eco.gems < cost) {
      return EconomyOutcome(
        state = state,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.GEMS, cost)),
        failureReason = "insufficient_gems",
      )
    }
    val deducted = state.copy(
      economy = eco.copy(
        gems = eco.gems - cost,
        dailyGemEnergyPurchases = eco.dailyGemEnergyPurchases + 1,
      ),
    )
    val granted = grantEnergy(deducted, config.gemEnergyRefillAmount, catalog, allowOverflow = true)
    return EconomyOutcome(state = granted, succeeded = true)
  }

  fun nextPantrySlotCost(state: ManorGameState, config: EconomyConfig): Int? {
    val currentPerm = state.pantry.unlockedPermanentSlots
    if (currentPerm >= config.pantryMaxSlots) return null
    val idx = currentPerm - config.pantryStartSlots
    return config.pantrySlotGemCosts.getOrNull(idx)
  }

  fun expandPantrySlot(
    state: ManorGameState,
    catalog: CatalogBundle,
  ): EconomyOutcome {
    val config = catalog.economyConfig
    val cost = nextPantrySlotCost(state, config)
      ?: return EconomyOutcome(state, succeeded = false, failureReason = "pantry_at_max_capacity")
    if (state.economy.gems < cost) {
      return EconomyOutcome(
        state = state,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.GEMS, cost)),
        failureReason = "insufficient_gems",
      )
    }
    val nextState = state.copy(
      economy = state.economy.copy(gems = state.economy.gems - cost),
      pantry = state.pantry.copy(unlockedPermanentSlots = state.pantry.unlockedPermanentSlots + 1),
    )
    return EconomyOutcome(state = nextState, succeeded = true)
  }

  fun firstFreePantrySlotIndex(state: ManorGameState): Int {
    val used = state.pantry.entries.map { it.slotIndex }.toSet()
    for (i in 0 until state.pantry.totalCapacity) {
      if (i !in used) return i
    }
    return state.pantry.entries.size
  }

  fun stashTileInPantry(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): EconomyOutcome {
    if (!BoardEngine.isValidIndex(tileIndex)) {
      return EconomyOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[tileIndex]
    if (tile.isEmpty || tile.isLocked || tile.isBubble) {
      return EconomyOutcome(state, succeeded = false, failureReason = "tile_not_stashable")
    }
    val itemId = tile.itemId ?: return EconomyOutcome(state, succeeded = false, failureReason = "tile_empty")
    val itemDef = catalog.findItem(itemId) ?: return EconomyOutcome(state, succeeded = false, failureReason = "unknown_item")
    if (itemDef.isGenerator || itemDef.isPassiveSpawner) {
      return EconomyOutcome(state, succeeded = false, failureReason = "generators_cannot_enter_pantry")
    }
    if (state.pantry.freeSlots <= 0) {
      return EconomyOutcome(state, succeeded = false, failureReason = "pantry_full")
    }

    val slotIdx = firstFreePantrySlotIndex(state)
    val entry = PantryEntry(
      slotIndex = slotIdx,
      itemId = itemId,
      applianceState = tile.appliance,
    )
    val updatedBoard = state.board.toMutableList()
    updatedBoard[tileIndex] = BoardTileState(index = tileIndex)
    var nextState = state.copy(
      board = updatedBoard,
      pantry = state.pantry.copy(entries = state.pantry.entries + entry),
    )
    nextState = AntiDeadlockGuard.flushGraceBufferToBoard(nextState, catalog, nowElapsedMs)
    return EconomyOutcome(state = nextState, succeeded = true)
  }

  fun retrievePantryEntry(
    state: ManorGameState,
    pantrySlotIndex: Int,
    targetTileIndex: Int? = null,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): EconomyOutcome {
    val entry = state.pantry.entries.firstOrNull { it.slotIndex == pantrySlotIndex }
      ?: return EconomyOutcome(state, succeeded = false, failureReason = "pantry_entry_not_found")

    val destIdx = if (targetTileIndex != null) {
      if (!BoardEngine.isValidIndex(targetTileIndex) || !state.board[targetTileIndex].isEmpty) {
        return EconomyOutcome(state, succeeded = false, failureReason = "target_tile_not_empty")
      }
      targetTileIndex
    } else {
      BoardEngine.findNearestEmptyTile(state.board, 24)
        ?: return EconomyOutcome(state, succeeded = false, failureReason = "board_full")
    }

    val updatedBoard = state.board.toMutableList()
    updatedBoard[destIdx] = BoardEngine.createUnlockedTile(
      index = destIdx,
      itemId = entry.itemId,
      catalog = catalog,
      nowElapsedMs = nowElapsedMs,
      existingAppliance = entry.applianceState,
    )
    val nextState = state.copy(
      board = updatedBoard,
      pantry = state.pantry.copy(entries = state.pantry.entries.filterNot { it.slotIndex == pantrySlotIndex }),
    )
    return EconomyOutcome(state = nextState, succeeded = true)
  }

  fun ensureDailyReset(state: ManorGameState, currentEpochDay: Long): ManorGameState {
    var next = state
    if (currentEpochDay > next.economy.dailyDayAnchorEpochDay) {
      next = next.copy(
        economy = next.economy.copy(
          dailyDayAnchorEpochDay = currentEpochDay,
          dailyCoinEnergyPurchases = 0,
          dailyGemEnergyPurchases = 0,
          dailyFreeRerollsUsed = 0,
          dailyRvEnergyCount = 0,
          dailyRvSkipCount = 0,
          dailyRvOrderCount = 0,
          dailyRvShopCount = 0,
          completedEvidenceOrdersToday = 0,
        ),
      )
    }
    return LiveOpsEngine.resetDailyDecreesIfNeeded(next, currentEpochDay)
  }
}
