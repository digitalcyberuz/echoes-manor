package com.example.echoesmanor.ui.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.echoesmanor.audio.AudioController
import com.example.echoesmanor.audio.HapticController
import com.example.echoesmanor.core.model.LocalizedText
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.domain.DomainHaptic
import com.example.echoesmanor.domain.DomainSfx
import com.example.echoesmanor.domain.ManorEffect
import com.example.echoesmanor.domain.ManorIntent
import com.example.echoesmanor.domain.OrderEngine
import com.example.echoesmanor.domain.StoryEngine
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.board.BoardScreen
import com.example.echoesmanor.ui.castle.CastleScreen
import com.example.echoesmanor.ui.clues.ClueBoardScreen
import com.example.echoesmanor.ui.components.ItemSprite
import com.example.echoesmanor.ui.components.TopHud
import com.example.echoesmanor.ui.recipes.RecipeAtlasScreen
import com.example.echoesmanor.ui.shop.RoyalShopScreen
import com.example.echoesmanor.ui.shop.SettingsDialog
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.manorColors
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable
sealed interface ManorRoute : NavKey {
  @Serializable
  data object Board : ManorRoute

  @Serializable
  data object Castle : ManorRoute

  @Serializable
  data object Recipes : ManorRoute

  @Serializable
  data object Clues : ManorRoute

  @Serializable
  data object Shop : ManorRoute
}

private fun ManorTab.toRoute(): ManorRoute = when (this) {
  ManorTab.BOARD -> ManorRoute.Board
  ManorTab.CASTLE -> ManorRoute.Castle
  ManorTab.RECIPES -> ManorRoute.Recipes
  ManorTab.CLUES -> ManorRoute.Clues
  ManorTab.SHOP -> ManorRoute.Shop
}

private fun NavKey?.toTab(): ManorTab = when (this) {
  ManorRoute.Castle -> ManorTab.CASTLE
  ManorRoute.Recipes -> ManorTab.RECIPES
  ManorRoute.Clues -> ManorTab.CLUES
  ManorRoute.Shop -> ManorTab.SHOP
  else -> ManorTab.BOARD
}

