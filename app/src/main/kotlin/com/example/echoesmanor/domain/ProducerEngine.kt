package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.CurrencyType
import com.example.echoesmanor.core.model.GeneratorDef
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.CatalogBundle
import kotlin.math.ceil
import kotlin.math.max
import kotlin.random.Random

/**
 * Pure domain engine for primary generators (Lv1-Lv6, charge pools + monotonic cooldowns),
 * passive auto-spawners (Orchard Pomegranate Planter, Window Herb Box),
 * and the free 12-slot Generator Workshop Drawer.
 */
object ProducerEngine {

  data class ProducerOutcome(
    val state: ManorGameState,
    val succeeded: Boolean,
    val spawnedItemIds: List<String> = emptyList(),
    val spawnedTileIndices: List<Int> = emptyList(),
    val mergedPartResultId: String? = null,
    val bannerEvents: List<BannerEvent> = emptyList(),
    val failureReason: String? = null,
  )

  fun skipCooldownCostGems(remainingMs: Long): Int {
    if (remainingMs <= 0L) return 0
    val remainingSec = ceil(remainingMs / 1000.0).toInt()
    return max(2, ceil(remainingSec / 180.0).toInt())
  }

  fun tapGenerator(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): ProducerOutcome {
    if (!BoardEngine.isValidIndex(tileIndex)) {
      return ProducerOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }

    // Reconcile generator cooldown if already elapsed
    var current = tickPrimaryGeneratorAt(state, tileIndex, catalog, nowElapsedMs)
    val tile = current.board[tileIndex]
    if (tile.isEmpty || tile.isLocked || tile.isBubble) {
      return ProducerOutcome(current, succeeded = false, failureReason = "generator_locked_or_empty")
    }
    val itemId = tile.itemId ?: return ProducerOutcome(current, succeeded = false, failureReason = "generator_missing_id")
    val genDef = catalog.findGenerator(itemId)
      ?: return ProducerOutcome(current, succeeded = false, failureReason = "not_a_generator")
    if (genDef.isPassiveSpawner) {
      return collectPassiveSpawnerDrop(current, tileIndex, catalog, nowElapsedMs, random)
    }

    if (tile.genCharges <= 0) {
      return ProducerOutcome(current, succeeded = false, failureReason = "generator_recharging")
    }

    val firstEmptyIdx = BoardEngine.findNearestEmptyTile(current.board, tileIndex)
      ?: return ProducerOutcome(current, succeeded = false, failureReason = "board_full")

    val spendOutcome = EconomyEngine.spendEnergy(current, genDef.energyCost, catalog, nowElapsedMs)
    if (!spendOutcome.succeeded) {
      return ProducerOutcome(
        state = current,
        succeeded = false,
        bannerEvents = spendOutcome.bannerEvents,
        failureReason = spendOutcome.failureReason,
      )
    }
    current = spendOutcome.state

    val drop1 = rollDrop(genDef, random)
    val workingBoard = current.board.toMutableList()
    workingBoard[firstEmptyIdx] = BoardEngine.createUnlockedTile(firstEmptyIdx, drop1, catalog, nowElapsedMs)

    val spawnedIds = mutableListOf(drop1)
    val spawnedIndices = mutableListOf(firstEmptyIdx)

    // Double drop chance (e.g., 10% at Lv6)
    if (genDef.doubleDropChance > 0.0 && random.nextDouble() < genDef.doubleDropChance) {
      val secondEmptyIdx = BoardEngine.findNearestEmptyTile(workingBoard, tileIndex)
      if (secondEmptyIdx != null) {
        val drop2 = rollDrop(genDef, random)
        workingBoard[secondEmptyIdx] = BoardEngine.createUnlockedTile(secondEmptyIdx, drop2, catalog, nowElapsedMs)
        spawnedIds += drop2
        spawnedIndices += secondEmptyIdx
      }
    }

    val remainingCharges = (tile.genCharges - 1).coerceAtLeast(0)
    val cooldownMs = if (remainingCharges == 0) genDef.cooldownSec * 1_000L else 0L
    workingBoard[tileIndex] = tile.copy(
      genCharges = remainingCharges,
      genCooldownRemainingMs = cooldownMs,
      genCooldownEndsElapsedMs = if (cooldownMs > 0L) nowElapsedMs + cooldownMs else 0L,
    )

    val nextState = current.copy(
      board = workingBoard,
      discoveredItemIds = current.discoveredItemIds + spawnedIds,
    )
    return ProducerOutcome(
      state = nextState,
      succeeded = true,
      spawnedItemIds = spawnedIds,
      spawnedTileIndices = spawnedIndices,
    )
  }

