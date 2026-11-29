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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.game.ItemChain
import com.example.echoesmanor.game.ItemDef

@Composable
fun SealedCrateToken(
  isSelected: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(Brush.verticalGradient(listOf(Color(0xFFC59660), Color(0xFF966838))))
      .border(
        width = if (isSelected) 2.5.dp else 1.5.dp,
        color = if (isSelected) Color(0xFFFFD54F) else Color(0xFF6B4420),
        shape = RoundedCornerShape(10.dp),
      ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      // Wood plank lines
      drawLine(Color(0xFF6B4420), Offset(0f, h * 0.34f), Offset(w, h * 0.34f), strokeWidth = 1.5.dp.toPx())
      drawLine(Color(0xFF6B4420), Offset(0f, h * 0.67f), Offset(w, h * 0.67f), strokeWidth = 1.5.dp.toPx())
      // Diagonal crate brace
      drawLine(Color(0xFF7D5229), Offset(w * 0.14f, h * 0.14f), Offset(w * 0.86f, h * 0.86f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
      // Sealing tape / ribbon across center
      drawRoundRect(
        color = Color(0xFFEBD2A4),
        topLeft = Offset(w * 0.36f, 0f),
        size = Size(w * 0.28f, h),
      )
      drawLine(Color(0xFFB38B52), Offset(w * 0.5f, h * 0.25f), Offset(w * 0.5f, h * 0.75f), strokeWidth = 1.4.dp.toPx())
    }
  }
}

@Composable
fun ItemToken(
  item: ItemDef,
  cobwebbed: Boolean = false,
  bubbleGemCost: Int = 0,
  isSelected: Boolean = false,
  isNeededForOrder: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val (topColor, bottomColor, borderColor) = chainPalette(item)

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(Brush.verticalGradient(colors = listOf(topColor, bottomColor)))
      .border(
        width = if (isSelected) 2.5.dp else 1.2.dp,
        color = when {
          isSelected -> Color(0xFFFFD54F)
          bubbleGemCost > 0 -> Color(0xFF42B4F5)
          isNeededForOrder && !cobwebbed -> Color(0xFF289C56)
          else -> borderColor
        },
        shape = RoundedCornerShape(10.dp),
      ),
    contentAlignment = Alignment.Center,
  ) {
    // Custom vector illustration for each item!
    Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
      drawCircle(
        color = Color.White.copy(alpha = 0.28f),
        radius = size.minDimension * 0.42f,
        center = Offset(size.width * 0.5f, size.height * 0.48f),
      )
      drawItemArtwork(item)
    }

    // Generator lightning badge or level pill
    if (item.isGenerator) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(2.dp)
          .size(16.dp)
          .clip(CircleShape)
          .background(if (item.level >= 2) Color(0xFFFF9800) else Color(0xFFFFC107))
          .border(1.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = if (item.level >= 2) "★" else "⚡", fontSize = 8.sp, color = Color(0xFF231F1B), fontWeight = FontWeight.Black)
      }
    } else if (item.maxLevel > 1) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(2.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(Color(0xD9231F1B))
          .padding(horizontal = 3.dp),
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

    if (isNeededForOrder && !cobwebbed && bubbleGemCost == 0) {
      Box(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(2.dp)
          .size(14.dp)
          .clip(CircleShape)
          .background(Color(0xFF289C56)),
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

    if (cobwebbed) {
      CobwebOverlay(modifier = Modifier.fillMaxSize())
    }

    if (bubbleGemCost > 0) {
      BubbleOverlay(gemCost = bubbleGemCost, modifier = Modifier.fillMaxSize())
    }
  }
}

@Composable
fun MiniItemChip(
  item: ItemDef,
  fulfilled: Boolean,
  size: Dp = 36.dp,
) {
  Box(
    modifier = Modifier
      .size(size)
      .clip(RoundedCornerShape(9.dp))
      .background(if (fulfilled) Color(0xFFD5F2DF) else Color(0xFFF6EDE0))
      .border(
        width = 1.2.dp,
        color = if (fulfilled) Color(0xFF289C56) else Color(0xFFD1BFA3),
        shape = RoundedCornerShape(9.dp),
      ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
      drawItemArtwork(item)
    }
    if (fulfilled) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(1.dp)
          .size(12.dp)
          .clip(CircleShape)
          .background(Color(0xFF289C56)),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = "✓", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, lineHeight = 9.sp)
      }
    }
  }
}

