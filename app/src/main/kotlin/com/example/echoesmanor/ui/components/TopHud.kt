package com.example.echoesmanor.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.EconomyState
import com.example.echoesmanor.core.model.LevelRewardDef
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.manorColors

/**
 * Unified persistent Top HUD bar shared across all 5 main destinations.
 * Calibrated for +35% Uzbek text headroom and tabular numeral stability.
 */
@Composable
fun TopHud(
  economy: EconomyState,
  language: AppLanguage,
  onEnergyRefillClick: () -> Unit,
  onGemsClick: () -> Unit,
  onToggleLanguage: () -> Unit,
  onSettingsClick: () -> Unit,
  modifier: Modifier = Modifier,
  levelCurve: List<LevelRewardDef> = emptyList(),
  soundEnabled: Boolean = true,
  onLevelClick: () -> Unit = {},
  onCoinsClick: () -> Unit = {},
  onStarsClick: () -> Unit = {},
) {
  val colors = MaterialTheme.manorColors
  val strings = LocalStrings.current
  val xpProgress = computeXpProgress(economy, levelCurve)

  Surface(
    color = colors.warmParchment.copy(alpha = 0.96f),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .padding(horizontal = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PlayerLevelRing(
          level = economy.playerLevel,
          xpProgress = xpProgress,
          onClick = onLevelClick,
        )

        EnergyHudPill(
          energy = economy.energy,
          maxEnergy = economy.maxEnergy,
          regenRemainingMs = economy.energyRegenRemainingMs,
          strings = strings,
          onClick = onEnergyRefillClick,
          modifier = Modifier.weight(1.42f),
        )

        CurrencyHudPill(
          iconRes = AssetRegistry.overlayDrawable("icon_coin"),
          amountText = formatCompactCurrency(economy.coins, strings),
          bgColor = colors.goldContainer,
          borderColor = colors.royalGold.copy(alpha = 0.65f),
          onClick = onCoinsClick,
          modifier = Modifier.weight(0.85f),
        )

        GemsHudPill(
          gems = economy.gems,
          strings = strings,
          onClick = onGemsClick,
          modifier = Modifier.weight(0.92f),
        )

        CurrencyHudPill(
          iconRes = AssetRegistry.overlayDrawable("icon_star"),
          amountText = "${economy.stars}",
          bgColor = colors.plumContainer,
          borderColor = colors.plumHeirloom.copy(alpha = 0.55f),
          onClick = onStarsClick,
          modifier = Modifier.weight(0.72f),
        )

        LanguageTogglePill(
          language = language,
          onClick = onToggleLanguage,
        )

        SettingsGearButton(
          soundEnabled = soundEnabled,
          onClick = onSettingsClick,
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(colors.parchmentBorder),
      )
    }
  }
}

