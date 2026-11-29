package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.ActiveOrder
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.ItemCategory
import com.example.echoesmanor.core.model.ItemDef
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.CatalogBundle

/**
 * Pure Anti-Deadlock Guard implementing the 5 commercial safeguards:
 * 1. Dynamic Order Feasibility Validator (checks unlocked generators + appliance tiers + Day complexity caps)
 * 2. Minimum Sellable Guarantee / Merge & Pantry availability check
 * 3. True Deadlock Detector (49/49 board + 0 merges + 0 pantry slots + 0 sellables)
 * 4. 49/49 Emergency Grace Buffer (up to 2 temporary slots in Season 1, 3 in future Lv3+ cobweb seasons)
 * 5. Automatic Grace Buffer Flush whenever a board tile opens
 */
object AntiDeadlockGuard {

  data class DeadlockRescueOutcome(
    val state: ManorGameState,
    val triggeredRescue: Boolean,
    val movedTileIndex: Int? = null,
    val bannerEvent: BannerEvent? = null,
  )

  fun maxOrderItemsForDay(day: Int): Int = when {
    day <= 2 -> 1
    day <= 6 -> 2
    else -> 3
  }

  fun maxOrderItemTierForDay(day: Int): Int = when {
    day <= 2 -> 3
    day <= 6 -> 5
    else -> 7
  }

  /**
   * Checks whether an individual item can be synthesized given the player's currently
   * unlocked generator families and appliance tiers.
   */
  fun isItemFeasible(
    itemId: String,
    unlockedGeneratorFamilies: Set<String>,
    unlockedApplianceIds: Set<String>,
    applianceMaxTier: Map<String, Int>,
    catalog: CatalogBundle,
    visited: MutableSet<String> = mutableSetOf(),
  ): Boolean {
    if (!visited.add(itemId)) return false
    val item = catalog.findItem(itemId) ?: return false

    // Cooked / crafted dish via appliance recipe
    val recipe = catalog.findRecipeByOutput(itemId)
    if (recipe != null) {
      if (recipe.applianceId !in unlockedApplianceIds) return false
      val tier = applianceMaxTier[recipe.applianceId] ?: 1
      if (tier < recipe.minApplianceLevel) return false
      return recipe.inputItemIds.all { inputId ->
        isItemFeasible(
          itemId = inputId,
          unlockedGeneratorFamilies = unlockedGeneratorFamilies,
          unlockedApplianceIds = unlockedApplianceIds,
          applianceMaxTier = applianceMaxTier,
          catalog = catalog,
          visited = visited.toMutableSet(),
        )
      }
    }

    // Ingredient / craft / alchemy item from generators or passive spawners
    if (item.sourceGeneratorIds.isNotEmpty()) {
      return item.sourceGeneratorIds.any { it in unlockedGeneratorFamilies }
    }

    return false
  }

  /**
   * Validates an order against unlocked generators, unlocked appliance levels, and Day complexity caps.
   */
  fun isOrderFeasible(
    order: ActiveOrder,
    unlockedGeneratorFamilies: Set<String>,
    unlockedApplianceIds: Set<String>,
    applianceMaxTier: Map<String, Int>,
    currentDay: Int,
    catalog: CatalogBundle,
    enforceDayComplexityCap: Boolean = true,
  ): Boolean {
    if (order.requiredItemIds.isEmpty()) return false
    if (enforceDayComplexityCap && order.requiredItemIds.size > maxOrderItemsForDay(currentDay)) {
      return false
    }
    val maxTier = maxOrderItemTierForDay(currentDay)
    return order.requiredItemIds.all { reqId ->
      val def = catalog.findItem(reqId) ?: return@all false
      if (enforceDayComplexityCap && def.category != ItemCategory.CUISINE && def.level > maxTier) {
        return@all false
      }
      isItemFeasible(
        itemId = reqId,
        unlockedGeneratorFamilies = unlockedGeneratorFamilies,
        unlockedApplianceIds = unlockedApplianceIds,
        applianceMaxTier = applianceMaxTier,
        catalog = catalog,
      )
    }
  }

