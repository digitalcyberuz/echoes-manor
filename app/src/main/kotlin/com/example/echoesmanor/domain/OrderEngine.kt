package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.ActiveOrder
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.CurrencyType
import com.example.echoesmanor.core.model.ItemCategory
import com.example.echoesmanor.core.model.ItemDef
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.OrderType
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.ReverseTraceInfo
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure domain engine for customer orders:
 * - Pantry-aware canFulfillOrder (scans BOTH unlocked Board tiles AND Royal Pantry slots)
 * - Board-first consumption on deliverOrder
 * - Dynamic Order Generator using AntiDeadlockGuard feasibility validation
 * - Special Evidence Orders (2/day, +2 Stars + Clue Pin)
 * - Daily Free + Gem Order Reroll
 * - Reverse-Trace supply tree lookup
 */
object OrderEngine {

  data class OrderItemAvailability(
    val itemId: String,
    val requiredCount: Int,
    val boardCount: Int,
    val pantryCount: Int,
  ) {
    val totalAvailable: Int get() = boardCount + pantryCount
    val isSatisfied: Boolean get() = totalAvailable >= requiredCount
  }

  data class OrderOutcome(
    val state: ManorGameState,
    val succeeded: Boolean,
    val deliveredOrder: ActiveOrder? = null,
    val rewardCoinsGranted: Int = 0,
    val rewardStarsGranted: Int = 0,
    val discoveredClueId: String? = null,
    val bannerEvents: List<BannerEvent> = emptyList(),
    val failureReason: String? = null,
  )

  data class ReverseTraceResult(
    val info: ReverseTraceInfo,
    val mergeChainItemIds: List<String>,
  )

  fun canFulfillOrder(state: ManorGameState, order: ActiveOrder): Boolean {
    if (order.requiredItemIds.isEmpty()) return false
    val available = availableItemCounts(state)
    val needed = order.requiredItemIds.groupingBy { it }.eachCount()
    return needed.all { (itemId, count) -> (available[itemId] ?: 0) >= count }
  }

  fun orderAvailability(state: ManorGameState, order: ActiveOrder): List<OrderItemAvailability> {
    val boardCounts = boardItemCounts(state)
    val pantryCounts = pantryItemCounts(state)
    return order.requiredItemIds
      .groupingBy { it }
      .eachCount()
      .map { (itemId, req) ->
        OrderItemAvailability(
          itemId = itemId,
          requiredCount = req,
          boardCount = boardCounts[itemId] ?: 0,
          pantryCount = pantryCounts[itemId] ?: 0,
        )
      }
  }

  private fun boardItemCounts(state: ManorGameState): Map<String, Int> {
    val counts = mutableMapOf<String, Int>()
    for (tile in state.board) {
      if (!tile.isLocked && !tile.isBubble && tile.appliance == null && tile.itemId != null) {
        counts[tile.itemId] = (counts[tile.itemId] ?: 0) + 1
      }
    }
    return counts
  }

  private fun pantryItemCounts(state: ManorGameState): Map<String, Int> {
    val counts = mutableMapOf<String, Int>()
    for (entry in state.pantry.entries) {
      if (entry.applianceState == null) {
        counts[entry.itemId] = (counts[entry.itemId] ?: 0) + 1
      }
    }
    return counts
  }

  private fun availableItemCounts(state: ManorGameState): Map<String, Int> {
    val total = boardItemCounts(state).toMutableMap()
    for ((id, count) in pantryItemCounts(state)) {
      total[id] = (total[id] ?: 0) + count
    }
    return total
  }

