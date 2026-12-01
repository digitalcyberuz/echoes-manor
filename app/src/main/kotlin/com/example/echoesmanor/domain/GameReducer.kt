package com.example.echoesmanor.domain

import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.CatalogBundle
import kotlin.random.Random

enum class DomainSfx {
  MERGE_POP,
  MERGE_HIGH,
  CRATE_CRACK,
  SPAWN_TAP,
  COOK_START,
  COOK_READY,
  ORDER_SERVE,
  STAR_CHIME,
  CLUE_PIN,
  BUTTON_TAP,
  LEVEL_UP,
  COBWEB_CLEAR,
  UI_DENIED,
}

enum class DomainHaptic {
  TICK,
  SNAP,
  MERGE,
  CRATE_CRACK,
  ORDER_SERVE,
  CELEBRATE,
  DENIED,
}

sealed interface ManorEffect {
  data class PlaySfx(val sfx: DomainSfx, val pitchLevel: Int = 1) : ManorEffect
  data class TriggerHaptic(val haptic: DomainHaptic, val level: Int = 1) : ManorEffect
  data class ShowBanner(val event: BannerEvent) : ManorEffect
  data class ShowLevelUp(
    val newLevel: Int,
    val newMaxEnergy: Int,
    val rewardGems: Int,
    val rewardItemIds: List<String>,
  ) : ManorEffect
  data class ShowWingReveal(val wingIndex: Int) : ManorEffect
  data class ShowClueDiscovered(val clueId: String) : ManorEffect
  data class ShowToast(val messageKey: String) : ManorEffect
}

sealed interface ManorIntent {
  // Board
  data class MoveOrMergeTile(val fromIndex: Int, val toIndex: Int) : ManorIntent
  data class UnlockBubble(val tileIndex: Int) : ManorIntent
  data class PopBubble(val tileIndex: Int) : ManorIntent
  data class SellTile(val tileIndex: Int) : ManorIntent
  data class RescueBoardToGraceBuffer(val preferredTileIndex: Int? = null) : ManorIntent
  data object FlushGraceBuffer : ManorIntent

  // Producers & Workshop Drawer
  data class TapGenerator(val tileIndex: Int) : ManorIntent
  data class SkipGeneratorCooldown(val tileIndex: Int) : ManorIntent
  data class CollectPassiveSpawnerDrop(val tileIndex: Int) : ManorIntent
  data class StashPartInWorkshopDrawer(val tileIndex: Int) : ManorIntent
  data class RetrievePartFromWorkshopDrawer(val drawerIndex: Int, val targetTileIndex: Int? = null) : ManorIntent
  data class MergeWorkshopParts(val indexA: Int, val indexB: Int) : ManorIntent
  data class MergeWorkshopPartsByItemId(val itemId: String) : ManorIntent

  // Royal Kitchen Appliances
  data class InsertIngredient(val sourceTileIndex: Int, val applianceTileIndex: Int) : ManorIntent
  data class EjectIngredient(val applianceTileIndex: Int, val slotIndex: Int) : ManorIntent
  data class FinishApplianceWithGems(val applianceTileIndex: Int) : ManorIntent
  data class FinishPantryApplianceWithGems(val pantrySlotIndex: Int) : ManorIntent
  data class CollectApplianceDish(val applianceTileIndex: Int) : ManorIntent
  data class StashApplianceInPantry(val applianceTileIndex: Int) : ManorIntent
  data class RetrieveApplianceFromPantry(val pantrySlotIndex: Int, val targetTileIndex: Int? = null) : ManorIntent

  // Orders
  data class DeliverOrder(val orderId: String) : ManorIntent
  data class RerollOrder(val orderId: String) : ManorIntent

