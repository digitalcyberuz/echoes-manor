package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.ChoreTaskDef
import com.example.echoesmanor.core.model.CurrencyType
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.OrderType
import com.example.echoesmanor.data.CatalogBundle
import kotlin.random.Random

/**
 * Pure domain engine for Season 1 story & mystery progression:
 * - 5 Castle Wings / 15 Days / 90 Chore Book tasks (Coin & Star gating)
 * - 3-style architectural decor selection per Wing
 * - Dialogue choice affinity & recording
 * - Mystery Clue Board pinning & linked suspect deductions
 */
object StoryEngine {

  data class StoryOutcome(
    val state: ManorGameState,
    val succeeded: Boolean,
    val completedTask: ChoreTaskDef? = null,
    val completedDay: Int? = null,
    val revealedWingIndex: Int? = null,
    val unlockedClueId: String? = null,
    val bannerEvents: List<BannerEvent> = emptyList(),
    val failureReason: String? = null,
  )

  fun isTaskAvailable(
    state: ManorGameState,
    taskId: String,
    catalog: CatalogBundle,
  ): Boolean {
    val task = catalog.tasksById[taskId] ?: return false
    if (taskId in state.completedTaskIds) return false

    // Previous tasks in the same day must be completed first
    val dayDef = catalog.wingsCatalog.days.firstOrNull { it.day == task.day } ?: return false
    val idxInDay = dayDef.taskIds.indexOf(taskId)
    if (idxInDay < 0) return false
    for (i in 0 until idxInDay) {
      if (dayDef.taskIds[i] !in state.completedTaskIds) return false
    }

    // If first task of Day > 1, all tasks of Day - 1 must be completed
    if (task.day > 1) {
      val prevDay = catalog.wingsCatalog.days.firstOrNull { it.day == task.day - 1 }
      if (prevDay != null && !state.completedTaskIds.containsAll(prevDay.taskIds)) {
        return false
      }
    }
    return true
  }

  fun nextAvailableTask(state: ManorGameState, catalog: CatalogBundle): ChoreTaskDef? =
    catalog.wingsCatalog.tasks
      .sortedWith(compareBy({ it.day }, { it.orderInDay }))
      .firstOrNull { isTaskAvailable(state, it.id, catalog) }