@Composable
private fun CobwebOverlay(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.background(Color(0x70E6EBF0))) {
    val silk = Color(0xFF8C9AA6)
    val w = size.width
    val h = size.height
    val stroke = 1.5.dp.toPx()

    drawLine(silk, Offset(0f, 0f), Offset(w, h), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(silk, Offset(w, 0f), Offset(0f, h), strokeWidth = stroke, cap = StrokeCap.Round)
    drawLine(silk, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = stroke * 0.7f)
    drawLine(silk, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = stroke * 0.7f)
    drawCircle(silk.copy(alpha = 0.75f), size.minDimension * 0.24f, style = Stroke(stroke * 0.75f))
    drawCircle(silk.copy(alpha = 0.55f), size.minDimension * 0.42f, style = Stroke(stroke * 0.75f))
  }
}

@Composable
private fun BubbleOverlay(gemCost: Int, modifier: Modifier = Modifier) {
  Box(modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color = Color(0x4580D8FF),
        radius = size.minDimension * 0.48f,
      )
      drawCircle(
        color = Color(0xCCFFFFFF),
        radius = size.minDimension * 0.48f,
        style = Stroke(width = 1.8.dp.toPx()),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.75f),
        radius = size.minDimension * 0.1f,
        center = Offset(size.width * 0.30f, size.height * 0.26f),
      )
    }
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(2.dp)
        .clip(RoundedCornerShape(6.dp))
        .background(Color(0xE61F82D6))
        .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
      Text(text = "💎$gemCost", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 10.sp)
    }
  }
}

private fun chainPalette(item: ItemDef): Triple<Color, Color, Color> =
  when (item.chain) {
    ItemChain.COFFEE -> Triple(Color(0xFFFFF3E6), Color(0xFFF7D9BA), Color(0xFFC9874E))
    ItemChain.SEAFOOD -> Triple(Color(0xFFE6F6FA), Color(0xFFBAE5F2), Color(0xFF4F9CB8))
    ItemChain.DECOR -> Triple(Color(0xFFF6ECFC), Color(0xFFE2C7F5), Color(0xFF9C69C4))
    ItemChain.REWARD -> Triple(Color(0xFFFFF8D9), Color(0xFFFCE293), Color(0xFFD49D1E))
    ItemChain.GENERATOR -> if (item.level >= 2) {
      Triple(Color(0xFFFFECC2), Color(0xFFF4BA4E), Color(0xFFB57214))
    } else {
      Triple(Color(0xFFF8ECDA), Color(0xFFE6C89E), Color(0xFF9A6A34))
    }
  }