  // Economy & Pantry
  data class ClaimRewardTile(val tileIndex: Int) : ManorIntent
  data object BuyEnergyWithCoins : ManorIntent
  data object BuyEnergyWithGems : ManorIntent
  data object ExpandPantrySlot : ManorIntent
  data class StashItemInPantry(val tileIndex: Int) : ManorIntent
  data class RetrieveItemFromPantry(val pantrySlotIndex: Int, val targetTileIndex: Int? = null) : ManorIntent
  data object ClaimDailyRvEnergy : ManorIntent
  data object ClaimDailyRvShopFreebie : ManorIntent
  data class ClaimDailyRvBubble(val tileIndex: Int) : ManorIntent
  data class ClaimDailyRvGeneratorSkip(val tileIndex: Int) : ManorIntent
  data class ClaimDailyRvApplianceSkip(val tileIndex: Int) : ManorIntent
  data class ClaimDailyRvOrderReroll(val orderId: String) : ManorIntent

  // Story, Decor, Dialogue & Clues
  data class CompleteTask(val taskId: String) : ManorIntent
  data class SelectDecorStyle(val wingIndex: Int, val styleIndex: Int) : ManorIntent
  data class ChooseDialogueOption(val taskId: String, val beatIndex: Int, val choiceIndex: Int) : ManorIntent
  data class PinClue(val clueId: String) : ManorIntent
  data class ClaimClueDeduction(val clueId: String) : ManorIntent

  // LiveOps & Album & Royal Pass
  data class ClaimDailyDecree(val decreeId: String) : ManorIntent
  data object ClaimDailyDecreeBonusChest : ManorIntent
  data class ClaimAlbumSetReward(val setId: String) : ManorIntent
  data class ExchangeAlbumDuplicates(val vaultTierCost: Int) : ManorIntent
  data class ClaimRoyalPassTier(val tier: Int, val isPremium: Boolean) : ManorIntent
  data class ActivateRoyalPassPremium(val jumpTiers: Int = 0) : ManorIntent
  data class ClaimFestivalTier(val tier: Int) : ManorIntent

  // Tick & Settings
  data object Tick : ManorIntent
  data class SetLanguage(val language: AppLanguage) : ManorIntent
  data class SetSoundEnabled(val enabled: Boolean) : ManorIntent
  data class SetHapticsEnabled(val enabled: Boolean) : ManorIntent
  data class SetSfxVolume(val volume: Float) : ManorIntent
  data class SetBgmVolume(val volume: Float) : ManorIntent
  data class SetConfirmHighGemSpend(val confirm: Boolean) : ManorIntent
}

data class ReduceResult(
  val state: ManorGameState,
  val effects: List<ManorEffect> = emptyList(),
  val success: Boolean = true,
  val failureReason: String? = null,
)

/**
 * Pure top-level state reducer coordinating all 8 domain engines and emitting
 * side-effect descriptors (`ManorEffect`) without touching Android APIs.
 */
object GameReducer {

  fun tick(
    state: ManorGameState,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
    currentEpochDay: Long = state.economy.dailyDayAnchorEpochDay,
  ): ReduceResult {
    val prevReadyApps = countReadyAppliances(state)
    var next = EconomyEngine.ensureDailyReset(state, currentEpochDay)
    next = EconomyEngine.tickEnergy(next, catalog, nowElapsedMs)
    next = BoardEngine.tickBubbles(next, nowElapsedMs)
    next = ProducerEngine.tickProducers(next, catalog, nowElapsedMs, random)
    next = ApplianceEngine.tickAppliances(next, nowElapsedMs)
    next = OrderEngine.tickOrders(next, nowElapsedMs)
    next = OrderEngine.ensureEvidenceOrderIfStarLocked(next, catalog, nowElapsedMs, random)
    next = LiveOpsEngine.tickBanquetStreak(next, catalog, nowElapsedMs)
    next = AntiDeadlockGuard.flushGraceBufferToBoard(next, catalog, nowElapsedMs)

    val newReadyApps = countReadyAppliances(next)
    val effects = if (newReadyApps > prevReadyApps) {
      listOf(
        ManorEffect.PlaySfx(DomainSfx.COOK_READY),
        ManorEffect.TriggerHaptic(DomainHaptic.SNAP),
      )
    } else {
      emptyList()
    }
    return ReduceResult(state = next, effects = effects, success = true)
  }

