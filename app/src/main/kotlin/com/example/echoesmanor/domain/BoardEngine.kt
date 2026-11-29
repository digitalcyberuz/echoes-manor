package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.ApplianceSlotState
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.ItemCategory
import com.example.echoesmanor.core.model.ItemDef
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.CatalogBundle
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure domain engine for the 7x7 (49-tile) merge board:
 * starter layout creation, move/swap/merge-2, orthogonal crate cracking,
 * cobweb matching unlocks, 90s timed gem bubbles, and safe item selling.
 */
object BoardEngine {

  data class BoardActionOutcome(
    val state: ManorGameState,
    val succeeded: Boolean,
    val mergedResultItemId: String? = null,
    val wasCobwebCleared: Boolean = false,
    val isFirstDiscovery: Boolean = false,
    val cratesCrackedCount: Int = 0,
    val spawnedBubbleTileIndex: Int? = null,
    val soldCoins: Int = 0,
    val bannerEvents: List<BannerEvent> = emptyList(),
    val failureReason: String? = null,
  )

  data class CrateCrackResult(
    val board: List<BoardTileState>,
    val crackedCount: Int,
    val brokenItemIds: List<String>,
    val unlockedApplianceIds: Set<String>,
    val applianceMaxTier: Map<String, Int>,
    val unlockedGeneratorFamilies: Set<String>,
    val discoveredItemIds: Set<String>,
  )

  fun isValidIndex(index: Int): Boolean = index in 0 until ManorGameState.BOARD_SIZE

  fun rowOf(index: Int): Int = index / ManorGameState.BOARD_COLS

  fun colOf(index: Int): Int = index % ManorGameState.BOARD_COLS

  fun indexOf(row: Int, col: Int): Int = row * ManorGameState.BOARD_COLS + col

  fun orthogonalNeighbors(index: Int): List<Int> {
    if (!isValidIndex(index)) return emptyList()
    val r = rowOf(index)
    val c = colOf(index)
    return buildList(4) {
      if (r > 0) add(indexOf(r - 1, c))
      if (r < ManorGameState.BOARD_ROWS - 1) add(indexOf(r + 1, c))
      if (c > 0) add(indexOf(r, c - 1))
      if (c < ManorGameState.BOARD_COLS - 1) add(indexOf(r, c + 1))
    }
  }

  fun allNeighbors8(index: Int): List<Int> {
    if (!isValidIndex(index)) return emptyList()
    val r = rowOf(index)
    val c = colOf(index)
    return buildList(8) {
      for (dr in -1..1) {
        for (dc in -1..1) {
          if (dr == 0 && dc == 0) continue
          val nr = r + dr
          val nc = c + dc
          if (nr in 0 until ManorGameState.BOARD_ROWS && nc in 0 until ManorGameState.BOARD_COLS) {
            add(indexOf(nr, nc))
          }
        }
      }
    }
  }

  fun findNearestEmptyTile(board: List<BoardTileState>, fromIndex: Int): Int? {
    val start = fromIndex.coerceIn(0, ManorGameState.BOARD_SIZE - 1)
    if (board.getOrNull(start)?.isEmpty == true) return start
    val visited = BooleanArray(ManorGameState.BOARD_SIZE)
    val queue = ArrayDeque<Int>()
    visited[start] = true
    queue.addLast(start)
    while (queue.isNotEmpty()) {
      val current = queue.removeFirst()
      for (next in orthogonalNeighbors(current)) {
        if (!visited[next]) {
          if (board.getOrNull(next)?.isEmpty == true) return next
          visited[next] = true
          queue.addLast(next)
        }
      }
    }
    return board.indexOfFirst { it.isEmpty }.takeIf { it >= 0 }
  }

  fun findNearestEmpty8Neighbor(board: List<BoardTileState>, fromIndex: Int): Int? =
    allNeighbors8(fromIndex).firstOrNull { board.getOrNull(it)?.isEmpty == true }

