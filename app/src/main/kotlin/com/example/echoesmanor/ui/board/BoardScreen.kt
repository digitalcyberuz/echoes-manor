package com.example.echoesmanor.ui.board

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.echoesmanor.core.model.ActiveOrder
import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.ApplianceSlotState
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.BannerEvent
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.ItemDef
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.OrderType
import com.example.echoesmanor.core.model.PortraitEmotion
import com.example.echoesmanor.core.model.RewardKind
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.components.CharacterMedallion
import com.example.echoesmanor.ui.components.ItemSprite
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.manorColors
import kotlin.math.ceil
import kotlin.math.roundToInt

private enum class ItemAvailability {
  BOARD,
  PANTRY,
  MISSING,
}

private enum class ServeGateState {
  DISABLED_MUTED,
  PARTIAL_PROGRESS,
  ACTIVE_EMERALD,
}

/**
 * Core 7x7 Merge Board & Royal Hearth Kitchen screen.
 * Pure Compose UI driven by immutable state, CatalogBundle, LocalStrings, and callbacks.
 */
@Composable
fun BoardScreen(
  state: ManorGameState,
  catalog: CatalogBundle,
  selectedTileIndex: Int?,
  onSelectTile: (Int?) -> Unit,
  onTileTap: (Int) -> Unit,
  onTileDragDrop: (Int, Int) -> Unit,
  onDeliverOrder: (String) -> Unit,
  onRerollOrder: (String) -> Unit,
  onUnlockBubble: (Int) -> Unit,
  onPopBubbleToCoin: (Int) -> Unit,
  onWatchRvBubble: (Int) -> Unit,
  onSkipGeneratorCooldown: (Int) -> Unit,
  onWatchRvGeneratorSkip: (Int) -> Unit,
  onStartApplianceCook: (Int) -> Unit,
  onInstantCookAppliance: (Int) -> Unit,
  onWatchRvApplianceSkip: (Int) -> Unit,
  onCollectApplianceDish: (Int) -> Unit,
  onEjectApplianceIngredient: (Int, Int) -> Unit,
  onStashToPantry: (Int) -> Unit,
  onRetrieveFromPantry: (Int) -> Unit,
  onExpandPantrySlot: () -> Unit,
  onStashToWorkshop: (Int) -> Unit,
  onRetrieveWorkshopPart: (Int) -> Unit,
  onMergeWorkshopParts: (String) -> Unit,
  onRetrieveGraceItem: (Int) -> Unit,
  onSellTile: (Int) -> Unit,
  modifier: Modifier = Modifier,
  onOpenChest: (Int) -> Unit = {},
  lastMergeTileIndex: Int? = null,
  mergeCounter: Int = 0,
  bannerEvent: BannerEvent? = null,
  onDismissBanner: () -> Unit = {},
) {
  val colors = MaterialTheme.manorColors
  val strings = LocalStrings.current

  var showPantryModal by remember { mutableStateOf(false) }
  var showWorkshopModal by remember { mutableStateOf(false) }
  var reverseTraceItemId by remember { mutableStateOf<String?>(null) }
  var highlightedFamilyId by remember { mutableStateOf<String?>(null) }

  val boardCounts = remember(state.board) {
    state.board
      .asSequence()
      .filter { !it.isLocked && !it.isBubble && it.itemId != null }
      .groupingBy { it.itemId!! }
      .eachCount()
  }
  val pantryCounts = remember(state.pantry.entries) {
    state.pantry.entries
      .asSequence()
      .filter { it.applianceState == null }
      .groupingBy { it.itemId }
      .eachCount()
  }
  val neededItemIds = remember(state.activeOrders) {
    state.activeOrders.flatMap { it.requiredItemIds }.toSet()
  }
  val hasWorkshopMergeReady = remember(state.workshopDrawer.partItemIds, state.board) {
    val drawerGroups = state.workshopDrawer.partItemIds.groupingBy { it }.eachCount()
    val hasPairInDrawer = drawerGroups.any { (id, count) ->
      count >= 2 && catalog.findItem(id)?.nextItemId != null
    }
    val boardUnlockedIds = state.board
      .asSequence()
      .filter { !it.isLocked && !it.isBubble }
      .mapNotNull { it.itemId }
      .toSet()
    val hasBoardPair = drawerGroups.keys.any { id ->
      id in boardUnlockedIds && catalog.findItem(id)?.nextItemId != null
    }
    hasPairInDrawer || hasBoardPair
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(colors.warmParchment)
      .padding(horizontal = 8.dp, vertical = 4.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // Top ~30% Royal Hearth Counter + Horizontal Customer Order Cards
    RoyalHearthCounter(
      state = state,
      catalog = catalog,
      boardCounts = boardCounts,
      pantryCounts = pantryCounts,
      bannerEvent = bannerEvent,
      strings = strings,
      onDeliverOrder = onDeliverOrder,
      onRerollOrder = onRerollOrder,
      onOpenReverseTrace = { reverseTraceItemId = it },
      onDismissBanner = onDismissBanner,
      modifier = Modifier
        .fillMaxWidth()
        .weight(0.30f),
    )

    // Center 7x7 Merge Board + Floating Emergency Grace Buffer Tray
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(0.54f),
      contentAlignment = Alignment.Center,
    ) {
      MergeBoardGrid(
        state = state,
        catalog = catalog,
        selectedTileIndex = selectedTileIndex,
        neededItemIds = neededItemIds,
        highlightedFamilyId = highlightedFamilyId,
        lastMergeTileIndex = lastMergeTileIndex,
        mergeCounter = mergeCounter,
        onSelectTile = { idx ->
          highlightedFamilyId = null
          onSelectTile(idx)
        },
        onTileTap = { idx ->
          highlightedFamilyId = null
          onTileTap(idx)
        },
        onOpenChest = { idx ->
          highlightedFamilyId = null
          onOpenChest(idx)
        },
        onTileDragDrop = { from, to ->
          highlightedFamilyId = null
          onTileDragDrop(from, to)
        },
      )

      if (state.emergencyGraceBufferItemIds.isNotEmpty()) {
        EmergencyGraceTray(
          itemIds = state.emergencyGraceBufferItemIds,
          catalog = catalog,
          strings = strings,
          onRetrieveGraceItem = onRetrieveGraceItem,
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 4.dp, start = 10.dp, end = 10.dp)
            .zIndex(15f),
        )
      }
    }

    // Bottom Action Bar: Royal Pantry + Workshop Drawer + Selected Tile Inspector
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .weight(0.16f)
        .heightIn(min = 84.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        DockUtilityButton(
          iconRes = AssetRegistry.itemDrawable("gen_pantry_1"),
          label = strings["board.pantry"],
          countText = "${state.pantry.entries.size}/${state.pantry.totalCapacity}",
          hasAlert = false,
          onClick = { showPantryModal = true },
          modifier = Modifier.weight(1f),
        )
        DockUtilityButton(
          iconRes = AssetRegistry.itemDrawable("gen_tableware_1"),
          label = strings["board.workshop"],
          countText = "${state.workshopDrawer.partItemIds.size}/${state.workshopDrawer.capacity}",
          hasAlert = hasWorkshopMergeReady,
          onClick = { showWorkshopModal = true },
          modifier = Modifier.weight(1f),
        )
      }

      SelectedTileInspector(
        state = state,
        catalog = catalog,
        selectedTileIndex = selectedTileIndex,
        strings = strings,
        onTileTap = onTileTap,
        onOpenReverseTrace = { reverseTraceItemId = it },
        onUnlockBubble = onUnlockBubble,
        onPopBubble = onPopBubbleToCoin,
        onWatchRvBubble = onWatchRvBubble,
        onSkipGeneratorCooldown = onSkipGeneratorCooldown,
        onWatchRvGeneratorSkip = onWatchRvGeneratorSkip,
        onStartApplianceCook = onStartApplianceCook,
        onInstantCookAppliance = onInstantCookAppliance,
        onWatchRvApplianceSkip = onWatchRvApplianceSkip,
        onCollectApplianceDish = onCollectApplianceDish,
        onEjectApplianceIngredient = onEjectApplianceIngredient,
        onStashToPantry = onStashToPantry,
        onStashToWorkshop = onStashToWorkshop,
        onSellTile = onSellTile,
        onOpenChest = onOpenChest,
        modifier = Modifier
          .weight(1f)
          .fillMaxHeight(),
      )
    }
  }

  reverseTraceItemId?.let { targetId ->
    ReverseTraceDialog(
      itemId = targetId,
      catalog = catalog,
      strings = strings,
      onLocateGenerator = { familyId ->
        highlightedFamilyId = familyId
        reverseTraceItemId = null
        val boardMatch = state.board.indexOfFirst { tile ->
          val item = tile.itemId?.let { catalog.findItem(it) }
          val gen = item?.let { catalog.findGenerator(it.id) }
          gen?.familyId == familyId
        }
        if (boardMatch >= 0) {
          onSelectTile(boardMatch)
        } else {
          val hasInWorkshop = state.workshopDrawer.partItemIds.any { partId ->
            catalog.findGenerator(partId)?.familyId == familyId
          }
          if (hasInWorkshop) showWorkshopModal = true
        }
      },
      onDismiss = { reverseTraceItemId = null },
    )
  }

  if (showPantryModal) {
    RoyalPantryModal(
      state = state,
      catalog = catalog,
      strings = strings,
      onRetrieveFromPantry = onRetrieveFromPantry,
      onExpandPantrySlot = onExpandPantrySlot,
      onDismiss = { showPantryModal = false },
    )
  }

  if (showWorkshopModal) {
    WorkshopDrawerModal(
      state = state,
      catalog = catalog,
      selectedTileIndex = selectedTileIndex,
      strings = strings,
      onStashToWorkshop = onStashToWorkshop,
      onRetrieveWorkshopPart = onRetrieveWorkshopPart,
      onMergeWorkshopParts = onMergeWorkshopParts,
      onDismiss = { showWorkshopModal = false },
    )
  }
}