@Composable
fun EchoesManorRoot(
  viewModel: ManorViewModel,
  audioController: AudioController? = null,
  hapticController: HapticController? = null,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val currentStrings by viewModel.strings.collectAsStateWithLifecycle()
  val gameState = uiState.gameState
  val catalog = uiState.catalog
  val lifecycleOwner = LocalLifecycleOwner.current

  DisposableEffect(lifecycleOwner, viewModel) {
    val observer = object : DefaultLifecycleObserver {
      override fun onStart(owner: LifecycleOwner) {
        viewModel.onLifecycleStart()
      }

      override fun onStop(owner: LifecycleOwner) {
        viewModel.onLifecycleStop()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  LaunchedEffect(
    gameState.soundEnabled,
    gameState.sfxVolume,
    gameState.bgmVolume,
    gameState.hapticsEnabled,
    audioController,
    hapticController,
  ) {
    audioController?.apply {
      sfxEnabled = gameState.soundEnabled
      setSfxVolume(gameState.sfxVolume)
      setBgmVolume(gameState.bgmVolume)
      setBgmEnabled(gameState.soundEnabled && gameState.bgmVolume > 0.01f)
    }
    hapticController?.enabled = gameState.hapticsEnabled
  }

  LaunchedEffect(viewModel, audioController, hapticController) {
    viewModel.effects.collect { effect ->
      when (effect) {
        is ManorEffect.PlaySfx -> {
          val audio = audioController ?: return@collect
          when (effect.sfx) {
            DomainSfx.MERGE_POP,
            DomainSfx.MERGE_HIGH -> audio.playMerge(effect.pitchLevel)
            DomainSfx.CRATE_CRACK -> audio.playCrateCrack(broken = true)
            DomainSfx.SPAWN_TAP -> audio.playSpawn()
            DomainSfx.COOK_START -> audio.playCookStart()
            DomainSfx.COOK_READY -> audio.playCookReady()
            DomainSfx.ORDER_SERVE -> audio.playOrderServe()
            DomainSfx.STAR_CHIME -> audio.playStarChime()
            DomainSfx.CLUE_PIN -> audio.playCluePin()
            DomainSfx.BUTTON_TAP -> audio.playButtonTap()
            DomainSfx.LEVEL_UP -> audio.playLevelUp()
            DomainSfx.COBWEB_CLEAR -> audio.playCobwebClear()
            DomainSfx.UI_DENIED -> audio.playUiDenied()
          }
        }
        is ManorEffect.TriggerHaptic -> {
          val haptics = hapticController ?: return@collect
          when (effect.haptic) {
            DomainHaptic.TICK -> haptics.tick()
            DomainHaptic.SNAP -> haptics.snap()
            DomainHaptic.MERGE -> haptics.merge(effect.level)
            DomainHaptic.CRATE_CRACK -> haptics.crateCrack()
            DomainHaptic.ORDER_SERVE -> haptics.orderServe()
            DomainHaptic.CELEBRATE -> haptics.celebrate()
            DomainHaptic.DENIED -> haptics.denied()
          }
        }
        else -> Unit
      }
    }
  }

  LaunchedEffect(uiState.statusBannerText) {
    if (uiState.statusBannerText != null) {
      delay(3_500L)
      viewModel.dismissStatusBanner()
    }
  }

  val backStack = rememberNavBackStack(ManorRoute.Board)
  val currentRoute = backStack.lastOrNull() ?: ManorRoute.Board

  val navigateToTab: (ManorTab) -> Unit = remember(backStack, viewModel) {
    { tab: ManorTab ->
      val targetRoute = tab.toRoute()
      val activeRoute = backStack.lastOrNull() ?: ManorRoute.Board
      viewModel.selectTab(tab)
      if (activeRoute != targetRoute) {
        while (backStack.size > 1) {
          backStack.removeAt(backStack.lastIndex)
        }
        if (targetRoute != ManorRoute.Board) {
          backStack.add(targetRoute)
        }
      }
    }
  }

  LaunchedEffect(currentRoute) {
    val routeTab = currentRoute.toTab()
    if (uiState.selectedTab != routeTab) {
      viewModel.selectTab(routeTab)
    }
  }

  val deliverableOrdersCount = remember(gameState.activeOrders, gameState.board, gameState.pantry) {
    gameState.activeOrders.count { OrderEngine.canFulfillOrder(gameState, it) }
  }
  val affordableTasksCount = remember(
    gameState.completedTaskIds,
    gameState.economy.coins,
    gameState.economy.stars,
    catalog,
  ) {
    val nextTask = StoryEngine.nextAvailableTask(gameState, catalog)
    if (nextTask != null &&
      gameState.economy.coins >= nextTask.coinCost &&
      gameState.economy.stars >= nextTask.starCost
    ) {
      1
    } else {
      0
    }
  }
  val clueBadgeCount = remember(gameState.clueState) {
    val unpinned = (gameState.clueState.discoveredClueIds - gameState.clueState.pinnedClueIds).size
    val claimableDeductions = (gameState.clueState.pinnedClueIds - gameState.clueState.claimedDeductionClueIds).size
    unpinned + claimableDeductions
  }
  val shopBadgeCount = remember(gameState.liveOps, catalog) {
    computeShopBadgeCount(gameState, catalog)
  }

  CompositionLocalProvider(LocalStrings provides currentStrings) {
    val strings = LocalStrings.current
    val colors = MaterialTheme.manorColors

    Scaffold(
      modifier = modifier.fillMaxSize(),
      containerColor = colors.warmParchment,
      topBar = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .background(colors.warmParchment)
            .statusBarsPadding(),
        ) {
          TopHud(
            economy = gameState.economy,
            language = gameState.language,
            onEnergyRefillClick = { navigateToTab(ManorTab.SHOP) },
            onGemsClick = { navigateToTab(ManorTab.SHOP) },
            onCoinsClick = { navigateToTab(ManorTab.CASTLE) },
            onStarsClick = { navigateToTab(ManorTab.CASTLE) },
            onToggleLanguage = viewModel::toggleLanguage,
            onSettingsClick = viewModel::openSettings,
            levelCurve = catalog.economyConfig.levelCurve,
            soundEnabled = gameState.soundEnabled,
          )
        }
      },
      bottomBar = {
        ManorBottomBar(
          currentTab = currentRoute.toTab(),
          strings = strings,
          boardBadge = deliverableOrdersCount,
          castleBadge = affordableTasksCount,
          cluesBadge = clueBadgeCount,
          shopBadge = shopBadgeCount,
          onSelectTab = navigateToTab,
        )
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        NavDisplay(
          backStack = backStack,
          modifier = Modifier.fillMaxSize(),
          onBack = {
            if (backStack.size > 1) {
              backStack.removeAt(backStack.lastIndex)
            }
          },
          entryProvider = entryProvider {
            entry<ManorRoute.Board> {
              BoardScreen(
                state = gameState,
                catalog = catalog,
                selectedTileIndex = uiState.selectedTileIndex,
                onSelectTile = viewModel::selectTile,
                onTileTap = viewModel::onTileTap,
                onTileDragDrop = viewModel::onTileDragDrop,
                onDeliverOrder = { viewModel.dispatch(ManorIntent.DeliverOrder(it)) },
                onRerollOrder = { viewModel.dispatch(ManorIntent.RerollOrder(it)) },
                onUnlockBubble = { viewModel.dispatch(ManorIntent.UnlockBubble(it)) },
                onPopBubbleToCoin = { viewModel.dispatch(ManorIntent.PopBubble(it)) },
                onWatchRvBubble = { viewModel.dispatch(ManorIntent.ClaimDailyRvBubble(it)) },
                onSkipGeneratorCooldown = { viewModel.dispatch(ManorIntent.SkipGeneratorCooldown(it)) },
                onWatchRvGeneratorSkip = { viewModel.dispatch(ManorIntent.ClaimDailyRvGeneratorSkip(it)) },
                onStartApplianceCook = viewModel::onStartApplianceCook,
                onInstantCookAppliance = { viewModel.dispatch(ManorIntent.FinishApplianceWithGems(it)) },
                onWatchRvApplianceSkip = { viewModel.dispatch(ManorIntent.ClaimDailyRvApplianceSkip(it)) },
                onCollectApplianceDish = { viewModel.dispatch(ManorIntent.CollectApplianceDish(it)) },
                onEjectApplianceIngredient = { appIdx, slotIdx ->
                  viewModel.dispatch(ManorIntent.EjectIngredient(appIdx, slotIdx))
                },
                onStashToPantry = viewModel::onStashToPantry,
                onRetrieveFromPantry = viewModel::onRetrieveFromPantry,
                onExpandPantrySlot = { viewModel.dispatch(ManorIntent.ExpandPantrySlot) },
                onStashToWorkshop = { viewModel.dispatch(ManorIntent.StashPartInWorkshopDrawer(it)) },
                onRetrieveWorkshopPart = {
                  viewModel.dispatch(ManorIntent.RetrievePartFromWorkshopDrawer(it))
                },
                onMergeWorkshopParts = {
                  viewModel.dispatch(ManorIntent.MergeWorkshopPartsByItemId(it))
                },
                onRetrieveGraceItem = viewModel::onRetrieveGraceItem,
                onSellTile = { viewModel.dispatch(ManorIntent.SellTile(it)) },
                onOpenChest = viewModel::onOpenChest,
                lastMergeTileIndex = uiState.lastMergeTileIndex,
                mergeCounter = uiState.mergeCounter,
                bannerEvent = uiState.bannerEvent,
                onDismissBanner = viewModel::dismissBanner,
              )
            }

            entry<ManorRoute.Castle> {
              CastleScreen(
                state = gameState,
                catalog = catalog,
                onCompleteTask = { viewModel.dispatch(ManorIntent.CompleteTask(it)) },
                onSelectStyle = { wingIdx, styleIdx ->
                  viewModel.dispatch(ManorIntent.SelectDecorStyle(wingIdx, styleIdx))
                },
                onSelectDialogueChoice = viewModel::onSelectDialogueChoice,
                activeCutsceneTaskId = uiState.activeCutsceneTaskId,
                onDismissCutscene = viewModel::dismissCutscene,
                onClaimDayChest = { _ -> },
              )
            }

            entry<ManorRoute.Recipes> {
              RecipeAtlasScreen(
                state = gameState,
                catalog = catalog,
              )
            }

            entry<ManorRoute.Clues> {
              ClueBoardScreen(
                state = gameState,
                catalog = catalog,
                onPinClue = { viewModel.dispatch(ManorIntent.PinClue(it)) },
                onClaimDeduction = { viewModel.dispatch(ManorIntent.ClaimClueDeduction(it)) },
                onNavigateToBoard = { navigateToTab(ManorTab.BOARD) },
              )
            }

            entry<ManorRoute.Shop> {
              RoyalShopScreen(
                state = gameState,
                catalog = catalog,
                onPurchaseSku = viewModel::onPurchaseSku,
                onBuyEnergyWithCoins = { viewModel.dispatch(ManorIntent.BuyEnergyWithCoins) },
                onBuyEnergyWithGems = { viewModel.dispatch(ManorIntent.BuyEnergyWithGems) },
                onWatchRewardedAd = viewModel::onWatchRewardedAd,
                onExpandPantry = { viewModel.dispatch(ManorIntent.ExpandPantrySlot) },
                onClaimDecree = { viewModel.dispatch(ManorIntent.ClaimDailyDecree(it)) },
                onClaimDecreeBonusChest = { viewModel.dispatch(ManorIntent.ClaimDailyDecreeBonusChest) },
                onClaimPassTier = { tier, isPremium ->
                  viewModel.dispatch(ManorIntent.ClaimRoyalPassTier(tier, isPremium))
                },
                onClaimAlbumSet = { viewModel.dispatch(ManorIntent.ClaimAlbumSetReward(it)) },
                onExchangeAlbumVault = { viewModel.dispatch(ManorIntent.ExchangeAlbumDuplicates(it)) },
              )
            }
          },
        )

        // Floating status / demo purchase / clue discovery banner
        AnimatedVisibility(
          visible = uiState.statusBannerText != null,
          enter = slideInVertically { -it } + fadeIn(),
          exit = slideOutVertically { -it } + fadeOut(),
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
          uiState.statusBannerText?.let { banner ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = colors.emeraldServe,
              shadowElevation = 6.dp,
              modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, colors.royalGold, RoundedCornerShape(14.dp))
                .clickable(onClick = viewModel::dismissStatusBanner),
            ) {
              Text(
                text = banner.get(strings.language),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          }
        }
      }
    }

    if (uiState.showSettings) {
      SettingsDialog(
        state = gameState,
        onSelectLanguage = viewModel::setLanguage,
        onToggleSound = { viewModel.dispatch(ManorIntent.SetSoundEnabled(it)) },
        onSfxVolumeChange = { viewModel.dispatch(ManorIntent.SetSfxVolume(it)) },
        onBgmVolumeChange = { viewModel.dispatch(ManorIntent.SetBgmVolume(it)) },
        onToggleHaptics = { viewModel.dispatch(ManorIntent.SetHapticsEnabled(it)) },
        onToggleConfirmGemSpend = { viewModel.dispatch(ManorIntent.SetConfirmHighGemSpend(it)) },
        onResetProgress = viewModel::resetProgress,
        onDismiss = viewModel::dismissSettings,
      )
    }

    uiState.levelUpEvent?.let { levelUp ->
      LevelUpCelebrationDialog(
        event = levelUp,
        catalog = catalog,
        strings = strings,
        onDismiss = viewModel::dismissLevelUp,
      )
    }

    uiState.wingRevealIndex?.let { wingIdx ->
      WingRevealBanner(
        wingIndex = wingIdx,
        catalog = catalog,
        strings = strings,
        onDismiss = viewModel::dismissWingReveal,
      )
    }
  }
}

@Composable
private fun ManorBottomBar(
  currentTab: ManorTab,
  strings: StringTable,
  boardBadge: Int,
  castleBadge: Int,
  cluesBadge: Int,
  shopBadge: Int,
  onSelectTab: (ManorTab) -> Unit,
) {
  val colors = MaterialTheme.manorColors

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.elevatedVellum)
      .navigationBarsPadding(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(1.dp)
        .background(colors.parchmentBorder),
    )
    NavigationBar(
      containerColor = colors.elevatedVellum,
      tonalElevation = 0.dp,
    ) {
      val items = listOf(
        Triple(ManorTab.BOARD, "🧩", strings["nav.board"] to boardBadge),
        Triple(ManorTab.CASTLE, "🏰", strings["nav.castle"] to castleBadge),
        Triple(ManorTab.RECIPES, "📜", strings["nav.recipes"] to 0),
        Triple(ManorTab.CLUES, "🔍", strings["nav.clues"] to cluesBadge),
        Triple(ManorTab.SHOP, "💎", strings["nav.shop"] to shopBadge),
      )

      items.forEach { (tab, emoji, labelAndBadge) ->
        val (label, badgeCount) = labelAndBadge
        val selected = currentTab == tab
        NavigationBarItem(
          selected = selected,
          onClick = { onSelectTab(tab) },
          icon = {
            BadgedBox(
              badge = {
                if (badgeCount > 0) {
                  Badge(
                    containerColor = colors.crimsonAlert,
                    contentColor = Color.White,
                  ) {
                    Text(
                      text = if (badgeCount > 9) "9+" else "$badgeCount",
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              },
            ) {
              Text(
                text = emoji,
                fontSize = 18.sp,
              )
            }
          },
          label = {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
          colors = NavigationBarItemDefaults.colors(
            selectedIconColor = colors.emeraldServe,
            selectedTextColor = colors.emeraldServe,
            unselectedIconColor = colors.umberMuted,
            unselectedTextColor = colors.umberMuted,
            indicatorColor = colors.emeraldContainer,
          ),
        )
      }
    }
  }
}

@Composable
fun LevelUpCelebrationDialog(
  event: ManorEffect.ShowLevelUp,
  catalog: CatalogBundle,
  strings: StringTable,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.manorColors

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = colors.elevatedVellum,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(2.dp, colors.royalGold, RoundedCornerShape(22.dp)),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(colors.goldContainer)
            .border(2.dp, colors.royalGold, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${event.newLevel}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colors.espressoInk,
          )
        }

        Text(
          text = LocalizedText(
            uz = "Yangi Daraja: ${event.newLevel}!",
            en = "Level Up: Level ${event.newLevel}!",
          ).get(strings.language),
          style = MaterialTheme.typography.headlineSmall,
          color = colors.espressoInk,
          textAlign = TextAlign.Center,
        )

        Text(
          text = LocalizedText(
            uz = "Maksimal Quvvat: ${event.newMaxEnergy} ⚡ · +${event.rewardGems} 💎",
            en = "Max Energy: ${event.newMaxEnergy} ⚡ · +${event.rewardGems} 💎",
          ).get(strings.language),
          style = ManorTextStyles.HudCounter,
          color = colors.royalSapphire,
          textAlign = TextAlign.Center,
        )

        if (event.rewardItemIds.isNotEmpty()) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            event.rewardItemIds.forEach { itemId ->
              val itemDef = catalog.findItem(itemId)
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.agedParchment,
                modifier = Modifier
                  .size(54.dp)
                  .border(1.dp, colors.parchmentBorder, RoundedCornerShape(12.dp)),
              ) {
                ItemSprite(
                  item = itemDef,
                  compact = true,
                  modifier = Modifier.fillMaxSize().padding(4.dp),
                )
              }
            }
          }
        }

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = LocalizedText("Mukofotni olish", "Claim Rewards").get(strings.language),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
          )
        }
      }
    }
  }
}

