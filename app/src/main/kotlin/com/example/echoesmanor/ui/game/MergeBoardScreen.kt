package com.example.echoesmanor.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.echoesmanor.game.AppLanguage
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.game.GameEngine
import com.example.echoesmanor.game.GameState
import com.example.echoesmanor.game.LocalizedText
import com.example.echoesmanor.game.StoryOrder
import com.example.echoesmanor.ui.theme.AmberGold
import com.example.echoesmanor.ui.theme.BoardWoodFrame
import com.example.echoesmanor.ui.theme.BoardWoodInner
import com.example.echoesmanor.ui.theme.ForestPrimary
import com.example.echoesmanor.ui.theme.InkDark
import com.example.echoesmanor.ui.theme.InkMuted
import com.example.echoesmanor.ui.theme.IvorySurface
import com.example.echoesmanor.ui.theme.SandSurface
import com.example.echoesmanor.ui.theme.TerracottaAccent
import com.example.echoesmanor.ui.theme.TileDark
import com.example.echoesmanor.ui.theme.TileLight
import kotlin.math.roundToInt

@Composable
fun MergeBoardScreen(
  state: GameState,
  onTileTap: (Int) -> Unit,
  onTileDragDrop: (Int, Int) -> Unit,
  onDeliverOrder: (String) -> Unit,
  onUnlockBubble: (Int) -> Unit,
  onPopBubbleToCoin: (Int) -> Unit,
  onStashSelected: () -> Unit,
  onRetrieveFromBackpack: (Int) -> Unit,
  onSellSelected: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.language
  var showBackpack by remember { mutableStateOf(false) }

  val neededItemIds = remember(state.activeOrders) {
    state.activeOrders.flatMap { it.requiredItemIds }.toSet()
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    OrdersCarousel(
      state = state,
      onDeliverOrder = onDeliverOrder,
    )

    AnimatedVisibility(
      visible = state.lastBanner != null,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      state.lastBanner?.let { banner ->
        Surface(
          color = SandSurface,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = banner.get(lang),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentAlignment = Alignment.Center,
    ) {
      MergeGrid(
        state = state,
        neededItemIds = neededItemIds,
        onTileTap = onTileTap,
        onTileDragDrop = onTileDragDrop,
      )
    }

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Backpack Button (Microfun/Happibits storage bag!)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFEEE0C9),
        modifier = Modifier
          .border(1.5.dp, Color(0xFFB5936B), RoundedCornerShape(14.dp))
          .clickable { showBackpack = true },
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(text = "🎒", fontSize = 18.sp)
          Text(
            text = "${state.backpack.size}/${GameState.BACKPACK_CAPACITY}",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = InkDark,
          )
        }
      }

      SelectedTileInspector(
        state = state,
        onPrimaryAction = { state.selectedTileIndex?.let(onTileTap) },
        onUnlockBubble = { state.selectedTileIndex?.let(onUnlockBubble) },
        onPopBubble = { state.selectedTileIndex?.let(onPopBubbleToCoin) },
        onStashSelected = onStashSelected,
        onSellSelected = onSellSelected,
        modifier = Modifier.weight(1f),
      )
    }
  }

  if (showBackpack) {
    BackpackDialog(
      state = state,
      onRetrieve = onRetrieveFromBackpack,
      onDismiss = { showBackpack = false },
    )
  }
}

@Composable
private fun OrdersCarousel(
  state: GameState,
  onDeliverOrder: (String) -> Unit,
) {
  val lang = state.language
  val availableCounts = remember(state.tiles) {
    state.tiles
      .asSequence()
      .filter { !it.isLocked && !it.isBubble && it.itemId != null }
      .groupingBy { it.itemId!! }
      .eachCount()
  }

  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(vertical = 2.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    items(state.activeOrders, key = { it.id }) { order ->
      OrderCard(
        order = order,
        lang = lang,
        availableCounts = availableCounts,
        canDeliver = GameEngine.canFulfillOrder(state, order),
        onDeliver = { onDeliverOrder(order.id) },
      )
    }
  }
}