@Composable
private fun RoyalHearthCounter(
  state: ManorGameState,
  catalog: CatalogBundle,
  boardCounts: Map<String, Int>,
  pantryCounts: Map<String, Int>,
  bannerEvent: BannerEvent?,
  strings: StringTable,
  onDeliverOrder: (String) -> Unit,
  onRerollOrder: (String) -> Unit,
  onOpenReverseTrace: (String) -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(colors.agedParchment.copy(alpha = 0.72f))
      .border(1.dp, colors.parchmentBorder, RoundedCornerShape(16.dp))
      .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    // Prince Timur Counter Header + Streak / Banner Pill
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CharacterMedallion(
        characterId = "char_timur",
        emotion = if (bannerEvent != null) PortraitEmotion.HAPPY else PortraitEmotion.NEUTRAL,
        size = 38.dp,
        isHighlighted = state.liveOps.banquetStreakTier > 0,
        contentDescription = strings["characters.timur.name"],
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = strings["characters.timur.name"],
          style = MaterialTheme.typography.titleSmall,
          color = colors.espressoInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = locText(
            strings,
            "Qirollik Oʻchoq Peshtaxtasi • ${state.currentDay}-kun",
            "Royal Hearth Counter • Day ${state.currentDay}",
          ),
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (state.liveOps.banquetStreakTier > 0) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = colors.copperContainer,
          modifier = Modifier.border(1.dp, colors.burnishedCopper, RoundedCornerShape(10.dp)),
        ) {
          Text(
            text = "🔥 " + strings.format(
              "liveops.banquet_streak",
              "tier" to state.liveOps.banquetStreakTier,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.espressoInk,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
          )
        }
      }
    }

    AnimatedVisibility(
      visible = bannerEvent != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      bannerEvent?.let { event ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = colors.goldContainer,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colors.royalGold, RoundedCornerShape(10.dp))
            .clickable(onClick = onDismissBanner),
        ) {
          Text(
            text = formatBannerEvent(event, catalog, strings),
            style = MaterialTheme.typography.labelMedium,
            color = colors.espressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
    }

    LazyRow(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      items(state.activeOrders, key = { it.id }) { order ->
        CustomerOrderCard(
          order = order,
          catalog = catalog,
          boardCounts = boardCounts,
          pantryCounts = pantryCounts,
          freeRerollsRemaining = (catalog.economyConfig.dailyFreeRerolls - state.economy.dailyFreeRerollsUsed)
            .coerceAtLeast(0),
          extraRerollGemCost = catalog.economyConfig.extraRerollGemCost,
          strings = strings,
          onServe = { onDeliverOrder(order.id) },
          onReroll = { onRerollOrder(order.id) },
          onInspectItem = onOpenReverseTrace,
        )
      }
    }
  }
}