  fun reduce(
    state: ManorGameState,
    intent: ManorIntent,
    catalog: CatalogBundle,
    nowElapsedMs: Long,
    random: Random = Random.Default,
    currentEpochDay: Long = state.economy.dailyDayAnchorEpochDay,
  ): ReduceResult {
    // Advance monotonic timers & daily resets before processing any action
    val ticked = tick(state, catalog, nowElapsedMs, random, currentEpochDay)
    val base = ticked.state
    val baseEffects = ticked.effects
    val prevLevel = base.economy.playerLevel

    val rawResult = when (intent) {
      is ManorIntent.Tick -> return ticked

      is ManorIntent.MoveOrMergeTile -> {
        val out = BoardEngine.moveOrMerge(base, intent.fromIndex, intent.toIndex, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(base, out.failureReason)
        else {
          val effects = mutableListOf<ManorEffect>()
          if (out.mergedResultItemId != null) {
            val lvl = catalog.findItem(out.mergedResultItemId)?.level ?: 1
            val sfx = if (lvl >= 5) DomainSfx.MERGE_HIGH else DomainSfx.MERGE_POP
            effects += ManorEffect.PlaySfx(sfx, pitchLevel = lvl)
            effects += ManorEffect.TriggerHaptic(DomainHaptic.MERGE, level = lvl)
            if (out.wasCobwebCleared) effects += ManorEffect.PlaySfx(DomainSfx.COBWEB_CLEAR)
            if (out.cratesCrackedCount > 0) {
              effects += ManorEffect.PlaySfx(DomainSfx.CRATE_CRACK)
              effects += ManorEffect.TriggerHaptic(DomainHaptic.CRATE_CRACK)
            }
          } else {
            effects += ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP)
            effects += ManorEffect.TriggerHaptic(DomainHaptic.SNAP)
          }
          out.bannerEvents.forEach { effects += ManorEffect.ShowBanner(it) }
          ReduceResult(out.state, effects, success = true)
        }
      }

      is ManorIntent.UnlockBubble -> {
        val out = BoardEngine.unlockBubbleWithGems(base, intent.tileIndex, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.PopBubble -> {
        val out = BoardEngine.popBubbleToCoin(base, intent.tileIndex)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.MERGE_POP), ManorEffect.TriggerHaptic(DomainHaptic.TICK)))
      }

      is ManorIntent.SellTile -> {
        val out = BoardEngine.sellItem(base, intent.tileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.TICK)))
      }

      is ManorIntent.RescueBoardToGraceBuffer -> {
        val out = AntiDeadlockGuard.rescueBoardToGraceBuffer(base, catalog, intent.preferredTileIndex)
        if (!out.triggeredRescue) denied(base, "grace_rescue_unavailable")
        else {
          val effects = buildList {
            add(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP))
            out.bannerEvent?.let { add(ManorEffect.ShowBanner(it)) }
          }
          ReduceResult(out.state, effects)
        }
      }

      is ManorIntent.FlushGraceBuffer -> {
        val next = AntiDeadlockGuard.flushGraceBufferToBoard(base, catalog, nowElapsedMs)
        ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP)))
      }

      is ManorIntent.TapGenerator -> {
        val out = ProducerEngine.tapGenerator(base, intent.tileIndex, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.SPAWN_TAP), ManorEffect.TriggerHaptic(DomainHaptic.TICK)))
      }

      is ManorIntent.SkipGeneratorCooldown -> {
        val out = ProducerEngine.skipGeneratorCooldownWithGems(base, intent.tileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.CollectPassiveSpawnerDrop -> {
        val out = ProducerEngine.collectPassiveSpawnerDrop(base, intent.tileIndex, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.SPAWN_TAP), ManorEffect.TriggerHaptic(DomainHaptic.TICK)))
      }

      is ManorIntent.StashPartInWorkshopDrawer -> {
        val out = ProducerEngine.stashPartInDrawer(base, intent.tileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.RetrievePartFromWorkshopDrawer -> {
        val out = ProducerEngine.retrievePartFromDrawer(base, intent.drawerIndex, intent.targetTileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.MergeWorkshopParts -> {
        val out = ProducerEngine.mergePartsInDrawer(base, intent.indexA, intent.indexB, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.MERGE_HIGH), ManorEffect.TriggerHaptic(DomainHaptic.MERGE)))
      }

      is ManorIntent.MergeWorkshopPartsByItemId -> {
        val out = ProducerEngine.mergeMatchingPartsInDrawer(base, intent.itemId, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.MERGE_HIGH), ManorEffect.TriggerHaptic(DomainHaptic.MERGE)))
      }

      is ManorIntent.InsertIngredient -> {
        val out = ApplianceEngine.insertIngredient(base, intent.sourceTileIndex, intent.applianceTileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else {
          val sfx = if (out.startedCooking) DomainSfx.COOK_START else DomainSfx.BUTTON_TAP
          ReduceResult(out.state, listOf(ManorEffect.PlaySfx(sfx), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
        }
      }

      is ManorIntent.EjectIngredient -> {
        val out = ApplianceEngine.ejectIngredient(base, intent.applianceTileIndex, intent.slotIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.TICK)))
      }

      is ManorIntent.FinishApplianceWithGems -> {
        val out = ApplianceEngine.finishNowWithGems(base, intent.applianceTileIndex, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.COOK_READY), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.FinishPantryApplianceWithGems -> {
        val out = ApplianceEngine.finishPantryApplianceWithGems(base, intent.pantrySlotIndex, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.COOK_READY), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.CollectApplianceDish -> {
        val out = ApplianceEngine.collectFinishedDish(base, intent.applianceTileIndex, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else {
          val effects = buildList {
            add(ManorEffect.PlaySfx(DomainSfx.COOK_READY))
            add(ManorEffect.TriggerHaptic(DomainHaptic.SNAP))
            out.bannerEvents.forEach { add(ManorEffect.ShowBanner(it)) }
          }
          ReduceResult(out.state, effects)
        }
      }

      is ManorIntent.StashApplianceInPantry -> {
        val out = ApplianceEngine.stashApplianceInPantry(base, intent.applianceTileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.RetrieveApplianceFromPantry -> {
        val out = ApplianceEngine.retrieveApplianceFromPantry(base, intent.pantrySlotIndex, intent.targetTileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.DeliverOrder -> {
        val out = OrderEngine.deliverOrder(base, intent.orderId, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else {
          val effects = mutableListOf<ManorEffect>(
            ManorEffect.PlaySfx(DomainSfx.ORDER_SERVE),
            ManorEffect.TriggerHaptic(DomainHaptic.ORDER_SERVE),
          )
          if (out.rewardStarsGranted > 0) effects += ManorEffect.PlaySfx(DomainSfx.STAR_CHIME)
          if (out.discoveredClueId != null) {
            effects += ManorEffect.PlaySfx(DomainSfx.CLUE_PIN)
            effects += ManorEffect.ShowClueDiscovered(out.discoveredClueId)
          }
          out.bannerEvents.forEach { effects += ManorEffect.ShowBanner(it) }
          ReduceResult(out.state, effects)
        }
      }

      is ManorIntent.RerollOrder -> {
        val out = OrderEngine.rerollOrder(base, intent.orderId, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.ClaimRewardTile -> {
        val out = EconomyEngine.claimRewardTile(base, intent.tileIndex, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.BuyEnergyWithCoins -> {
        val out = EconomyEngine.buyEnergyWithCoins(base, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.BuyEnergyWithGems -> {
        val out = EconomyEngine.buyEnergyWithGems(base, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.ExpandPantrySlot -> {
        val out = EconomyEngine.expandPantrySlot(base, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.StashItemInPantry -> {
        val out = EconomyEngine.stashTileInPantry(base, intent.tileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.RetrieveItemFromPantry -> {
        val out = EconomyEngine.retrievePantryEntry(base, intent.pantrySlotIndex, intent.targetTileIndex, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.ClaimDailyRvEnergy -> {
        if (base.economy.dailyRvEnergyCount >= 2 ||
          base.economy.totalDailyRvUsed >= catalog.economyConfig.dailyRvCap ||
          base.economy.energy >= base.economy.maxEnergy
        ) {
          denied(base, "rv_energy_unavailable")
        } else {
          val granted = EconomyEngine.grantEnergy(base, 25, catalog, allowOverflow = true)
          val next = granted.copy(
            economy = granted.economy.copy(dailyRvEnergyCount = granted.economy.dailyRvEnergyCount + 1),
          )
          ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
        }
      }

      is ManorIntent.ClaimDailyRvShopFreebie -> {
        if (base.economy.dailyRvShopCount >= 2 || base.economy.totalDailyRvUsed >= catalog.economyConfig.dailyRvCap) {
          denied(base, "rv_shop_unavailable")
        } else {
          val next = EconomyEngine.placeRewardItemOnBoardOrGrace(base, "energy_2", catalog, nowElapsedMs)
            .let { it.copy(economy = it.economy.copy(dailyRvShopCount = it.economy.dailyRvShopCount + 1)) }
          ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
        }
      }

      is ManorIntent.ClaimDailyRvBubble -> {
        val tile = base.board.getOrNull(intent.tileIndex)
        if (tile == null || !tile.isBubble || tile.itemId == null || tile.bubbleGemCost > 25 ||
          base.economy.dailyRvSkipCount >= 2 || base.economy.totalDailyRvUsed >= catalog.economyConfig.dailyRvCap
        ) {
          denied(base, "rv_bubble_unavailable")
        } else {
          val updatedBoard = base.board.toMutableList()
          updatedBoard[intent.tileIndex] = tile.copy(bubbleGemCost = 0, bubbleExpiresElapsedMs = 0L, bubbleRemainingMs = 0L)
          val next = base.copy(
            board = updatedBoard,
            discoveredItemIds = base.discoveredItemIds + tile.itemId,
            economy = base.economy.copy(dailyRvSkipCount = base.economy.dailyRvSkipCount + 1),
          )
          ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
        }
      }

      is ManorIntent.ClaimDailyRvGeneratorSkip -> {
        val tile = base.board.getOrNull(intent.tileIndex)
        val genDef = tile?.itemId?.let { catalog.findGenerator(it) }
        if (tile == null || genDef == null || genDef.isPassiveSpawner || tile.genCharges > 0 ||
          tile.genCooldownRemainingMs > 1_200_000L ||
          base.economy.dailyRvSkipCount >= 2 || base.economy.totalDailyRvUsed >= catalog.economyConfig.dailyRvCap
        ) {
          denied(base, "rv_generator_skip_unavailable")
        } else {
          val updatedBoard = base.board.toMutableList()
          updatedBoard[intent.tileIndex] = tile.copy(genCharges = genDef.maxCharges, genCooldownEndsElapsedMs = 0L, genCooldownRemainingMs = 0L)
          val next = base.copy(
            board = updatedBoard,
            economy = base.economy.copy(dailyRvSkipCount = base.economy.dailyRvSkipCount + 1),
          )
          ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
        }
      }

      is ManorIntent.ClaimDailyRvApplianceSkip -> {
        val tile = base.board.getOrNull(intent.tileIndex)
        val app = tile?.appliance
        if (tile == null || app == null || app.status != com.example.echoesmanor.core.model.ApplianceState.COOKING ||
          app.cookRemainingMs > 1_200_000L ||
          base.economy.dailyRvSkipCount >= 2 || base.economy.totalDailyRvUsed >= catalog.economyConfig.dailyRvCap
        ) {
          denied(base, "rv_appliance_skip_unavailable")
        } else {
          val updatedBoard = base.board.toMutableList()
          updatedBoard[intent.tileIndex] = tile.copy(
            appliance = app.copy(status = com.example.echoesmanor.core.model.ApplianceState.READY, cookRemainingMs = 0L, cookEndsElapsedMs = 0L),
          )
          val next = base.copy(
            board = updatedBoard,
            economy = base.economy.copy(dailyRvSkipCount = base.economy.dailyRvSkipCount + 1),
          )
          ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.COOK_READY), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
        }
      }

      is ManorIntent.ClaimDailyRvOrderReroll -> {
        val order = base.activeOrders.firstOrNull { it.id == intent.orderId }
        if (order == null || order.orderType == com.example.echoesmanor.core.model.OrderType.EVIDENCE ||
          base.economy.dailyRvOrderCount >= 2 || base.economy.totalDailyRvUsed >= catalog.economyConfig.dailyRvCap
        ) {
          denied(base, "rv_order_reroll_unavailable")
        } else {
          val exclude = (base.activeOrders.flatMap { it.requiredItemIds } + order.requiredItemIds).toSet()
          val replacement = OrderEngine.generateOrder(base, order.slotIndex, com.example.echoesmanor.core.model.OrderType.NORMAL, catalog, nowElapsedMs, random, exclude)
          val next = base.copy(
            activeOrders = base.activeOrders.map { if (it.id == intent.orderId) replacement else it },
            economy = base.economy.copy(dailyRvOrderCount = base.economy.dailyRvOrderCount + 1),
          )
          ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
        }
      }

      is ManorIntent.CompleteTask -> {
        val out = StoryEngine.completeTask(base, intent.taskId, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason, out.bannerEvents)
        else {
          val effects = mutableListOf<ManorEffect>(
            ManorEffect.PlaySfx(DomainSfx.STAR_CHIME),
            ManorEffect.TriggerHaptic(DomainHaptic.CELEBRATE),
          )
          if (out.unlockedClueId != null) {
            effects += ManorEffect.PlaySfx(DomainSfx.CLUE_PIN)
            effects += ManorEffect.ShowClueDiscovered(out.unlockedClueId)
          }
          if (out.revealedWingIndex != null) {
            effects += ManorEffect.ShowWingReveal(out.revealedWingIndex)
          }
          out.bannerEvents.forEach { effects += ManorEffect.ShowBanner(it) }
          ReduceResult(out.state, effects)
        }
      }

      is ManorIntent.SelectDecorStyle -> {
        val out = StoryEngine.selectDecorStyle(base, intent.wingIndex, intent.styleIndex, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.ChooseDialogueOption -> {
        val out = StoryEngine.chooseDialogueOption(base, intent.taskId, intent.beatIndex, intent.choiceIndex, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP), ManorEffect.TriggerHaptic(DomainHaptic.TICK)))
      }

      is ManorIntent.PinClue -> {
        val out = StoryEngine.pinClue(base, intent.clueId, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else {
          val effects = buildList {
            add(ManorEffect.PlaySfx(DomainSfx.CLUE_PIN))
            add(ManorEffect.TriggerHaptic(DomainHaptic.SNAP))
            out.bannerEvents.forEach { add(ManorEffect.ShowBanner(it)) }
          }
          ReduceResult(out.state, effects)
        }
      }

      is ManorIntent.ClaimClueDeduction -> {
        val out = StoryEngine.claimClueDeduction(base, intent.clueId, catalog, nowElapsedMs)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.CELEBRATE)))
      }

      is ManorIntent.ClaimDailyDecree -> {
        val out = LiveOpsEngine.claimDailyDecree(base, intent.decreeId, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.ClaimDailyDecreeBonusChest -> {
        val out = LiveOpsEngine.claimDailyDecreeBonusChest(base, catalog, random)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.LEVEL_UP), ManorEffect.TriggerHaptic(DomainHaptic.CELEBRATE)))
      }

      is ManorIntent.ClaimAlbumSetReward -> {
        val out = LiveOpsEngine.claimAlbumSetReward(base, intent.setId, catalog)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.CELEBRATE)))
      }

      is ManorIntent.ExchangeAlbumDuplicates -> {
        val out = LiveOpsEngine.exchangeDuplicateStars(base, intent.vaultTierCost, catalog, random)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.ClaimRoyalPassTier -> {
        val out = LiveOpsEngine.claimPassReward(base, intent.tier, intent.isPremium, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.ActivateRoyalPassPremium -> {
        val next = LiveOpsEngine.activateRoyalPassPremium(base, catalog, intent.jumpTiers)
        ReduceResult(next, listOf(ManorEffect.PlaySfx(DomainSfx.LEVEL_UP), ManorEffect.TriggerHaptic(DomainHaptic.CELEBRATE)))
      }

      is ManorIntent.ClaimFestivalTier -> {
        val out = LiveOpsEngine.claimFestivalTier(base, intent.tier, catalog, nowElapsedMs, random)
        if (!out.succeeded) denied(out.state, out.failureReason)
        else ReduceResult(out.state, listOf(ManorEffect.PlaySfx(DomainSfx.STAR_CHIME), ManorEffect.TriggerHaptic(DomainHaptic.SNAP)))
      }

      is ManorIntent.SetLanguage -> ReduceResult(base.copy(language = intent.language), listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP)))
      is ManorIntent.SetSoundEnabled -> ReduceResult(base.copy(soundEnabled = intent.enabled))
      is ManorIntent.SetHapticsEnabled -> ReduceResult(base.copy(hapticsEnabled = intent.enabled))
      is ManorIntent.SetSfxVolume -> ReduceResult(base.copy(sfxVolume = intent.volume.coerceIn(0f, 1f)))
      is ManorIntent.SetBgmVolume -> ReduceResult(base.copy(bgmVolume = intent.volume.coerceIn(0f, 1f)))
      is ManorIntent.SetConfirmHighGemSpend -> ReduceResult(base.copy(confirmHighGemSpend = intent.confirm))
    }

    // Check if player leveled up during this action and emit ShowLevelUp effect
    val newLevel = rawResult.state.economy.playerLevel
    val levelEffects = if (newLevel > prevLevel) {
      val rewardDef = catalog.economyConfig.levelCurve.firstOrNull { it.level == newLevel }
      listOf(
        ManorEffect.PlaySfx(DomainSfx.LEVEL_UP),
        ManorEffect.TriggerHaptic(DomainHaptic.CELEBRATE),
        ManorEffect.ShowLevelUp(
          newLevel = newLevel,
          newMaxEnergy = rawResult.state.economy.maxEnergy,
          rewardGems = rewardDef?.rewardGems ?: 25,
          rewardItemIds = rewardDef?.rewardItemIds ?: listOf("chest_3"),
        ),
      )
    } else {
      emptyList()
    }

    // Check true deadlock after action and auto-open Emergency Grace Buffer if needed
    val finalResult = if (rawResult.success) {
      val rescue = AntiDeadlockGuard.ensureNoDeadlock(rawResult.state, catalog)
      if (rescue.triggeredRescue && rescue.bannerEvent != null) {
        rawResult.copy(
          state = rescue.state,
          effects = baseEffects + rawResult.effects + levelEffects + ManorEffect.ShowBanner(rescue.bannerEvent),
        )
      } else {
        rawResult.copy(effects = baseEffects + rawResult.effects + levelEffects)
      }
    } else {
      rawResult.copy(effects = baseEffects + rawResult.effects)
    }

    return finalResult
  }

  private fun denied(
    state: ManorGameState,
    reason: String?,
    banners: List<BannerEvent> = emptyList(),
  ): ReduceResult {
    val effects = buildList {
      add(ManorEffect.PlaySfx(DomainSfx.UI_DENIED))
      add(ManorEffect.TriggerHaptic(DomainHaptic.DENIED))
      banners.forEach { add(ManorEffect.ShowBanner(it)) }
    }
    return ReduceResult(
      state = state,
      effects = effects,
      success = false,
      failureReason = reason,
    )
  }

  private fun countReadyAppliances(state: ManorGameState): Int {
    val onBoard = state.board.count { it.appliance?.status == com.example.echoesmanor.core.model.ApplianceState.READY }
    val inPantry = state.pantry.entries.count { it.applianceState?.status == com.example.echoesmanor.core.model.ApplianceState.READY }
    return onBoard + inPantry
  }
}