  fun deliverOrder(
    state: ManorGameState,
    orderId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): OrderOutcome {
    val order = state.activeOrders.firstOrNull { it.id == orderId }
      ?: return OrderOutcome(state, succeeded = false, failureReason = "order_not_found")
    if (!canFulfillOrder(state, order)) {
      return OrderOutcome(state, succeeded = false, failureReason = "missing_required_items")
    }

    // Consume Board-first, then Pantry
    val remainingToConsume = order.requiredItemIds.groupingBy { it }.eachCount().toMutableMap()
    val updatedBoard = state.board.toMutableList()
    for (idx in updatedBoard.indices) {
      val tile = updatedBoard[idx]
      if (tile.isLocked || tile.isBubble || tile.appliance != null) continue
      val id = tile.itemId ?: continue
      val rem = remainingToConsume[id] ?: 0
      if (rem > 0) {
        updatedBoard[idx] = BoardTileState(index = idx)
        remainingToConsume[id] = rem - 1
      }
    }

    val updatedPantryEntries = state.pantry.entries.filter { entry ->
      if (entry.applianceState != null) {
        true
      } else {
        val rem = remainingToConsume[entry.itemId] ?: 0
        if (rem > 0) {
          remainingToConsume[entry.itemId] = rem - 1
          false
        } else {
          true
        }
      }
    }

    // Banquet Streak multiplier & progression
    var nextState = state.copy(
      board = updatedBoard,
      pantry = state.pantry.copy(entries = updatedPantryEntries),
    )
    nextState = LiveOpsEngine.tickBanquetStreak(nextState, catalog, nowElapsedMs)
    val streakMult = LiveOpsEngine.banquetCoinMultiplier(nextState.liveOps.banquetStreakTier)
    val coinPayout = (order.rewardCoins * streakMult).roundToInt().coerceAtLeast(order.rewardCoins)
    nextState = LiveOpsEngine.advanceBanquetStreak(nextState, catalog, nowElapsedMs)

    val newCompletedCount = nextState.economy.completedOrderCount + 1
    val newEvidenceToday = if (order.orderType == OrderType.EVIDENCE) {
      nextState.economy.completedEvidenceOrdersToday + 1
    } else {
      nextState.economy.completedEvidenceOrdersToday
    }

    val newDiscoveredClues = if (order.rewardClueId != null) {
      nextState.clueState.discoveredClueIds + order.rewardClueId
    } else {
      nextState.clueState.discoveredClueIds
    }

    nextState = nextState.copy(
      economy = nextState.economy.copy(
        coins = nextState.economy.coins + coinPayout,
        stars = nextState.economy.stars + order.rewardStars,
        completedOrderCount = newCompletedCount,
        completedEvidenceOrdersToday = newEvidenceToday,
      ),
      clueState = nextState.clueState.copy(discoveredClueIds = newDiscoveredClues),
    )

    // XP, Card Pack, Royal Pass Seals, Daily Decree
    nextState = EconomyEngine.addXp(nextState, order.rewardXp, catalog, nowElapsedMs, random).state
    if (order.rewardCardPackStars > 0) {
      nextState = LiveOpsEngine.openCardPack(nextState, order.rewardCardPackStars, catalog, random).state
    }
    val passSeals = when (order.orderType) {
      OrderType.NORMAL -> 15
      OrderType.RUSH -> 25
      OrderType.EVIDENCE -> 35
    }
    nextState = LiveOpsEngine.addRoyalPassSeals(nextState, passSeals, catalog)
    nextState = LiveOpsEngine.recordDecreeMetric(nextState, "DELIVER_ORDERS", 1, catalog)

    // Banquet streak tier bonuses (Tier 3-4: +1 energy_1, Tier 5: +1 gem_1)
    if (nextState.liveOps.banquetStreakTier in 3..4) {
      nextState = EconomyEngine.placeRewardItemOnBoardOrGrace(nextState, "energy_1", catalog, nowElapsedMs)
    } else if (nextState.liveOps.banquetStreakTier >= 5) {
      nextState = EconomyEngine.placeRewardItemOnBoardOrGrace(nextState, "gem_1", catalog, nowElapsedMs)
    }

    // Every 5th Normal/Rush order grants a Wooden Supply Chest (chest_1)
    if (order.orderType != OrderType.EVIDENCE && newCompletedCount % 5 == 0) {
      nextState = EconomyEngine.placeRewardItemOnBoardOrGrace(nextState, "chest_1", catalog, nowElapsedMs)
    }

    // Flush grace buffer if board space opened
    nextState = AntiDeadlockGuard.flushGraceBufferToBoard(nextState, catalog, nowElapsedMs)

    // Replace delivered order in queue
    val remainingOrders = nextState.activeOrders.filterNot { it.id == orderId }
    val replacement = buildReplacementOrder(
      state = nextState,
      remainingOrders = remainingOrders,
      slotIndex = order.slotIndex,
      previousOrder = order,
      catalog = catalog,
      nowElapsedMs = nowElapsedMs,
      random = random,
    )
    val finalOrders = (remainingOrders + listOfNotNull(replacement)).sortedBy { it.slotIndex }
    nextState = nextState.copy(activeOrders = finalOrders)

    val banners = buildList {
      add(BannerEvent.OrderDelivered(rewardCoins = coinPayout, rewardStars = order.rewardStars))
      if (order.rewardClueId != null) {
        add(BannerEvent.CluePinned(order.rewardClueId))
      }
    }

    return OrderOutcome(
      state = nextState,
      succeeded = true,
      deliveredOrder = order,
      rewardCoinsGranted = coinPayout,
      rewardStarsGranted = order.rewardStars,
      discoveredClueId = order.rewardClueId,
      bannerEvents = banners,
    )
  }