@Composable
private fun CustomerOrderCard(
  order: ActiveOrder,
  catalog: CatalogBundle,
  boardCounts: Map<String, Int>,
  pantryCounts: Map<String, Int>,
  freeRerollsRemaining: Int,
  extraRerollGemCost: Int,
  strings: StringTable,
  onServe: () -> Unit,
  onReroll: () -> Unit,
  onInspectItem: (String) -> Unit,
) {
  val colors = MaterialTheme.manorColors

  // Allocate board first, then pantry for each required item
  val availabilities = remember(order.requiredItemIds, boardCounts, pantryCounts) {
    val remBoard = boardCounts.toMutableMap()
    val remPantry = pantryCounts.toMutableMap()
    order.requiredItemIds.map { reqId ->
      val onBoard = (remBoard[reqId] ?: 0) > 0
      if (onBoard) {
        remBoard[reqId] = (remBoard[reqId] ?: 1) - 1
        reqId to ItemAvailability.BOARD
      } else {
        val inPantry = (remPantry[reqId] ?: 0) > 0
        if (inPantry) {
          remPantry[reqId] = (remPantry[reqId] ?: 1) - 1
          reqId to ItemAvailability.PANTRY
        } else {
          reqId to ItemAvailability.MISSING
        }
      }
    }
  }

  val fulfilledCount = availabilities.count { it.second != ItemAvailability.MISSING }
  val totalCount = availabilities.size.coerceAtLeast(1)
  val gateState = when {
    fulfilledCount >= totalCount -> ServeGateState.ACTIVE_EMERALD
    fulfilledCount > 0 -> ServeGateState.PARTIAL_PROGRESS
    else -> ServeGateState.DISABLED_MUTED
  }

  val pulse = rememberInfiniteTransition(label = "servePulse")
  val serveScale by pulse.animateFloat(
    initialValue = 1.0f,
    targetValue = if (gateState == ServeGateState.ACTIVE_EMERALD) 1.04f else 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1400),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "serveScale",
  )

  val isEvidence = order.orderType == OrderType.EVIDENCE
  val isRush = order.orderType == OrderType.RUSH
  val cardBorder = when {
    gateState == ServeGateState.ACTIVE_EMERALD -> colors.emeraldServe
    isEvidence -> colors.plumHeirloom
    isRush -> colors.burnishedCopper
    else -> colors.parchmentBorder
  }
  val cardBg = when {
    gateState == ServeGateState.ACTIVE_EMERALD -> colors.emeraldContainer.copy(alpha = 0.55f)
    isEvidence -> colors.indigoContainer.copy(alpha = 0.45f)
    else -> colors.elevatedVellum
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = cardBg,
    shadowElevation = 2.dp,
    modifier = Modifier
      .width(248.dp)
      .fillMaxHeight()
      .border(if (gateState == ServeGateState.ACTIVE_EMERALD) 2.dp else 1.2.dp, cardBorder, RoundedCornerShape(14.dp)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(8.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Row: CharacterMedallion + Name + Type Badge + Rewards + Reroll
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CharacterMedallion(
          characterId = order.characterId,
          emotion = when {
            gateState == ServeGateState.ACTIVE_EMERALD -> PortraitEmotion.HAPPY
            isEvidence -> PortraitEmotion.SUSPICIOUS
            else -> PortraitEmotion.NEUTRAL
          },
          size = 38.dp,
          isHighlighted = gateState == ServeGateState.ACTIVE_EMERALD,
        )

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = resolveCharacterDisplayName(order.characterId, strings),
              style = MaterialTheme.typography.titleSmall,
              fontSize = 12.sp,
              color = colors.espressoInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (isEvidence) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.plumHeirloom,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Image(
                    painter = painterResource(AssetRegistry.overlayDrawable("clue_pin")),
                    contentDescription = null,
                    modifier = Modifier.size(9.dp),
                  )
                  Text(
                    text = strings["orders.evidence_tag"],
                    style = ManorTextStyles.HudTimer,
                    fontSize = 8.5.sp,
                    color = Color.White,
                    maxLines = 1,
                  )
                }
              }
            } else if (isRush) {
              val rushSecs = ((order.remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.burnishedCopper,
              ) {
                Text(
                  text = strings.format("orders.rush_tag", "time" to strings.formatDuration(rushSecs)),
                  style = ManorTextStyles.HudTimer,
                  fontSize = 8.5.sp,
                  color = Color.White,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
              }
            }
          }

          // Reward chips
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            RewardInlineChip(iconKey = "icon_coin", text = "+${order.rewardCoins}")
            if (order.rewardStars > 0) {
              RewardInlineChip(iconKey = "icon_star", text = "+${order.rewardStars}")
            }
            if (order.rewardCardPackStars > 0) {
              Text(
                text = "🃏+${order.rewardCardPackStars}★",
                style = ManorTextStyles.HudTimer,
                color = colors.plumHeirloom,
              )
            }
          }
        }

        if (order.orderType == OrderType.NORMAL) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.agedParchment,
            modifier = Modifier
              .border(1.dp, colors.parchmentBorder, RoundedCornerShape(8.dp))
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onReroll),
          ) {
            Text(
              text = if (freeRerollsRemaining > 0) "↻" else "↻💎$extraRerollGemCost",
              style = ManorTextStyles.HudTimer,
              fontSize = 9.5.sp,
              color = colors.espressoInk,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
            )
          }
        }
      }

      // Bottom Row: Dish ItemSprite chips + 3-state SERVE button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          availabilities.forEach { (reqId, availability) ->
            val reqItem = catalog.findItem(reqId)
            OrderDishChip(
              item = reqItem,
              availability = availability,
              strings = strings,
              onClick = { onInspectItem(reqId) },
            )
          }
        }

        ServeGateButton(
          gateState = gateState,
          fulfilledCount = fulfilledCount,
          totalCount = totalCount,
          scale = serveScale,
          strings = strings,
          onClick = onServe,
        )
      }
    }
  }
}

