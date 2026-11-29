package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.ApplianceSlotState
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.CurrencyType
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.PantryEntry
import com.example.echoesmanor.data.CatalogBundle
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Pure domain engine for the 5 upgradeable Royal Kitchen Appliances (Lv1-Lv3, 2-4 slots):
 * ingredient insertion, recipe matching, monotonic cook timers, gem instant-finish,
 * finished dish collection (+ bonus drops), and Appliance-as-Storage in the Royal Pantry.
 */
object ApplianceEngine {

  data class ApplianceOutcome(
    val state: ManorGameState,
    val succeeded: Boolean,
    val startedCooking: Boolean = false,
    val matchedRecipeId: String? = null,
    val collectedDishId: String? = null,
    val bonusItemId: String? = null,
    val bannerEvents: List<BannerEvent> = emptyList(),
    val failureReason: String? = null,
  )

  fun instantFinishCostGems(remainingMs: Long): Int {
    if (remainingMs <= 0L) return 0
    val remainingSec = ceil(remainingMs / 1000.0).toInt()
    return max(1, ceil(remainingSec / 30.0).toInt())
  }

  fun insertIngredient(
    state: ManorGameState,
    sourceTileIndex: Int,
    applianceTileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ApplianceOutcome {
    if (!BoardEngine.isValidIndex(sourceTileIndex) || !BoardEngine.isValidIndex(applianceTileIndex) || sourceTileIndex == applianceTileIndex) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val sourceTile = state.board[sourceTileIndex]
    val appTile = state.board[applianceTileIndex]

    if (sourceTile.isEmpty || sourceTile.isLocked || sourceTile.isBubble || sourceTile.appliance != null) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "invalid_ingredient_source")
    }
    val inputId = sourceTile.itemId ?: return ApplianceOutcome(state, succeeded = false, failureReason = "source_empty")
    val inputDef = catalog.findItem(inputId) ?: return ApplianceOutcome(state, succeeded = false, failureReason = "unknown_item")
    if (inputDef.isGenerator || inputDef.isPassiveSpawner || inputDef.isAppliance || inputDef.rewardKind != null) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "item_not_cookable_ingredient")
    }

    if (appTile.isLocked || appTile.isBubble) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "appliance_locked")
    }
    val appItemId = appTile.itemId ?: return ApplianceOutcome(state, succeeded = false, failureReason = "appliance_missing")
    val tierDef = catalog.findApplianceTier(appItemId)
      ?: return ApplianceOutcome(state, succeeded = false, failureReason = "target_not_an_appliance")
    val appState = appTile.appliance ?: ApplianceSlotState(
      applianceItemId = appItemId,
      applianceId = tierDef.applianceId,
      level = tierDef.level,
      status = ApplianceState.IDLE,
    )

    if (appState.status != ApplianceState.IDLE && appState.status != ApplianceState.LOADING) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "appliance_busy")
    }
    if (appState.loadedInputIds.size >= tierDef.slotCount) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "appliance_slots_full")
    }

    val newLoaded = appState.loadedInputIds + inputId
    val matchedRecipe = catalog.matchRecipe(
      applianceId = tierDef.applianceId,
      applianceLevel = tierDef.level,
      inputItemIds = newLoaded,
    )

    val updatedApp = if (matchedRecipe != null) {
      val durationMs = (matchedRecipe.cookDurationSec * 1_000.0 / tierDef.speedMultiplier)
        .roundToLong()
        .coerceAtLeast(1_000L)
      appState.copy(
        status = ApplianceState.COOKING,
        loadedInputIds = newLoaded,
        activeRecipeId = matchedRecipe.id,
        cookStartedElapsedMs = nowElapsedMs,
        cookEndsElapsedMs = nowElapsedMs + durationMs,
        cookRemainingMs = durationMs,
        outputItemId = matchedRecipe.outputItemId,
      )
    } else {
      appState.copy(
        status = ApplianceState.LOADING,
        loadedInputIds = newLoaded,
      )
    }

    val updatedBoard = state.board.toMutableList()
    updatedBoard[sourceTileIndex] = BoardTileState(index = sourceTileIndex)
    updatedBoard[applianceTileIndex] = appTile.copy(appliance = updatedApp)

    var nextState = state.copy(board = updatedBoard)
    nextState = AntiDeadlockGuard.flushGraceBufferToBoard(nextState, catalog, nowElapsedMs)

    return ApplianceOutcome(
      state = nextState,
      succeeded = true,
      startedCooking = matchedRecipe != null,
      matchedRecipeId = matchedRecipe?.id,
    )
  }

  fun ejectIngredient(
    state: ManorGameState,
    applianceTileIndex: Int,
    slotIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ApplianceOutcome {
    if (!BoardEngine.isValidIndex(applianceTileIndex)) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val appTile = state.board[applianceTileIndex]
    val appState = appTile.appliance ?: return ApplianceOutcome(state, succeeded = false, failureReason = "not_an_appliance")
    if (appState.status != ApplianceState.IDLE && appState.status != ApplianceState.LOADING) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "cannot_eject_while_cooking_or_ready")
    }
    if (slotIndex !in appState.loadedInputIds.indices) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "invalid_slot_index")
    }
    val emptyIdx = BoardEngine.findNearestEmptyTile(state.board, applianceTileIndex)
      ?: return ApplianceOutcome(state, succeeded = false, failureReason = "board_full")

    val ejectedId = appState.loadedInputIds[slotIndex]
    val remainingInputs = appState.loadedInputIds.toMutableList().apply { removeAt(slotIndex) }
    val nextApp = appState.copy(
      loadedInputIds = remainingInputs,
      status = if (remainingInputs.isEmpty()) ApplianceState.IDLE else ApplianceState.LOADING,
    )

    val updatedBoard = state.board.toMutableList()
    updatedBoard[applianceTileIndex] = appTile.copy(appliance = nextApp)
    updatedBoard[emptyIdx] = BoardEngine.createUnlockedTile(emptyIdx, ejectedId, catalog, nowElapsedMs)

    return ApplianceOutcome(state = state.copy(board = updatedBoard), succeeded = true)
  }

  fun tickAppliances(state: ManorGameState, nowElapsedMs: Long): ManorGameState {
    var boardChanged = false
    val updatedBoard = state.board.map { tile ->
      val app = tile.appliance
      if (app != null && app.status == ApplianceState.COOKING) {
        val advanced = advanceApplianceState(app, nowElapsedMs)
        if (advanced != app) boardChanged = true
        tile.copy(appliance = advanced)
      } else {
        tile
      }
    }

    var pantryChanged = false
    val updatedPantryEntries = state.pantry.entries.map { entry ->
      val app = entry.applianceState
      if (app != null && app.status == ApplianceState.COOKING) {
        val advanced = advanceApplianceState(app, nowElapsedMs)
        if (advanced != app) pantryChanged = true
        entry.copy(applianceState = advanced)
      } else {
        entry
      }
    }

    return if (boardChanged || pantryChanged) {
      state.copy(
        board = if (boardChanged) updatedBoard else state.board,
        pantry = if (pantryChanged) state.pantry.copy(entries = updatedPantryEntries) else state.pantry,
      )
    } else {
      state
    }
  }

  private fun advanceApplianceState(app: ApplianceSlotState, nowElapsedMs: Long): ApplianceSlotState {
    if (app.status != ApplianceState.COOKING) return app
    return if (nowElapsedMs >= app.cookEndsElapsedMs) {
      app.copy(
        status = ApplianceState.READY,
        cookRemainingMs = 0L,
        cookEndsElapsedMs = 0L,
      )
    } else {
      val rem = (app.cookEndsElapsedMs - nowElapsedMs).coerceAtLeast(0L)
      if (rem != app.cookRemainingMs) app.copy(cookRemainingMs = rem) else app
    }
  }

  fun finishNowWithGems(
    state: ManorGameState,
    applianceTileIndex: Int,
    nowElapsedMs: Long,
  ): ApplianceOutcome {
    if (!BoardEngine.isValidIndex(applianceTileIndex)) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val ticked = tickAppliances(state, nowElapsedMs)
    val tile = ticked.board[applianceTileIndex]
    val app = tile.appliance ?: return ApplianceOutcome(ticked, succeeded = false, failureReason = "not_an_appliance")
    if (app.status != ApplianceState.COOKING) {
      return ApplianceOutcome(ticked, succeeded = false, failureReason = "appliance_not_cooking")
    }
    val remMs = (app.cookEndsElapsedMs - nowElapsedMs).coerceAtLeast(1L)
    val cost = instantFinishCostGems(remMs)
    if (ticked.economy.gems < cost) {
      return ApplianceOutcome(
        state = ticked,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.GEMS, cost)),
        failureReason = "insufficient_gems",
      )
    }

    val updatedBoard = ticked.board.toMutableList()
    updatedBoard[applianceTileIndex] = tile.copy(
      appliance = app.copy(
        status = ApplianceState.READY,
        cookRemainingMs = 0L,
        cookEndsElapsedMs = 0L,
      ),
    )
    val nextState = ticked.copy(
      board = updatedBoard,
      economy = ticked.economy.copy(gems = ticked.economy.gems - cost),
    )
    return ApplianceOutcome(state = nextState, succeeded = true)
  }

  fun finishPantryApplianceWithGems(
    state: ManorGameState,
    pantrySlotIndex: Int,
    nowElapsedMs: Long,
  ): ApplianceOutcome {
    val ticked = tickAppliances(state, nowElapsedMs)
    val entry = ticked.pantry.entries.firstOrNull { it.slotIndex == pantrySlotIndex }
      ?: return ApplianceOutcome(ticked, succeeded = false, failureReason = "pantry_entry_not_found")
    val app = entry.applianceState ?: return ApplianceOutcome(ticked, succeeded = false, failureReason = "pantry_entry_not_appliance")
    if (app.status != ApplianceState.COOKING) {
      return ApplianceOutcome(ticked, succeeded = false, failureReason = "appliance_not_cooking")
    }
    val remMs = (app.cookEndsElapsedMs - nowElapsedMs).coerceAtLeast(1L)
    val cost = instantFinishCostGems(remMs)
    if (ticked.economy.gems < cost) {
      return ApplianceOutcome(
        state = ticked,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.GEMS, cost)),
        failureReason = "insufficient_gems",
      )
    }

    val updatedEntries = ticked.pantry.entries.map {
      if (it.slotIndex == pantrySlotIndex) {
        it.copy(
          applianceState = app.copy(
            status = ApplianceState.READY,
            cookRemainingMs = 0L,
            cookEndsElapsedMs = 0L,
          ),
        )
      } else {
        it
      }
    }
    return ApplianceOutcome(
      state = ticked.copy(
        pantry = ticked.pantry.copy(entries = updatedEntries),
        economy = ticked.economy.copy(gems = ticked.economy.gems - cost),
      ),
      succeeded = true,
    )
  }

  fun collectFinishedDish(
    state: ManorGameState,
    applianceTileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): ApplianceOutcome {
    if (!BoardEngine.isValidIndex(applianceTileIndex)) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val ticked = tickAppliances(state, nowElapsedMs)
    val tile = ticked.board[applianceTileIndex]
    val app = tile.appliance ?: return ApplianceOutcome(ticked, succeeded = false, failureReason = "not_an_appliance")
    if (app.status != ApplianceState.READY || app.outputItemId == null) {
      return ApplianceOutcome(ticked, succeeded = false, failureReason = "dish_not_ready")
    }
    val emptyIdx = BoardEngine.findNearestEmptyTile(ticked.board, applianceTileIndex)
      ?: return ApplianceOutcome(ticked, succeeded = false, failureReason = "board_full")

    val dishId = app.outputItemId
    val recipe = app.activeRecipeId?.let { catalog.recipesById[it] } ?: catalog.findRecipeByOutput(dishId)
    val tierDef = catalog.findApplianceTier(app.applianceItemId)

    val workingBoard = ticked.board.toMutableList()
    workingBoard[emptyIdx] = BoardEngine.createUnlockedTile(emptyIdx, dishId, catalog, nowElapsedMs)

    var bonusId: String? = null
    if (tierDef != null && tierDef.bonusDropChance > 0.0 && tierDef.bonusItemId != null) {
      if (random.nextDouble() < tierDef.bonusDropChance) {
        val bonusEmpty = BoardEngine.findNearestEmptyTile(workingBoard, applianceTileIndex)
        if (bonusEmpty != null) {
          workingBoard[bonusEmpty] = BoardEngine.createUnlockedTile(bonusEmpty, tierDef.bonusItemId, catalog, nowElapsedMs)
          bonusId = tierDef.bonusItemId
        }
      }
    }

    workingBoard[applianceTileIndex] = tile.copy(
      appliance = app.copy(
        status = ApplianceState.IDLE,
        loadedInputIds = emptyList(),
        activeRecipeId = null,
        cookStartedElapsedMs = 0L,
        cookEndsElapsedMs = 0L,
        cookRemainingMs = 0L,
        outputItemId = null,
      ),
    )

    val discovered = ticked.discoveredItemIds + listOfNotNull(dishId, bonusId)
    var nextState = ticked.copy(
      board = workingBoard,
      discoveredItemIds = discovered,
    )
    val claimXp = recipe?.claimXp ?: 4
    nextState = EconomyEngine.addXp(nextState, claimXp, catalog, nowElapsedMs, random).state
    nextState = LiveOpsEngine.recordDecreeMetric(nextState, "COOK_DISHES", 1, catalog)

    return ApplianceOutcome(
      state = nextState,
      succeeded = true,
      collectedDishId = dishId,
      bonusItemId = bonusId,
      bannerEvents = listOf(BannerEvent.DishCooked(dishId)),
    )
  }

  fun stashApplianceInPantry(
    state: ManorGameState,
    applianceTileIndex: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): ApplianceOutcome {
    if (!BoardEngine.isValidIndex(applianceTileIndex)) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "invalid_tile_index")
    }
    val tile = state.board[applianceTileIndex]
    if (tile.isLocked || tile.isBubble) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "appliance_locked")
    }
    val itemId = tile.itemId ?: return ApplianceOutcome(state, succeeded = false, failureReason = "tile_empty")
    val tierDef = catalog.findApplianceTier(itemId)
      ?: return ApplianceOutcome(state, succeeded = false, failureReason = "not_an_appliance")
    if (state.pantry.freeSlots <= 0) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "pantry_full")
    }

    val appState = tile.appliance ?: ApplianceSlotState(
      applianceItemId = itemId,
      applianceId = tierDef.applianceId,
      level = tierDef.level,
      status = ApplianceState.IDLE,
    )
    val slotIdx = EconomyEngine.firstFreePantrySlotIndex(state)
    val updatedBoard = state.board.toMutableList()
    updatedBoard[applianceTileIndex] = BoardTileState(index = applianceTileIndex)
    var nextState = state.copy(
      board = updatedBoard,
      pantry = state.pantry.copy(
        entries = state.pantry.entries + PantryEntry(
          slotIndex = slotIdx,
          itemId = itemId,
          applianceState = appState,
        ),
      ),
    )
    nextState = AntiDeadlockGuard.flushGraceBufferToBoard(nextState, catalog, nowElapsedMs)
    return ApplianceOutcome(state = nextState, succeeded = true)
  }

  fun retrieveApplianceFromPantry(
    state: ManorGameState,
    pantrySlotIndex: Int,
    targetTileIndex: Int? = null,
    catalog: CatalogBundle,
    nowElapsedMs: Long = 0L,
  ): ApplianceOutcome {
    val entry = state.pantry.entries.firstOrNull { it.slotIndex == pantrySlotIndex }
      ?: return ApplianceOutcome(state, succeeded = false, failureReason = "pantry_entry_not_found")
    if (entry.applianceState == null && catalog.findApplianceTier(entry.itemId) == null) {
      return ApplianceOutcome(state, succeeded = false, failureReason = "pantry_entry_not_appliance")
    }
    val ecoOutcome = EconomyEngine.retrievePantryEntry(
      state = state,
      pantrySlotIndex = pantrySlotIndex,
      targetTileIndex = targetTileIndex,
      catalog = catalog,
      nowElapsedMs = nowElapsedMs,
    )
    return ApplianceOutcome(
      state = ecoOutcome.state,
      succeeded = ecoOutcome.succeeded,
      failureReason = ecoOutcome.failureReason,
    )
  }
}