  /**
   * Builds the canonical Day 1 7x7 starter board matching the GDD FTUE layout:
   * - Center 3x3 open zone (rows 2..4, cols 2..4): gen_pantry_1 at (3,3), 2x bak_1, 2x dai_1, 4 free tiles
   * - 10 cobwebbed tiles on the outer perimeter (all <= Lv2)
   * - 14 sealed crates (10 CRATE_1 + 4 CRATE_2) outside the center 3x3
   * - 16 remaining open tiles (20 free tiles total)
   */
  fun createStarterBoard(catalog: CatalogBundle, nowElapsedMs: Long = 0L): List<BoardTileState> {
    val tiles = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    val pantryGenCharges = catalog.findGenerator("gen_pantry_1")?.maxCharges ?: 8

    tiles[24] = BoardTileState(index = 24, itemId = "gen_pantry_1", genCharges = pantryGenCharges)
    tiles[23] = BoardTileState(index = 23, itemId = "bak_1")
    tiles[25] = BoardTileState(index = 25, itemId = "bak_1")
    tiles[17] = BoardTileState(index = 17, itemId = "dai_1")
    tiles[31] = BoardTileState(index = 31, itemId = "dai_1")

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
    for ((idx, itemId) in cobwebs) {
      tiles[idx] = BoardTileState(index = idx, itemId = itemId, cobwebbed = true)
    }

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
    for ((idx, itemId) in crates1) {
      tiles[idx] = BoardTileState(index = idx, itemId = itemId, crateHitsRemaining = 1)
    }

    val crates2 = mapOf(
      3 to "gen_tea_1",
      10 to "app_skillet_1",
      38 to "coin_2",
      45 to "energy_2",
    )
    for ((idx, itemId) in crates2) {
      tiles[idx] = BoardTileState(index = idx, itemId = itemId, crateHitsRemaining = 2)
    }

    // Touch nowElapsedMs to keep signature consistent for timed starter elements if added later.
    if (nowElapsedMs < 0L) return tiles
    return tiles
  }

  /**
   * Creates a tile populated with proper runtime state for generators, passive spawners,
   * appliances, or regular items.
   */
  fun createUnlockedTile(
    index: Int,
    itemId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    existingAppliance: ApplianceSlotState? = null,
    genChargesOverride: Int? = null,
  ): BoardTileState {
    val itemDef = catalog.findItem(itemId)
    val genDef = catalog.findGenerator(itemId)
    val appTier = catalog.findApplianceTier(itemId)
    return when {
      itemDef?.isGenerator == true && genDef != null -> BoardTileState(
        index = index,
        itemId = itemId,
        genCharges = genChargesOverride ?: genDef.maxCharges,
      )
      itemDef?.isPassiveSpawner == true && genDef != null -> {
        val cdMs = genDef.cooldownSec * 1_000L
        BoardTileState(
          index = index,
          itemId = itemId,
          passiveNextDropElapsedMs = nowElapsedMs + cdMs,
          passiveNextDropRemainingMs = cdMs,
        )
      }
      itemDef?.isAppliance == true && appTier != null -> {
        val appState = existingAppliance ?: ApplianceSlotState(
          applianceItemId = itemId,
          applianceId = appTier.applianceId,
          level = appTier.level,
          status = ApplianceState.IDLE,
        )
        BoardTileState(
          index = index,
          itemId = itemId,
          appliance = appState,
        )
      }
      else -> BoardTileState(index = index, itemId = itemId)
    }
  }

