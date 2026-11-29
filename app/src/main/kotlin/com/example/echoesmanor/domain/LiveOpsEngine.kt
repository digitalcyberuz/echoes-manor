package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.AlbumCardDef
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.CurrencyType
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.CatalogBundle
import kotlin.random.Random

/**
 * Pure domain engine for Day-1+ LiveOps:
 * - Daily Royal Decrees (5/day + Bonus Chest)
 * - Banquet Win-Streak (Tier 1..5, 4h rolling window + Royal Grace Shield)
 * - Weekend Silk Road Festival (Caravan Tokens + 12-Tier Milestone Track)
 * - Royal Chronicle Card Album (81 cards across 9 sets + Duplicate Star Vault)
 * - 30-Day Royal Pass (Seals, Free & Premium tracks, +2 Temporary Seasonal Pantry Slots)
 */
object LiveOpsEngine {

  data class LiveOpsOutcome(
    val state: ManorGameState,
    val succeeded: Boolean,
    val drawnCardIds: List<String> = emptyList(),
    val duplicateStarsAdded: Int = 0,
    val bannerEvents: List<BannerEvent> = emptyList(),
    val failureReason: String? = null,
  )

  fun resetDailyDecreesIfNeeded(state: ManorGameState, currentEpochDay: Long): ManorGameState {
    if (currentEpochDay <= state.liveOps.decreeDayAnchorEpochDay) return state
    return state.copy(
      liveOps = state.liveOps.copy(
        decreeDayAnchorEpochDay = currentEpochDay,
        decreeProgress = emptyMap(),
        claimedDecreeIds = emptySet(),
        decreeBonusClaimed = false,
      ),
    )
  }

  fun recordDecreeMetric(
    state: ManorGameState,
    metric: String,
    delta: Int,
    catalog: CatalogBundle,
  ): ManorGameState {
    if (delta <= 0) return state
    val updatedProgress = state.liveOps.decreeProgress.toMutableMap()
    var changed = false
    for (decree in catalog.albumLiveOps.dailyDecrees) {
      if (decree.metric == metric) {
        val prev = updatedProgress[decree.id] ?: 0
        updatedProgress[decree.id] = (prev + delta).coerceAtMost(decree.targetCount)
        changed = true
      }
    }
    return if (changed) {
      state.copy(liveOps = state.liveOps.copy(decreeProgress = updatedProgress))
    } else {
      state
    }
  }

