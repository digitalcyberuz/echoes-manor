package com.example.echoesmanor.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.game.ItemChain
import com.example.echoesmanor.game.ItemDef

@Composable
fun ItemToken(
  item: ItemDef,
  cobwebbed: Boolean = false,
  isSelected: Boolean = false,
  isNeededForOrder: Boolean = false,
  modifier: Modifier = Modifier,
  emojiSizeSp: Int = 24,
) {
  val (topColor, bottomColor, borderColor) = chainPalette(item)

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(
        Brush.verticalGradient(
          colors = listOf(topColor, bottomColor),
        ),
      )
      .border(
        width = if (isSelected) 2.5.dp else 1.dp,
        color = when {
          isSelected -> Color(0xFFFFD54F)
          isNeededForOrder && !cobwebbed -> Color(0xFF2E9E5B)
          else -> borderColor
        },
        shape = RoundedCornerShape(10.dp),
      ),
    contentAlignment = Alignment.Center,
  ) {
    // Subtle decorative halo behind the item
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color = Color.White.copy(alpha = 0.25f),
        radius = size.minDimension * 0.34f,
        center = Offset(size.width * 0.45f, size.height * 0.42f),
      )
    }

    Text(
      text = item.emoji,
      fontSize = emojiSizeSp.sp,
      modifier = Modifier.padding(bottom = 2.dp),
    )

    // Tier or generator badge in bottom-right
    if (item.isGenerator) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(2.dp)
          .size(16.dp)
          .clip(CircleShape)
          .background(Color(0xFFFFC107)),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = "⚡", fontSize = 9.sp)
      }
    } else if (item.maxLevel > 1) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(2.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(Color(0xCC231F1B))
          .padding(horizontal = 3.dp, vertical = 0.dp),
      ) {
        Text(
          text = "${item.level}",
          color = Color.White,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 11.sp,
        )
      }
    }

    // Green checkmark indicator when an active order needs this item
    if (isNeededForOrder && !cobwebbed) {
      Box(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(2.dp)
          .size(14.dp)
          .clip(CircleShape)
          .background(Color(0xFF2E9E5B)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "✓",
          color = Color.White,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 10.sp,
        )
      }
    }

    // Cobweb overlay for locked tiles
    if (cobwebbed) {
      CobwebOverlay(modifier = Modifier.fillMaxSize())
    }
  }
}

@Composable
private fun CobwebOverlay(modifier: Modifier = Modifier) {
  Canvas(
    modifier = modifier
      .background(Color(0x70E8ECEF)),
  ) {
    val silk = Color(0xFF9AA7B2)
    val w = size.width
    val h = size.height
    val stroke = 1.6.dp.toPx()

    // Diagonal & cross silk strands
    drawLine(silk, Offset(0f, 0f), Offset(w, h), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(silk, Offset(w, 0f), Offset(0f, h), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(silk, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = stroke * 0.8f)
    drawLine(silk, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = stroke * 0.8f)

    // Inner web rings
    drawCircle(
      color = silk.copy(alpha = 0.75f),
      radius = size.minDimension * 0.24f,
      style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke * 0.75f),
    )
    drawCircle(
      color = silk.copy(alpha = 0.6f),
      radius = size.minDimension * 0.42f,
      style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke * 0.75f),
    )
  }
}

@Composable
fun MiniItemChip(
  item: ItemDef,
  fulfilled: Boolean,
  size: Dp = 32.dp,
) {
  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(8.dp))
      .background(if (fulfilled) Color(0xFFD5F2DF) else Color(0xFFF3E9D6))
      .border(
        width = 1.dp,
        color = if (fulfilled) Color(0xFF2E9E5B) else Color(0xFFCCB899),
        shape = RoundedCornerShape(8.dp),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Text(text = item.emoji, fontSize = 17.sp)
    if (fulfilled) {
      Text(
        text = "✓",
        color = Color(0xFF1A733E),
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = 2.dp),
      )
    }
  }
}

private fun chainPalette(item: ItemDef): Triple<Color, Color, Color> =
  when (item.chain) {
    ItemChain.BOTANY -> Triple(Color(0xFFE3F4E4), Color(0xFFC4E5C7), Color(0xFF6FA876))
    ItemChain.WORKSHOP -> Triple(Color(0xFFE8EEF5), Color(0xFFC9D6E6), Color(0xFF6B85A3))
    ItemChain.KITCHEN -> Triple(Color(0xFFFFEFE6), Color(0xFFF9D7C5), Color(0xFFD0815E))
    ItemChain.REWARD -> Triple(Color(0xFFFFF6D6), Color(0xFFFCE297), Color(0xFFD19A22))
    ItemChain.GENERATOR -> Triple(Color(0xFFFAF0DC), Color(0xFFEAD1A4), Color(0xFF9C6D32))
  }