  /**
   * Computes all items that are currently feasible for order generation given player progression.
   */
  fun feasibleCandidateItems(
    state: ManorGameState,
    catalog: CatalogBundle,
  ): List<ItemDef> {
    val effectiveGenFamilies = effectiveUnlockedGeneratorFamilies(state, catalog)
    val effectiveAppTiers = effectiveUnlockedApplianceTiers(state, catalog)
    val effectiveAppIds = state.unlockedApplianceIds + effectiveAppTiers.keys
    val maxTier = maxOrderItemTierForDay(state.currentDay)

    return catalog.items.filter { def ->
      val isOrderableCategory = def.category == ItemCategory.INGREDIENT ||
        def.category == ItemCategory.CRAFT ||
        def.category == ItemCategory.ALCHEMY ||
        def.category == ItemCategory.CUISINE
      if (!isOrderableCategory) return@filter false
      if (def.category != ItemCategory.CUISINE && def.level > maxTier) return@filter false
      isItemFeasible(
        itemId = def.id,
        unlockedGeneratorFamilies = effectiveGenFamilies,
        unlockedApplianceIds = effectiveAppIds,
        applianceMaxTier = effectiveAppTiers,
        catalog = catalog,
      )
    }
  }

  fun effectiveUnlockedGeneratorFamilies(
    state: ManorGameState,
    catalog: CatalogBundle,
  ): Set<String> {
    val fromBoard = state.board
      .filter { !it.isLocked && !it.isBubble && it.itemId != null }
      .mapNotNull { catalog.findGenerator(it.itemId!!)?.familyId }
    val fromDrawer = state.workshopDrawer.partItemIds
      .mapNotNull { catalog.findGenerator(it)?.familyId }
    return state.unlockedGeneratorFamilies + fromBoard + fromDrawer
  }

  fun effectiveUnlockedApplianceTiers(
    state: ManorGameState,
    catalog: CatalogBundle,
  ): Map<String, Int> {
    val result = state.applianceMaxTier.toMutableMap()
    for (appId in state.unlockedApplianceIds) {
      if (appId !in result) result[appId] = 1
    }
    for (tile in state.board) {
      if (!tile.isLocked && !tile.isBubble && tile.itemId != null) {
        catalog.findApplianceTier(tile.itemId)?.let { tier ->
          result[tier.applianceId] = maxOf(result[tier.applianceId] ?: 0, tier.level)
        }
      }
    }
    for (entry in state.pantry.entries) {
      catalog.findApplianceTier(entry.itemId)?.let { tier ->
        result[tier.applianceId] = maxOf(result[tier.applianceId] ?: 0, tier.level)
      }
    }
    return result
  }

  fun countValidMerges(board: List<BoardTileState>, catalog: CatalogBundle): Int {
    val unlockedByItem = mutableMapOf<String, Int>()
    val cobwebByItem = mutableMapOf<String, Int>()

    for (tile in board) {
      val id = tile.itemId ?: continue
      if (tile.crateHitsRemaining > 0 || tile.isBubble) continue
      val def = catalog.findItem(id) ?: continue
      if (def.nextItemId == null) continue
      if (tile.cobwebbed) {
        cobwebByItem[id] = (cobwebByItem[id] ?: 0) + 1
      } else {
        if (def.isAppliance) {
          val app = tile.appliance
          val isIdle = app == null || (app.status == ApplianceState.IDLE && app.loadedInputIds.isEmpty() && app.outputItemId == null)
          if (!isIdle) continue
        }
        unlockedByItem[id] = (unlockedByItem[id] ?: 0) + 1
      }
    }

    var merges = 0
    for ((id, count) in unlockedByItem) {
      if (count >= 2) merges += count / 2
      if ((cobwebByItem[id] ?: 0) > 0 && count >= 1) merges += 1
    }
    return merges
  }

  fun countSellableBoardItems(board: List<BoardTileState>, catalog: CatalogBundle): Int =
    board.count { tile ->
      !tile.isEmpty && !tile.isLocked && !tile.isBubble && tile.appliance == null &&
        (tile.itemId?.let { catalog.findItem(it)?.isSellable } == true)
    }

  fun countClaimableRewards(board: List<BoardTileState>, catalog: CatalogBundle): Int =
    board.count { tile ->
      !tile.isEmpty && !tile.isLocked && !tile.isBubble &&
        (tile.itemId?.let { catalog.findItem(it)?.isCollectibleReward } == true)
    }

  fun hasDeliverableOrder(state: ManorGameState): Boolean =
    state.activeOrders.any { OrderEngine.canFulfillOrder(state, it) }

  /**
   * Minimum Sellable / Actionable Guarantee:
   * Returns true if the player has at least one empty tile, valid merge, pantry space,
   * sellable item, claimable reward, deliverable order, or available emergency grace slot.
   */
  fun hasActionableBoardMove(state: ManorGameState, catalog: CatalogBundle): Boolean {
    if (state.board.any { it.isEmpty }) return true
    if (countValidMerges(state.board, catalog) > 0) return true
    if (state.pantry.freeSlots > 0) return true
    if (countSellableBoardItems(state.board, catalog) > 0) return true
    if (countClaimableRewards(state.board, catalog) > 0) return true
    if (hasDeliverableOrder(state)) return true
    if (state.emergencyGraceBufferItemIds.size < emergencyGraceCapacity(state, catalog)) return true
    return false
  }