  fun claimDailyDecree(
    state: ManorGameState,
    decreeId: String,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): LiveOpsOutcome {
    val def = catalog.albumLiveOps.dailyDecrees.firstOrNull { it.id == decreeId }
      ?: return LiveOpsOutcome(state, succeeded = false, failureReason = "unknown_decree")
    if (decreeId in state.liveOps.claimedDecreeIds) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "decree_already_claimed")
    }
    val progress = state.liveOps.decreeProgress[decreeId] ?: 0
    if (progress < def.targetCount) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "decree_incomplete")
    }

    var next = state.copy(
      liveOps = state.liveOps.copy(
        claimedDecreeIds = state.liveOps.claimedDecreeIds + decreeId,
      ),
      economy = state.economy.copy(
        coins = state.economy.coins + def.rewardCoins,
        gems = state.economy.gems + def.rewardGems,
      ),
    )
    if (def.rewardEnergy > 0) {
      next = EconomyEngine.grantEnergy(next, def.rewardEnergy, catalog, allowOverflow = true)
    }
    if (def.rewardXp > 0) {
      next = EconomyEngine.addXp(next, def.rewardXp, catalog, nowElapsedMs, random).state
    }
    if (def.rewardCardPackStars > 0) {
      next = openCardPack(next, def.rewardCardPackStars, catalog, random).state
    }
    next = addRoyalPassSeals(next, 50, catalog)
    return LiveOpsOutcome(state = next, succeeded = true)
  }

  fun claimDailyDecreeBonusChest(
    state: ManorGameState,
    catalog: CatalogBundle,
    random: Random = Random.Default,
  ): LiveOpsOutcome {
    val liveOpsCatalog = catalog.albumLiveOps
    if (state.liveOps.decreeBonusClaimed) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "bonus_chest_already_claimed")
    }
    val allIds = liveOpsCatalog.dailyDecrees.map { it.id }.toSet()
    if (!state.liveOps.claimedDecreeIds.containsAll(allIds)) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "not_all_decrees_claimed")
    }

    var next = state.copy(
      liveOps = state.liveOps.copy(decreeBonusClaimed = true),
      economy = state.economy.copy(
        gems = state.economy.gems + liveOpsCatalog.dailyDecreeBonusChestGems,
      ),
    )
    next = EconomyEngine.grantEnergy(next, liveOpsCatalog.dailyDecreeBonusChestEnergy, catalog, allowOverflow = true)
    next = openCardPack(next, liveOpsCatalog.dailyDecreeBonusChestCardStars, catalog, random).state
    next = addRoyalPassSeals(next, liveOpsCatalog.dailyDecreeBonusChestPassSeals, catalog)
    return LiveOpsOutcome(state = next, succeeded = true)
  }

  fun banquetCoinMultiplier(tier: Int): Double = when {
    tier <= 0 -> 1.0
    tier <= 2 -> 1.10
    tier <= 4 -> 1.20
    else -> 1.30
  }

  fun advanceBanquetStreak(
    state: ManorGameState,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ManorGameState {
    if (state.currentDay < 2) return state
    val windowMs = catalog.albumLiveOps.banquetStreakWindowSec * 1_000L
    val currentTier = if (state.liveOps.banquetStreakExpiresElapsedMs > 0L && nowElapsedMs > state.liveOps.banquetStreakExpiresElapsedMs) {
      (state.liveOps.banquetStreakTier - 1).coerceAtLeast(0)
    } else {
      state.liveOps.banquetStreakTier
    }
    val nextTier = (currentTier + 1).coerceAtMost(5)
    return state.copy(
      liveOps = state.liveOps.copy(
        banquetStreakTier = nextTier,
        banquetStreakExpiresElapsedMs = nowElapsedMs + windowMs,
        banquetStreakRemainingMs = windowMs,
      ),
    )
  }

  fun tickBanquetStreak(
    state: ManorGameState,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
  ): ManorGameState {
    val tier = state.liveOps.banquetStreakTier
    val expires = state.liveOps.banquetStreakExpiresElapsedMs
    if (tier <= 0 || expires <= 0L) return state
    val windowMs = catalog.albumLiveOps.banquetStreakWindowSec * 1_000L
    if (nowElapsedMs < expires) {
      val rem = expires - nowElapsedMs
      return if (rem != state.liveOps.banquetStreakRemainingMs) {
        state.copy(liveOps = state.liveOps.copy(banquetStreakRemainingMs = rem))
      } else {
        state
      }
    }
    // Expired
    val overdue = nowElapsedMs - expires
    return if (state.liveOps.graceShieldAvailable && overdue <= windowMs) {
      state.copy(
        liveOps = state.liveOps.copy(
          graceShieldAvailable = false,
          banquetStreakExpiresElapsedMs = nowElapsedMs + windowMs,
          banquetStreakRemainingMs = windowMs,
        ),
      )
    } else {
      val decayedTier = (tier - 1).coerceAtLeast(0)
      state.copy(
        liveOps = state.liveOps.copy(
          banquetStreakTier = decayedTier,
          banquetStreakExpiresElapsedMs = if (decayedTier > 0) nowElapsedMs + windowMs else 0L,
          banquetStreakRemainingMs = if (decayedTier > 0) windowMs else 0L,
        ),
      )
    }
  }

  /**
   * Weekend Silk Road Festival awards 1 Caravan Token per 10 Energy spent on the main board.
   */
  fun recordEnergySpentForFestival(state: ManorGameState, energySpent: Int): ManorGameState {
    if (energySpent <= 0) return state
    val award = when {
      energySpent >= 10 -> energySpent / 10
      energySpent == 1 && (state.economy.energy % 10 == 0) -> 1
      else -> 0
    }
    if (award <= 0) return state
    return state.copy(
      liveOps = state.liveOps.copy(festivalTokens = state.liveOps.festivalTokens + award),
    )
  }

  fun grantFestivalTokens(state: ManorGameState, tokens: Int): ManorGameState {
    if (tokens <= 0) return state
    return state.copy(liveOps = state.liveOps.copy(festivalTokens = state.liveOps.festivalTokens + tokens))
  }

  fun claimFestivalTier(
    state: ManorGameState,
    tier: Int,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): LiveOpsOutcome {
    val tierDef = catalog.albumLiveOps.festivalTiers.firstOrNull { it.tier == tier }
      ?: return LiveOpsOutcome(state, succeeded = false, failureReason = "unknown_festival_tier")
    if (tier in state.liveOps.claimedFestivalTiers) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "festival_tier_already_claimed")
    }
    if (state.liveOps.festivalTokens < tierDef.tokensRequired) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "insufficient_festival_tokens")
    }

    var next = state.copy(
      liveOps = state.liveOps.copy(
        claimedFestivalTiers = state.liveOps.claimedFestivalTiers + tier,
      ),
    )
    next = applyLiveOpsReward(
      state = next,
      rewardType = tierDef.rewardType,
      rewardAmount = tierDef.rewardAmount,
      rewardItemId = tierDef.rewardItemId,
      catalog = catalog,
      nowElapsedMs = nowElapsedMs,
      random = random,
    )
    return LiveOpsOutcome(state = next, succeeded = true)
  }

  fun openCardPack(
    state: ManorGameState,
    packRarityStars: Int,
    catalog: CatalogBundle,
    random: Random = Random.Default,
    guaranteeNew: Boolean = false,
  ): LiveOpsOutcome {
    val allCards = catalog.albumLiveOps.albumSets.flatMap { it.cards }
    if (allCards.isEmpty()) return LiveOpsOutcome(state, succeeded = true)

    val cardCount = when {
      packRarityStars <= 1 -> 1
      packRarityStars == 2 -> 2
      packRarityStars in 3..4 -> 3
      else -> 5
    }

    val collected = state.liveOps.collectedCardIds.toMutableSet()
    val drawn = mutableListOf<String>()
    var dupStars = 0
    val dupValues = catalog.albumLiveOps.duplicateValuesByRarity

    for (i in 0 until cardCount) {
      val card: AlbumCardDef = if (i == 0 && (guaranteeNew || packRarityStars >= 5)) {
        val uncollectedHigh = allCards.filter { it.id !in collected && it.rarityStars >= packRarityStars.coerceAtMost(5) }
        val uncollectedAny = allCards.filter { it.id !in collected }
        (uncollectedHigh.ifEmpty { uncollectedAny }).let { pool ->
          if (pool.isNotEmpty()) pool[random.nextInt(pool.size)] else pickWeightedCard(allCards, packRarityStars, random)
        }
      } else {
        pickWeightedCard(allCards, packRarityStars, random)
      }
      drawn += card.id
      if (card.id in collected) {
        dupStars += dupValues[card.rarityStars] ?: card.rarityStars
      } else {
        collected += card.id
      }
    }

    val nextState = state.copy(
      liveOps = state.liveOps.copy(
        collectedCardIds = collected,
        albumDuplicateStars = state.liveOps.albumDuplicateStars + dupStars,
      ),
    )
    return LiveOpsOutcome(
      state = nextState,
      succeeded = true,
      drawnCardIds = drawn,
      duplicateStarsAdded = dupStars,
    )
  }

  private fun pickWeightedCard(
    allCards: List<AlbumCardDef>,
    packStars: Int,
    random: Random,
  ): AlbumCardDef {
    val preferred = allCards.filter { it.rarityStars <= (packStars + 1).coerceAtMost(5) }
    val pool = preferred.ifEmpty { allCards }
    return pool[random.nextInt(pool.size)]
  }

  fun claimAlbumSetReward(
    state: ManorGameState,
    setId: String,
    catalog: CatalogBundle,
  ): LiveOpsOutcome {
    val setDef = catalog.albumLiveOps.albumSets.firstOrNull { it.id == setId }
      ?: return LiveOpsOutcome(state, succeeded = false, failureReason = "unknown_album_set")
    if (setId in state.liveOps.claimedAlbumSetIds) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "album_set_already_claimed")
    }
    val requiredIds = setDef.cards.map { it.id }
    if (!state.liveOps.collectedCardIds.containsAll(requiredIds)) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "album_set_incomplete")
    }

    var next = state.copy(
      liveOps = state.liveOps.copy(
        claimedAlbumSetIds = state.liveOps.claimedAlbumSetIds + setId,
      ),
      economy = state.economy.copy(
        gems = state.economy.gems + setDef.rewardGems,
      ),
    )
    next = EconomyEngine.grantEnergy(next, setDef.rewardEnergy, catalog, allowOverflow = true)

    // Grand Album 81/81 Jackpot check
    val allCardIds = catalog.albumLiveOps.albumSets.flatMap { it.cards }.map { it.id }
    if ("__grand_album__" !in next.liveOps.claimedAlbumSetIds &&
      next.liveOps.collectedCardIds.containsAll(allCardIds)
    ) {
      next = next.copy(
        liveOps = next.liveOps.copy(
          claimedAlbumSetIds = next.liveOps.claimedAlbumSetIds + "__grand_album__",
        ),
        economy = next.economy.copy(
          gems = next.economy.gems + catalog.albumLiveOps.grandAlbumRewardGems,
        ),
      )
      next = EconomyEngine.grantEnergy(next, catalog.albumLiveOps.grandAlbumRewardEnergy, catalog, allowOverflow = true)
    }

    return LiveOpsOutcome(state = next, succeeded = true)
  }

  fun exchangeDuplicateStars(
    state: ManorGameState,
    vaultTierCost: Int,
    catalog: CatalogBundle,
    random: Random = Random.Default,
  ): LiveOpsOutcome {
    if (vaultTierCost !in catalog.albumLiveOps.duplicateVaultTiers) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "invalid_vault_tier")
    }
    if (state.liveOps.albumDuplicateStars < vaultTierCost) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "insufficient_duplicate_stars")
    }

    var next = state.copy(
      liveOps = state.liveOps.copy(
        albumDuplicateStars = state.liveOps.albumDuplicateStars - vaultTierCost,
      ),
    )
    val packResult = when (vaultTierCost) {
      150 -> {
        next = EconomyEngine.grantEnergy(next, 60, catalog, allowOverflow = true)
        openCardPack(next, 2, catalog, random)
      }
      350 -> {
        next = EconomyEngine.grantEnergy(next, 150, catalog, allowOverflow = true)
        openCardPack(next, 4, catalog, random)
      }
      else -> {
        next = EconomyEngine.grantEnergy(next, 300, catalog, allowOverflow = true)
        openCardPack(next, 5, catalog, random, guaranteeNew = true)
      }
    }
    return packResult
  }

  fun addRoyalPassSeals(
    state: ManorGameState,
    seals: Int,
    catalog: CatalogBundle,
  ): ManorGameState {
    if (seals <= 0) return state
    val newSeals = state.liveOps.royalPassSeals + seals
    val highestReached = catalog.albumLiveOps.royalPassTiers
      .filter { newSeals >= it.requiredSeals }
      .maxOfOrNull { it.tier } ?: 0
    val newTier = maxOf(state.liveOps.royalPassTier, highestReached)
    return state.copy(
      liveOps = state.liveOps.copy(
        royalPassSeals = newSeals,
        royalPassTier = newTier,
      ),
    )
  }

  fun activateRoyalPassPremium(
    state: ManorGameState,
    catalog: CatalogBundle,
    jumpTiers: Int = 0,
  ): ManorGameState {
    val targetTier = (state.liveOps.royalPassTier + jumpTiers).coerceAtMost(30)
    val requiredSealsForTarget = catalog.albumLiveOps.royalPassTiers
      .firstOrNull { it.tier == targetTier }
      ?.requiredSeals ?: state.liveOps.royalPassSeals
    return state.copy(
      liveOps = state.liveOps.copy(
        royalPassPremium = true,
        royalPassTier = targetTier,
        royalPassSeals = maxOf(state.liveOps.royalPassSeals, requiredSealsForTarget),
      ),
      pantry = state.pantry.copy(temporarySeasonalSlots = 2),
    )
  }

  fun claimPassReward(
    state: ManorGameState,
    tier: Int,
    isPremium: Boolean,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
  ): LiveOpsOutcome {
    val tierDef = catalog.albumLiveOps.royalPassTiers.firstOrNull { it.tier == tier }
      ?: return LiveOpsOutcome(state, succeeded = false, failureReason = "unknown_pass_tier")
    if (state.liveOps.royalPassTier < tier && state.liveOps.royalPassSeals < tierDef.requiredSeals) {
      return LiveOpsOutcome(state, succeeded = false, failureReason = "pass_tier_locked")
    }
    if (isPremium) {
      if (!state.liveOps.royalPassPremium) {
        return LiveOpsOutcome(state, succeeded = false, failureReason = "premium_pass_required")
      }
      if (tier in state.liveOps.claimedPremiumPassTiers) {
        return LiveOpsOutcome(state, succeeded = false, failureReason = "premium_tier_already_claimed")
      }
      var next = state.copy(
        liveOps = state.liveOps.copy(claimedPremiumPassTiers = state.liveOps.claimedPremiumPassTiers + tier),
      )
      next = applyLiveOpsReward(
        state = next,
        rewardType = tierDef.premiumRewardType,
        rewardAmount = tierDef.premiumRewardAmount,
        rewardItemId = tierDef.premiumRewardItemId,
        catalog = catalog,
        nowElapsedMs = nowElapsedMs,
        random = random,
      )
      return LiveOpsOutcome(state = next, succeeded = true)
    } else {
      if (tier in state.liveOps.claimedFreePassTiers) {
        return LiveOpsOutcome(state, succeeded = false, failureReason = "free_tier_already_claimed")
      }
      var next = state.copy(
        liveOps = state.liveOps.copy(claimedFreePassTiers = state.liveOps.claimedFreePassTiers + tier),
      )
      next = applyLiveOpsReward(
        state = next,
        rewardType = tierDef.freeRewardType,
        rewardAmount = tierDef.freeRewardAmount,
        rewardItemId = tierDef.freeRewardItemId,
        catalog = catalog,
        nowElapsedMs = nowElapsedMs,
        random = random,
      )
      return LiveOpsOutcome(state = next, succeeded = true)
    }
  }

  private fun applyLiveOpsReward(
    state: ManorGameState,
    rewardType: String,
    rewardAmount: Int,
    rewardItemId: String?,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random,
  ): ManorGameState {
    return when (rewardType) {
      "ENERGY" -> EconomyEngine.grantEnergy(state, rewardAmount, catalog, allowOverflow = true)
      "COINS" -> state.copy(economy = state.economy.copy(coins = state.economy.coins + rewardAmount))
      "GEMS" -> state.copy(economy = state.economy.copy(gems = state.economy.gems + rewardAmount))
      "CARD_PACK" -> openCardPack(state, rewardAmount, catalog, random).state
      "WILD_CARD_5" -> openCardPack(state, 5, catalog, random, guaranteeNew = true).state
      "CHEST", "GENERATOR_PART" -> {
        val itemId = rewardItemId ?: return state
        EconomyEngine.placeRewardItemOnBoardOrGrace(state, itemId, catalog, nowElapsedMs)
      }
      else -> state
    }
  }
}