  fun starDeficitForCurrentDay(
    state: ManorGameState,
    catalog: CatalogBundle,
  ): Int {
    val incompleteDayTasks = catalog.wingsCatalog.tasks.filter {
      it.day == state.currentDay && it.id !in state.completedTaskIds
    }
    if (incompleteDayTasks.isEmpty()) return 0
    val neededStars = incompleteDayTasks.sumOf { it.starCost }
    val rewardStarsFromRemainingTasks = incompleteDayTasks.sumOf { it.rewardStars }
    return (neededStars - (state.economy.stars + rewardStarsFromRemainingTasks)).coerceAtLeast(0)
  }

  fun ensureEvidenceOrderIfStarLocked(
    state: ManorGameState,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): ManorGameState {
    if (state.activeOrders.isEmpty()) return state
    if (state.activeOrders.any { it.orderType == OrderType.EVIDENCE }) return state
    if (starDeficitForCurrentDay(state, catalog) <= 0) return state

    return if (state.activeOrders.size < 4) {
      val nextSlot = (0..3).firstOrNull { slot -> state.activeOrders.none { it.slotIndex == slot } }
        ?: state.activeOrders.size
      val evOrder = generateEvidenceOrder(state, nextSlot, catalog, state.currentDay, nowElapsedMs, random)
      state.copy(activeOrders = (state.activeOrders + evOrder).sortedBy { it.slotIndex })
    } else {
      val replaceTarget = state.activeOrders.lastOrNull {
        it.orderType == OrderType.NORMAL && !canFulfillOrder(state, it)
      } ?: state.activeOrders.lastOrNull { it.orderType == OrderType.NORMAL } ?: return state
      val evOrder = generateEvidenceOrder(state, replaceTarget.slotIndex, catalog, state.currentDay, nowElapsedMs, random)
      state.copy(
        activeOrders = state.activeOrders.map { if (it.id == replaceTarget.id) evOrder else it },
      )
    }
  }

  private fun buildReplacementOrder(
    state: ManorGameState,
    remainingOrders: List<ActiveOrder>,
    slotIndex: Int,
    previousOrder: ActiveOrder,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random,
  ): ActiveOrder? {
    val exclude = (remainingOrders.flatMap { it.requiredItemIds } + previousOrder.requiredItemIds).toSet()
    val dayDef = catalog.wingsCatalog.days.firstOrNull { it.day == state.currentDay }
    val evidenceCap = dayDef?.evidenceOrderCount ?: 2
    val noActiveEvidence = remainingOrders.none { it.orderType == OrderType.EVIDENCE }
    val needsStarsForDayGate = starDeficitForCurrentDay(state, catalog) > 0

    if (noActiveEvidence && (state.economy.completedEvidenceOrdersToday < evidenceCap || needsStarsForDayGate)) {
      return generateEvidenceOrder(state, slotIndex, catalog, state.currentDay, nowElapsedMs, random)
    }

    val nextType = if (state.currentDay >= 3 &&
      state.economy.completedOrderCount % 4 == 0 &&
      remainingOrders.none { it.orderType == OrderType.RUSH }
    ) {
      OrderType.RUSH
    } else {
      OrderType.NORMAL
    }
    return generateOrder(state, slotIndex, nextType, catalog, nowElapsedMs, random, exclude)
  }

