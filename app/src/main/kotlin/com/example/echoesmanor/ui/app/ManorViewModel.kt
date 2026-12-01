package com.example.echoesmanor.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.ClockAnchor
import com.example.echoesmanor.core.model.LocalizedText
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.CatalogRepository
import com.example.echoesmanor.data.LocalizationRepository
import com.example.echoesmanor.data.ManorPersistence
import com.example.echoesmanor.data.MonotonicTimeProvider
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.domain.BoardEngine
import com.example.echoesmanor.domain.DomainHaptic
import com.example.echoesmanor.domain.DomainSfx
import com.example.echoesmanor.domain.EconomyEngine
import com.example.echoesmanor.domain.GameReducer
import com.example.echoesmanor.domain.LiveOpsEngine
import com.example.echoesmanor.domain.ManorEffect
import com.example.echoesmanor.domain.ManorIntent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ManorTab {
  BOARD,
  CASTLE,
  RECIPES,
  CLUES,
  SHOP,
}

data class ManorUiState(
  val gameState: ManorGameState,
  val catalog: CatalogBundle,
  val selectedTileIndex: Int? = null,
  val lastMergeTileIndex: Int? = null,
  val mergeCounter: Int = 0,
  val bannerEvent: BannerEvent? = null,
  val activeCutsceneTaskId: String? = null,
  val levelUpEvent: ManorEffect.ShowLevelUp? = null,
  val wingRevealIndex: Int? = null,
  val showSettings: Boolean = false,
  val selectedTab: ManorTab = ManorTab.BOARD,
  val statusBannerText: LocalizedText? = null,
)

