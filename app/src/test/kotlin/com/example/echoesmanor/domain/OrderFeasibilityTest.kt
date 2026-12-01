package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.ActiveOrder
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.OrderType
import com.example.echoesmanor.core.model.PantryEntry
import com.example.echoesmanor.core.model.PantryState
import com.example.echoesmanor.data.TestAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class OrderFeasibilityTest {
  private val catalog = TestAssets.createCatalogRepository().load()

  @Test
  fun canFulfillOrder_scansBothBoardAndPantry_andDeliverConsumesBoardFirst() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[5] = BoardTileState(index = 5, itemId = "bak_2") // 1 on board

    val pantry = PantryState(
      unlockedPermanentSlots = 5,
      entries = listOf(
        PantryEntry(slotIndex = 0, itemId = "bak_2"), // 1 extra in pantry
        PantryEntry(slotIndex = 1, itemId = "dai_2"), // 1 in pantry only
      ),
    )

    val order = ActiveOrder(
      id = "ord_test_1",
      slotIndex = 0,
      orderType = OrderType.NORMAL,
      characterId = "farhod",
      quoteKey = "orders.quote.guild_1",
      requiredItemIds = listOf("bak_2", "bak_2", "dai_2"),
      rewardCoins = 40,
      rewardStars = 0,
      rewardXp = 20,
    )

    val state = ManorGameState(board = board, pantry = pantry, activeOrders = listOf(order))
    assertTrue(OrderEngine.canFulfillOrder(state, order))

    val availability = OrderEngine.orderAvailability(state, order).associateBy { it.itemId }
    assertEquals(1, availability["bak_2"]!!.boardCount)
    assertEquals(1, availability["bak_2"]!!.pantryCount)
    assertEquals(0, availability["dai_2"]!!.boardCount)
    assertEquals(1, availability["dai_2"]!!.pantryCount)

    val delivered = OrderEngine.deliverOrder(state, "ord_test_1", catalog, nowElapsedMs = 1_000L, random = Random(1L))
    assertTrue(delivered.succeeded)
    assertTrue(delivered.state.board[5].isEmpty)
    assertTrue(delivered.state.pantry.entries.isEmpty())
    assertEquals(60 + 40, delivered.state.economy.coins)
  }

  @Test
  fun feasibilityValidator_rejectsLockedGeneratorsAndInsufficientApplianceTiers() {
    val impossibleGenOrder = ActiveOrder(
      id = "ord_bad_gen",
      slotIndex = 0,
      orderType = OrderType.NORMAL,
      characterId = "farhod",
      quoteKey = "orders.quote.guild_1",
      requiredItemIds = listOf("alc_2"), // Requires gen_cellar
      rewardCoins = 50,
    )
    assertFalse(
      AntiDeadlockGuard.isOrderFeasible(
        order = impossibleGenOrder,
        unlockedGeneratorFamilies = setOf("gen_pantry"),
        unlockedApplianceIds = emptySet(),
        applianceMaxTier = emptyMap(),
        currentDay = 1,
        catalog = catalog,
      ),
    )

    val lv2DishOrder = ActiveOrder(
      id = "ord_bad_tier",
      slotIndex = 0,
      orderType = OrderType.NORMAL,
      characterId = "farhod",
      quoteKey = "orders.quote.guild_1",
      requiredItemIds = listOf("dish_saffron_samovar_chai"), // Requires app_samovar Lv2
      rewardCoins = 175,
    )
    assertFalse(
      AntiDeadlockGuard.isOrderFeasible(
        order = lv2DishOrder,
        unlockedGeneratorFamilies = setOf("gen_pantry", "gen_tea"),
        unlockedApplianceIds = setOf("app_samovar"),
        applianceMaxTier = mapOf("app_samovar" to 1),
        currentDay = 3,
        catalog = catalog,
      ),
    )
    assertTrue(
      AntiDeadlockGuard.isOrderFeasible(
        order = lv2DishOrder,
        unlockedGeneratorFamilies = setOf("gen_pantry", "gen_tea"),
        unlockedApplianceIds = setOf("app_samovar"),
        applianceMaxTier = mapOf("app_samovar" to 2),
        currentDay = 3,
        catalog = catalog,
      ),
    )
  }

  @Test
  fun evidenceOrder_awardsStarsAndPinsClue_andRerollWorksOnlyOnNormalOrders() {
    val board = MutableList(ManorGameState.BOARD_SIZE) { BoardTileState(index = it) }
    board[0] = BoardTileState(index = 0, itemId = "bak_2")

    val normalOrder = ActiveOrder(
      id = "ord_norm",
      slotIndex = 0,
      orderType = OrderType.NORMAL,
      characterId = "farhod",
      quoteKey = "orders.quote.guild_1",
      requiredItemIds = listOf("bak_2"),
      rewardCoins = 20,
    )
    val evOrder = ActiveOrder(
      id = "ord_ev",
      slotIndex = 1,
      orderType = OrderType.EVIDENCE,
      characterId = "kamila",
      quoteKey = "orders.quote.evidence_kamila",
      requiredItemIds = listOf("bak_2"),
      rewardCoins = 24,
      rewardStars = 2,
      rewardClueId = "clue_seal",
    )

    val state = ManorGameState(
      board = board,
      economy = EconomyState(gems = 25),
      activeOrders = listOf(normalOrder, evOrder),
    )

    // Reroll Evidence Order is blocked
    assertFalse(OrderEngine.rerollOrder(state, "ord_ev", catalog, 0L).succeeded)

    // 1st reroll on Normal Order is free
    val reroll1 = OrderEngine.rerollOrder(state, "ord_norm", catalog, 0L, Random(2L))
    assertTrue(reroll1.succeeded)
    assertEquals(1, reroll1.state.economy.dailyFreeRerollsUsed)
    assertEquals(25, reroll1.state.economy.gems)

    // 2nd reroll costs 10 gems
    val reroll2 = OrderEngine.rerollOrder(reroll1.state, reroll1.state.activeOrders[0].id, catalog, 0L, Random(3L))
    assertTrue(reroll2.succeeded)
    assertEquals(15, reroll2.state.economy.gems)

    // Deliver Evidence Order grants +2 stars and discovers clue
    val evDelivered = OrderEngine.deliverOrder(reroll2.state, "ord_ev", catalog, 1_000L, Random(4L))
    assertTrue(evDelivered.succeeded)
    assertEquals(2, evDelivered.state.economy.stars)
    assertTrue("clue_seal" in evDelivered.state.clueState.discoveredClueIds)
  }

  @Test
  fun rushOrderExpiry_convertsGracefullyToNormal_andReverseTraceResolvesChain() {
    val rushOrder = ActiveOrder(
      id = "ord_rush",
      slotIndex = 0,
      orderType = OrderType.RUSH,
      characterId = "yasmin",
      quoteKey = "orders.quote.guild_1",
      requiredItemIds = listOf("bak_2"),
      rewardCoins = 30,
      rewardCardPackStars = 1,
      expiresElapsedMs = 900_000L,
      remainingMs = 900_000L,
    )
    val state = ManorGameState(activeOrders = listOf(rushOrder))
    val expired = OrderEngine.tickOrders(state, nowElapsedMs = 900_000L)
    assertEquals(OrderType.NORMAL, expired.activeOrders.first().orderType)
    assertEquals(0L, expired.activeOrders.first().remainingMs)

    val trace = OrderEngine.reverseTrace("dish_tashkent_plov", catalog)
    assertNotNull(trace)
    assertEquals("app_kazan", trace!!.info.appliance?.id)
    assertTrue(trace.info.sourceGenerators.any { it.familyId == "gen_hearth" })
  }

  @Test
  fun starDeficitAtDayGate_guaranteesEvidenceOrderRecoveryEvenAfterDailyCap() {
    // Reproduces exact stuck state: Day 3, T01..T17 completed, 16 Stars (< T18's 18 Stars), 0 Evidence Orders
    val completedT01ToT17 = (1..17).map { "T${it.toString().padStart(2, '0')}" }.toSet()
    val normalOnly = listOf(
      ActiveOrder(
        id = "ord_norm_1",
        slotIndex = 0,
        orderType = OrderType.NORMAL,
        characterId = "farhod",
        quoteKey = "orders.quote.guild_1",
        requiredItemIds = listOf("bak_2"),
        rewardCoins = 20,
      ),
      ActiveOrder(
        id = "ord_norm_2",
        slotIndex = 1,
        orderType = OrderType.NORMAL,
        characterId = "yasmin",
        quoteKey = "orders.quote.guild_1",
        requiredItemIds = listOf("tea_2"),
        rewardCoins = 22,
      ),
    )
    val stuckState = ManorGameState(
      board = BoardEngine.createStarterBoard(catalog, 0L),
      currentDay = 3,
      currentWingIndex = 1,
      completedTaskIds = completedT01ToT17,
      claimedDayChestDays = setOf(1, 2),
      economy = EconomyState(
        stars = 16,
        completedEvidenceOrdersToday = 2,
      ),
      activeOrders = normalOnly,
    )

    assertEquals(2, OrderEngine.starDeficitForCurrentDay(stuckState, catalog))
    val recovered = OrderEngine.ensureEvidenceOrderIfStarLocked(stuckState, catalog, 5_000L, Random(1L))
    assertTrue(recovered.activeOrders.any { it.orderType == OrderType.EVIDENCE && it.rewardStars == 2 })
  }
}