  fun skipGeneratorCooldownWithGems(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ProducerOutcome {
    if (!BoardEngine.isValidIndex(tileIndex)) {
      return ProducerOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val current = tickPrimaryGeneratorAt(state, tileIndex, catalog, nowElapsedMs)
    val tile = current.board[tileIndex]
    val itemId = tile.itemId ?: return ProducerOutcome(current, succeeded = false, failureReason = "tile_empty")
    val genDef = catalog.findGenerator(itemId) ?: return ProducerOutcome(current, succeeded = false, failureReason = "not_a_generator")
    if (genDef.isPassiveSpawner) {
      return ProducerOutcome(current, succeeded = false, failureReason = "passive_spawner_not_skippable")
    }
    if (tile.genCharges > 0 || tile.genCooldownRemainingMs <= 0L) {
      return ProducerOutcome(current, succeeded = false, failureReason = "generator_not_recharging")
    }
    val cost = skipCooldownCostGems(tile.genCooldownRemainingMs)
    if (current.economy.gems < cost) {
      return ProducerOutcome(
        state = current,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.GEMS, cost)),
        failureReason = "insufficient_gems",
      )
    }

    val updatedBoard = current.board.toMutableList()
    updatedBoard[tileIndex] = tile.copy(
      genCharges = genDef.maxCharges,
      genCooldownEndsElapsedMs = 0L,
      genCooldownRemainingMs = 0L,
    )
    val nextState = current.copy(
      board = updatedBoard,
      economy = current.economy.copy(gems = current.economy.gems - cost),
    )
    return ProducerOutcome(state = nextState, succeeded = true)
  }