  fun moveOrMerge(
    state: ManorGameState,
    fromIndex: Int,
    toIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): BoardActionOutcome {
    if (!isValidIndex(fromIndex) || !isValidIndex(toIndex) || fromIndex == toIndex) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    if (state.board.size != ManorGameState.BOARD_SIZE) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "invalid_board_size")
    }

    val fromTile = state.board[fromIndex]
    val toTile = state.board[toIndex]

    if (fromTile.isEmpty || fromTile.isLocked || fromTile.isBubble) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "source_not_movable")
    }
    val fromItemId = fromTile.itemId ?: return BoardActionOutcome(state, succeeded = false, failureReason = "source_empty")
    val fromDef = catalog.findItem(fromItemId) ?: return BoardActionOutcome(state, succeeded = false, failureReason = "unknown_item")

    // Case 1: Move to empty tile
    if (toTile.isEmpty) {
      val updatedBoard = state.board.toMutableList()
      updatedBoard[toIndex] = fromTile.copy(index = toIndex)
      updatedBoard[fromIndex] = BoardTileState(index = fromIndex)
      val movedState = state.copy(board = updatedBoard)
      val flushed = AntiDeadlockGuard.flushGraceBufferToBoard(movedState, catalog, nowElapsedMs)
      return BoardActionOutcome(state = flushed, succeeded = true)
    }

    // Cannot move onto sealed crates or timed bubbles
    if (toTile.crateHitsRemaining > 0 || toTile.isBubble) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "target_blocked")
    }

    val toItemId = toTile.itemId ?: return BoardActionOutcome(state, succeeded = false, failureReason = "target_empty")

    // Case 2: Cobwebbed target — must match itemId and be mergeable
    if (toTile.cobwebbed) {
      if (toItemId != fromItemId || fromDef.nextItemId == null) {
        return BoardActionOutcome(state, succeeded = false, failureReason = "cobweb_mismatch")
      }
      return executeMerge(
        state = state,
        fromIndex = fromIndex,
        toIndex = toIndex,
        resultItemId = fromDef.nextItemId,
        wasCobwebCleared = true,
        catalog = catalog,
        nowElapsedMs = nowElapsedMs,
        random = random,
      )
    }

    // Case 3: Matching unlocked tiles -> Merge-2 if not max level
    if (toItemId == fromItemId && fromDef.nextItemId != null) {
      if (fromDef.isAppliance) {
        val fromApp = fromTile.appliance
        val toApp = toTile.appliance
        val fromIdle = fromApp == null || (fromApp.status == ApplianceState.IDLE && fromApp.loadedInputIds.isEmpty() && fromApp.outputItemId == null)
        val toIdle = toApp == null || (toApp.status == ApplianceState.IDLE && toApp.loadedInputIds.isEmpty() && toApp.outputItemId == null)
        if (!fromIdle || !toIdle) {
          return swapTiles(state, fromIndex, toIndex)
        }
      }
      return executeMerge(
        state = state,
        fromIndex = fromIndex,
        toIndex = toIndex,
        resultItemId = fromDef.nextItemId,
        wasCobwebCleared = false,
        catalog = catalog,
        nowElapsedMs = nowElapsedMs,
        random = random,
      )
    }

    // Case 4: Different unlocked items (or max-level items) -> Atomic Swap
    return swapTiles(state, fromIndex, toIndex)
  }

  private fun swapTiles(
    state: ManorGameState,
    fromIndex: Int,
    toIndex: Int,
  ): BoardActionOutcome {
    val fromTile = state.board[fromIndex]
    val toTile = state.board[toIndex]
    val updatedBoard = state.board.toMutableList()
    updatedBoard[fromIndex] = toTile.copy(index = fromIndex)
    updatedBoard[toIndex] = fromTile.copy(index = toIndex)
    return BoardActionOutcome(state = state.copy(board = updatedBoard), succeeded = true)
  }

  private fun executeMerge(
    state: ManorGameState,
    fromIndex: Int,
    toIndex: Int,
    resultItemId: String,
    wasCobwebCleared: Boolean,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random,
  ): BoardActionOutcome {
    val resultDef = catalog.findItem(resultItemId)
      ?: return BoardActionOutcome(state, succeeded = false, failureReason = "missing_next_item")

    val workingBoard = state.board.toMutableList()
    workingBoard[fromIndex] = BoardTileState(index = fromIndex)
    workingBoard[toIndex] = createUnlockedTile(
      index = toIndex,
      itemId = resultItemId,
      catalog = catalog,
      nowElapsedMs = nowElapsedMs,
    )

    // Orthogonal crate cracking
    val crackResult = crackAdjacentCrates(
      board = workingBoard,
      centerIndex = toIndex,
      catalog = catalog,
      nowElapsedMs = nowElapsedMs,
    )
    val boardAfterCracks = crackResult.board.toMutableList()

    val isFirstDiscovery = resultItemId !in state.discoveredItemIds
    val updatedDiscovered = (state.discoveredItemIds + resultItemId + crackResult.discoveredItemIds)

    val banners = mutableListOf<BannerEvent>()
    banners += BannerEvent.MergedItem(resultItemId = resultItemId, isDiscovery = isFirstDiscovery)
    if (crackResult.crackedCount > 0) {
      val revealed = crackResult.brokenItemIds.firstOrNull() ?: resultItemId
      banners += BannerEvent.CrateCracked(count = crackResult.crackedCount, resultItemId = revealed)
    }

    // 22% Timed Gem Bubble roll on Lv4+ non-reward merges (when an empty tile exists)
    var bubbleTileIndex: Int? = null
    if (shouldEligibleForBubble(resultDef)) {
      val emptyIdx = findNearestEmptyTile(boardAfterCracks, toIndex)
      if (emptyIdx != null && random.nextDouble() < catalog.economyConfig.bubbleSpawnChance) {
        val bubbleCost = computeBubbleGemCost(state, resultDef)
        val durationMs = catalog.economyConfig.bubbleDurationSec * 1_000L
        boardAfterCracks[emptyIdx] = BoardTileState(
          index = emptyIdx,
          itemId = resultItemId,
          bubbleGemCost = bubbleCost,
          bubbleExpiresElapsedMs = nowElapsedMs + durationMs,
          bubbleRemainingMs = durationMs,
        )
        bubbleTileIndex = emptyIdx
      }
    }

    // Update unlocks if crates broke open generators/appliances or merge upgraded an appliance/generator
    val newUnlockedGens = state.unlockedGeneratorFamilies + crackResult.unlockedGeneratorFamilies +
      listOfNotNull(catalog.findGenerator(resultItemId)?.familyId)
    val newUnlockedApps = state.unlockedApplianceIds + crackResult.unlockedApplianceIds +
      listOfNotNull(catalog.findApplianceTier(resultItemId)?.applianceId)
    val newAppMaxTier = state.applianceMaxTier.toMutableMap().apply {
      for ((appId, lvl) in crackResult.applianceMaxTier) {
        this[appId] = maxOf(this[appId] ?: 0, lvl)
      }
      catalog.findApplianceTier(resultItemId)?.let { tier ->
        this[tier.applianceId] = maxOf(this[tier.applianceId] ?: 0, tier.level)
      }
    }

    // XP formula: 1 + (k - 1)/3 + 2*cracks + 3*cobweb + 5*firstDiscovery
    val mergeXp = 1 + ((resultDef.level - 1) / 3) +
      (2 * crackResult.crackedCount) +
      (if (wasCobwebCleared) 3 else 0) +
      (if (isFirstDiscovery) 5 else 0)

    var nextState = state.copy(
      board = boardAfterCracks,
      discoveredItemIds = updatedDiscovered,
      unlockedGeneratorFamilies = newUnlockedGens,
      unlockedApplianceIds = newUnlockedApps,
      applianceMaxTier = newAppMaxTier,
    )
    nextState = EconomyEngine.addXp(nextState, mergeXp, catalog, nowElapsedMs).state
    nextState = LiveOpsEngine.recordDecreeMetric(nextState, "MERGES", 1, catalog)
    if (crackResult.crackedCount > 0) {
      nextState = LiveOpsEngine.recordDecreeMetric(nextState, "COINS_OR_CRATES", crackResult.crackedCount, catalog)
    }
    nextState = AntiDeadlockGuard.flushGraceBufferToBoard(nextState, catalog, nowElapsedMs)

    return BoardActionOutcome(
      state = nextState,
      succeeded = true,
      mergedResultItemId = resultItemId,
      wasCobwebCleared = wasCobwebCleared,
      isFirstDiscovery = isFirstDiscovery,
      cratesCrackedCount = crackResult.crackedCount,
      spawnedBubbleTileIndex = bubbleTileIndex,
      bannerEvents = banners,
    )
  }

  private fun shouldEligibleForBubble(item: ItemDef): Boolean =
    item.level >= 4 &&
      !item.isGenerator &&
      !item.isPassiveSpawner &&
      !item.isAppliance &&
      item.category != ItemCategory.REWARD &&
      item.bubbleGemCost > 0

  fun computeBubbleGemCost(state: ManorGameState, item: ItemDef): Int {
    val inActiveOrder = state.activeOrders.any { item.id in it.requiredItemIds }
    val demandMultiplier = if (inActiveOrder) 0.85 else 1.0
    return (item.bubbleGemCost * demandMultiplier).roundToInt().coerceAtLeast(1)
  }

  fun crackAdjacentCrates(
    board: List<BoardTileState>,
    centerIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): CrateCrackResult {
    val updated = board.toMutableList()
    var crackedCount = 0
    val brokenItems = mutableListOf<String>()
    val unlockedApps = mutableSetOf<String>()
    val appMaxTier = mutableMapOf<String, Int>()
    val unlockedGens = mutableSetOf<String>()
    val discovered = mutableSetOf<String>()

    for (neighborIdx in orthogonalNeighbors(centerIndex)) {
      val tile = updated[neighborIdx]
      if (tile.crateHitsRemaining <= 0) continue
      crackedCount += 1
      val remainingHits = tile.crateHitsRemaining - 1
      if (remainingHits > 0) {
        updated[neighborIdx] = tile.copy(crateHitsRemaining = remainingHits)
      } else {
        val revealedId = tile.itemId
        if (revealedId != null) {
          brokenItems += revealedId
          discovered += revealedId
          catalog.findGenerator(revealedId)?.let { unlockedGens += it.familyId }
          catalog.findApplianceTier(revealedId)?.let { tier ->
            unlockedApps += tier.applianceId
            appMaxTier[tier.applianceId] = maxOf(appMaxTier[tier.applianceId] ?: 0, tier.level)
          }
          updated[neighborIdx] = createUnlockedTile(
            index = neighborIdx,
            itemId = revealedId,
            catalog = catalog,
            nowElapsedMs = nowElapsedMs,
          )
        } else {
          updated[neighborIdx] = BoardTileState(index = neighborIdx)
        }
      }
    }

    return CrateCrackResult(
      board = updated,
      crackedCount = crackedCount,
      brokenItemIds = brokenItems,
      unlockedApplianceIds = unlockedApps,
      applianceMaxTier = appMaxTier,
      unlockedGeneratorFamilies = unlockedGens,
      discoveredItemIds = discovered,
    )
  }

  fun unlockBubbleWithGems(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
  ): BoardActionOutcome {
    if (!isValidIndex(tileIndex)) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[tileIndex]
    if (!tile.isBubble || tile.itemId == null) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "not_a_bubble")
    }
    val cost = tile.bubbleGemCost
    if (state.economy.gems < cost) {
      return BoardActionOutcome(
        state = state,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(com.example.echoesmanor.core.model.CurrencyType.GEMS, cost)),
        failureReason = "insufficient_gems",
      )
    }

    val updatedBoard = state.board.toMutableList()
    updatedBoard[tileIndex] = tile.copy(
      bubbleGemCost = 0,
      bubbleExpiresElapsedMs = 0L,
      bubbleRemainingMs = 0L,
    )
    val nextState = state.copy(
      board = updatedBoard,
      economy = state.economy.copy(gems = state.economy.gems - cost),
      discoveredItemIds = state.discoveredItemIds + tile.itemId,
    )
    return BoardActionOutcome(state = nextState, succeeded = true)
  }

  fun popBubbleToCoin(
    state: ManorGameState,
    tileIndex: Int,
  ): BoardActionOutcome {
    if (!isValidIndex(tileIndex)) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[tileIndex]
    if (!tile.isBubble) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "not_a_bubble")
    }
    val updatedBoard = state.board.toMutableList()
    updatedBoard[tileIndex] = BoardTileState(index = tileIndex, itemId = "coin_1")
    return BoardActionOutcome(
      state = state.copy(
        board = updatedBoard,
        discoveredItemIds = state.discoveredItemIds + "coin_1",
      ),
      succeeded = true,
    )
  }

  fun tickBubbles(state: ManorGameState, nowElapsedMs: Long): ManorGameState {
    var changed = false
    val discovered = state.discoveredItemIds.toMutableSet()
    val updatedBoard = state.board.map { tile ->
      if (!tile.isBubble) {
        tile
      } else {
        val rem = (tile.bubbleExpiresElapsedMs - nowElapsedMs).coerceAtLeast(0L)
        if (rem == 0L) {
          changed = true
          discovered += "coin_1"
          BoardTileState(index = tile.index, itemId = "coin_1")
        } else {
          if (rem != tile.bubbleRemainingMs) changed = true
          tile.copy(bubbleRemainingMs = rem)
        }
      }
    }
    return if (changed) state.copy(board = updatedBoard, discoveredItemIds = discovered) else state
  }

  fun sellItem(
    state: ManorGameState,
    tileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): BoardActionOutcome {
    if (!isValidIndex(tileIndex)) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[tileIndex]
    if (tile.isEmpty || tile.isLocked || tile.isBubble || tile.appliance != null) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "tile_not_sellable")
    }
    val itemId = tile.itemId ?: return BoardActionOutcome(state, succeeded = false, failureReason = "tile_empty")
    val itemDef = catalog.findItem(itemId) ?: return BoardActionOutcome(state, succeeded = false, failureReason = "unknown_item")
    if (!itemDef.isSellable) {
      return BoardActionOutcome(state, succeeded = false, failureReason = "protected_item_not_sellable")
    }

    val updatedBoard = state.board.toMutableList()
    updatedBoard[tileIndex] = BoardTileState(index = tileIndex)
    var nextState = state.copy(
      board = updatedBoard,
      economy = state.economy.copy(coins = state.economy.coins + itemDef.sellValue),
    )
    nextState = AntiDeadlockGuard.flushGraceBufferToBoard(nextState, catalog, nowElapsedMs)
    return BoardActionOutcome(
      state = nextState,
      succeeded = true,
      soldCoins = itemDef.sellValue,
    )
  }

  fun manhattanDistance(a: Int, b: Int): Int =
    abs(rowOf(a) - rowOf(b)) + abs(colOf(a) - colOf(b))
}