@Composable
private fun OrderCard(
  order: StoryOrder,
  lang: AppLanguage,
  availableCounts: Map<String, Int>,
  canDeliver: Boolean,
  onDeliver: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (canDeliver) Color(0xFFE7F7EC) else IvorySurface,
    tonalElevation = 2.dp,
    shadowElevation = 2.dp,
    modifier = Modifier
      .width(222.dp)
      .border(
        width = if (canDeliver) 1.5.dp else 1.dp,
        color = if (canDeliver) ForestPrimary else Color(0xFFDDCFB8),
        shape = RoundedCornerShape(14.dp),
      ),
  ) {
    Column(
      modifier = Modifier.padding(9.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        CharacterAvatar(characterId = order.characterId, size = 32.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = order.characterName.get(lang),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val gemTag = if (order.rewardGems > 0) "  +${order.rewardGems}💎" else ""
          Text(
            text = "+${order.rewardCoins}🪙  +${order.rewardStars}⭐$gemTag",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = AmberGold,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          val remaining = availableCounts.toMutableMap()
          order.requiredItemIds.forEach { reqId ->
            val have = (remaining[reqId] ?: 0) > 0
            if (have) remaining[reqId] = (remaining[reqId] ?: 1) - 1
            MiniItemChip(item = GameCatalog.item(reqId), fulfilled = have)
          }
        }

        if (canDeliver) {
          Button(
            onClick = onDeliver,
            colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.height(30.dp),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = LocalizedText("Berish!", "Serve!").get(lang),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MergeGrid(
  state: GameState,
  neededItemIds: Set<String>,
  onTileTap: (Int) -> Unit,
  onTileDragDrop: (Int, Int) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val density = LocalDensity.current
  var draggingIndex by remember { mutableStateOf<Int?>(null) }
  var dragPointerOffset by remember { mutableStateOf(Offset.Zero) }
  var hoveredIndex by remember { mutableStateOf<Int?>(null) }

  // Merge burst animation driven by mergeCounter
  val burstAnim = remember { Animatable(0f) }
  LaunchedEffect(state.mergeCounter) {
    if (state.mergeCounter > 0) {
      burstAnim.snapTo(0f)
      burstAnim.animateTo(1f, animationSpec = tween(durationMillis = 360))
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(GameState.BOARD_COLS.toFloat() / GameState.BOARD_ROWS.toFloat())
      .clip(RoundedCornerShape(16.dp))
      .background(BoardWoodFrame)
      .padding(6.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(BoardWoodInner)
      .padding(4.dp),
  ) {
    val cellWidth = maxWidth / GameState.BOARD_COLS
    val cellHeight = maxHeight / GameState.BOARD_ROWS
    val cellWidthPx = with(density) { cellWidth.toPx() }
    val cellHeightPx = with(density) { cellHeight.toPx() }

    Column(modifier = Modifier.fillMaxSize()) {
      for (row in 0 until GameState.BOARD_ROWS) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
          for (col in 0 until GameState.BOARD_COLS) {
            val index = row * GameState.BOARD_COLS + col
            val tile = state.tiles[index]
            val item = GameCatalog.findItemOrNull(tile.itemId)
            val isSelected = state.selectedTileIndex == index
            val isHovered = hoveredIndex == index && draggingIndex != null && draggingIndex != index
            val isBeingDragged = draggingIndex == index

            val draggedDef = draggingIndex?.let { GameCatalog.findItemOrNull(state.tiles[it].itemId) }
            val isMergeTarget = isHovered &&
              !tile.sealedCrate &&
              !tile.isBubble &&
              draggedDef != null &&
              item != null &&
              draggedDef.id == item.id &&
              draggedDef.nextItemId != null

            val isCheckerLight = (row + col) % 2 == 0
            val cellBg = when {
              isMergeTarget -> Color(0xFFA7E8BC)
              isHovered && !tile.isLocked && !tile.isBubble -> Color(0xFFFFE4A8)
              isCheckerLight -> TileLight
              else -> TileDark
            }

            val isBursting = state.lastMergeTileIndex == index && burstAnim.value < 1f && state.mergeCounter > 0
            val scale by animateFloatAsState(
              targetValue = when {
                isBursting -> 1.12f
                isSelected || isMergeTarget -> 1.05f
                else -> 1f
              },
              label = "tileScale",
            )

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .padding(2.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(cellBg)
                .clickable { onTileTap(index) }
                .pointerInput(index, tile.itemId, tile.isLocked, tile.isBubble) {
                  if (tile.itemId == null || tile.isLocked || tile.isBubble) return@pointerInput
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
                        .coerceIn(0, GameState.BOARD_COLS - 1)
                      val targetRow = (dragPointerOffset.y / cellHeightPx)
                        .toInt()
                        .coerceIn(0, GameState.BOARD_ROWS - 1)
                      hoveredIndex = targetRow * GameState.BOARD_COLS + targetCol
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
              when {
                tile.sealedCrate -> {
                  SealedCrateToken(
                    isSelected = isSelected,
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(2.dp),
                  )
                }
                item != null && !isBeingDragged -> {
                  ItemToken(
                    item = item,
                    cobwebbed = tile.cobwebbed,
                    bubbleGemCost = tile.bubbleGemCost,
                    isSelected = isSelected,
                    isNeededForOrder = item.id in neededItemIds,
                    modifier = Modifier
                      .fillMaxSize()
                      .padding(2.dp)
                      .scale(scale),
                  )
                }
              }

              if (isBursting) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  val p = burstAnim.value
                  drawCircle(
                    color = Color(0xFFFFD54F).copy(alpha = (1f - p) * 0.9f),
                    radius = size.minDimension * (0.25f + 0.45f * p),
                    style = Stroke(width = 3.dp.toPx()),
                  )
                }
              }
            }
          }
        }
      }
    }

    val activeDragIdx = draggingIndex
    if (activeDragIdx != null) {
      val draggedItem = GameCatalog.findItemOrNull(state.tiles[activeDragIdx].itemId)
      if (draggedItem != null) {
        ItemToken(
          item = draggedItem,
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

@Composable
private fun SelectedTileInspector(
  state: GameState,
  onPrimaryAction: () -> Unit,
  onUnlockBubble: () -> Unit,
  onPopBubble: () -> Unit,
  onStashSelected: () -> Unit,
  onSellSelected: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.language
  val selectedTile = state.selectedTileIndex?.let { state.tiles.getOrNull(it) }
  val selectedItem = GameCatalog.findItemOrNull(selectedTile?.itemId)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = IvorySurface,
    tonalElevation = 2.dp,
    modifier = modifier.border(1.dp, Color(0xFFDDCFB8), RoundedCornerShape(14.dp)),
  ) {
    if (selectedTile == null || (selectedItem == null && !selectedTile.sealedCrate)) {
      Box(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        Text(
          text = LocalizedText(
            "💡 Qutini 2x bosing va bir xil taomlarni birlashtiring!",
            "💡 Double-tap a generator & drag matching dishes together!",
          ).get(lang),
          fontSize = 11.5.sp,
          color = InkMuted,
          maxLines = 2,
        )
      }
    } else if (selectedTile.sealedCrate) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SealedCrateToken(modifier = Modifier.size(38.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = LocalizedText("Muhrlangan quti", "Sealed Crate").get(lang),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = InkDark,
          )
          Text(
            text = LocalizedText(
              "Yonidagi katakda birlashtirsangiz ochiladi!",
              "Merge next to this crate to crack it open!",
            ).get(lang),
            fontSize = 11.sp,
            color = InkMuted,
          )
        }
      }
    } else if (selectedItem != null) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ItemToken(
          item = selectedItem,
          cobwebbed = selectedTile.cobwebbed,
          bubbleGemCost = selectedTile.bubbleGemCost,
          modifier = Modifier.size(40.dp),
        )

        Column(modifier = Modifier.weight(1f)) {
          val levelTag = if (selectedItem.maxLevel > 1) {
            " (${selectedItem.level}/${selectedItem.maxLevel})"
          } else {
            ""
          }
          Text(
            text = selectedItem.name.get(lang) + levelTag,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = when {
              selectedTile.cobwebbed -> LocalizedText(
                "To'r! Ustiga mos buyum sudrang.",
                "Cobweb! Merge matching item onto it.",
              ).get(lang)
              selectedTile.isBubble -> LocalizedText(
                "Bonus pufakcha! Olmos bilan oching yoki tangaga aylantiring.",
                "Bonus bubble! Unlock with gems or pop for coins.",
              ).get(lang)
              else -> selectedItem.description.get(lang)
            },
            fontSize = 10.5.sp,
            color = InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (selectedTile.isBubble) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
              onClick = onUnlockBubble,
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F82D6)),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(text = "💎${selectedTile.bubbleGemCost}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Button(
              onClick = onPopBubble,
              colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
              contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(text = "🪙", fontSize = 12.sp)
            }
          }
        } else if (!selectedTile.cobwebbed) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (!selectedItem.isGenerator) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = SandSurface,
                modifier = Modifier
                  .border(1.dp, Color(0xFFB5936B), RoundedCornerShape(8.dp))
                  .clickable { onStashSelected() },
              ) {
                Text(
                  text = "🎒",
                  fontSize = 14.sp,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                )
              }
            }
            when {
              selectedItem.isGenerator -> {
                Button(
                  onClick = onPrimaryAction,
                  colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                  contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = LocalizedText("Chiqar ⚡", "Spawn ⚡").get(lang),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              selectedItem.isCollectibleReward -> {
                Button(
                  onClick = onPrimaryAction,
                  colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                  contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = LocalizedText("Yig'ish", "Collect").get(lang),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkDark,
                  )
                }
              }
              selectedItem.sellValue > 0 -> {
                Button(
                  onClick = onSellSelected,
                  colors = ButtonDefaults.buttonColors(containerColor = TerracottaAccent),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(8.dp),
                ) {
                  Text(
                    text = "+${selectedItem.sellValue}🪙",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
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
private fun BackpackDialog(
  state: GameState,
  onRetrieve: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val lang = state.language
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = IvorySurface,
      modifier = Modifier.border(2.dp, BoardWoodFrame, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = LocalizedText(
            "🎒 Zaxira sumkasi (${state.backpack.size}/${GameState.BACKPACK_CAPACITY})",
            "🎒 Storage Backpack (${state.backpack.size}/${GameState.BACKPACK_CAPACITY})",
          ).get(lang),
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp,
          color = InkDark,
        )
        Text(
          text = LocalizedText(
            "Doskaga qaytarish uchun buyumni bosing.",
            "Tap a stored item to place it back onto the board.",
          ).get(lang),
          fontSize = 12.sp,
          color = InkMuted,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          for (slot in 0 until GameState.BACKPACK_CAPACITY) {
            val itemId = state.backpack.getOrNull(slot)
            val item = GameCatalog.findItemOrNull(itemId)
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(SandSurface)
                .border(1.dp, Color(0xFFCCB899), RoundedCornerShape(10.dp))
                .clickable(enabled = item != null) { onRetrieve(slot) },
              contentAlignment = Alignment.Center,
            ) {
              if (item != null) {
                ItemToken(item = item, modifier = Modifier.fillMaxSize().padding(3.dp))
              } else {
                Text(text = "+", color = InkMuted, fontSize = 14.sp)
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text(LocalizedText("Yopish", "Close").get(lang))
          }
        }
      }
    }
  }
}