class ManorViewModel(
  catalogRepository: CatalogRepository,
  private val localizationRepository: LocalizationRepository,
  private val timeProvider: MonotonicTimeProvider,
  private val persistence: ManorPersistence,
  private val random: Random = Random.Default,
  private val enableTicker: Boolean = true,
  private val tickerDispatcher: CoroutineDispatcher? = null,
) : ViewModel() {

  private val catalog: CatalogBundle = catalogRepository.load()

  private var lastAnchor: ClockAnchor = timeProvider.createAnchor()

  private val _uiState: MutableStateFlow<ManorUiState>
  val uiState: StateFlow<ManorUiState>

  val strings: StateFlow<StringTable> = localizationRepository.currentStrings

  private val _effects = MutableSharedFlow<ManorEffect>(extraBufferCapacity = 64)
  val effects: SharedFlow<ManorEffect> = _effects.asSharedFlow()

  private var tickerJob: Job? = null

  init {
    val loadedState = persistence.loadOrInitialize(timeProvider)
    lastAnchor = persistence.loadAnchor() ?: timeProvider.createAnchor()
    localizationRepository.setLanguage(loadedState.language)

    val initialBanner = if (loadedState.migratedFromV2 && loadedState.v2BonusAwarded) {
      BannerEvent.V2Migrated
    } else {
      null
    }

    _uiState = MutableStateFlow(
      ManorUiState(
        gameState = loadedState,
        catalog = catalog,
        bannerEvent = initialBanner,
      ),
    )
    uiState = _uiState.asStateFlow()

    if (enableTicker) {
      startTicker()
    }
  }

  private fun startTicker() {
    if (tickerJob?.isActive == true) return
    val dispatcher = tickerDispatcher ?: Dispatchers.Main.immediate
    tickerJob = viewModelScope.launch(dispatcher) {
      while (isActive) {
        delay(TICK_INTERVAL_MS)
        onTick()
      }
    }
  }

  private fun currentEpochDay(): Long =
    (timeProvider.nowWallUtcMs() / MILLIS_PER_DAY).coerceAtLeast(1L)

  fun onTick() {
    val current = _uiState.value.gameState
    val nowElapsed = timeProvider.nowElapsedMs()
    val epochDay = currentEpochDay()
    val result = GameReducer.tick(
      state = current,
      catalog = catalog,
      nowElapsedMs = nowElapsed,
      random = random,
      currentEpochDay = epochDay,
    )
    val discreteChange =
      result.state.economy.energy != current.economy.energy ||
        result.state.economy.dailyDayAnchorEpochDay != current.economy.dailyDayAnchorEpochDay ||
        result.effects.isNotEmpty() ||
        hasReadyCountChanged(current, result.state)

    if (result.state != current) {
      _uiState.update { it.copy(gameState = result.state) }
      if (discreteChange) {
        persistState(result.state)
      }
    }
    emitEffects(result.effects)
  }

  fun onLifecycleStart() {
    val reconciliation = timeProvider.reconcile(lastAnchor)
    lastAnchor = reconciliation.updatedAnchor
    val current = _uiState.value.gameState
    val advanced = timeProvider.advanceStateTimers(current, reconciliation, catalog.economyConfig)
    val ticked = GameReducer.tick(
      state = advanced,
      catalog = catalog,
      nowElapsedMs = reconciliation.nowElapsedMs,
      random = random,
      currentEpochDay = currentEpochDay(),
    )
    _uiState.update { it.copy(gameState = ticked.state) }
    persistState(ticked.state, reconciliation.updatedAnchor)
    emitEffects(ticked.effects)
    if (enableTicker) {
      startTicker()
    }
  }

  fun onLifecycleStop() {
    tickerJob?.cancel()
    tickerJob = null
    val anchor = timeProvider.createAnchor()
    lastAnchor = anchor
    persistState(_uiState.value.gameState, anchor)
  }

  fun dispatch(intent: ManorIntent): Boolean {
    val prevUi = _uiState.value
    val prevState = prevUi.gameState
    val nowElapsed = timeProvider.nowElapsedMs()
    val epochDay = currentEpochDay()

    val result = GameReducer.reduce(
      state = prevState,
      intent = intent,
      catalog = catalog,
      nowElapsedMs = nowElapsed,
      random = random,
      currentEpochDay = epochDay,
    )

    if (intent is ManorIntent.SetLanguage) {
      localizationRepository.setLanguage(result.state.language)
    }

    var nextBanner = prevUi.bannerEvent
    var nextLevelUp = prevUi.levelUpEvent
    var nextWingReveal = prevUi.wingRevealIndex
    var nextCutsceneTaskId = prevUi.activeCutsceneTaskId
    var nextStatusBanner = prevUi.statusBannerText
    var nextLastMergeIdx = prevUi.lastMergeTileIndex
    var nextMergeCounter = prevUi.mergeCounter
    var nextSelectedIdx = prevUi.selectedTileIndex

    for (effect in result.effects) {
      when (effect) {
        is ManorEffect.ShowBanner -> nextBanner = effect.event
        is ManorEffect.ShowLevelUp -> nextLevelUp = effect
        is ManorEffect.ShowWingReveal -> nextWingReveal = effect.wingIndex
        is ManorEffect.ShowClueDiscovered -> {
          val clue = catalog.cluesById[effect.clueId]
          if (clue != null) {
            val clueName = localizationRepository.tableFor(result.state.language)[clue.titleKey]
            nextStatusBanner = LocalizedText(
              uz = "Yangi dalil topildi: $clueName",
              en = "Clue discovered: $clueName",
            )
          }
        }
        is ManorEffect.ShowToast -> {
          val msg = localizationRepository.tableFor(result.state.language)[effect.messageKey]
          nextStatusBanner = LocalizedText(uz = msg, en = msg)
        }
        is ManorEffect.PlaySfx, is ManorEffect.TriggerHaptic -> Unit
      }
    }

    if (result.success) {
      when (intent) {
        is ManorIntent.MoveOrMergeTile -> {
          val targetChangedToMerge = result.effects.any {
            it is ManorEffect.PlaySfx &&
              (it.sfx == DomainSfx.MERGE_POP || it.sfx == DomainSfx.MERGE_HIGH)
          }
          if (targetChangedToMerge) {
            nextLastMergeIdx = intent.toIndex
            nextMergeCounter = prevUi.mergeCounter + 1
          }
          nextSelectedIdx = intent.toIndex
        }
        is ManorIntent.SellTile -> {
          if (nextSelectedIdx == intent.tileIndex) nextSelectedIdx = null
        }
        is ManorIntent.StashItemInPantry,
        is ManorIntent.StashApplianceInPantry,
        is ManorIntent.StashPartInWorkshopDrawer,
        is ManorIntent.ClaimRewardTile,
        is ManorIntent.PopBubble -> {
          if (nextSelectedIdx == intent.extractTileIndex()) nextSelectedIdx = null
        }
        is ManorIntent.CompleteTask -> {
          val task = catalog.tasksById[intent.taskId]
          if (task != null && task.dialogueBeats.isNotEmpty()) {
            nextCutsceneTaskId = task.id
          }
        }
        else -> Unit
      }
    }

    _uiState.update {
      it.copy(
        gameState = result.state,
        selectedTileIndex = nextSelectedIdx,
        lastMergeTileIndex = nextLastMergeIdx,
        mergeCounter = nextMergeCounter,
        bannerEvent = nextBanner,
        activeCutsceneTaskId = nextCutsceneTaskId,
        levelUpEvent = nextLevelUp,
        wingRevealIndex = nextWingReveal,
        statusBannerText = nextStatusBanner,
      )
    }

    if (result.state != prevState) {
      persistState(result.state)
    }
    emitEffects(result.effects)
    return result.success
  }

  // ---- Navigation, Language, Settings & Dialog Controls ----

  fun selectTab(tab: ManorTab) {
    _uiState.update { it.copy(selectedTab = tab) }
    emitEffects(listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP)))
  }

  fun toggleLanguage() {
    val next = if (_uiState.value.gameState.language == AppLanguage.UZ) {
      AppLanguage.EN
    } else {
      AppLanguage.UZ
    }
    setLanguage(next)
  }

  fun setLanguage(language: AppLanguage) {
    dispatch(ManorIntent.SetLanguage(language))
  }

  fun openSettings() {
    _uiState.update { it.copy(showSettings = true) }
    emitEffects(listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP)))
  }

  fun dismissSettings() {
    _uiState.update { it.copy(showSettings = false) }
  }

  fun dismissBanner() {
    _uiState.update { it.copy(bannerEvent = null) }
  }

  fun dismissStatusBanner() {
    _uiState.update { it.copy(statusBannerText = null) }
  }

  fun dismissCutscene() {
    _uiState.update { it.copy(activeCutsceneTaskId = null) }
  }

  fun dismissLevelUp() {
    _uiState.update { it.copy(levelUpEvent = null) }
  }

  fun dismissWingReveal() {
    _uiState.update { it.copy(wingRevealIndex = null) }
  }

  fun resetProgress() {
    val nowElapsed = timeProvider.nowElapsedMs()
    val currentLanguage = _uiState.value.gameState.language
    val starter = persistence.createInitialDay1State().copy(
      language = currentLanguage,
      board = BoardEngine.createStarterBoard(catalog, nowElapsed),
    )
    val anchor = timeProvider.createAnchor()
    lastAnchor = anchor
    persistence.saveStateAtomic(starter, anchor)
    localizationRepository.setLanguage(currentLanguage)
    _uiState.value = ManorUiState(
      gameState = starter,
      catalog = catalog,
      selectedTab = ManorTab.BOARD,
      statusBannerText = LocalizedText(
        uz = "Oʻyin jarayoni boshlangʻich holatga qaytarildi.",
        en = "Game progress has been reset.",
      ),
    )
    emitEffects(listOf(ManorEffect.PlaySfx(DomainSfx.BUTTON_TAP)))
  }

  // ---- Board Screen Callbacks ----

  fun selectTile(index: Int?) {
    _uiState.update { it.copy(selectedTileIndex = index) }
  }

  fun onOpenChest(index: Int) {
    dispatch(ManorIntent.ClaimRewardTile(index))
  }

  fun onTileTap(index: Int) {
    val tile = _uiState.value.gameState.board.getOrNull(index)
    if (tile == null || tile.isEmpty || tile.isLocked || tile.isBubble) {
      selectTile(index)
      return
    }
    if (tile.appliance?.status == ApplianceState.READY) {
      dispatch(ManorIntent.CollectApplianceDish(index))
      return
    }
    val item = tile.itemId?.let { catalog.findItem(it) }
    when {
      item?.isGenerator == true -> dispatch(ManorIntent.TapGenerator(index))
      item?.isPassiveSpawner == true -> dispatch(ManorIntent.CollectPassiveSpawnerDrop(index))
      item?.isCollectibleReward == true -> dispatch(ManorIntent.ClaimRewardTile(index))
      else -> selectTile(index)
    }
  }

  fun onTileDragDrop(fromIndex: Int, toIndex: Int) {
    if (fromIndex == toIndex) return
    val state = _uiState.value.gameState
    val fromTile = state.board.getOrNull(fromIndex)
    val toTile = state.board.getOrNull(toIndex)
    val fromDef = fromTile?.itemId?.let { catalog.findItem(it) }
    val toIsAppliance = toTile != null &&
      !toTile.isLocked &&
      !toTile.isBubble &&
      toTile.appliance != null

    val shouldInsertIngredient = toIsAppliance &&
      fromTile != null &&
      fromDef != null &&
      fromTile.itemId != toTile.itemId &&
      !fromDef.isGenerator &&
      !fromDef.isPassiveSpawner &&
      !fromDef.isAppliance &&
      fromDef.rewardKind == null &&
      (toTile.appliance.status == ApplianceState.IDLE || toTile.appliance.status == ApplianceState.LOADING)

    if (shouldInsertIngredient) {
      dispatch(ManorIntent.InsertIngredient(sourceTileIndex = fromIndex, applianceTileIndex = toIndex))
    } else {
      dispatch(ManorIntent.MoveOrMergeTile(fromIndex = fromIndex, toIndex = toIndex))
    }
  }

  fun onStartApplianceCook(tileIndex: Int) {
    val tile = _uiState.value.gameState.board.getOrNull(tileIndex)
    val app = tile?.appliance
    if (app != null && app.status == ApplianceState.READY) {
      dispatch(ManorIntent.CollectApplianceDish(tileIndex))
    } else {
      emitEffects(listOf(ManorEffect.PlaySfx(DomainSfx.COOK_START)))
    }
  }

  fun onStashToPantry(tileIndex: Int) {
    val tile = _uiState.value.gameState.board.getOrNull(tileIndex)
    if (tile?.appliance != null || tile?.itemId?.let { catalog.findApplianceTier(it) } != null) {
      dispatch(ManorIntent.StashApplianceInPantry(tileIndex))
    } else {
      dispatch(ManorIntent.StashItemInPantry(tileIndex))
    }
  }

  fun onRetrieveFromPantry(pantrySlotIndex: Int) {
    val entry = _uiState.value.gameState.pantry.entries.firstOrNull { it.slotIndex == pantrySlotIndex }
    if (entry?.applianceState != null || entry?.itemId?.let { catalog.findApplianceTier(it) } != null) {
      dispatch(ManorIntent.RetrieveApplianceFromPantry(pantrySlotIndex))
    } else {
      dispatch(ManorIntent.RetrieveItemFromPantry(pantrySlotIndex))
    }
  }

  fun onRetrieveGraceItem(@Suppress("UNUSED_PARAMETER") graceIndex: Int) {
    val beforeSize = _uiState.value.gameState.emergencyGraceBufferItemIds.size
    dispatch(ManorIntent.FlushGraceBuffer)
    val afterSize = _uiState.value.gameState.emergencyGraceBufferItemIds.size
    if (afterSize == beforeSize && afterSize > 0) {
      _uiState.update { it.copy(bannerEvent = BannerEvent.BoardFullRescue) }
      emitEffects(listOf(ManorEffect.PlaySfx(DomainSfx.UI_DENIED), ManorEffect.TriggerHaptic(DomainHaptic.DENIED)))
    }
  }

  // ---- Castle & Cutscene Callbacks ----

  fun onSelectDialogueChoice(taskId: String, choiceIndex: Int) {
    val state = _uiState.value.gameState
    val task = catalog.tasksById[taskId] ?: return
    val beatIdx = task.dialogueBeats.indices.firstOrNull { idx ->
      val key = "$taskId:$idx"
      key !in state.clueState.dialogueChoiceSelections &&
        task.dialogueBeats[idx].choices.any { it.index == choiceIndex }
    } ?: task.dialogueBeats.indexOfFirst { beat ->
      beat.choices.any { it.index == choiceIndex }
    }
    if (beatIdx >= 0) {
      dispatch(ManorIntent.ChooseDialogueOption(taskId = taskId, beatIndex = beatIdx, choiceIndex = choiceIndex))
    }
  }

  // ---- Shop & LiveOps Callbacks (with Offline/Sandbox Play Store Preview) ----

  fun onWatchRewardedAd(placement: String) {
    when (placement) {
      "ENERGY" -> dispatch(ManorIntent.ClaimDailyRvEnergy)
      "SHOP_GIFT" -> dispatch(ManorIntent.ClaimDailyRvShopFreebie)
      else -> dispatch(ManorIntent.ClaimDailyRvShopFreebie)
    }
  }

  fun onPurchaseSku(skuId: String) {
    val nowElapsed = timeProvider.nowElapsedMs()
    val current = _uiState.value.gameState
    var next = current
    val label: LocalizedText
    var isGemChestPurchase = false

    when (skuId) {
      "gem_chest_1", "gem_chest_2" -> {
        val (cost, chestId, chestLabel) = if (skuId == "gem_chest_1") {
          Triple(40, "chest_1", LocalizedText("Yogʻoch Taʼminot Sandigʻi doskaga qoʻshildi!", "Wooden Supply Chest delivered to board!"))
        } else {
          Triple(95, "chest_2", LocalizedText("Temir Qulf Sandigʻi doskaga qoʻshildi!", "Ironbound Supply Chest delivered to board!"))
        }
        if (current.economy.gems < cost) {
          _uiState.update {
            it.copy(
              statusBannerText = LocalizedText(
                uz = "Olmos yetarli emas ($cost 💎 kerak)",
                en = "Not enough gems ($cost 💎 required)",
              ),
            )
          }
          emitEffects(listOf(ManorEffect.PlaySfx(DomainSfx.UI_DENIED), ManorEffect.TriggerHaptic(DomainHaptic.DENIED)))
          return
        }
        next = grantBundleResources(next, gems = -cost, itemIds = listOf(chestId), nowElapsedMs = nowElapsed)
        label = chestLabel
        isGemChestPurchase = true
      }
      "sku_pass_steward" -> {
        dispatch(ManorIntent.ActivateRoyalPassPremium(jumpTiers = 0))
        _uiState.update {
          it.copy(
            statusBannerText = LocalizedText(
              uz = "Demo xarid: Qirollik Boshqaruvchi Ruxsatnomasi faollashtirildi!",
              en = "Demo Play Store Purchase: Royal Steward Pass activated!",
            ),
          )
        }
        return
      }
      "sku_pass_sovereign" -> {
        dispatch(ManorIntent.ActivateRoyalPassPremium(jumpTiers = 5))
        _uiState.update {
          it.copy(
            statusBannerText = LocalizedText(
              uz = "Demo xarid: Shohona Oliy Ruxsatnoma+ (+5 bosqich) faollashtirildi!",
              en = "Demo Play Store Purchase: Royal Sovereign Pass+ (+5 tiers) activated!",
            ),
          )
        }
        return
      }
      "sku_starter_prince" -> {
        next = grantBundleResources(next, gems = 120, energy = 150, itemIds = listOf("gen_pantry_2", "gen_pantry_2"), nowElapsedMs = nowElapsed)
        label = LocalizedText("Shahzoda Boshlangʻich Toʻplami (+120 💎, +150 ⚡)", "Prince's Welcome Kit (+120 💎, +150 ⚡)")
      }
      "sku_wing_artisan" -> {
        next = grantBundleResources(next, gems = 350, energy = 300, itemIds = listOf("chest_3"), cardPackStars = 3, nowElapsedMs = nowElapsed)
        label = LocalizedText("Qasr Tiklash Sandigʻi (+350 💎, +300 ⚡)", "Wing Restoration Chest (+350 💎, +300 ⚡)")
      }
      "sku_pantry_relief" -> {
        next = grantBundleResources(next, gems = 220, energy = 100, itemIds = listOf("energy_4"), nowElapsedMs = nowElapsed)
        label = LocalizedText("Ombor Kengaytirish Toʻplami (+220 💎, +100 ⚡)", "Royal Pantry Booster (+220 💎, +100 ⚡)")
      }
      "sku_festival_caravan" -> {
        next = grantBundleResources(next, gems = 750, energy = 600, festivalTokens = 200, cardPackStars = 4, nowElapsedMs = nowElapsed)
        label = LocalizedText("Ipak Yoʻli Elchisi (+750 💎, +600 ⚡, +200 Karvon)", "Silk Road Envoy (+750 💎, +600 ⚡, +200 Tokens)")
      }
      "sku_sovereign_vault" -> {
        next = grantBundleResources(next, gems = 1600, energy = 1200, itemIds = listOf("chest_3", "chest_3"), cardPackStars = 5, nowElapsedMs = nowElapsed)
        label = LocalizedText("Buyuk Xazina Sandigʻi (+1,600 💎, +1,200 ⚡)", "Grand Sovereign Vault (+1,600 💎, +1,200 ⚡)")
      }
      "sku_gem_handful" -> {
        next = grantBundleResources(next, gems = 100, nowElapsedMs = nowElapsed)
        label = LocalizedText("Bir Hovuch Olmos (+100 💎)", "Handful of Sapphires (+100 💎)")
      }
      "sku_gem_pouch" -> {
        next = grantBundleResources(next, gems = 275, nowElapsedMs = nowElapsed)
        label = LocalizedText("Baxmal Olmos Xaltasi (+275 💎)", "Velvet Pouch (+275 💎)")
      }
      "sku_gem_chest" -> {
        next = grantBundleResources(next, gems = 600, nowElapsedMs = nowElapsed)
        label = LocalizedText("Qirollik Olmos Sandigʻi (+600 💎)", "Royal Chest (+600 💎)")
      }
      "sku_gem_crown" -> {
        next = grantBundleResources(next, gems = 1300, nowElapsedMs = nowElapsed)
        label = LocalizedText("Toj Xazinasi (+1,300 💎)", "Crown Jewel Treasury (+1,300 💎)")
      }
      "sku_gem_imperial" -> {
        next = grantBundleResources(next, gems = 3500, nowElapsedMs = nowElapsed)
        label = LocalizedText("Imperator Qalʼa Zaxirasi (+3,500 💎)", "Imperial Citadel Reserve (+3,500 💎)")
      }
      else -> {
        emitEffects(listOf(ManorEffect.PlaySfx(DomainSfx.UI_DENIED), ManorEffect.TriggerHaptic(DomainHaptic.DENIED)))
        return
      }
    }

    _uiState.update {
      it.copy(
        gameState = next,
        statusBannerText = if (isGemChestPurchase) {
          label
        } else {
          LocalizedText(
            uz = "Demo xarid: ${label.uz}",
            en = "Demo Play Store Purchase: ${label.en}",
          )
        },
      )
    }
    persistState(next)
    emitEffects(
      listOf(
        ManorEffect.PlaySfx(DomainSfx.LEVEL_UP),
        ManorEffect.TriggerHaptic(DomainHaptic.CELEBRATE),
      ),
    )
  }

  private fun grantBundleResources(
    state: ManorGameState,
    gems: Int = 0,
    energy: Int = 0,
    itemIds: List<String> = emptyList(),
    festivalTokens: Int = 0,
    cardPackStars: Int = 0,
    nowElapsedMs: Long,
  ): ManorGameState {
    var next = state.copy(
      economy = state.economy.copy(
        gems = state.economy.gems + gems,
      ),
    )
    if (energy > 0) {
      next = EconomyEngine.grantEnergy(next, energy, catalog, allowOverflow = true)
    }
    for (itemId in itemIds) {
      next = EconomyEngine.placeRewardItemOnBoardOrGrace(next, itemId, catalog, nowElapsedMs)
    }
    if (festivalTokens > 0) {
      next = next.copy(
        liveOps = next.liveOps.copy(
          festivalTokens = next.liveOps.festivalTokens + festivalTokens,
        ),
      )
    }
    if (cardPackStars > 0) {
      next = LiveOpsEngine.openCardPack(next, cardPackStars, catalog, random).state
    }
    return next
  }

  private fun persistState(
    state: ManorGameState,
    anchor: ClockAnchor = timeProvider.createAnchor(),
  ) {
    lastAnchor = anchor
    persistence.saveStateAtomic(state, anchor)
  }

  private fun emitEffects(list: List<ManorEffect>) {
    for (effect in list) {
      _effects.tryEmit(effect)
    }
  }

  private fun hasReadyCountChanged(prev: ManorGameState, next: ManorGameState): Boolean {
    val prevReady = prev.board.count { it.appliance?.status == ApplianceState.READY } +
      prev.pantry.entries.count { it.applianceState?.status == ApplianceState.READY }
    val nextReady = next.board.count { it.appliance?.status == ApplianceState.READY } +
      next.pantry.entries.count { it.applianceState?.status == ApplianceState.READY }
    return prevReady != nextReady
  }

  private fun ManorIntent.extractTileIndex(): Int? = when (this) {
    is ManorIntent.StashItemInPantry -> tileIndex
    is ManorIntent.StashApplianceInPantry -> applianceTileIndex
    is ManorIntent.StashPartInWorkshopDrawer -> tileIndex
    is ManorIntent.ClaimRewardTile -> tileIndex
    is ManorIntent.PopBubble -> tileIndex
    else -> null
  }

  class Factory(
    private val catalogRepository: CatalogRepository,
    private val localizationRepository: LocalizationRepository,
    private val timeProvider: MonotonicTimeProvider,
    private val persistence: ManorPersistence,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      if (modelClass.isAssignableFrom(ManorViewModel::class.java)) {
        return ManorViewModel(
          catalogRepository = catalogRepository,
          localizationRepository = localizationRepository,
          timeProvider = timeProvider,
          persistence = persistence,
        ) as T
      }
      throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }

  companion object {
    const val TICK_INTERVAL_MS = 1_000L
    private const val MILLIS_PER_DAY = 86_400_000L
  }
}
