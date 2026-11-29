package com.example.echoesmanor.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.core.model.PortraitEmotion
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.theme.manorColors

/**
 * Heraldic circular character bust portrait with emotion-calibrated rim highlights
 * and warm Storybook radial backdrop.
 */
@Composable
fun CharacterMedallion(
  characterId: String,
  modifier: Modifier = Modifier,
  emotion: PortraitEmotion = PortraitEmotion.NEUTRAL,
  size: Dp = 44.dp,
  showEmotionBadge: Boolean = false,
  isHighlighted: Boolean = false,
  contentDescription: String? = null,
) {
  val colors = MaterialTheme.manorColors
  val rimColor = when {
    isHighlighted -> colors.emeraldServe
    emotion == PortraitEmotion.HAPPY -> colors.royalGold
    emotion == PortraitEmotion.SUSPICIOUS -> colors.slateMystery
    emotion == PortraitEmotion.SHOCKED -> colors.crimsonAlert
    emotion == PortraitEmotion.SAD -> colors.umberMuted
    else -> colors.brassHairline
  }
  val backdropColors = when (emotion) {
    PortraitEmotion.HAPPY -> listOf(colors.goldContainer, colors.agedParchment)
    PortraitEmotion.SUSPICIOUS -> listOf(colors.indigoContainer, colors.slateMystery.copy(alpha = 0.25f))
    PortraitEmotion.SHOCKED -> listOf(Color(0xFFFCE0E0), colors.copperContainer)
    PortraitEmotion.SAD -> listOf(colors.agedParchment, Color(0xFFD0C6B8))
    PortraitEmotion.NEUTRAL -> listOf(colors.elevatedVellum, colors.agedParchment)
  }
  val borderWidth = if (isHighlighted || emotion != PortraitEmotion.NEUTRAL) 2.2.dp else 1.6.dp

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
        .clip(CircleShape)
        .background(Brush.radialGradient(backdropColors))
        .border(borderWidth, rimColor, CircleShape)
        .padding(1.5.dp)
        .clip(CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(AssetRegistry.characterDrawable(characterId)),
        contentDescription = contentDescription ?: characterId,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    if (showEmotionBadge && emotion != PortraitEmotion.NEUTRAL) {
      val badgeSymbol = when (emotion) {
        PortraitEmotion.HAPPY -> "✦"
        PortraitEmotion.SUSPICIOUS -> "?"
        PortraitEmotion.SHOCKED -> "!"
        PortraitEmotion.SAD -> "•"
        PortraitEmotion.NEUTRAL -> ""
      }
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .offset(x = 2.dp, y = 2.dp)
          .size((size.value * 0.34f).coerceIn(13f, 22f).dp)
          .clip(CircleShape)
          .background(rimColor)
          .border(1.dp, colors.elevatedVellum, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = badgeSymbol,
          color = Color.White,
          fontSize = (size.value * 0.20f).coerceIn(8f, 12f).sp,
          fontWeight = FontWeight.ExtraBold,
          lineHeight = 10.sp,
        )
      }
    }
  }
}