@Composable
private fun OrderDishChip(
  item: ItemDef?,
  availability: ItemAvailability,
  strings: StringTable,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val ringColor = when (availability) {
    ItemAvailability.BOARD -> colors.emeraldServe
    ItemAvailability.PANTRY -> colors.royalSapphire
    ItemAvailability.MISSING -> colors.parchmentBorder
  }
  Box(
    modifier = Modifier
      .size(40.dp)
      .clip(RoundedCornerShape(9.dp))
      .clickable(onClick = onClick),
  ) {
    ItemSprite(
      item = item,
      showLevelBadge = false,
      compact = true,
      modifier = Modifier
        .fillMaxSize()
        .alpha(if (availability == ItemAvailability.MISSING) 0.58f else 1f)
        .border(1.5.dp, ringColor, RoundedCornerShape(9.dp)),
    )

    when (availability) {
      ItemAvailability.BOARD -> {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(13.dp)
            .clip(CircleShape)
            .background(colors.emeraldServe)
            .border(1.dp, Color.White, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "✓",
            color = Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 9.sp,
          )
        }
      }
      ItemAvailability.PANTRY -> {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(13.dp)
            .clip(CircleShape)
            .background(colors.royalSapphire)
            .border(1.dp, Color.White, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = locText(strings, "O", "P"),
            color = Color.White,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 8.sp,
          )
        }
      }
      ItemAvailability.MISSING -> {
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .size(12.dp)
            .clip(CircleShape)
            .background(colors.slateMystery.copy(alpha = 0.8f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "i",
            color = Color.White,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 8.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun ServeGateButton(
  gateState: ServeGateState,
  fulfilledCount: Int,
  totalCount: Int,
  scale: Float,
  strings: StringTable,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val containerColor = when (gateState) {
    ServeGateState.ACTIVE_EMERALD -> colors.emeraldServe
    ServeGateState.PARTIAL_PROGRESS -> colors.goldContainer
    ServeGateState.DISABLED_MUTED -> colors.disabledCta
  }
  val contentColor = when (gateState) {
    ServeGateState.ACTIVE_EMERALD -> Color.White
    ServeGateState.PARTIAL_PROGRESS -> colors.espressoInk
    ServeGateState.DISABLED_MUTED -> colors.umberMuted
  }
  val label = when (gateState) {
    ServeGateState.ACTIVE_EMERALD -> strings["board.serve"]
    ServeGateState.PARTIAL_PROGRESS -> "$fulfilledCount/$totalCount"
    ServeGateState.DISABLED_MUTED -> strings["board.serve"]
  }

  Button(
    onClick = onClick,
    enabled = gateState == ServeGateState.ACTIVE_EMERALD,
    colors = ButtonDefaults.buttonColors(
      containerColor = containerColor,
      contentColor = contentColor,
      disabledContainerColor = containerColor,
      disabledContentColor = contentColor,
    ),
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier
      .height(34.dp)
      .scale(scale)
      .then(
        if (gateState == ServeGateState.PARTIAL_PROGRESS) {
          Modifier.border(1.dp, colors.royalGold, RoundedCornerShape(10.dp))
        } else {
          Modifier
        },
      ),
  ) {
    Text(
      text = label,
      style = ManorTextStyles.ServeCta,
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
private fun RewardInlineChip(
  iconKey: String,
  text: String,
) {
  val colors = MaterialTheme.manorColors
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Image(
      painter = painterResource(AssetRegistry.overlayDrawable(iconKey)),
      contentDescription = null,
      modifier = Modifier.size(12.dp),
    )
    Text(
      text = text,
      style = ManorTextStyles.HudCounter,
      fontSize = 10.5.sp,
      color = colors.espressoInk,
      maxLines = 1,
    )
  }
}

@Composable
private fun MergeBoardGrid(
  state: ManorGameState,
  catalog: CatalogBundle,
  selectedTileIndex: Int?,
  neededItemIds: Set<String>,
  highlightedFamilyId: String?,
  lastMergeTileIndex: Int?,
  mergeCounter: Int,
  onSelectTile: (Int?) -> Unit,
  onTileTap: (Int) -> Unit,
  onOpenChest: (Int) -> Unit,
  onTileDragDrop: (Int, Int) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current

  var draggingIndex by remember { mutableStateOf<Int?>(null) }
  var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }
  var hoveredIndex by remember { mutableStateOf<Int?>(null) }

  val burstAnim = remember { Animatable(1f) }
  LaunchedEffect(mergeCounter) {
    if (mergeCounter > 0) {
      burstAnim.snapTo(0f)
      burstAnim.animateTo(1f, animationSpec = tween(durationMillis = 380))
    }
  }

  val activeSourceIdx = draggingIndex ?: selectedTileIndex
  val activeSourceTile = activeSourceIdx?.let { state.board.getOrNull(it) }
  val activeSourceItem = if (activeSourceTile != null && !activeSourceTile.isLocked && !activeSourceTile.isBubble) {
    activeSourceTile.itemId?.let { catalog.findItem(it) }
  } else {
    null
  }

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    val boardSide = minOf(maxWidth, maxHeight)
    BoxWithConstraints(
      modifier = Modifier
        .size(boardSide)
        .clip(RoundedCornerShape(18.dp))
        .background(colors.walnutTimber)
        .border(1.5.dp, colors.brassHairline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
        .padding(6.dp)
        .clip(RoundedCornerShape(13.dp))
        .background(colors.oakInlay)
        .padding(4.dp),
    ) {
    val cellWidth = maxWidth / ManorGameState.BOARD_COLS
    val cellHeight = maxHeight / ManorGameState.BOARD_ROWS
    val cellWidthPx = with(density) { cellWidth.toPx() }
    val cellHeightPx = with(density) { cellHeight.toPx() }

    Column(modifier = Modifier.fillMaxSize()) {
      for (row in 0 until ManorGameState.BOARD_ROWS) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
          for (col in 0 until ManorGameState.BOARD_COLS) {
            val index = row * ManorGameState.BOARD_COLS + col
            val tile = state.board.getOrNull(index) ?: BoardTileState(index = index)
            val item = tile.itemId?.let { catalog.findItem(it) }
            val genDef = item?.let { catalog.findGenerator(it.id) }
            val appTierDef = tile.appliance?.let { catalog.findApplianceTier(it.applianceItemId) }
              ?: item?.let { catalog.findApplianceTier(it.id) }

            val isSelected = selectedTileIndex == index
            val isBeingDragged = draggingIndex == index
            val isHovered = hoveredIndex == index && draggingIndex != null && draggingIndex != index

            val canMergeTarget = activeSourceIdx != null &&
              activeSourceIdx != index &&
              activeSourceItem != null &&
              tile.crateHitsRemaining == 0 &&
              !tile.isBubble &&
              item != null &&
              item.id == activeSourceItem.id &&
              activeSourceItem.nextItemId != null

            val canLoadApplianceTarget = activeSourceIdx != null &&
              activeSourceIdx != index &&
              activeSourceItem != null &&
              !tile.isLocked &&
              !tile.isBubble &&
              canIngredientLoadIntoAppliance(activeSourceItem.id, tile.appliance, catalog)

            val isLocatedHighlight = highlightedFamilyId != null &&
              genDef?.familyId == highlightedFamilyId

            val isCheckerLight = (row + col) % 2 == 0
            val cellBg = when {
              isHovered && canMergeTarget -> colors.emeraldContainer
              isHovered && canLoadApplianceTarget -> colors.goldContainer
              isHovered && !tile.isLocked && !tile.isBubble -> Color(0xFFFFECC8)
              isLocatedHighlight -> colors.sapphireContainer
              isCheckerLight -> colors.tileAlabaster
              else -> colors.tileSandstone
            }

            val isBursting = lastMergeTileIndex == index && burstAnim.value < 1f && mergeCounter > 0
            val scale by animateFloatAsState(
              targetValue = when {
                isBursting -> 1.12f
                (isHovered && (canMergeTarget || canLoadApplianceTarget)) || isSelected -> 1.05f
                else -> 1f
              },
              label = "boardTileScale",
            )

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .padding(1.5.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(cellBg)
                .then(
                  when {
                    canMergeTarget -> Modifier.border(
                      width = if (isHovered) 2.dp else 1.3.dp,
                      color = colors.emeraldServe,
                      shape = RoundedCornerShape(9.dp),
                    )
                    canLoadApplianceTarget -> Modifier.border(
                      width = if (isHovered) 2.dp else 1.3.dp,
                      color = colors.burnishedCopper,
                      shape = RoundedCornerShape(9.dp),
                    )
                    isLocatedHighlight -> Modifier.border(
                      width = 2.dp,
                      color = colors.royalSapphire,
                      shape = RoundedCornerShape(9.dp),
                    )
                    else -> Modifier
                  },
                )
                .clickable {
                  if (selectedTileIndex != null && selectedTileIndex != index && (canMergeTarget || canLoadApplianceTarget)) {
                    onTileDragDrop(selectedTileIndex, index)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  } else if (selectedTileIndex == index && !tile.isLocked && !tile.isBubble && item?.rewardKind == RewardKind.CHEST) {
                    onOpenChest(index)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  } else {
                    onSelectTile(index)
                    onTileTap(index)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                }
                .pointerInput(index, tile.itemId, tile.appliance, tile.crateHitsRemaining, tile.cobwebbed, tile.bubbleGemCost) {
                  val canDrag = (tile.itemId != null || tile.appliance != null) && !tile.isLocked && !tile.isBubble
                  if (!canDrag) return@pointerInput
                  detectDragGestures(
                    onDragStart = { startOffset ->
                      draggingIndex = index
                      dragPointerOffset = Offset(
                        x = col * cellWidthPx + startOffset.x,
                        y = row * cellHeightPx + startOffset.y,
                      )
                      hoveredIndex = index
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDrag = { change, dragAmount ->
                      change.consume()
                      dragPointerOffset += dragAmount
                      val targetCol = (dragPointerOffset.x / cellWidthPx)
                        .toInt()
                        .coerceIn(0, ManorGameState.BOARD_COLS - 1)
                      val targetRow = (dragPointerOffset.y / cellHeightPx)
                        .toInt()
                        .coerceIn(0, ManorGameState.BOARD_ROWS - 1)
                      hoveredIndex = targetRow * ManorGameState.BOARD_COLS + targetCol
                    },
                    onDragEnd = {
                      val from = draggingIndex
                      val to = hoveredIndex
                      draggingIndex = null
                      hoveredIndex = null
                      if (from != null && to != null && from != to) {
                        onTileDragDrop(from, to)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                      }
                    },
                    onDragCancel = {
                      draggingIndex = null
                      hoveredIndex = null
                    },
                  )
                },
              contentAlignment = Alignment.Center,
            ) {
              if ((item != null || tile.crateHitsRemaining > 0 || tile.appliance != null) && !isBeingDragged) {
                ItemSprite(
                  item = item,
                  tile = tile,
                  generatorDef = genDef,
                  applianceTierDef = appTierDef,
                  isSelected = isSelected,
                  isNeededForOrder = item?.id in neededItemIds,
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp)
                    .scale(scale),
                )
              }

              if (isBursting) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  val p = burstAnim.value
                  drawCircle(
                    color = colors.royalGold.copy(alpha = (1f - p) * 0.92f),
                    radius = size.minDimension * (0.24f + 0.48f * p),
                    style = Stroke(width = 3.dp.toPx()),
                  )
                }
              }
            }
          }
        }
      }
    }

    val activeDrag = draggingIndex
    if (activeDrag != null) {
      val dragTile = state.board.getOrNull(activeDrag)
      val dragItem = dragTile?.itemId?.let { catalog.findItem(it) }
      if (dragTile != null && (dragItem != null || dragTile.appliance != null)) {
        val dragAppTier = dragTile.appliance?.let { catalog.findApplianceTier(it.applianceItemId) }
        ItemSprite(
          item = dragItem,
          tile = dragTile,
          applianceTierDef = dragAppTier,
          isSelected = true,
          modifier = Modifier
            .zIndex(10f)
            .offset {
              IntOffset(
                x = (dragPointerOffset.x - cellWidthPx * 0.55f).roundToInt(),
                y = (dragPointerOffset.y - cellHeightPx * 0.55f).roundToInt(),
              )
            }
            .size(cellWidth * 1.1f, cellHeight * 1.1f)
            .scale(1.08f),
        )
      }
    }
    }
  }
}

@Composable
private fun EmergencyGraceTray(
  itemIds: List<String>,
  catalog: CatalogBundle,
  strings: StringTable,
  onRetrieveGraceItem: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.goldContainer,
    shadowElevation = 6.dp,
    modifier = modifier.border(1.5.dp, colors.royalGold, RoundedCornerShape(14.dp)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = strings["board.grace_tray"],
        style = MaterialTheme.typography.labelMedium,
        color = colors.espressoInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      itemIds.forEachIndexed { idx, id ->
        val item = catalog.findItem(id)
        ItemSprite(
          item = item,
          compact = true,
          modifier = Modifier
            .size(36.dp)
            .clickable { onRetrieveGraceItem(idx) },
        )
      }
    }
  }
}

@Composable
private fun DockUtilityButton(
  iconRes: Int,
  label: String,
  countText: String,
  hasAlert: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = colors.agedParchment,
    modifier = modifier
      .width(108.dp)
      .border(1.2.dp, if (hasAlert) colors.emeraldServe else colors.brassHairline, RoundedCornerShape(12.dp))
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
      Row(
        modifier = Modifier.align(Alignment.CenterStart),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Image(
          painter = painterResource(iconRes),
          contentDescription = label,
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(20.dp),
        )
        Column {
          Text(
            text = countText,
            style = ManorTextStyles.HudCounter,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            color = colors.espressoInk,
            maxLines = 1,
          )
          Text(
            text = label,
            style = ManorTextStyles.HudTimer,
            fontSize = 8.sp,
            lineHeight = 9.sp,
            color = colors.umberMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      if (hasAlert) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .size(9.dp)
            .clip(CircleShape)
            .background(colors.emeraldServe)
            .border(1.dp, Color.White, CircleShape),
        )
      }
    }
  }
}