@Composable
private fun PlayerLevelRing(
  level: Int,
  xpProgress: Float,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val clamped = xpProgress.coerceIn(0f, 1f)
  Box(
    modifier = Modifier
      .size(38.dp)
      .clip(CircleShape)
      .background(colors.elevatedVellum)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
      val stroke = 3.2.dp.toPx()
      drawArc(
        color = colors.agedParchment,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )
      if (clamped > 0.01f) {
        drawArc(
          color = colors.royalGold,
          startAngle = -90f,
          sweepAngle = 360f * clamped,
          useCenter = false,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "Lv",
        style = ManorTextStyles.HudTimer,
        fontSize = 7.5.sp,
        lineHeight = 8.sp,
        color = colors.umberMuted,
      )
      Text(
        text = "$level",
        style = ManorTextStyles.HudCounter,
        fontSize = 12.sp,
        lineHeight = 13.sp,
        color = colors.espressoInk,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun EnergyHudPill(
  energy: Int,
  maxEnergy: Int,
  regenRemainingMs: Long,
  strings: StringTable,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  val isOverflow = energy > maxEnergy
  val showTimer = energy < maxEnergy && regenRemainingMs > 0L

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.sapphireContainer,
    modifier = modifier
      .height(36.dp)
      .border(1.dp, colors.boltAzure.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Image(
        painter = painterResource(AssetRegistry.overlayDrawable("icon_energy")),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(14.dp),
      )
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "$energy/$maxEnergy",
          style = ManorTextStyles.HudCounter,
          fontSize = 10.5.sp,
          lineHeight = 11.5.sp,
          color = if (isOverflow) colors.emeraldServe else colors.espressoInk,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Clip,
        )
        if (showTimer) {
          val secs = ((regenRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
          Text(
            text = strings.formatDuration(secs),
            style = ManorTextStyles.HudTimer,
            fontSize = 8.sp,
            lineHeight = 9.sp,
            color = colors.umberMuted,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
      Box(
        modifier = Modifier
          .size(15.dp)
          .clip(CircleShape)
          .background(colors.emeraldServe),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "+",
          color = Color.White,
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          lineHeight = 11.sp,
        )
      }
    }
  }
}

@Composable
private fun CurrencyHudPill(
  iconRes: Int,
  amountText: String,
  bgColor: Color,
  borderColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    modifier = modifier
      .height(34.dp)
      .border(1.dp, borderColor, RoundedCornerShape(14.dp))
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .padding(horizontal = 4.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(14.dp),
      )
      Spacer(modifier = Modifier.width(2.dp))
      Text(
        text = amountText,
        style = ManorTextStyles.HudCounter,
        fontSize = 10.5.sp,
        lineHeight = 11.5.sp,
        color = colors.espressoInk,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun GemsHudPill(
  gems: Int,
  strings: StringTable,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.sapphireContainer,
    modifier = modifier
      .height(34.dp)
      .border(1.dp, colors.royalSapphire.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Image(
        painter = painterResource(AssetRegistry.overlayDrawable("icon_gem")),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = formatCompactCurrency(gems, strings),
        style = ManorTextStyles.HudCounter,
        fontSize = 10.5.sp,
        lineHeight = 11.5.sp,
        color = colors.espressoInk,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = Modifier.padding(horizontal = 1.dp),
      )
      Box(
        modifier = Modifier
          .size(14.dp)
          .clip(CircleShape)
          .background(colors.royalSapphire),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "+",
          color = Color.White,
          fontSize = 10.sp,
          fontWeight = FontWeight.ExtraBold,
          lineHeight = 10.sp,
        )
      }
    }
  }
}

@Composable
private fun LanguageTogglePill(
  language: AppLanguage,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = colors.elevatedVellum,
    modifier = Modifier
      .widthIn(min = 38.dp)
      .height(34.dp)
      .border(1.dp, colors.brassHairline, RoundedCornerShape(12.dp))
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 7.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = if (language == AppLanguage.UZ) "UZ" else "EN",
        style = ManorTextStyles.HudCounter,
        fontSize = 11.sp,
        color = colors.espressoInk,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun SettingsGearButton(
  soundEnabled: Boolean,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = colors.agedParchment,
    modifier = Modifier
      .size(34.dp)
      .border(1.dp, colors.parchmentBorder, RoundedCornerShape(12.dp))
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.size(18.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = size.minDimension * 0.36f
        val rInner = size.minDimension * 0.16f
        val ink = colors.espressoInk
        val toothCount = 6
        for (i in 0 until toothCount) {
          val angleRad = Math.toRadians((i * 60.0))
          val tx = cx + (rOuter * 1.18f) * kotlin.math.cos(angleRad).toFloat()
          val ty = cy + (rOuter * 1.18f) * kotlin.math.sin(angleRad).toFloat()
          drawCircle(color = ink, radius = size.minDimension * 0.09f, center = Offset(tx, ty))
        }
        drawCircle(
          color = ink,
          radius = rOuter,
          center = Offset(cx, cy),
          style = Stroke(width = size.minDimension * 0.16f),
        )
        drawCircle(
          color = colors.agedParchment,
          radius = rInner,
          center = Offset(cx, cy),
        )
        if (!soundEnabled) {
          drawLine(
            color = colors.crimsonAlert,
            start = Offset(2f, size.height - 2f),
            end = Offset(size.width - 2f, 2f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
    }
  }
}

private fun formatCompactCurrency(value: Int, strings: StringTable): String {
  if (value <= 99_999) return strings.formatNumber(value)
  val thousands = value / 1000.0
  return String.format(java.util.Locale.US, "%.1fK", thousands)
}

private fun computeXpProgress(
  economy: EconomyState,
  levelCurve: List<LevelRewardDef>,
): Float {
  val current = levelCurve.firstOrNull { it.level == economy.playerLevel }
  if (current == null || current.xpToNextLevel <= 0) {
    return ((economy.xp % 100).coerceAtLeast(0)) / 100f
  }
  val relXp = if (economy.xp >= current.cumulativeXp) {
    economy.xp - current.cumulativeXp
  } else {
    economy.xp
  }
  return (relXp.toFloat() / current.xpToNextLevel.toFloat()).coerceIn(0f, 1f)
}