  fun isTrueDeadlock(state: ManorGameState, catalog: CatalogBundle): Boolean {
    val emptyTiles = state.board.count { it.isEmpty }
    val validMerges = countValidMerges(state.board, catalog)
    val pantryFree = state.pantry.freeSlots
    val sellables = countSellableBoardItems(state.board, catalog)
    return emptyTiles == 0 && validMerges == 0 && pantryFree == 0 && sellables == 0
  }

  fun emergencyGraceCapacity(state: ManorGameState, catalog: CatalogBundle): Int {
    val hasHighCobweb = state.board.any { tile ->
      tile.cobwebbed && (tile.itemId?.let { catalog.findItem(it)?.level ?: 1 } ?: 1) >= 3
    }
    return if (hasHighCobweb) {
      catalog.economyConfig.emergencyGraceBufferMaxSlotsFuture
    } else {
      catalog.economyConfig.emergencyGraceBufferMaxSlotsSeason1
    }
  }

  /**
   * Moves a non-locked tile into the temporary Emergency Grace Buffer when the board is
   * deadlocked at 49/49 with 0 merges, 0 pantry slots, and 0 sellables.
   */
  fun rescueBoardToGraceBuffer(
    state: ManorGameState,
    catalog: CatalogBundle,
    preferredTileIndex: Int? = null,
  ): DeadlockRescueOutcome {
    val capacity = emergencyGraceCapacity(state, catalog)
    if (state.emergencyGraceBufferItemIds.size >= capacity) {
      return DeadlockRescueOutcome(state, triggeredRescue = false)
    }

    val candidateTile = if (preferredTileIndex != null && BoardEngine.isValidIndex(preferredTileIndex)) {
      state.board[preferredTileIndex].takeIf { isGraceParkable(it) }
    } else {
      // Prefer parking a passive spawner or generator or idle appliance so player can keep merging
      state.board.firstOrNull { isGraceParkable(it) && it.appliance == null }
        ?: state.board.firstOrNull { isGraceParkable(it) }
    } ?: return DeadlockRescueOutcome(state, triggeredRescue = false)

    val itemId = candidateTile.itemId ?: return DeadlockRescueOutcome(state, triggeredRescue = false)
    val updatedBoard = state.board.toMutableList()
    updatedBoard[candidateTile.index] = BoardTileState(index = candidateTile.index)

    val rescued = state.copy(
      board = updatedBoard,
      emergencyGraceBufferItemIds = state.emergencyGraceBufferItemIds + itemId,
    )
    return DeadlockRescueOutcome(
      state = rescued,
      triggeredRescue = true,
      movedTileIndex = candidateTile.index,
      bannerEvent = BannerEvent.BoardFullRescue,
    )
  }

  private fun isGraceParkable(tile: BoardTileState): Boolean {
    if (tile.isEmpty || tile.isLocked || tile.isBubble) return false
    val app = tile.appliance
    if (app != null && (app.status == ApplianceState.COOKING || app.status == ApplianceState.READY || app.loadedInputIds.isNotEmpty())) {
      return false
    }
    return true
  }

  /**
   * Checks for true 49/49 deadlock and automatically opens emergency grace slot if needed.
   */
  fun ensureNoDeadlock(state: ManorGameState, catalog: CatalogBundle): DeadlockRescueOutcome {
    if (!isTrueDeadlock(state, catalog)) {
      return DeadlockRescueOutcome(state, triggeredRescue = false)
    }
    return rescueBoardToGraceBuffer(state, catalog)
  }

  fun flushGraceBufferToBoard(
    state: ManorGameState,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ManorGameState {
    if (state.emergencyGraceBufferItemIds.isEmpty()) return state
    val remaining = state.emergencyGraceBufferItemIds.toMutableList()
    val updatedBoard = state.board.toMutableList()
    var changed = false

    while (remaining.isNotEmpty()) {
      val emptyIdx = updatedBoard.indexOfFirst { it.isEmpty }
      if (emptyIdx < 0) break
      val itemId = remaining.removeAt(0)
      updatedBoard[emptyIdx] = BoardEngine.createUnlockedTile(
        index = emptyIdx,
        itemId = itemId,
        catalog = catalog,
        nowElapsedMs = nowElapsedMs,
      )
      changed = true
    }

    return if (changed) {
      state.copy(board = updatedBoard, emergencyGraceBufferItemIds = remaining)
    } else {
      state
    }
  }
}