  fun generateOrder(
    state: ManorGameState,
    slotIndex: Int,
    orderType: OrderType,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
    excludeItemIds: Set<String> = emptySet(),
  ): ActiveOrder {
    val candidates = AntiDeadlockGuard.feasibleCandidateItems(state, catalog)
      .ifEmpty { listOfNotNull(catalog.findItem("bak_1"), catalog.findItem("dai_1")) }

    val nonExcluded = candidates.filter { it.id !in excludeItemIds }.ifEmpty { candidates }
    val maxItems = AntiDeadlockGuard.maxOrderItemsForDay(state.currentDay)
    val desiredCount = when {
      state.currentDay <= 2 -> 1
      slotIndex == 0 -> 1
      slotIndex == 1 -> if (maxItems >= 2 && random.nextDouble() < 0.6) 2 else 1
      else -> (1..maxItems).random(random)
    }.coerceIn(1, maxItems)

    val picked = mutableListOf<ItemDef>()
    val primary = pickWeightedBySlot(nonExcluded, slotIndex, state.currentDay, random)
    picked += primary
    while (picked.size < desiredCount) {
      val secondaryPool = nonExcluded.filter { it.id !in picked.map { p -> p.id } }.ifEmpty { nonExcluded }
      picked += secondaryPool[random.nextInt(secondaryPool.size)]
    }

    val requiredIds = picked.map { it.id }
    val totalEeb = picked.sumOf { it.eebCost.coerceAtLeast(1) }
    val dayRate = (0.95 + (state.currentDay - 1) * 0.08).coerceAtMost(2.25)
    val rushMult = if (orderType == OrderType.RUSH) 1.35 else 1.0
    val recipeBonus = picked.sumOf { item -> catalog.findRecipeByOutput(item.id)?.orderBenchmarkCoins ?: 0 }
    val computedCoins = maxOf(
      (totalEeb * dayRate * rushMult).roundToInt(),
      ((recipeBonus * 0.85) * rushMult).roundToInt(),
    ).coerceAtLeast(10)

    val xp = (15 + totalEeb / 4).coerceIn(15, 50)
    val rushDurationMs = if (orderType == OrderType.RUSH) {
      if (state.currentDay >= 7) 1_800_000L else 900_000L
    } else {
      0L
    }

    val characters = listOf("farhod", "yasmin", "davron", "nigora")
    val charId = characters[(slotIndex + state.economy.completedOrderCount) % characters.size]

    return ActiveOrder(
      id = "ord_${state.currentDay}_${slotIndex}_${nowElapsedMs}_${random.nextInt(10_000)}",
      slotIndex = slotIndex,
      orderType = orderType,
      characterId = charId,
      quoteKey = "orders.quote.guild_1",
      requiredItemIds = requiredIds,
      rewardCoins = computedCoins,
      rewardStars = 0,
      rewardXp = xp,
      rewardCardPackStars = if (orderType == OrderType.RUSH) 1 else 0,
      expiresElapsedMs = if (rushDurationMs > 0L) nowElapsedMs + rushDurationMs else 0L,
      remainingMs = rushDurationMs,
    )
  }

  private fun pickWeightedBySlot(
    pool: List<ItemDef>,
    slotIndex: Int,
    day: Int,
    random: Random,
  ): ItemDef {
    val sorted = pool.sortedBy { it.eebCost }
    val filtered = when (slotIndex) {
      0 -> sorted.filter { it.eebCost <= 25 }.ifEmpty { sorted }
      1 -> sorted.filter { it.eebCost in 4..65 }.ifEmpty { sorted }
      else -> sorted.filter { it.eebCost >= (if (day >= 4) 12 else 4) }.ifEmpty { sorted }
    }
    return filtered[random.nextInt(filtered.size)]
  }