  fun completeTask(
    state: ManorGameState,
    taskId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): StoryOutcome {
    val task = catalog.tasksById[taskId]
      ?: return StoryOutcome(state, succeeded = false, failureReason = "unknown_task")
    if (taskId in state.completedTaskIds) {
      return StoryOutcome(state, succeeded = false, failureReason = "task_already_completed")
    }
    if (!isTaskAvailable(state, taskId, catalog)) {
      return StoryOutcome(state, succeeded = false, failureReason = "previous_task_incomplete")
    }
    if (state.economy.coins < task.coinCost) {
      return StoryOutcome(
        state = state,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.COINS, task.coinCost)),
        failureReason = "insufficient_coins",
      )
    }
    if (state.economy.stars < task.starCost) {
      return StoryOutcome(
        state = state,
        succeeded = false,
        bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.STARS, task.starCost)),
        failureReason = "insufficient_stars",
      )
    }

    var next = state.copy(
      economy = state.economy.copy(
        coins = state.economy.coins - task.coinCost + task.rewardCoins,
        stars = state.economy.stars - task.starCost + task.rewardStars,
        gems = state.economy.gems + task.rewardGems,
      ),
      completedTaskIds = state.completedTaskIds + taskId,
    )

    if (task.rewardEnergy > 0) {
      next = EconomyEngine.grantEnergy(next, task.rewardEnergy, catalog, allowOverflow = true)
    }
    if (task.rewardXp > 0) {
      next = EconomyEngine.addXp(next, task.rewardXp, catalog, nowElapsedMs, random).state
    }
    if (task.rewardCardPackStars > 0) {
      next = LiveOpsEngine.openCardPack(next, task.rewardCardPackStars, catalog, random).state
    }
    if (task.unlocksPantrySlots > 0) {
      next = next.copy(
        pantry = next.pantry.copy(
          bonusWingPantrySlots = next.pantry.bonusWingPantrySlots + task.unlocksPantrySlots,
        ),
      )
    }
    if (task.clueId != null) {
      next = next.copy(
        clueState = next.clueState.copy(
          discoveredClueIds = next.clueState.discoveredClueIds + task.clueId,
        ),
      )
    }

    // Unlock generator / passive spawner / appliance or appliance upgrade core
    if (task.unlocksItemId != null) {
      next = applyTaskItemUnlock(next, task.unlocksItemId, catalog, nowElapsedMs)
    }

    // Day completion check (6/6 tasks) -> Day Chest (+2 Stars) & advance Day/Wing
    var completedDay: Int? = null
    var revealedWing: Int? = null
    val dayDef = catalog.wingsCatalog.days.firstOrNull { it.day == task.day }
    if (dayDef != null &&
      next.completedTaskIds.containsAll(dayDef.taskIds) &&
      task.day !in next.claimedDayChestDays
    ) {
      completedDay = task.day
      val nextDay = (task.day + 1).coerceAtMost(catalog.wingsCatalog.days.maxOf { it.day })
      val nextWing = catalog.wingsCatalog.days.firstOrNull { it.day == nextDay }?.wingIndex ?: next.currentWingIndex
      next = next.copy(
        claimedDayChestDays = next.claimedDayChestDays + task.day,
        economy = next.economy.copy(
          stars = next.economy.stars + dayDef.completionChestStars,
          completedEvidenceOrdersToday = if (nextDay > task.day) 0 else next.economy.completedEvidenceOrdersToday,
        ),
        currentDay = nextDay,
        currentWingIndex = nextWing,
      )
      val wingDef = catalog.wingsCatalog.wings.firstOrNull { it.index == task.wingIndex }
      if (wingDef != null && task.day == wingDef.days.maxOrNull()) {
        revealedWing = wingDef.index
      }
      // Ensure Day 2+ gets a 3rd Normal Order slot if queue has < 3 slots
      if (nextDay >= 2 && next.activeOrders.size < 3) {
        val extraOrder = OrderEngine.generateOrder(
          state = next,
          slotIndex = next.activeOrders.size,
          orderType = OrderType.NORMAL,
          catalog = catalog,
          nowElapsedMs = nowElapsedMs,
          random = random,
        )
        next = next.copy(activeOrders = next.activeOrders + extraOrder)
      }
      // Queue Evidence Order for newly unlocked day if none active
      if (nextDay > task.day && next.activeOrders.none { it.orderType == OrderType.EVIDENCE }) {
        val evSlot = next.activeOrders.size.coerceAtMost(3)
        val evOrder = OrderEngine.generateEvidenceOrder(next, evSlot, catalog, nextDay, nowElapsedMs, random)
        next = next.copy(activeOrders = next.activeOrders + evOrder)
      }
    }

    next = LiveOpsEngine.recordDecreeMetric(next, "CHORE_TASKS", 1, catalog)
    next = LiveOpsEngine.addRoyalPassSeals(next, 40, catalog)

    val banners = buildList {
      add(BannerEvent.TaskCompleted(taskId))
      if (task.clueId != null) {
        add(BannerEvent.CluePinned(task.clueId))
      }
    }

    return StoryOutcome(
      state = next,
      succeeded = true,
      completedTask = task,
      completedDay = completedDay,
      revealedWingIndex = revealedWing,
      unlockedClueId = task.clueId,
      bannerEvents = banners,
    )
  }

  private fun applyTaskItemUnlock(
    state: ManorGameState,
    itemId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ManorGameState {
    var next = state
    val genDef = catalog.findGenerator(itemId)
    val appTier = catalog.findApplianceTier(itemId)

    if (genDef != null) {
      next = next.copy(
        unlockedGeneratorFamilies = next.unlockedGeneratorFamilies + genDef.familyId,
        discoveredItemIds = next.discoveredItemIds + itemId,
      )
      // Avoid duplicating starter items already placed (unlocked or inside starter crates) on board/pantry/drawer
      val alreadyOwned = hasGeneratorOrPart(next, genDef.familyId, itemId, catalog)
      if (!alreadyOwned || genDef.level >= 2) {
        next = EconomyEngine.placeRewardItemOnBoardOrGrace(next, itemId, catalog, nowElapsedMs)
      }
    } else if (appTier != null) {
      val prevMax = next.applianceMaxTier[appTier.applianceId] ?: 0
      next = next.copy(
        unlockedApplianceIds = next.unlockedApplianceIds + appTier.applianceId,
        applianceMaxTier = next.applianceMaxTier + (appTier.applianceId to maxOf(prevMax, appTier.level)),
        discoveredItemIds = next.discoveredItemIds + itemId,
      )
      if (appTier.level >= 2) {
        // Upgrade existing lower-tier copy in-place on board or pantry if present, preserving cooking/loaded state
        val upgraded = upgradeExistingApplianceInPlace(next, appTier.applianceId, itemId, appTier.level)
        next = if (upgraded != null) {
          upgraded
        } else {
          EconomyEngine.placeRewardItemOnBoardOrGrace(next, itemId, catalog, nowElapsedMs)
        }
      } else {
        val alreadyOnBoardOrPantry = hasAppliance(next, appTier.applianceId, catalog)
        if (!alreadyOnBoardOrPantry) {
          next = EconomyEngine.placeRewardItemOnBoardOrGrace(next, itemId, catalog, nowElapsedMs)
        }
      }
    }
    return next
  }

  private fun hasGeneratorOrPart(
    state: ManorGameState,
    familyId: String,
    exactItemId: String,
    catalog: CatalogBundle,
  ): Boolean {
    val onBoard = state.board.any { tile ->
      val id = tile.itemId ?: return@any false
      id == exactItemId || catalog.findGenerator(id)?.familyId == familyId
    }
    val inPantry = state.pantry.entries.any { entry ->
      entry.itemId == exactItemId || catalog.findGenerator(entry.itemId)?.familyId == familyId
    }
    val inDrawer = state.workshopDrawer.partItemIds.any { id ->
      id == exactItemId || catalog.findGenerator(id)?.familyId == familyId
    }
    val inGrace = state.emergencyGraceBufferItemIds.any { id ->
      id == exactItemId || catalog.findGenerator(id)?.familyId == familyId
    }
    return onBoard || inPantry || inDrawer || inGrace
  }

  private fun hasAppliance(
    state: ManorGameState,
    applianceId: String,
    catalog: CatalogBundle,
  ): Boolean {
    val onBoard = state.board.any { tile ->
      tile.appliance?.applianceId == applianceId ||
        (tile.itemId != null && catalog.findApplianceTier(tile.itemId)?.applianceId == applianceId)
    }
    val inPantry = state.pantry.entries.any { entry ->
      entry.applianceState?.applianceId == applianceId ||
        catalog.findApplianceTier(entry.itemId)?.applianceId == applianceId
    }
    val inDrawer = state.workshopDrawer.partItemIds.any { id ->
      catalog.findApplianceTier(id)?.applianceId == applianceId
    }
    return onBoard || inPantry || inDrawer
  }

  private fun upgradeExistingApplianceInPlace(
    state: ManorGameState,
    applianceId: String,
    newItemId: String,
    newLevel: Int,
  ): ManorGameState? {
    val boardIdx = state.board.indexOfFirst { tile ->
      !tile.isLocked && tile.appliance?.applianceId == applianceId && (tile.appliance.level < newLevel)
    }
    if (boardIdx >= 0) {
      val updatedBoard = state.board.toMutableList()
      val tile = updatedBoard[boardIdx]
      val app = tile.appliance!!
      updatedBoard[boardIdx] = tile.copy(
        itemId = newItemId,
        appliance = app.copy(applianceItemId = newItemId, level = newLevel),
      )
      return state.copy(board = updatedBoard)
    }
    val pantryIdx = state.pantry.entries.indexOfFirst { entry ->
      entry.applianceState?.applianceId == applianceId && entry.applianceState.level < newLevel
    }
    if (pantryIdx >= 0) {
      val updatedEntries = state.pantry.entries.toMutableList()
      val entry = updatedEntries[pantryIdx]
      val app = entry.applianceState!!
      updatedEntries[pantryIdx] = entry.copy(
        itemId = newItemId,
        applianceState = app.copy(applianceItemId = newItemId, level = newLevel),
      )
      return state.copy(pantry = state.pantry.copy(entries = updatedEntries))
    }
    return null
  }

  fun selectDecorStyle(
    state: ManorGameState,
    wingIndex: Int,
    styleIndex: Int,
    catalog: CatalogBundle,
  ): StoryOutcome {
    val wing = catalog.wingsCatalog.wings.firstOrNull { it.index == wingIndex }
      ?: return StoryOutcome(state, succeeded = false, failureReason = "unknown_wing")
    if (wing.styleOptions.none { it.index == styleIndex }) {
      return StoryOutcome(state, succeeded = false, failureReason = "invalid_style_index")
    }
    return StoryOutcome(
      state = state.copy(decorChoices = state.decorChoices + (wingIndex to styleIndex)),
      succeeded = true,
    )
  }

  fun chooseDialogueOption(
    state: ManorGameState,
    taskId: String,
    beatIndex: Int,
    choiceIndex: Int,
    catalog: CatalogBundle,
  ): StoryOutcome {
    val task = catalog.tasksById[taskId]
      ?: return StoryOutcome(state, succeeded = false, failureReason = "unknown_task")
    val beat = task.dialogueBeats.getOrNull(beatIndex)
      ?: return StoryOutcome(state, succeeded = false, failureReason = "invalid_beat_index")
    val choice = beat.choices.firstOrNull { it.index == choiceIndex }
      ?: return StoryOutcome(state, succeeded = false, failureReason = "invalid_choice_index")

    val selectionKey = "$taskId:$beatIndex"
    if (selectionKey in state.clueState.dialogueChoiceSelections) {
      return StoryOutcome(state, succeeded = false, failureReason = "dialogue_choice_already_recorded")
    }

    // Apply affinity to the primary interlocutor in the scene (preferring non-Timur suspect/ally)
    val partnerId = task.dialogueBeats
      .map { it.speakerId }
      .firstOrNull { it != "timur" }
      ?: beat.speakerId
    val prevAffinity = state.clueState.characterAffinity[partnerId] ?: 0
    val nextState = state.copy(
      clueState = state.clueState.copy(
        dialogueChoiceSelections = state.clueState.dialogueChoiceSelections + (selectionKey to choiceIndex),
        characterAffinity = state.clueState.characterAffinity + (partnerId to (prevAffinity + choice.affinityDelta)),
      ),
    )
    return StoryOutcome(state = nextState, succeeded = true)
  }

  fun pinClue(
    state: ManorGameState,
    clueId: String,
    catalog: CatalogBundle,
  ): StoryOutcome {
    if (catalog.cluesById[clueId] == null) {
      return StoryOutcome(state, succeeded = false, failureReason = "unknown_clue")
    }
    if (clueId !in state.clueState.discoveredClueIds) {
      return StoryOutcome(state, succeeded = false, failureReason = "clue_not_discovered")
    }
    val nextState = state.copy(
      clueState = state.clueState.copy(
        pinnedClueIds = state.clueState.pinnedClueIds + clueId,
      ),
    )
    return StoryOutcome(
      state = nextState,
      succeeded = true,
      bannerEvents = listOf(BannerEvent.CluePinned(clueId)),
    )
  }

  fun canClaimClueDeduction(
    state: ManorGameState,
    clueId: String,
    catalog: CatalogBundle,
  ): Boolean {
    val clue = catalog.cluesById[clueId] ?: return false
    if (clueId !in state.clueState.discoveredClueIds) return false
    if (clueId in state.clueState.claimedDeductionClueIds) return false
    if (clueId !in state.clueState.pinnedClueIds) return false
    return clue.linksToClueIds.any { it in state.clueState.discoveredClueIds } || clue.linksToClueIds.isEmpty()
  }

  fun claimClueDeduction(
    state: ManorGameState,
    clueId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): StoryOutcome {
    val clue = catalog.cluesById[clueId]
      ?: return StoryOutcome(state, succeeded = false, failureReason = "unknown_clue")
    if (clueId !in state.clueState.discoveredClueIds) {
      return StoryOutcome(state, succeeded = false, failureReason = "clue_not_discovered")
    }
    if (clueId in state.clueState.claimedDeductionClueIds) {
      return StoryOutcome(state, succeeded = false, failureReason = "deduction_already_claimed")
    }
    if (clueId !in state.clueState.pinnedClueIds) {
      return StoryOutcome(state, succeeded = false, failureReason = "clue_must_be_pinned_first")
    }
    val hasLinkedClue = clue.linksToClueIds.isEmpty() ||
      clue.linksToClueIds.any { it in state.clueState.discoveredClueIds }
    if (!hasLinkedClue) {
      return StoryOutcome(state, succeeded = false, failureReason = "linked_clue_required")
    }

    var next = state.copy(
      clueState = state.clueState.copy(
        claimedDeductionClueIds = state.clueState.claimedDeductionClueIds + clueId,
      ),
      economy = state.economy.copy(
        gems = state.economy.gems + clue.deductionRewardGems,
      ),
    )
    next = EconomyEngine.placeRewardItemOnBoardOrGrace(next, clue.deductionRewardItemId, catalog, nowElapsedMs)
    return StoryOutcome(state = next, succeeded = true)
  }
}