@Composable
private fun SelectedTileInspector(
  state: ManorGameState,
  catalog: CatalogBundle,
  selectedTileIndex: Int?,
  strings: StringTable,
  onTileTap: (Int) -> Unit,
  onOpenReverseTrace: (String) -> Unit,
  onUnlockBubble: (Int) -> Unit,
  onPopBubble: (Int) -> Unit,
  onWatchRvBubble: (Int) -> Unit,
  onSkipGeneratorCooldown: (Int) -> Unit,
  onWatchRvGeneratorSkip: (Int) -> Unit,
  onStartApplianceCook: (Int) -> Unit,
  onInstantCookAppliance: (Int) -> Unit,
  onWatchRvApplianceSkip: (Int) -> Unit,
  onCollectApplianceDish: (Int) -> Unit,
  onEjectApplianceIngredient: (Int, Int) -> Unit,
  onStashToPantry: (Int) -> Unit,
  onStashToWorkshop: (Int) -> Unit,
  onSellTile: (Int) -> Unit,
  onOpenChest: (Int) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  val tile = selectedTileIndex?.let { state.board.getOrNull(it) }
  val item = tile?.itemId?.let { catalog.findItem(it) }
  var pendingConfirmSellIndex by remember(selectedTileIndex, item?.id) { mutableStateOf<Int?>(null) }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.elevatedVellum,
    shadowElevation = 2.dp,
    modifier = modifier.border(1.2.dp, colors.parchmentBorder, RoundedCornerShape(14.dp)),
  ) {
    if (tile == null || selectedTileIndex == null || (item == null && tile.crateHitsRemaining == 0 && tile.appliance == null)) {
      val freeCount = state.board.count { it.isEmpty }
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = locText(
            strings,
            "Katakni bosing yoki mos buyumlarni birlashtiring.",
            "Tap a tile or drag matching items together.",
          ),
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (freeCount < 2) colors.copperContainer else colors.agedParchment,
        ) {
          Text(
            text = "$freeCount/49",
            style = ManorTextStyles.HudTimer,
            color = if (freeCount < 2) colors.crimsonAlert else colors.espressoInk,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
          )
        }
      }
      return@Surface
    }

    if (tile.crateHitsRemaining > 0) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ItemSprite(item = item, tile = tile, modifier = Modifier.size(44.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${strings["board.sealed_crate"]} (${tile.crateHitsRemaining})",
            style = MaterialTheme.typography.titleSmall,
            color = colors.espressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = locText(
              strings,
              "Ochish uchun yonidagi katakda buyum birlashtiring.",
              "Merge on an adjacent tile to crack this crate open.",
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.umberMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      return@Surface
    }

    val appState = tile.appliance
    val genDef = item?.let { catalog.findGenerator(it.id) }
    val appTierDef = appState?.let { catalog.findApplianceTier(it.applianceItemId) }
      ?: item?.let { catalog.findApplianceTier(it.id) }

    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Box(
        modifier = Modifier
          .size(46.dp)
          .clickable(enabled = item != null) { item?.let { onOpenReverseTrace(it.id) } },
      ) {
        ItemSprite(
          item = item,
          tile = tile,
          generatorDef = genDef,
          applianceTierDef = appTierDef,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          val levelTag = if (item != null && item.maxLevel > 1) " (${item.level}/${item.maxLevel})" else ""
          Text(
            text = (item?.let { strings[it.nameKey] } ?: appState?.applianceId ?: "") + levelTag,
            style = MaterialTheme.typography.titleSmall,
            fontSize = 12.sp,
            color = colors.espressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (item != null) {
            Box(
              modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(colors.indigoContainer)
                .border(1.dp, colors.slateMystery.copy(alpha = 0.5f), CircleShape)
                .clickable { onOpenReverseTrace(item.id) },
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "i",
                style = ManorTextStyles.TileLevelBadge,
                fontSize = 10.sp,
                color = colors.slateMystery,
              )
            }
          }
        }

        if (appState != null) {
          ApplianceSlotInspectorRow(
            appState = appState,
            slotCount = appTierDef?.slotCount ?: 2,
            catalog = catalog,
            strings = strings,
            onEjectIngredient = { slotIdx -> onEjectApplianceIngredient(selectedTileIndex, slotIdx) },
          )
        } else {
          val subtitle = when {
            tile.cobwebbed -> strings["board.cobweb"]
            tile.isBubble -> strings["board.bubble"]
            item != null -> strings[item.descKey]
            else -> ""
          }
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.sp,
            color = colors.umberMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Contextual Actions Stack (2 compact rows max so Uzbek item names keep full width)
      Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.End,
      ) {
        when {
          tile.isBubble -> {
            InspectorActionPill(
              label = strings.format("board.unlock_bubble", "gems" to "💎${tile.bubbleGemCost}"),
              bgColor = colors.royalSapphire,
              textColor = Color.White,
              onClick = { onUnlockBubble(selectedTileIndex) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (tile.bubbleGemCost <= 25 && state.economy.totalDailyRvUsed < catalog.economyConfig.dailyRvCap) {
                InspectorActionPill(
                  label = strings["board.watch_rv"],
                  bgColor = colors.plumHeirloom,
                  textColor = Color.White,
                  onClick = { onWatchRvBubble(selectedTileIndex) },
                )
              }
              InspectorActionPill(
                label = strings["board.pop_bubble"],
                bgColor = colors.royalGold,
                textColor = colors.espressoInk,
                onClick = { onPopBubble(selectedTileIndex) },
              )
            }
          }

          tile.cobwebbed -> {
            // Cobwebbed tiles only unlock via matching merge
          }

          appState != null -> {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              when (appState.status) {
                ApplianceState.READY -> {
                  InspectorActionPill(
                    label = strings["board.collect"],
                    bgColor = colors.emeraldServe,
                    textColor = Color.White,
                    onClick = { onCollectApplianceDish(selectedTileIndex) },
                  )
                }
                ApplianceState.COOKING -> {
                  val remainSecs = ((appState.cookRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                  val skipGems = kotlin.math.max(1, ceil(remainSecs / 30.0).toInt())
                  InspectorActionPill(
                    label = "⚡💎$skipGems",
                    bgColor = colors.royalSapphire,
                    textColor = Color.White,
                    onClick = { onInstantCookAppliance(selectedTileIndex) },
                  )
                }
                ApplianceState.IDLE, ApplianceState.LOADING -> {
                  val matchedRecipe = catalog.matchRecipe(
                    applianceId = appState.applianceId,
                    applianceLevel = appState.level,
                    inputItemIds = appState.loadedInputIds,
                  )
                  if (matchedRecipe != null) {
                    InspectorActionPill(
                      label = strings["board.cook"],
                      bgColor = colors.emeraldServe,
                      textColor = Color.White,
                      onClick = { onStartApplianceCook(selectedTileIndex) },
                    )
                  }
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (appState.status == ApplianceState.COOKING) {
                val remainSecs = ((appState.cookRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                if (remainSecs <= 120 && state.economy.totalDailyRvUsed < catalog.economyConfig.dailyRvCap) {
                  InspectorActionPill(
                    label = strings["board.watch_rv"],
                    bgColor = colors.plumHeirloom,
                    textColor = Color.White,
                    onClick = { onWatchRvApplianceSkip(selectedTileIndex) },
                  )
                }
              }
              if (state.pantry.freeSlots > 0) {
                InspectorActionPill(
                  label = strings["board.stash"],
                  bgColor = colors.agedParchment,
                  textColor = colors.espressoInk,
                  onClick = { onStashToPantry(selectedTileIndex) },
                )
              }
            }
          }

          item != null -> {
            val isWorkshopEligible = (item.isGenerator || item.isAppliance) &&
              item.level <= 2 &&
              state.workshopDrawer.freeSlots > 0

            if (item.isGenerator) {
              if (tile.genCharges > 0) {
                InspectorActionPill(
                  label = "⚡1",
                  bgColor = colors.emeraldServe,
                  textColor = Color.White,
                  onClick = { onTileTap(selectedTileIndex) },
                )
              } else {
                val remainSecs = ((tile.genCooldownRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                val skipGems = kotlin.math.max(2, ceil(remainSecs / 180.0).toInt())
                InspectorActionPill(
                  label = strings.format("board.skip_cooldown", "gems" to "💎$skipGems"),
                  bgColor = colors.royalSapphire,
                  textColor = Color.White,
                  onClick = { onSkipGeneratorCooldown(selectedTileIndex) },
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (tile.genCharges == 0 && state.economy.totalDailyRvUsed < catalog.economyConfig.dailyRvCap) {
                  InspectorActionPill(
                    label = strings["board.watch_rv"],
                    bgColor = colors.plumHeirloom,
                    textColor = Color.White,
                    onClick = { onWatchRvGeneratorSkip(selectedTileIndex) },
                  )
                }
                if (isWorkshopEligible) {
                  InspectorActionPill(
                    label = "🔧",
                    bgColor = colors.agedParchment,
                    textColor = colors.espressoInk,
                    onClick = { onStashToWorkshop(selectedTileIndex) },
                  )
                }
              }
            } else if (item.isCollectibleReward) {
              InspectorActionPill(
                label = strings["board.collect"],
                bgColor = colors.royalGold,
                textColor = colors.espressoInk,
                onClick = { onTileTap(selectedTileIndex) },
              )
            } else {
              if (item.rewardKind == RewardKind.CHEST) {
                InspectorActionPill(
                  label = locText(strings, "Ochish", "Open"),
                  bgColor = colors.emeraldServe,
                  textColor = Color.White,
                  onClick = { onOpenChest(selectedTileIndex) },
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!item.isPassiveSpawner && state.pantry.freeSlots > 0) {
                  InspectorActionPill(
                    label = strings["board.stash"],
                    bgColor = colors.agedParchment,
                    textColor = colors.espressoInk,
                    onClick = { onStashToPantry(selectedTileIndex) },
                  )
                }
                if (item.isSellable) {
                  val needsConfirm = item.level >= 5
                  val isConfirming = pendingConfirmSellIndex == selectedTileIndex
                  InspectorActionPill(
                    label = if (isConfirming) {
                      strings.format("board.confirm_sell", "coins" to item.sellValue)
                    } else {
                      "+${item.sellValue}🪙"
                    },
                    bgColor = if (isConfirming) colors.crimsonAlert else colors.burnishedCopper,
                    textColor = Color.White,
                    onClick = {
                      if (needsConfirm && !isConfirming) {
                        pendingConfirmSellIndex = selectedTileIndex
                      } else {
                        pendingConfirmSellIndex = null
                        onSellTile(selectedTileIndex)
                      }
                    },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ApplianceSlotInspectorRow(
  appState: ApplianceSlotState,
  slotCount: Int,
  catalog: CatalogBundle,
  strings: StringTable,
  onEjectIngredient: (Int) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    for (idx in 0 until slotCount.coerceIn(2, 4)) {
      val inputId = appState.loadedInputIds.getOrNull(idx)
      val inputItem = inputId?.let { catalog.findItem(it) }
      val canEject = inputItem != null &&
        (appState.status == ApplianceState.IDLE || appState.status == ApplianceState.LOADING)
      Box(
        modifier = Modifier
          .size(22.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(colors.agedParchment)
          .border(1.dp, colors.burnishedCopper.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
          .clickable(enabled = canEject) { onEjectIngredient(idx) },
        contentAlignment = Alignment.Center,
      ) {
        if (inputItem != null) {
          ItemSprite(
            item = inputItem,
            showLevelBadge = false,
            compact = true,
            modifier = Modifier.fillMaxSize().padding(1.dp),
          )
        } else {
          Text(
            text = "+",
            fontSize = 10.sp,
            color = colors.umberMuted,
          )
        }
      }
    }

    val statusText = when (appState.status) {
      ApplianceState.COOKING -> {
        val secs = ((appState.cookRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
        strings.formatDuration(secs)
      }
      ApplianceState.READY -> strings["pantry.appliance_ready"]
      else -> strings.format(
        "appliance.loading",
        "loaded" to appState.loadedInputIds.size,
        "capacity" to slotCount,
      )
    }
    Text(
      text = statusText,
      style = ManorTextStyles.HudTimer,
      fontSize = 9.5.sp,
      color = if (appState.status == ApplianceState.READY) colors.emeraldServe else colors.umberMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun InspectorActionPill(
  label: String,
  bgColor: Color,
  textColor: Color,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(9.dp),
    color = bgColor,
    modifier = Modifier
      .height(27.dp)
      .clip(RoundedCornerShape(9.dp))
      .clickable(onClick = onClick),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 7.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = ManorTextStyles.ServeCta,
        fontSize = 10.sp,
        color = textColor,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun ReverseTraceDialog(
  itemId: String,
  catalog: CatalogBundle,
  strings: StringTable,
  onLocateGenerator: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val trace = remember(itemId) { catalog.reverseTrace(itemId) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = colors.elevatedVellum,
      modifier = Modifier.border(2.dp, colors.walnutTimber, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings["appliance.reverse_trace_title"],
          style = MaterialTheme.typography.titleLarge,
          color = colors.espressoInk,
        )

        if (trace != null) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ItemSprite(item = trace.targetItem, modifier = Modifier.size(52.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings[trace.targetItem.nameKey],
                style = MaterialTheme.typography.titleMedium,
                color = colors.espressoInk,
              )
              Text(
                text = strings[trace.targetItem.descKey],
                style = MaterialTheme.typography.bodySmall,
                color = colors.umberMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          if (trace.sourceGenerators.isNotEmpty()) {
            Text(
              text = locText(strings, "Asosiy Generatorlar:", "Source Generators:"),
              style = MaterialTheme.typography.labelLarge,
              color = colors.espressoInk,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(trace.sourceGenerators, key = { it.itemId }) { genDef ->
                val genItem = catalog.findItem(genDef.itemId)
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = colors.agedParchment,
                  modifier = Modifier
                    .border(1.dp, colors.brassHairline, RoundedCornerShape(10.dp))
                    .clickable { onLocateGenerator(genDef.familyId) },
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    ItemSprite(item = genItem, compact = true, modifier = Modifier.size(32.dp))
                    Column {
                      Text(
                        text = genItem?.let { strings[it.nameKey] } ?: genDef.familyId,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.espressoInk,
                        maxLines = 1,
                      )
                      Text(
                        text = locText(strings, "Topish", "Locate"),
                        style = ManorTextStyles.HudTimer,
                        color = colors.royalSapphire,
                      )
                    }
                  }
                }
              }
            }
          }

          val recipe = trace.recipe
          val appliance = trace.appliance
          if (recipe != null && appliance != null) {
            Text(
              text = locText(strings, "Oshxona Retsepti:", "Kitchen Formula:"),
              style = MaterialTheme.typography.labelLarge,
              color = colors.espressoInk,
            )
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = colors.copperContainer.copy(alpha = 0.55f),
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.burnishedCopper.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  val tierItem = appliance.tier(recipe.minApplianceLevel)?.itemId?.let { catalog.findItem(it) }
                  ItemSprite(item = tierItem, compact = true, modifier = Modifier.size(32.dp))
                  Text(
                    text = "${strings[appliance.nameKey]} (Lv${recipe.minApplianceLevel}+ • ${strings.formatDuration(recipe.cookDurationSec)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.espressoInk,
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  recipe.inputItemIds.forEach { inputId ->
                    val inputDef = catalog.findItem(inputId)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                      ItemSprite(item = inputDef, compact = true, modifier = Modifier.size(34.dp))
                      Text(
                        text = inputDef?.let { "Lv${it.level}" } ?: "",
                        style = ManorTextStyles.HudTimer,
                        color = colors.umberMuted,
                      )
                    }
                  }
                  Text(text = "→", style = MaterialTheme.typography.titleMedium, color = colors.espressoInk)
                  ItemSprite(item = trace.targetItem, compact = true, modifier = Modifier.size(36.dp))
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text(text = locText(strings, "Yopish", "Close"))
          }
        }
      }
    }
  }
}

@Composable
private fun RoyalPantryModal(
  state: ManorGameState,
  catalog: CatalogBundle,
  strings: StringTable,
  onRetrieveFromPantry: (Int) -> Unit,
  onExpandPantrySlot: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val pantry = state.pantry
  val startSlots = catalog.economyConfig.pantryStartSlots
  val maxSlots = catalog.economyConfig.pantryMaxSlots
  val canExpandMore = pantry.unlockedPermanentSlots < maxSlots
  val costIdx = (pantry.unlockedPermanentSlots - startSlots).coerceAtLeast(0)
  val nextSlotGemCost = catalog.economyConfig.pantrySlotGemCosts.getOrNull(costIdx)

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = colors.elevatedVellum,
      modifier = Modifier.border(2.dp, colors.walnutTimber, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.format(
            "pantry.title",
            "used" to pantry.entries.size,
            "cap" to pantry.totalCapacity,
          ),
          style = MaterialTheme.typography.titleLarge,
          color = colors.espressoInk,
        )
        Text(
          text = locText(
            strings,
            "Saqlangan buyum yoki pishirayotgan jihozni doskaga qaytarish uchun bosing.",
            "Tap a stored item or active appliance to place it back on the board.",
          ),
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
        )

        val slotIndices = (0 until pantry.totalCapacity).toList()
        LazyVerticalGrid(
          columns = GridCells.Fixed(5),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 280.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          itemsIndexed(slotIndices) { _, slotIndex ->
            val entry = pantry.entries.firstOrNull { it.slotIndex == slotIndex }
              ?: pantry.entries.getOrNull(slotIndex)
            val entryItem = entry?.itemId?.let { catalog.findItem(it) }
            val appTier = entry?.applianceState?.let { catalog.findApplianceTier(it.applianceItemId) }

            Box(
              modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.agedParchment)
                .border(1.dp, colors.parchmentBorder, RoundedCornerShape(10.dp))
                .clickable(enabled = entry != null) {
                  entry?.let { onRetrieveFromPantry(it.slotIndex) }
                },
              contentAlignment = Alignment.Center,
            ) {
              if (entry != null && entryItem != null) {
                ItemSprite(
                  item = entryItem,
                  applianceState = entry.applianceState,
                  applianceTierDef = appTier,
                  compact = true,
                  modifier = Modifier.fillMaxSize().padding(2.dp),
                )
              } else {
                Text(
                  text = "+",
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.umberMuted.copy(alpha = 0.55f),
                )
              }
            }
          }
        }

        if (canExpandMore && nextSlotGemCost != null) {
          Button(
            onClick = onExpandPantrySlot,
            colors = ButtonDefaults.buttonColors(containerColor = colors.royalSapphire),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings.format("pantry.expand", "gems" to "💎$nextSlotGemCost"),
              style = ManorTextStyles.ServeCta,
              color = Color.White,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text(text = locText(strings, "Yopish", "Close"))
          }
        }
      }
    }
  }
}

@Composable
private fun WorkshopDrawerModal(
  state: ManorGameState,
  catalog: CatalogBundle,
  selectedTileIndex: Int?,
  strings: StringTable,
  onStashToWorkshop: (Int) -> Unit,
  onRetrieveWorkshopPart: (Int) -> Unit,
  onMergeWorkshopParts: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val drawer = state.workshopDrawer
  val mergeablePartIds = remember(drawer.partItemIds) {
    drawer.partItemIds
      .groupingBy { it }
      .eachCount()
      .filter { (id, count) -> count >= 2 && catalog.findItem(id)?.nextItemId != null }
      .keys
      .toList()
  }

  val selectedTile = selectedTileIndex?.let { state.board.getOrNull(it) }
  val selectedPart = selectedTile?.itemId?.let { catalog.findItem(it) }
  val canStashSelected = selectedTileIndex != null &&
    selectedTile != null &&
    !selectedTile.isLocked &&
    !selectedTile.isBubble &&
    selectedPart != null &&
    (selectedPart.isGenerator || selectedPart.isAppliance) &&
    selectedPart.level <= 2 &&
    drawer.freeSlots > 0

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = colors.elevatedVellum,
      modifier = Modifier.border(2.dp, colors.walnutTimber, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = strings.format(
            "workshop.title",
            "used" to drawer.partItemIds.size,
            "cap" to drawer.capacity,
          ),
          style = MaterialTheme.typography.titleLarge,
          color = colors.espressoInk,
        )
        Text(
          text = locText(
            strings,
            "1–2 darajali generator qismlarini bepul saqlang va birlashtiring.\nQismlar har 5 ta buyurtma sandigʻi, Daraja oshishi (Lv2, Lv4, Lv5...), Qasr vazifalari va Festivaldan tushadi.",
            "Store unmerged Lv1–2 generator & appliance parts for free and merge pairs directly.\nEarn new parts from every 5th Order Chest, Level-Up Rewards, Castle Tasks & Festivals.",
          ),
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
        )

        if (mergeablePartIds.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            mergeablePartIds.forEach { partId ->
              val partDef = catalog.findItem(partId)
              Button(
                onClick = { onMergeWorkshopParts(partId) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(
                  text = "${strings["workshop.merge_ready"]} (${partDef?.let { strings[it.nameKey] } ?: partId})",
                  style = ManorTextStyles.ServeCta,
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        val slotIndices = (0 until drawer.capacity).toList()
        LazyVerticalGrid(
          columns = GridCells.Fixed(4),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 230.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          itemsIndexed(slotIndices) { _, idx ->
            val partId = drawer.partItemIds.getOrNull(idx)
            val partItem = partId?.let { catalog.findItem(it) }
            val isPairReady = partId != null && partId in mergeablePartIds
            Box(
              modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isPairReady) colors.emeraldContainer else colors.agedParchment)
                .border(
                  width = if (isPairReady) 1.5.dp else 1.dp,
                  color = if (isPairReady) colors.emeraldServe else colors.parchmentBorder,
                  shape = RoundedCornerShape(10.dp),
                )
                .clickable(enabled = partItem != null) { onRetrieveWorkshopPart(idx) },
              contentAlignment = Alignment.Center,
            ) {
              if (partItem != null) {
                ItemSprite(
                  item = partItem,
                  compact = true,
                  modifier = Modifier.fillMaxSize().padding(3.dp),
                )
              } else {
                Text(
                  text = "+",
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.umberMuted.copy(alpha = 0.55f),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (canStashSelected && selectedTileIndex != null) {
            Button(
              onClick = { onStashToWorkshop(selectedTileIndex) },
              colors = ButtonDefaults.buttonColors(containerColor = colors.royalGold),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = strings["board.stash"],
                style = ManorTextStyles.ServeCta,
                color = colors.espressoInk,
              )
            }
          } else {
            Spacer(modifier = Modifier.width(1.dp))
          }
          TextButton(onClick = onDismiss) {
            Text(text = locText(strings, "Yopish", "Close"))
          }
        }
      }
    }
  }
}

private fun canIngredientLoadIntoAppliance(
  ingredientId: String,
  appliance: ApplianceSlotState?,
  catalog: CatalogBundle,
): Boolean {
  if (appliance == null) return false
  if (appliance.status != ApplianceState.IDLE && appliance.status != ApplianceState.LOADING) return false
  val tier = catalog.findApplianceTier(appliance.applianceItemId) ?: return false
  if (appliance.loadedInputIds.size >= tier.slotCount) return false
  val nextInputs = appliance.loadedInputIds + ingredientId
  return catalog.recipes.any { recipe ->
    recipe.applianceId == appliance.applianceId &&
      recipe.minApplianceLevel <= appliance.level &&
      containsAllMultiset(recipe.inputItemIds, nextInputs)
  }
}

private fun containsAllMultiset(
  recipeInputs: List<String>,
  candidateSubset: List<String>,
): Boolean {
  if (candidateSubset.size > recipeInputs.size) return false
  val available = recipeInputs.groupingBy { it }.eachCount().toMutableMap()
  for (id in candidateSubset) {
    val count = available[id] ?: 0
    if (count <= 0) return false
    available[id] = count - 1
  }
  return true
}

private fun resolveCharacterDisplayName(characterId: String, strings: StringTable): String {
  val shortId = characterId.removePrefix("char_").lowercase()
  val key = "characters.$shortId.name"
  if (strings.contains(key)) return strings[key]
  return shortId.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun formatBannerEvent(
  event: BannerEvent,
  catalog: CatalogBundle,
  strings: StringTable,
): String = when (event) {
  is BannerEvent.CrateCracked -> {
    val itemName = catalog.findItem(event.resultItemId)?.let { strings[it.nameKey] } ?: event.resultItemId
    strings.plural("banner.crate_cracked", event.count, "itemName" to itemName)
  }
  is BannerEvent.MergedItem -> {
    val itemName = catalog.findItem(event.resultItemId)?.let { strings[it.nameKey] } ?: event.resultItemId
    val key = if (event.isDiscovery) "banner.merged_discovery" else "banner.merged"
    strings.format(key, "itemName" to itemName)
  }
  is BannerEvent.DishCooked -> {
    val itemName = catalog.findItem(event.dishItemId)?.let { strings[it.nameKey] } ?: event.dishItemId
    strings.format("banner.dish_cooked", "itemName" to itemName)
  }
  is BannerEvent.OrderDelivered -> strings.format("banner.order_delivered", "coins" to event.rewardCoins)
  is BannerEvent.TaskCompleted -> {
    val taskTitle = catalog.tasksById[event.taskId]?.let { strings[it.titleKey] } ?: event.taskId
    strings.format("banner.task_completed", "taskTitle" to taskTitle)
  }
  is BannerEvent.CluePinned -> {
    val clueTitle = catalog.cluesById[event.clueId]?.let { strings[it.titleKey] } ?: event.clueId
    strings.format("banner.clue_pinned", "clueTitle" to clueTitle)
  }
  is BannerEvent.InsufficientEnergy -> locText(
    strings,
    "Quvvat yetarli emas! Quvvatni toʻldiring.",
    "Not enough Energy! Refill to continue.",
  )
  is BannerEvent.InsufficientCurrency -> locText(
    strings,
    "Mablagʻ yetarli emas (${event.needed}).",
    "Insufficient currency (${event.needed} needed).",
  )
  is BannerEvent.BoardFullRescue -> strings["banner.board_rescue"]
  is BannerEvent.V2Migrated -> strings["banner.v2_migrated"]
}

private fun locText(strings: StringTable, uz: String, en: String): String =
  if (strings.language == AppLanguage.UZ) uz else en
