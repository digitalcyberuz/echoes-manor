package com.example.echoesmanor.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun CharacterAvatar(
  characterId: String,
  size: Dp = 42.dp,
  modifier: Modifier = Modifier,
) {
  val (bgTop, bgBot, hair, outfit, skin) = when (characterId) {
    "lina" -> listOf(Color(0xFFFFE0B2), Color(0xFFFFB74D), Color(0xFF5D3A29), Color(0xFFD95B43), Color(0xFFF6CBB0))
    "sam" -> listOf(Color(0xFFCDE9F9), Color(0xFF7CBBE8), Color(0xFF8C532B), Color(0xFF2D6A8E), Color(0xFFEEC09E))
    "marco" -> listOf(Color(0xFFFFDFD6), Color(0xFFF29F8B), Color(0xFF2D2926), Color(0xFFFFFFFF), Color(0xFFF2C2A2))
    "clara" -> listOf(Color(0xFFE7DCF7), Color(0xFFB79BE8), Color(0xFFA84C36), Color(0xFF5B4882), Color(0xFFF7D0B8))
    else -> listOf(Color(0xFFDDF3E4), Color(0xFF8ED1A6), Color(0xFF3A2D28), Color(0xFF3A7D56), Color(0xFFF5C9AC))
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(Brush.verticalGradient(listOf(bgTop, bgBot)))
      .border(1.5.dp, Color.White, CircleShape),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = this.size.width
      val h = this.size.height

      // Shoulders / outfit
      drawRoundRect(
        color = outfit,
        topLeft = Offset(w * 0.18f, h * 0.66f),
        size = Size(w * 0.64f, h * 0.42f),
        cornerRadius = CornerRadius(w * 0.25f),
      )

      // Chef hat for Marco or visor/scarf accents
      if (characterId == "marco") {
        drawRoundRect(
          color = Color.White,
          topLeft = Offset(w * 0.28f, h * 0.06f),
          size = Size(w * 0.44f, h * 0.22f),
          cornerRadius = CornerRadius(w * 0.12f),
        )
      }

      // Back hair for Lina / Clara
      if (characterId == "lina" || characterId == "clara") {
        drawCircle(
          color = hair,
          radius = w * 0.28f,
          center = Offset(w * 0.5f, h * 0.43f),
        )
      }

      // Face
      drawCircle(
        color = skin,
        radius = w * 0.22f,
        center = Offset(w * 0.5f, h * 0.44f),
      )

      // Hair crown
      val crownPath = Path().apply {
        moveTo(w * 0.28f, h * 0.40f)
        quadraticTo(w * 0.5f, h * 0.14f, w * 0.72f, h * 0.40f)
        quadraticTo(w * 0.58f, h * 0.29f, w * 0.42f, h * 0.30f)
        close()
      }
      drawPath(crownPath, color = hair)

      // Eyes
      drawCircle(color = Color(0xFF2B2420), radius = w * 0.028f, center = Offset(w * 0.42f, h * 0.45f))
      drawCircle(color = Color(0xFF2B2420), radius = w * 0.028f, center = Offset(w * 0.58f, h * 0.45f))

      // Warm smile
      drawArc(
        color = Color(0xFF9C4C3D),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.42f, h * 0.47f),
        size = Size(w * 0.16f, h * 0.09f),
        style = Stroke(width = w * 0.032f, cap = StrokeCap.Round),
      )

      // Glasses for Clara
      if (characterId == "clara") {
        val rim = Color(0xFF3E2E47)
        drawCircle(color = rim, radius = w * 0.065f, center = Offset(w * 0.42f, h * 0.45f), style = Stroke(w * 0.022f))
        drawCircle(color = rim, radius = w * 0.065f, center = Offset(w * 0.58f, h * 0.45f), style = Stroke(w * 0.022f))
      }
    }
  }
}