  fun generateEvidenceOrder(
    state: ManorGameState,
    slotIndex: Int,
    catalog: CatalogBundle,
    day: Int,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): ActiveOrder {
    val candidates = AntiDeadlockGuard.feasibleCandidateItems(state, catalog)
    val preferred = candidates.filter { it.category == ItemCategory.CUISINE || it.level >= 2 }.ifEmpty { candidates }
    val picked = preferred[random.nextInt(preferred.size)]
    val undiscoveredClue = catalog.clues.firstOrNull {
      it.evidenceOrderTriggerDay <= day && it.id !in state.clueState.discoveredClueIds
    }
    val useKamila = state.economy.completedEvidenceOrdersToday % 2 == 0
    val charId = if (useKamila) "kamila" else "nigora"
    val quoteKey = if (useKamila) "orders.quote.evidence_kamila" else "orders.quote.evidence_nigora"
    val coins = (picked.eebCost * (1.1 + day * 0.06)).roundToInt().coerceAtLeast(20)

    return ActiveOrder(
      id = "ord_ev_${day}_${slotIndex}_${nowElapsedMs}_${random.nextInt(10_000)}",
      slotIndex = slotIndex,
      orderType = OrderType.EVIDENCE,
      characterId = charId,
      quoteKey = quoteKey,
      requiredItemIds = listOf(picked.id),
      rewardCoins = coins,
      rewardStars = 2,
      rewardXp = 20 + (day * 2),
      rewardClueId = undiscoveredClue?.id,
    )
  }

  fun rerollOrder(
    state: ManorGameState,
    orderId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): OrderOutcome {
    val order = state.activeOrders.firstOrNull { it.id == orderId }
      ?: return OrderOutcome(state, succeeded = false, failureReason = "order_not_found")
    if (order.orderType == OrderType.EVIDENCE) {
      return OrderOutcome(state, succeeded = false, failureReason = "cannot_reroll_evidence_order")
    }

    val eco = state.economy
    val config = catalog.economyConfig
    val isFree = eco.dailyFreeRerollsUsed < config.dailyFreeRerolls
    val nextEco = if (isFree) {
      eco.copy(dailyFreeRerollsUsed = eco.dailyFreeRerollsUsed + 1)
    } else {
      if (eco.gems < config.extraRerollGemCost) {
        return OrderOutcome(
          state = state,
          succeeded = false,
          bannerEvents = listOf(BannerEvent.InsufficientCurrency(CurrencyType.GEMS, config.extraRerollGemCost)),
          failureReason = "insufficient_gems",
        )
      }
      eco.copy(gems = eco.gems - config.extraRerollGemCost)
    }

    val stateAfterCost = state.copy(economy = nextEco)
    val exclude = (state.activeOrders.flatMap { it.requiredItemIds } + order.requiredItemIds).toSet()
    val replacement = generateOrder(
      state = stateAfterCost,
      slotIndex = order.slotIndex,
      orderType = OrderType.NORMAL,
      catalog = catalog,
      nowElapsedMs = nowElapsedMs,
      random = random,
      excludeItemIds = exclude,
    )
    val updatedOrders = stateAfterCost.activeOrders.map { if (it.id == orderId) replacement else it }
    return OrderOutcome(state = stateAfterCost.copy(activeOrders = updatedOrders), succeeded = true)
  }

  fun tickOrders(state: ManorGameState, nowElapsedMs: Long): ManorGameState {
    var changed = false
    val updated = state.activeOrders.map { order ->
      if (order.orderType == OrderType.RUSH && order.expiresElapsedMs > 0L) {
        if (nowElapsedMs >= order.expiresElapsedMs) {
          changed = true
          // Gracefully convert expired Rush order to Normal order (zero punishment)
          order.copy(
            orderType = OrderType.NORMAL,
            expiresElapsedMs = 0L,
            remainingMs = 0L,
            rewardCardPackStars = 0,
          )
        } else {
          val rem = order.expiresElapsedMs - nowElapsedMs
          if (rem != order.remainingMs) {
            changed = true
            order.copy(remainingMs = rem)
          } else {
            order
          }
        }
      } else {
        order
      }
    }
    return if (changed) state.copy(activeOrders = updated) else state
  }

  fun reverseTrace(itemId: String, catalog: CatalogBundle): ReverseTraceResult? {
    val info = catalog.reverseTrace(itemId) ?: return null
    val chainItems = catalog.items
      .filter { it.chain == info.targetItem.chain && it.level <= info.targetItem.level }
      .sortedBy { it.level }
      .map { it.id }
    return ReverseTraceResult(info = info, mergeChainItemIds = chainItems)
  }
}