@Composable
fun WingRevealBanner(
  wingIndex: Int,
  catalog: CatalogBundle,
  strings: StringTable,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val wingDef = catalog.wingsCatalog.wings.firstOrNull { it.index == wingIndex }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = colors.elevatedVellum,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(2.dp, colors.royalGold, RoundedCornerShape(22.dp)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = LocalizedText(
            uz = "$wingIndex-Qanot Tiklandi!",
            en = "Wing $wingIndex Restored!",
          ).get(strings.language),
          style = MaterialTheme.typography.titleLarge,
          color = colors.royalGold,
          textAlign = TextAlign.Center,
        )

        Image(
          painter = painterResource(AssetRegistry.wingDrawable(wingIndex, restored = true)),
          contentDescription = wingDef?.let { strings[it.titleKey] },
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, colors.brassHairline, RoundedCornerShape(14.dp)),
        )

        if (wingDef != null) {
          Text(
            text = strings[wingDef.titleKey],
            style = MaterialTheme.typography.titleMedium,
            color = colors.espressoInk,
            textAlign = TextAlign.Center,
          )
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.slateMystery,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings[wingDef.cliffhangerKey],
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = LocalizedText("Davom etish", "Continue").get(strings.language),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
          )
        }
      }
    }
  }
}

private fun computeShopBadgeCount(
  state: ManorGameState,
  catalog: CatalogBundle,
): Int {
  val liveOps = state.liveOps
  val decreesReady = catalog.albumLiveOps.dailyDecrees.count { decree ->
    (liveOps.decreeProgress[decree.id] ?: 0) >= decree.targetCount &&
      decree.id !in liveOps.claimedDecreeIds
  }
  val allDecreesIds = catalog.albumLiveOps.dailyDecrees.map { it.id }
  val bonusChestReady = if (!liveOps.decreeBonusClaimed &&
    allDecreesIds.isNotEmpty() &&
    liveOps.claimedDecreeIds.containsAll(allDecreesIds)
  ) {
    1
  } else {
    0
  }
  val passRewardsReady = catalog.albumLiveOps.royalPassTiers.count { tier ->
    val unlocked = liveOps.royalPassTier >= tier.tier || liveOps.royalPassSeals >= tier.requiredSeals
    val freeReady = unlocked && tier.tier !in liveOps.claimedFreePassTiers
    val premReady = unlocked && liveOps.royalPassPremium && tier.tier !in liveOps.claimedPremiumPassTiers
    freeReady || premReady
  }
  val albumSetsReady = catalog.albumLiveOps.albumSets.count { set ->
    set.id !in liveOps.claimedAlbumSetIds &&
      set.cards.isNotEmpty() &&
      set.cards.all { it.id in liveOps.collectedCardIds }
  }
  return decreesReady + bonusChestReady + passRewardsReady + albumSetsReady
}
