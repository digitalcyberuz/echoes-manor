package com.example.echoesmanor.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
  onSellSelected: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.language
  val neededItemIds = remember(state.activeOrders) {
    state.activeOrders.flatMap { it.requiredItemIds }.toSet()
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Active Orders Carousel
    OrdersCarousel(
      state = state,
      onDeliverOrder = onDeliverOrder,
    )

    // Event Banner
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
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }

    // 7x6 Interactive Merge Grid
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

    // Bottom Inspector Bar for selected tile
    SelectedTileInspector(
      state = state,
      onPrimaryAction = {
        state.selectedTileIndex?.let(onTileTap)
      },
      onSellSelected = onSellSelected,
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
      .filter { !it.cobwebbed && it.itemId != null }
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
      .width(214.dp)
      .border(
        width = if (canDeliver) 1.5.dp else 1.dp,
        color = if (canDeliver) ForestPrimary else Color(0xFFDDCFB8),
        shape = RoundedCornerShape(14.dp),
      ),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(SandSurface),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = order.characterEmoji, fontSize = 16.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = order.characterName.get(lang),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "+${order.rewardCoins} 🪙  +${order.rewardStars} ⭐",
            fontSize = 11.sp,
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
              text = LocalizedText("Topshirish", "Deliver").get(lang),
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
              draggedDef != null &&
              item != null &&
              draggedDef.id == item.id &&
              draggedDef.nextItemId != null

            val isCheckerLight = (row + col) % 2 == 0
            val cellBg = when {
              isMergeTarget -> Color(0xFFA7E8BC)
              isHovered && !tile.cobwebbed -> Color(0xFFFFE4A8)
              isCheckerLight -> TileLight
              else -> TileDark
            }

            val scale by animateFloatAsState(
              targetValue = if (isSelected || isMergeTarget) 1.05f else 1f,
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
                .pointerInput(index, tile.itemId, tile.cobwebbed) {
                  if (tile.itemId == null || tile.cobwebbed) return@pointerInput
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
              if (item != null && !isBeingDragged) {
                ItemToken(
                  item = item,
                  cobwebbed = tile.cobwebbed,
                  isSelected = isSelected,
                  isNeededForOrder = item.id in neededItemIds,
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .scale(scale),
                )
              }
            }
          }
        }
      }
    }

    // Floating preview of the item currently being dragged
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
          emojiSizeSp = 28,
        )
      }
    }
  }
}

@Composable
private fun SelectedTileInspector(
  state: GameState,
  onPrimaryAction: () -> Unit,
  onSellSelected: () -> Unit,
) {
  val lang = state.language
  val selectedTile = state.selectedTileIndex?.let { state.tiles.getOrNull(it) }
  val selectedItem = GameCatalog.findItemOrNull(selectedTile?.itemId)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = IvorySurface,
    tonalElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, Color(0xFFDDCFB8), RoundedCornerShape(14.dp)),
  ) {
    if (selectedTile == null || selectedItem == null) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = LocalizedText(
            "💡 Qutini 2 marta bosib buyum chiqaring, so'ng bir xil buyumlarni birlashtiring.",
            "💡 Double-tap a crate to spawn items, then drag matching items together.",
          ).get(lang),
          fontSize = 12.sp,
          color = InkMuted,
        )
      }
    } else {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ItemToken(
          item = selectedItem,
          cobwebbed = selectedTile.cobwebbed,
          modifier = Modifier.size(44.dp),
          emojiSizeSp = 22,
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
            text = if (selectedTile.cobwebbed) {
              LocalizedText(
                "O'rgimchak to'ri! Bir xil buyumni ustiga sudrab oching.",
                "Cobwebbed! Merge an identical item onto it to unlock.",
              ).get(lang)
            } else {
              selectedItem.description.get(lang)
            },
            fontSize = 11.sp,
            color = InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (!selectedTile.cobwebbed) {
          when {
            selectedItem.isGenerator -> {
              Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = LocalizedText("Chiqarish ⚡", "Spawn ⚡").get(lang),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            selectedItem.isCollectibleReward -> {
              Button(
                onClick = onPrimaryAction,
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = LocalizedText("Yig'ish", "Collect").get(lang),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = InkDark,
                )
              }
            }
            selectedItem.sellValue > 0 -> {
              Button(
                onClick = onSellSelected,
                colors = ButtonDefaults.buttonColors(containerColor = TerracottaAccent),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = "+${selectedItem.sellValue} 🪙",
                  fontSize = 12.sp,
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
