package com.example.echoesmanor.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.game.AppLanguage
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.game.GameState
import com.example.echoesmanor.game.LocalizedText
import com.example.echoesmanor.ui.theme.ForestPrimary
import com.example.echoesmanor.ui.theme.IvorySurface
import com.example.echoesmanor.ui.theme.SandSurface

@Composable
fun HarborSceneBanner(
  state: GameState,
  modifier: Modifier = Modifier,
) {
  val total = GameCatalog.restorationTasks.size
  val doneCount = state.completedTaskIds.size
  val progress = (doneCount.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)

  val deckDone = "task_1_1" in state.completedTaskIds
  val awningDone = "task_1_2" in state.completedTaskIds
  val tablesDone = "task_2_1" in state.completedTaskIds
  val flowersDone = "task_2_2" in state.completedTaskIds
  val lightsDone = "task_3_2" in state.completedTaskIds
  val fountainDone = "task_4_1" in state.completedTaskIds
  val signDone = "task_4_2" in state.completedTaskIds
  val grandDone = "task_4_3" in state.completedTaskIds

  fun styleColors(taskId: String): Pair<Color, Color> {
    val task = GameCatalog.task(taskId)
    val idx = state.decorChoices[taskId] ?: 0
    val opt = task?.styleOptions?.getOrNull(idx)
    return if (opt != null) Color(opt.primaryHex) to Color(opt.accentHex) else Color(0xFFD95B43) to Color(0xFFFFF7EE)
  }

  Surface(
    shape = RoundedCornerShape(18.dp),
    tonalElevation = 3.dp,
    shadowElevation = 3.dp,
    modifier = modifier
      .fillMaxWidth()
      .border(1.5.dp, Color(0xFFD5C3A5), RoundedCornerShape(18.dp)),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(172.dp),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height

          // Sky transitions from smoky evening to vibrant coastal sunset
          val skyTop = if (lightsDone || grandDone) Color(0xFF1E3C5E) else Color(0xFF3E566E)
          val skyBottom = if (grandDone) Color(0xFFFFB56B) else Color(0xFFEBC399)
          drawRect(Brush.verticalGradient(listOf(skyTop, skyBottom)), size = size)

          // Sun / Moon reflection
          drawCircle(
            color = if (grandDone) Color(0xFFFFEE9C) else Color(0xFFFFE5A3).copy(alpha = 0.78f),
            radius = 20.dp.toPx(),
            center = Offset(w * 0.16f, h * 0.24f),
          )

          // Ocean harbor water & wave shimmer
          drawRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF2B7FA3), Color(0xFF1B5778))),
            topLeft = Offset(0f, h * 0.58f),
            size = Size(w, h * 0.42f),
          )
          for (i in 0..4) {
            drawRoundRect(
              color = Color(0x55FFFFFF),
              topLeft = Offset(w * (0.06f + i * 0.18f), h * (0.64f + (i % 2) * 0.05f)),
              size = Size(w * 0.11f, 2.dp.toPx()),
              cornerRadius = CornerRadius(2.dp.toPx()),
            )
          }

          // Pier Deck (style chosen in task_1_1)
          val (deckColor, deckAccent) = styleColors("task_1_1")
          drawRect(
            color = if (deckDone) deckColor else Color(0xFF4B433C),
            topLeft = Offset(0f, h * 0.73f),
            size = Size(w, h * 0.27f),
          )
          if (deckDone) {
            for (x in 0..8) {
              drawLine(
                color = deckAccent.copy(alpha = 0.45f),
                start = Offset(w * (x / 8f), h * 0.73f),
                end = Offset(w * (x / 8f), h),
                strokeWidth = 1.2.dp.toPx(),
              )
            }
          }

          // Bistro Main Building
          val bLeft = w * 0.26f
          val bWidth = w * 0.50f
          val bTop = h * 0.28f
          val bHeight = h * 0.46f
          drawRoundRect(
            color = Color(0xFFFDF3E1),
            topLeft = Offset(bLeft, bTop),
            size = Size(bWidth, bHeight),
            cornerRadius = CornerRadius(6.dp.toPx()),
          )
          // Roof
          val roof = Path().apply {
            moveTo(bLeft - 8.dp.toPx(), bTop + 2.dp.toPx())
            lineTo(w * 0.51f, h * 0.12f)
            lineTo(bLeft + bWidth + 8.dp.toPx(), bTop + 2.dp.toPx())
            close()
          }
          drawPath(roof, Color(0xFF8A4B38))

          // Rooftop Sign (task_4_2)
          if (signDone) {
            val (signGlow, signBg) = styleColors("task_4_2")
            drawRoundRect(
              color = signBg,
              topLeft = Offset(w * 0.36f, h * 0.05f),
              size = Size(w * 0.30f, h * 0.12f),
              cornerRadius = CornerRadius(6.dp.toPx()),
            )
            drawRoundRect(
              color = signGlow,
              topLeft = Offset(w * 0.38f, h * 0.07f),
              size = Size(w * 0.26f, h * 0.08f),
              cornerRadius = CornerRadius(4.dp.toPx()),
            )
          }

          // Windows & Door
          val winColor = if (deckDone) Color(0xFFFFD978) else Color(0xFF484E54)
          drawRoundRect(winColor, Offset(w * 0.31f, h * 0.46f), Size(w * 0.11f, h * 0.16f), CornerRadius(3.dp.toPx()))
          drawRoundRect(winColor, Offset(w * 0.60f, h * 0.46f), Size(w * 0.11f, h * 0.16f), CornerRadius(3.dp.toPx()))
          drawRoundRect(Color(0xFF6B4226), Offset(w * 0.46f, h * 0.48f), Size(w * 0.09f, h * 0.26f), CornerRadius(4.dp.toPx()))

          // Striped Bistro Awning (task_1_2)
          if (awningDone) {
            val (awnPrimary, awnStripe) = styleColors("task_1_2")
            val stripes = 7
            val stripeW = (bWidth + 12.dp.toPx()) / stripes
            for (i in 0 until stripes) {
              drawRoundRect(
                color = if (i % 2 == 0) awnPrimary else awnStripe,
                topLeft = Offset(bLeft - 6.dp.toPx() + i * stripeW, h * 0.34f),
                size = Size(stripeW + 1f, h * 0.10f),
                cornerRadius = CornerRadius(3.dp.toPx()),
              )
            }
          }

          // Patio Tables & Umbrellas (task_2_1)
          if (tablesDone) {
            val (umbPrimary, umbAccent) = styleColors("task_2_1")
            listOf(0.16f, 0.84f).forEach { tx ->
              drawLine(Color(0xFF5D4037), Offset(w * tx, h * 0.56f), Offset(w * tx, h * 0.80f), strokeWidth = 2.dp.toPx())
              drawArc(umbPrimary, 180f, 180f, true, Offset(w * tx - 18.dp.toPx(), h * 0.50f), Size(36.dp.toPx(), 20.dp.toPx()))
              drawRoundRect(umbAccent, Offset(w * tx - 10.dp.toPx(), h * 0.74f), Size(20.dp.toPx(), 4.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
          }

          // Flower Planters (task_2_2)
          if (flowersDone) {
            val (petal, leaf) = styleColors("task_2_2")
            listOf(0.30f, 0.35f, 0.62f, 0.67f).forEach { fx ->
              drawCircle(leaf, 5.dp.toPx(), Offset(w * fx, h * 0.71f))
              drawCircle(petal, 3.2.dp.toPx(), Offset(w * fx, h * 0.69f))
            }
          }

          // Harbor Fountain (task_4_1)
          if (fountainDone) {
            val (stone, water) = styleColors("task_4_1")
            drawRoundRect(stone, Offset(w * 0.78f, h * 0.82f), Size(w * 0.16f, h * 0.08f), CornerRadius(5.dp.toPx()))
            drawCircle(water, 6.dp.toPx(), Offset(w * 0.86f, h * 0.78f))
          }

          // Fairy Lights (task_3_2)
          if (lightsDone) {
            val (bulbGlow, _) = styleColors("task_3_2")
            for (i in 0..8) {
              val lx = w * (0.12f + i * 0.095f)
              val ly = h * (0.28f + (i % 2) * 0.03f)
              drawCircle(bulbGlow.copy(alpha = 0.45f), 7.dp.toPx(), Offset(lx, ly))
              drawCircle(bulbGlow, 3.dp.toPx(), Offset(lx, ly))
            }
          }
        }

        Surface(
          color = Color(0xCC1E262E),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
        ) {
          Text(
            text = LocalizedText(
              "Echoes Harbor Bistro • $doneCount/$total",
              "Echoes Harbor Bistro • $doneCount/$total",
            ).get(state.language),
            color = IvorySurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { progress },
        color = ForestPrimary,
        trackColor = SandSurface,
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp),
      )
    }
  }
}