  fun collectPassiveSpawnerDrop(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): ProducerOutcome {
    if (!BoardEngine.isValidIndex(tileIndex)) {
      return ProducerOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[tileIndex]
    val itemId = tile.itemId ?: return ProducerOutcome(state, succeeded = false, failureReason = "tile_empty")
    val genDef = catalog.findGenerator(itemId) ?: return ProducerOutcome(state, succeeded = false, failureReason = "not_a_spawner")
    if (!genDef.isPassiveSpawner) {
      return ProducerOutcome(state, succeeded = false, failureReason = "not_a_passive_spawner")
    }
    if (tile.passiveQueuedDrops <= 0) {
      return ProducerOutcome(state, succeeded = false, failureReason = "no_queued_drops")
    }
    val emptyIdx = BoardEngine.findNearestEmpty8Neighbor(state.board, tileIndex)
      ?: BoardEngine.findNearestEmptyTile(state.board, tileIndex)
      ?: return ProducerOutcome(state, succeeded = false, failureReason = "board_full")

    val drop = rollDrop(genDef, random)
    val updatedBoard = state.board.toMutableList()
    updatedBoard[emptyIdx] = BoardEngine.createUnlockedTile(emptyIdx, drop, catalog, nowElapsedMs)
    val remainingQueued = (tile.passiveQueuedDrops - 1).coerceAtLeast(0)
    val cooldownMs = genDef.cooldownSec * 1_000L
    val nextDropAt = if (tile.passiveNextDropElapsedMs > nowElapsedMs) tile.passiveNextDropElapsedMs else nowElapsedMs + cooldownMs
    updatedBoard[tileIndex] = tile.copy(
      passiveQueuedDrops = remainingQueued,
      passiveNextDropElapsedMs = nextDropAt,
      passiveNextDropRemainingMs = (nextDropAt - nowElapsedMs).coerceAtLeast(0L),
    )

    return ProducerOutcome(
      state = state.copy(board = updatedBoard, discoveredItemIds = state.discoveredItemIds + drop),
      succeeded = true,
      spawnedItemIds = listOf(drop),
      spawnedTileIndices = listOf(emptyIdx),
    )
  }

  fun tickProducers(
    state: ManorGameState,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): ManorGameState {
    val updatedBoard = state.board.toMutableList()
    val discovered = state.discoveredItemIds.toMutableSet()
    var changed = false

    for (idx in updatedBoard.indices) {
      val tile = updatedBoard[idx]
      if (tile.isLocked || tile.isBubble) continue
      val itemId = tile.itemId ?: continue
      val genDef = catalog.findGenerator(itemId) ?: continue

      if (!genDef.isPassiveSpawner) {
        if (tile.genCharges == 0 && tile.genCooldownEndsElapsedMs > 0L) {
          if (nowElapsedMs >= tile.genCooldownEndsElapsedMs) {
            updatedBoard[idx] = tile.copy(
              genCharges = genDef.maxCharges,
              genCooldownEndsElapsedMs = 0L,
              genCooldownRemainingMs = 0L,
            )
            changed = true
          } else {
            val rem = tile.genCooldownEndsElapsedMs - nowElapsedMs
            if (rem != tile.genCooldownRemainingMs) {
              updatedBoard[idx] = tile.copy(genCooldownRemainingMs = rem)
              changed = true
            }
          }
        }
      } else {
        // Passive Auto-Spawner
        val cooldownMs = genDef.cooldownSec * 1_000L
        var queued = tile.passiveQueuedDrops
        var nextDropAt = tile.passiveNextDropElapsedMs
        val maxQueue = genDef.maxQueuedDrops.coerceAtLeast(1)

        if (nextDropAt == 0L) {
          nextDropAt = nowElapsedMs + cooldownMs
          changed = true
        }

        while (queued < maxQueue && nowElapsedMs >= nextDropAt) {
          queued += 1
          nextDropAt += cooldownMs
          changed = true
        }

        if (queued >= maxQueue && nextDropAt < nowElapsedMs) {
          nextDropAt = nowElapsedMs + cooldownMs
          changed = true
        }

        // Auto-eject into adjacent 8-neighbor empty tiles; pauses silently if all 8 neighbors occupied
        while (queued > 0) {
          val emptyNeighbor = BoardEngine.findNearestEmpty8Neighbor(updatedBoard, idx) ?: break
          val drop = rollDrop(genDef, random)
          updatedBoard[emptyNeighbor] = BoardEngine.createUnlockedTile(emptyNeighbor, drop, catalog, nowElapsedMs)
          discovered += drop
          queued -= 1
          changed = true
        }

        val rem = if (queued >= maxQueue) 0L else (nextDropAt - nowElapsedMs).coerceAtLeast(0L)
        val newTile = tile.copy(
          passiveQueuedDrops = queued,
          passiveNextDropElapsedMs = nextDropAt,
          passiveNextDropRemainingMs = rem,
        )
        if (newTile != updatedBoard[idx]) {
          updatedBoard[idx] = newTile
          changed = true
        }
      }
    }

    return if (changed) {
      state.copy(board = updatedBoard, discoveredItemIds = discovered)
    } else {
      state
    }
  }

  private fun tickPrimaryGeneratorAt(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ManorGameState {
    val tile = state.board[tileIndex]
    val itemId = tile.itemId ?: return state
    val genDef = catalog.findGenerator(itemId) ?: return state
    if (genDef.isPassiveSpawner || tile.genCharges > 0 || tile.genCooldownEndsElapsedMs <= 0L) return state
    return if (nowElapsedMs >= tile.genCooldownEndsElapsedMs) {
      val updatedBoard = state.board.toMutableList()
      updatedBoard[tileIndex] = tile.copy(
        genCharges = genDef.maxCharges,
        genCooldownEndsElapsedMs = 0L,
        genCooldownRemainingMs = 0L,
      )
      state.copy(board = updatedBoard)
    } else {
      state
    }
  }

  fun stashPartInDrawer(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): ProducerOutcome {
    if (!BoardEngine.isValidIndex(tileIndex)) {
      return ProducerOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[tileIndex]
    if (tile.isEmpty || tile.isLocked || tile.isBubble) {
      return ProducerOutcome(state, succeeded = false, failureReason = "tile_not_stashable")
    }
    val itemId = tile.itemId ?: return ProducerOutcome(state, succeeded = false, failureReason = "tile_empty")
    val def = catalog.findItem(itemId) ?: return ProducerOutcome(state, succeeded = false, failureReason = "unknown_item")

    val isEligibleKind = def.isGenerator || def.isPassiveSpawner || def.isAppliance
    if (!isEligibleKind || def.level > 2) {
      return ProducerOutcome(state, succeeded = false, failureReason = "only_lv1_lv2_parts_allowed_in_drawer")
    }
    if (def.isAppliance) {
      val app = tile.appliance
      val isIdle = app == null || (app.status == ApplianceState.IDLE && app.loadedInputIds.isEmpty() && app.outputItemId == null)
      if (!isIdle) {
        return ProducerOutcome(state, succeeded = false, failureReason = "busy_appliance_must_use_pantry")
      }
    }
    if (state.workshopDrawer.freeSlots <= 0) {
      return ProducerOutcome(state, succeeded = false, failureReason = "workshop_drawer_full")
    }

    val updatedBoard = state.board.toMutableList()
    updatedBoard[tileIndex] = BoardTileState(index = tileIndex)
    var nextState = state.copy(
      board = updatedBoard,
      workshopDrawer = state.workshopDrawer.copy(
        partItemIds = state.workshopDrawer.partItemIds + itemId,
      ),
    )
    nextState = AntiDeadlockGuard.flushGraceBufferToBoard(nextState, catalog, nowElapsedMs)
    return ProducerOutcome(state = nextState, succeeded = true)
  }

  fun retrievePartFromDrawer(
    state: ManorGameState,
    drawerIndex: Int,
    targetTileIndex: Int? = null,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): ProducerOutcome {
    val parts = state.workshopDrawer.partItemIds
    if (drawerIndex !in parts.indices) {
      return ProducerOutcome(state, succeeded = false, failureReason = "invalid_drawer_index")
    }
    val destIdx = if (targetTileIndex != null) {
      if (!BoardEngine.isValidIndex(targetTileIndex) || !state.board[targetTileIndex].isEmpty) {
        return ProducerOutcome(state, succeeded = false, failureReason = "target_tile_not_empty")
      }
      targetTileIndex
    } else {
      BoardEngine.findNearestEmptyTile(state.board, 24)
        ?: return ProducerOutcome(state, succeeded = false, failureReason = "board_full")
    }

    val itemId = parts[drawerIndex]
    val remaining = parts.toMutableList().apply { removeAt(drawerIndex) }
    val updatedBoard = state.board.toMutableList()
    updatedBoard[destIdx] = BoardEngine.createUnlockedTile(destIdx, itemId, catalog, nowElapsedMs)

    return ProducerOutcome(
      state = state.copy(
        board = updatedBoard,
        workshopDrawer = state.workshopDrawer.copy(partItemIds = remaining),
      ),
      succeeded = true,
      spawnedItemIds = listOf(itemId),
      spawnedTileIndices = listOf(destIdx),
    )
  }

  fun mergePartsInDrawer(
    state: ManorGameState,
    indexA: Int,
    indexB: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): ProducerOutcome {
    val parts = state.workshopDrawer.partItemIds
    if (indexA !in parts.indices || indexB !in parts.indices || indexA == indexB) {
      return ProducerOutcome(state, succeeded = false, failureReason = "invalid_drawer_indices")
    }
    val itemA = parts[indexA]
    val itemB = parts[indexB]
    if (itemA != itemB) {
      return ProducerOutcome(state, succeeded = false, failureReason = "parts_do_not_match")
    }
    val def = catalog.findItem(itemA) ?: return ProducerOutcome(state, succeeded = false, failureReason = "unknown_part")
    val nextId = def.nextItemId ?: return ProducerOutcome(state, succeeded = false, failureReason = "part_at_max_level")

    val minIdx = minOf(indexA, indexB)
    val maxIdx = maxOf(indexA, indexB)
    val updatedParts = parts.toMutableList().apply {
      removeAt(maxIdx)
      this[minIdx] = nextId
    }

    val isDiscovery = nextId !in state.discoveredItemIds
    var nextState = state.copy(
      workshopDrawer = state.workshopDrawer.copy(partItemIds = updatedParts),
      discoveredItemIds = state.discoveredItemIds + nextId,
    )
    val xp = 1 + ((def.level) / 3) + (if (isDiscovery) 5 else 0)
    nextState = EconomyEngine.addXp(nextState, xp, catalog, nowElapsedMs).state
    nextState = LiveOpsEngine.recordDecreeMetric(nextState, "MERGES", 1, catalog)

    return ProducerOutcome(
      state = nextState,
      succeeded = true,
      mergedPartResultId = nextId,
    )
  }

  fun mergeMatchingPartsInDrawer(
    state: ManorGameState,
    itemId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): ProducerOutcome {
    val firstIdx = state.workshopDrawer.partItemIds.indexOf(itemId)
    if (firstIdx < 0) {
      return ProducerOutcome(state, succeeded = false, failureReason = "part_not_found")
    }
    val secondIdx = state.workshopDrawer.partItemIds.withIndex()
      .firstOrNull { it.index != firstIdx && it.value == itemId }?.index
      ?: return ProducerOutcome(state, succeeded = false, failureReason = "matching_part_not_found")
    return mergePartsInDrawer(state, firstIdx, secondIdx, catalog, nowElapsedMs)
  }

  fun rollDrop(genDef: GeneratorDef, random: Random): String {
    val entries = genDef.dropWeights.entries.toList()
    val total = entries.sumOf { it.value }
    var roll = random.nextDouble() * total
    for ((itemId, weight) in entries) {
      roll -= weight
      if (roll <= 0.0) return itemId
    }
    return entries.last().key
  }
}