private fun DrawScope.drawItemArtwork(item: ItemDef) {
  val w = size.width
  val h = size.height
  when (item.id) {
    // Generators
    "gen_coffee_1", "gen_coffee_2" -> {
      val bodyColor = if (item.level >= 2) Color(0xFFD4881C) else Color(0xFF9E4432)
      drawRoundRect(bodyColor, Offset(w * 0.18f, h * 0.20f), Size(w * 0.64f, h * 0.65f), CornerRadius(w * 0.12f))
      drawRoundRect(Color(0xFF3E2A24), Offset(w * 0.28f, h * 0.42f), Size(w * 0.44f, h * 0.34f), CornerRadius(w * 0.06f))
      drawRoundRect(Color.White, Offset(w * 0.38f, h * 0.54f), Size(w * 0.24f, h * 0.20f), CornerRadius(w * 0.06f))
      drawRoundRect(Color(0xFFE0CFC2), Offset(w * 0.24f, h * 0.12f), Size(w * 0.52f, h * 0.12f), CornerRadius(w * 0.05f))
    }
    "gen_seafood_1", "gen_seafood_2" -> {
      val coolerColor = if (item.level >= 2) Color(0xFF1D6AA8) else Color(0xFF3594C4)
      drawRoundRect(coolerColor, Offset(w * 0.14f, h * 0.28f), Size(w * 0.72f, h * 0.54f), CornerRadius(w * 0.1f))
      drawRoundRect(Color.White, Offset(w * 0.12f, h * 0.20f), Size(w * 0.76f, h * 0.16f), CornerRadius(w * 0.07f))
      drawCircle(Color(0xFFFF8A65), w * 0.10f, Offset(w * 0.46f, h * 0.58f))
      drawCircle(Color(0xFFFF8A65), w * 0.07f, Offset(w * 0.58f, h * 0.54f))
    }
    "gen_decor_1", "gen_decor_2" -> {
      val basket = if (item.level >= 2) Color(0xFFB57B32) else Color(0xFFC48B4B)
      drawRoundRect(basket, Offset(w * 0.16f, h * 0.38f), Size(w * 0.68f, h * 0.44f), CornerRadius(w * 0.1f))
      drawArc(Color(0xFF7D5222), 180f, 180f, false, Offset(w * 0.24f, h * 0.14f), Size(w * 0.52f, h * 0.42f), style = Stroke(w * 0.08f))
      drawCircle(Color(0xFFE95C7B), w * 0.10f, Offset(w * 0.36f, h * 0.38f))
      drawCircle(Color(0xFF5FB878), w * 0.10f, Offset(w * 0.62f, h * 0.38f))
    }

    // Coffee chain
    "cof_1" -> {
      drawCircle(Color(0xFF6B3E26), w * 0.20f, Offset(w * 0.38f, h * 0.52f))
      drawCircle(Color(0xFF54301D), w * 0.20f, Offset(w * 0.62f, h * 0.48f))
      drawLine(Color(0xFFD2A679), Offset(w * 0.34f, h * 0.38f), Offset(w * 0.42f, h * 0.66f), strokeWidth = 1.6.dp.toPx())
    }
    "cof_2" -> {
      drawRoundRect(Color(0xFFE5DFD5), Offset(w * 0.22f, h * 0.72f), Size(w * 0.56f, h * 0.12f), CornerRadius(w * 0.06f))
      drawRoundRect(Color.White, Offset(w * 0.28f, h * 0.34f), Size(w * 0.44f, h * 0.40f), CornerRadius(w * 0.10f))
      drawOval(Color(0xFF5D331B), Offset(w * 0.31f, h * 0.36f), Size(w * 0.38f, h * 0.10f))
    }
    "cof_3" -> {
      drawRoundRect(Color(0xFFFFFBF4), Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.56f), CornerRadius(w * 0.1f))
      drawRoundRect(Color(0xFFC68B59), Offset(w * 0.30f, h * 0.42f), Size(w * 0.40f, h * 0.34f), CornerRadius(w * 0.06f))
      drawCircle(Color(0xFFFFF0D9), w * 0.16f, Offset(w * 0.5f, h * 0.27f))
      drawArc(Color(0xFF8C532B), 0f, 180f, false, Offset(w * 0.38f, h * 0.22f), Size(w * 0.24f, h * 0.10f), style = Stroke(2.dp.toPx()))
    }
    "cof_4" -> {
      drawOval(Color(0xFFE39B3B), Offset(w * 0.16f, h * 0.34f), Size(w * 0.68f, h * 0.38f))
      drawOval(Color(0xFFF3B85B), Offset(w * 0.28f, h * 0.30f), Size(w * 0.44f, h * 0.34f))
      drawLine(Color(0xFFAD691B), Offset(w * 0.38f, h * 0.34f), Offset(w * 0.34f, h * 0.62f), strokeWidth = 1.6.dp.toPx())
      drawLine(Color(0xFFAD691B), Offset(w * 0.62f, h * 0.34f), Offset(w * 0.66f, h * 0.62f), strokeWidth = 1.6.dp.toPx())
    }
    "cof_5" -> {
      drawRoundRect(Color(0xFFF5C99B), Offset(w * 0.20f, h * 0.42f), Size(w * 0.60f, h * 0.38f), CornerRadius(w * 0.08f))
      drawRoundRect(Color(0xFFFFF6EE), Offset(w * 0.18f, h * 0.36f), Size(w * 0.64f, h * 0.16f), CornerRadius(w * 0.08f))
      drawCircle(Color(0xFFE03E52), w * 0.09f, Offset(w * 0.38f, h * 0.32f))
      drawCircle(Color(0xFFE03E52), w * 0.09f, Offset(w * 0.60f, h * 0.32f))
      drawCircle(Color(0xFF3E4C9E), w * 0.07f, Offset(w * 0.49f, h * 0.27f))
    }
    "cof_6" -> {
      drawRoundRect(Color(0xFFD9963B), Offset(w * 0.46f, h * 0.18f), Size(w * 0.08f, h * 0.66f))
      drawRoundRect(Color(0xFFFFF4DC), Offset(w * 0.16f, h * 0.70f), Size(w * 0.68f, h * 0.10f), CornerRadius(w * 0.05f))
      drawRoundRect(Color(0xFFFFF4DC), Offset(w * 0.24f, h * 0.46f), Size(w * 0.52f, h * 0.09f), CornerRadius(w * 0.05f))
      drawCircle(Color(0xFFE86A82), w * 0.09f, Offset(w * 0.36f, h * 0.63f))
      drawCircle(Color(0xFFF4B942), w * 0.09f, Offset(w * 0.62f, h * 0.63f))
      drawCircle(Color(0xFF6B3E26), w * 0.09f, Offset(w * 0.50f, h * 0.38f))
    }
    "cof_7" -> {
      drawRoundRect(Color(0xFF7D4B2A), Offset(w * 0.12f, h * 0.68f), Size(w * 0.76f, h * 0.16f), CornerRadius(w * 0.06f))
      drawRoundRect(Color.White, Offset(w * 0.20f, h * 0.38f), Size(w * 0.26f, h * 0.30f), CornerRadius(w * 0.06f))
      drawRoundRect(Color(0xFFFFD166), Offset(w * 0.50f, h * 0.28f), Size(w * 0.28f, h * 0.40f), CornerRadius(w * 0.08f))
      drawCircle(Color(0xFFE03E52), w * 0.08f, Offset(w * 0.64f, h * 0.22f))
    }

    // Seafood chain
    "sea_1" -> {
      drawArc(Color(0xFFFF7A59), 200f, 230f, false, Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), style = Stroke(w * 0.14f, cap = StrokeCap.Round))
      drawCircle(Color(0xFF2B2420), w * 0.04f, Offset(w * 0.34f, h * 0.34f))
    }
    "sea_2" -> {
      drawOval(Color(0xFF7CA7BF), Offset(w * 0.18f, h * 0.32f), Size(w * 0.54f, h * 0.36f))
      val tail = Path().apply {
        moveTo(w * 0.68f, h * 0.50f)
        lineTo(w * 0.86f, h * 0.32f)
        lineTo(w * 0.86f, h * 0.68f)
        close()
      }
      drawPath(tail, Color(0xFF5A87A1))
      drawLine(Color(0xFF3E3028), Offset(w * 0.36f, h * 0.36f), Offset(w * 0.36f, h * 0.64f), strokeWidth = 1.6.dp.toPx())
      drawLine(Color(0xFF3E3028), Offset(w * 0.50f, h * 0.36f), Offset(w * 0.50f, h * 0.64f), strokeWidth = 1.6.dp.toPx())
    }
    "sea_3" -> {
      drawArc(Color.White, 0f, 180f, true, Offset(w * 0.16f, h * 0.26f), Size(w * 0.68f, h * 0.56f))
      drawOval(Color(0xFFF3C669), Offset(w * 0.22f, h * 0.36f), Size(w * 0.56f, h * 0.22f))
      drawCircle(Color(0xFF4B6B82), w * 0.08f, Offset(w * 0.38f, h * 0.42f))
      drawCircle(Color(0xFF4B6B82), w * 0.08f, Offset(w * 0.62f, h * 0.44f))
    }
    "sea_4" -> {
      drawArc(Color(0xFF2D4654), 0f, 180f, true, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.60f))
      drawCircle(Color(0xFFFF825C), w * 0.16f, Offset(w * 0.42f, h * 0.46f))
      drawCircle(Color(0xFF70B85D), w * 0.14f, Offset(w * 0.62f, h * 0.48f))
      drawCircle(Color(0xFFFFF8E8), w * 0.10f, Offset(w * 0.52f, h * 0.38f))
    }
    "sea_5" -> {
      val boat = Path().apply {
        moveTo(w * 0.10f, h * 0.54f)
        lineTo(w * 0.90f, h * 0.54f)
        lineTo(w * 0.76f, h * 0.76f)
        lineTo(w * 0.24f, h * 0.76f)
        close()
      }
      drawPath(boat, Color(0xFF8C532B))
      drawRoundRect(Color.White, Offset(w * 0.26f, h * 0.38f), Size(w * 0.16f, h * 0.16f), CornerRadius(w * 0.04f))
      drawRoundRect(Color(0xFFFF7A59), Offset(w * 0.26f, h * 0.34f), Size(w * 0.16f, h * 0.07f), CornerRadius(w * 0.03f))
      drawRoundRect(Color.White, Offset(w * 0.48f, h * 0.38f), Size(w * 0.18f, h * 0.16f), CornerRadius(w * 0.04f))
      drawRoundRect(Color(0xFF3E6B48), Offset(w * 0.48f, h * 0.34f), Size(w * 0.18f, h * 0.07f), CornerRadius(w * 0.03f))
    }
    "sea_6", "sea_7" -> {
      drawOval(Color(0xFFF3E7D3), Offset(w * 0.10f, h * 0.28f), Size(w * 0.80f, h * 0.50f))
      drawOval(Color(0xFFD93E2B), Offset(w * 0.28f, h * 0.36f), Size(w * 0.44f, h * 0.30f))
      drawCircle(Color(0xFFD93E2B), w * 0.11f, Offset(w * 0.24f, h * 0.38f))
      drawCircle(Color(0xFFD93E2B), w * 0.11f, Offset(w * 0.76f, h * 0.38f))
      drawCircle(Color(0xFFFFD54F), w * 0.08f, Offset(w * 0.50f, h * 0.66f))
    }

    // Decor chain
    "dec_1" -> {
      drawCircle(Color(0xFFFFC8B8), w * 0.28f, Offset(w * 0.5f, h * 0.5f))
      drawLine(Color(0xFFE09884), Offset(w * 0.5f, h * 0.22f), Offset(w * 0.5f, h * 0.78f), strokeWidth = 1.5.dp.toPx())
    }
    "dec_2" -> {
      val gem = Path().apply {
        moveTo(w * 0.5f, h * 0.18f)
        lineTo(w * 0.8f, h * 0.48f)
        lineTo(w * 0.5f, h * 0.82f)
        lineTo(w * 0.2f, h * 0.48f)
        close()
      }
      drawPath(gem, Color(0xFF56C2B7))
    }
    "dec_3" -> {
      drawRoundRect(Color(0xFFFFD57E), Offset(w * 0.32f, h * 0.40f), Size(w * 0.36f, h * 0.42f), CornerRadius(w * 0.06f))
      drawOval(Color(0xFFFF9800), Offset(w * 0.44f, h * 0.18f), Size(w * 0.12f, h * 0.20f))
    }
    "dec_4" -> {
      drawRoundRect(Color(0xFF4F8CC9), Offset(w * 0.32f, h * 0.44f), Size(w * 0.36f, h * 0.40f), CornerRadius(w * 0.14f))
      drawCircle(Color(0xFFE85D75), w * 0.12f, Offset(w * 0.42f, h * 0.32f))
      drawCircle(Color(0xFFFFC145), w * 0.12f, Offset(w * 0.58f, h * 0.34f))
    }
    "dec_5" -> {
      drawRoundRect(Color(0xFFD48832), Offset(w * 0.28f, h * 0.26f), Size(w * 0.44f, h * 0.56f), CornerRadius(w * 0.08f))
      drawRoundRect(Color(0xFFFFEB8A), Offset(w * 0.35f, h * 0.36f), Size(w * 0.30f, h * 0.36f), CornerRadius(w * 0.05f))
    }
    "dec_6" -> {
      drawRoundRect(Color(0xFFE0DCD3), Offset(w * 0.16f, h * 0.62f), Size(w * 0.68f, h * 0.20f), CornerRadius(w * 0.08f))
      drawRoundRect(Color(0xFFD4CEC3), Offset(w * 0.40f, h * 0.36f), Size(w * 0.20f, h * 0.30f))
      drawCircle(Color(0xFF64C7EB), w * 0.18f, Offset(w * 0.50f, h * 0.30f))
    }

    // Rewards
    "coin_1", "coin_2", "coin_3", "coin_4" -> {
      drawCircle(Color(0xFFF5B82E), w * 0.28f, Offset(w * 0.50f, h * 0.52f))
      drawCircle(Color(0xFFFFDE6B), w * 0.20f, Offset(w * 0.50f, h * 0.52f))
      if (item.level >= 2) {
        drawCircle(Color(0xFFD9961A), w * 0.20f, Offset(w * 0.66f, h * 0.40f))
      }
    }
    "energy_1", "energy_2", "energy_3" -> {
      val bolt = Path().apply {
        moveTo(w * 0.56f, h * 0.14f)
        lineTo(w * 0.28f, h * 0.54f)
        lineTo(w * 0.50f, h * 0.54f)
        lineTo(w * 0.42f, h * 0.86f)
        lineTo(w * 0.72f, h * 0.44f)
        lineTo(w * 0.50f, h * 0.44f)
        close()
      }
      drawPath(bolt, Color(0xFF2196F3))
    }
    "gem_1", "gem_2", "gem_3" -> {
      val diamond = Path().apply {
        moveTo(w * 0.30f, h * 0.26f)
        lineTo(w * 0.70f, h * 0.26f)
        lineTo(w * 0.84f, h * 0.46f)
        lineTo(w * 0.50f, h * 0.82f)
        lineTo(w * 0.16f, h * 0.46f)
        close()
      }
      drawPath(diamond, Color(0xFF2CA6F0))
      drawLine(Color(0xFFB3E5FC), Offset(w * 0.30f, h * 0.26f), Offset(w * 0.50f, h * 0.82f), strokeWidth = 1.4.dp.toPx())
    }
    "star_1", "star_2" -> {
      val star = Path().apply {
        moveTo(w * 0.50f, h * 0.14f)
        lineTo(w * 0.61f, h * 0.38f)
        lineTo(w * 0.86f, h * 0.41f)
        lineTo(w * 0.67f, h * 0.58f)
        lineTo(w * 0.72f, h * 0.84f)
        lineTo(w * 0.50f, h * 0.70f)
        lineTo(w * 0.28f, h * 0.84f)
        lineTo(w * 0.33f, h * 0.58f)
        lineTo(w * 0.14f, h * 0.41f)
        lineTo(w * 0.39f, h * 0.38f)
        close()
      }
      drawPath(star, Color(0xFFFFB300))
    }
  }
}
