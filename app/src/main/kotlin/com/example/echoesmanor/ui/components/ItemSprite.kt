package com.example.echoesmanor.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.R
import com.example.echoesmanor.core.model.ApplianceState
import com.example.echoesmanor.core.model.ApplianceSlotState
import com.example.echoesmanor.core.model.ApplianceTierDef
import com.example.echoesmanor.core.model.BoardTileState
import com.example.echoesmanor.core.model.GeneratorDef
import com.example.echoesmanor.core.model.ItemChain
import com.example.echoesmanor.core.model.ItemDef
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.manorColors
import kotlin.math.ceil

/**
 * Renders any Echoes Manor item, generator, passive spawner, appliance,
 * sealed crate, cobwebbed tile, or 90s timed gem bubble with calibrated
 * chain-tinted framing and live state overlays.
 */
@Composable
fun ItemSprite(
  item: ItemDef?,
  modifier: Modifier = Modifier,
  tile: BoardTileState? = null,
  generatorDef: GeneratorDef? = null,
  applianceTierDef: ApplianceTierDef? = null,
  applianceState: ApplianceSlotState? = tile?.appliance,
  isSelected: Boolean = false,
  isNeededForOrder: Boolean = false,
  showLevelBadge: Boolean = true,
  compact: Boolean = false,
) {
  val colors = MaterialTheme.manorColors
  val strings = LocalStrings.current
  val crateHits = tile?.crateHitsRemaining ?: 0
  val isCobwebbed = tile?.cobwebbed == true
  val isBubble = tile?.isBubble == true
  val isReadyAppliance = applianceState?.status == ApplianceState.READY

  val pulseTransition = rememberInfiniteTransition(label = "spritePulse")
  val readyGlow by pulseTransition.animateFloat(
    initialValue = 0.55f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "readyGlow",
  )

  val chainStyle = chainFraming(item?.chain, colors)
  val cornerRadius = if (compact) 8.dp else 10.dp
  val shape = RoundedCornerShape(cornerRadius)

  val borderColor = when {
    isSelected -> colors.royalGold
    isReadyAppliance -> colors.emeraldServe.copy(alpha = readyGlow)
    isBubble -> colors.royalSapphire
    isCobwebbed -> colors.umberMuted.copy(alpha = 0.65f)
    crateHits > 0 -> colors.walnutTimber
    else -> chainStyle.border
  }
  val borderWidth = when {
    isSelected || isReadyAppliance -> if (compact) 1.8.dp else 2.2.dp
    else -> if (compact) 1.dp else 1.2.dp
  }

  Box(
    modifier = modifier
      .clip(shape)
      .background(
        Brush.verticalGradient(
          colors = if (crateHits > 0) {
            listOf(Color(0xFFD7BC96), Color(0xFFB58E5E))
          } else {
            listOf(chainStyle.topBg, chainStyle.bottomBg)
          },
        ),
      )
      .border(borderWidth, borderColor, shape),
    contentAlignment = Alignment.Center,
  ) {
    // 1. Sealed Crate rendering (1-hit or 2-hit)
    if (crateHits > 0) {
      if (item != null) {
        // Faint silhouette preview of what's sealed inside
        Image(
          painter = painterResource(resolveItemDrawable(item)),
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxSize()
            .padding(if (compact) 4.dp else 6.dp)
            .alpha(0.22f),
        )
      }
      val crateKey = if (crateHits >= 2) "crate_2" else "crate_1"
      Image(
        painter = painterResource(AssetRegistry.itemDrawable(crateKey)),
        contentDescription = strings["board.sealed_crate"],
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .padding(if (compact) 2.dp else 3.dp),
      )
      // Hit-count pip in top-right
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(2.dp)
          .size(if (compact) 12.dp else 14.dp)
          .clip(CircleShape)
          .background(if (crateHits >= 2) colors.burnishedCopper else colors.walnutTimber)
          .border(1.dp, colors.keyLightRim, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "$crateHits",
          style = ManorTextStyles.TileLevelBadge,
          fontSize = if (compact) 7.5.sp else 9.sp,
          color = Color.White,
        )
      }
      return@Box
    }

    // 2. Primary Item / Generator / Passive Spawner / Appliance artwork
    if (item != null) {
      Image(
        painter = painterResource(resolveItemDrawable(item)),
        contentDescription = strings[item.nameKey],
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .padding(if (compact) 3.dp else 4.dp)
          .alpha(if (isCobwebbed) 0.58f else 1f),
      )
    }

    // 3. Cobweb overlay
    if (isCobwebbed) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0x52D8DCE3)),
      )
      Image(
        painter = painterResource(AssetRegistry.overlayDrawable("cobweb_overlay")),
        contentDescription = strings["board.cobweb"],
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .alpha(0.86f),
      )
    }

    // 4. Generator charge pips & cooldown progress ring
    if (item != null && item.isGenerator && tile != null && !isCobwebbed && !isBubble) {
      val maxCharges = generatorDef?.maxCharges?.coerceAtLeast(1) ?: 8
      val charges = tile.genCharges.coerceAtLeast(0)
      val cooldownRemaining = tile.genCooldownRemainingMs

      if (charges > 0) {
        // Top-right BoltAzure lightning crest + numeric charge pip badge
        Row(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(2.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(colors.slateMystery.copy(alpha = 0.82f))
            .padding(horizontal = 3.dp, vertical = 1.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
          Image(
            painter = painterResource(AssetRegistry.overlayDrawable("icon_energy")),
            contentDescription = null,
            modifier = Modifier.size(if (compact) 8.dp else 10.dp),
          )
          Text(
            text = "$charges",
            style = ManorTextStyles.TileLevelBadge,
            fontSize = if (compact) 7.5.sp else 8.5.sp,
            color = colors.keyLightRim,
          )
        }
        // Subtle bottom-left charge bar
        if (!compact) {
          val fraction = (charges.toFloat() / maxCharges.toFloat()).coerceIn(0f, 1f)
          Canvas(
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(start = 4.dp, bottom = 4.dp)
              .size(width = 18.dp, height = 3.5.dp),
          ) {
            drawRoundRect(
              color = colors.slateMystery.copy(alpha = 0.4f),
              cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            )
            drawRoundRect(
              color = colors.boltAzure,
              size = size.copy(width = size.width * fraction),
              cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
            )
          }
        }
      } else {
        // Depleted cooldown ring
        val totalCooldownMs = (generatorDef?.cooldownSec?.coerceAtLeast(1) ?: 720) * 1000L
        val progress = (1f - (cooldownRemaining.toFloat() / totalCooldownMs.toFloat())).coerceIn(0.05f, 1f)
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(colors.slateMystery.copy(alpha = 0.42f)),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize().padding(if (compact) 4.dp else 6.dp)) {
            val stroke = 2.6.dp.toPx()
            drawArc(
              color = Color.White.copy(alpha = 0.25f),
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = stroke),
            )
            drawArc(
              color = colors.boltAzure,
              startAngle = -90f,
              sweepAngle = 360f * progress,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }
          if (cooldownRemaining > 0L) {
            val secs = ((cooldownRemaining + 999L) / 1000L).toInt()
            Box(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(colors.slateMystery.copy(alpha = 0.88f))
                .padding(horizontal = 3.dp, vertical = 1.dp),
            ) {
              Text(
                text = strings.formatDuration(secs),
                style = ManorTextStyles.HudTimer,
                fontSize = if (compact) 7.sp else 8.sp,
                color = Color.White,
              )
            }
          }
        }
      }
    }

    // 5. Passive Spawner drop indicator
    if (item != null && item.isPassiveSpawner && tile != null && !isCobwebbed) {
      val queued = tile.passiveQueuedDrops
      if (queued > 0) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(2.dp)
            .clip(CircleShape)
            .background(colors.emeraldServe)
            .border(1.dp, Color.White, CircleShape)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        ) {
          Text(
            text = "+$queued",
            style = ManorTextStyles.TileLevelBadge,
            fontSize = 8.sp,
            color = Color.White,
          )
        }
      } else if (tile.passiveNextDropRemainingMs > 0L && !compact) {
        val totalMs = (generatorDef?.cooldownSec?.coerceAtLeast(1) ?: 1500) * 1000L
        val progress = (1f - (tile.passiveNextDropRemainingMs.toFloat() / totalMs.toFloat())).coerceIn(0.05f, 1f)
        Canvas(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(3.dp)
            .size(12.dp),
        ) {
          drawArc(
            color = colors.emeraldServe.copy(alpha = 0.25f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = 2.dp.toPx()),
          )
          drawArc(
            color = colors.emeraldServe,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
          )
        }
      }
    }

    // 6. Appliance multi-slot dots + circular cook timer ring + READY dish indicator
    if (applianceState != null && !isCobwebbed && !isBubble) {
      val slotCapacity = applianceTierDef?.slotCount?.coerceIn(2, 4)
        ?: applianceState.loadedInputIds.size.coerceIn(2, 4)
      val loadedCount = applianceState.loadedInputIds.size

      when (applianceState.status) {
        ApplianceState.COOKING -> {
          val totalMs = (applianceState.cookEndsElapsedMs - applianceState.cookStartedElapsedMs)
            .coerceAtLeast(1000L)
          val progress = (1f - (applianceState.cookRemainingMs.toFloat() / totalMs.toFloat()))
            .coerceIn(0.06f, 1f)

          Canvas(modifier = Modifier.fillMaxSize().padding(if (compact) 3.dp else 5.dp)) {
            val stroke = if (compact) 2.2.dp.toPx() else 3.dp.toPx()
            drawArc(
              color = colors.agedParchment.copy(alpha = 0.65f),
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              style = Stroke(width = stroke),
            )
            drawArc(
              color = colors.burnishedCopper,
              startAngle = -90f,
              sweepAngle = 360f * progress,
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
          }
          val secs = ((applianceState.cookRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
          Box(
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = 2.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(colors.burnishedCopper)
              .padding(horizontal = 3.dp, vertical = 1.dp),
          ) {
            Text(
              text = strings.formatDuration(secs),
              style = ManorTextStyles.HudTimer,
              fontSize = if (compact) 7.sp else 8.sp,
              color = Color.White,
            )
          }
        }
        ApplianceState.READY -> {
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(2.dp)
              .clip(CircleShape)
              .background(colors.emeraldServe)
              .border(1.dp, Color.White, CircleShape)
              .padding(horizontal = 4.dp, vertical = 1.dp),
          ) {
            Text(
              text = "✓",
              style = ManorTextStyles.TileLevelBadge,
              fontSize = if (compact) 8.sp else 9.sp,
              color = Color.White,
            )
          }
        }
        ApplianceState.IDLE, ApplianceState.LOADING -> Unit
      }

      // 2..4 mini ingredient slot dots along bottom-left/center edge
      Row(
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(start = 3.dp, bottom = 3.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(colors.espressoInk.copy(alpha = 0.55f))
          .padding(horizontal = 3.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (slotIdx in 0 until slotCapacity) {
          val isFilled = slotIdx < loadedCount ||
            applianceState.status == ApplianceState.COOKING ||
            applianceState.status == ApplianceState.READY
          Box(
            modifier = Modifier
              .size(if (compact) 4.dp else 5.dp)
              .clip(CircleShape)
              .background(
                when {
                  applianceState.status == ApplianceState.READY -> colors.emeraldServe
                  isFilled -> colors.royalGold
                  else -> Color.White.copy(alpha = 0.45f)
                },
              ),
          )
        }
      }
    }

    // 7. 90s Timed Gem Bubble overlay with countdown ring
    if (isBubble && tile != null) {
      val totalBubbleMs = 90_000f
      val bubbleFraction = (tile.bubbleRemainingMs.toFloat() / totalBubbleMs).coerceIn(0f, 1f)
      val remainSecs = ceil(tile.bubbleRemainingMs / 1000.0).toInt().coerceAtLeast(0)

      Image(
        painter = painterResource(AssetRegistry.overlayDrawable("bubble_overlay")),
        contentDescription = strings["board.bubble"],
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .alpha(0.75f),
      )

      Canvas(modifier = Modifier.fillMaxSize().padding(if (compact) 2.dp else 4.dp)) {
        val stroke = 2.2.dp.toPx()
        drawArc(
          color = Color.White.copy(alpha = 0.35f),
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          style = Stroke(width = stroke),
        )
        drawArc(
          color = colors.royalSapphire,
          startAngle = -90f,
          sweepAngle = 360f * bubbleFraction,
          useCenter = false,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      }

      // Top-right gem unlock cost badge
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(1.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(colors.royalSapphire)
          .border(0.8.dp, Color.White, RoundedCornerShape(6.dp))
          .padding(horizontal = 3.dp, vertical = 1.dp),
      ) {
        Text(
          text = "💎${tile.bubbleGemCost}",
          style = ManorTextStyles.TileLevelBadge,
          fontSize = if (compact) 7.sp else 8.sp,
          color = Color.White,
        )
      }

      if (tile.bubbleRemainingMs > 0L) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 2.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(colors.slateMystery.copy(alpha = 0.85f))
            .padding(horizontal = 3.dp, vertical = 1.dp),
        ) {
          Text(
            text = "${remainSecs}s",
            style = ManorTextStyles.HudTimer,
            fontSize = if (compact) 7.sp else 8.sp,
            color = Color.White,
          )
        }
      }
    }

    // 8. Needed-for-order top-left emerald check dot
    if (isNeededForOrder && !isCobwebbed && !isBubble) {
      Box(
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(2.dp)
          .size(if (compact) 11.dp else 13.dp)
          .clip(CircleShape)
          .background(colors.emeraldServe)
          .border(1.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "✓",
          color = Color.White,
          fontSize = if (compact) 7.sp else 8.sp,
          fontWeight = FontWeight.ExtraBold,
          lineHeight = 9.sp,
        )
      }
    }

    // 9. Bottom-right Tier level badge
    if (showLevelBadge && item != null && item.maxLevel > 1 && !isBubble && !isCobwebbed) {
      val isMax = item.level >= item.maxLevel
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(2.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(
            if (isMax) colors.royalGold else colors.espressoInk.copy(alpha = 0.78f),
          )
          .padding(horizontal = if (compact) 3.dp else 4.dp, vertical = 1.dp),
      ) {
        Text(
          text = if (isMax) "${item.level}★" else "${item.level}",
          style = ManorTextStyles.TileLevelBadge,
          fontSize = if (compact) 7.5.sp else 8.5.sp,
          color = if (isMax) colors.espressoInk else Color.White,
        )
      }
    }
  }
}

@DrawableRes
internal fun resolveItemDrawable(item: ItemDef): Int {
  val raw = AssetRegistry.itemDrawable(item.spriteKey)
  if (raw != R.drawable.item_fallback) return raw
  val stripped = item.spriteKey.removePrefix("item_").ifBlank { item.id }
  val resolved = AssetRegistry.itemDrawable(stripped)
  return if (resolved != R.drawable.item_fallback) resolved else AssetRegistry.itemDrawable(item.id)
}

private data class ChainFraming(
  val topBg: Color,
  val bottomBg: Color,
  val border: Color,
)

private fun chainFraming(
  chain: ItemChain?,
  colors: com.example.echoesmanor.ui.theme.ManorExtendedColors,
): ChainFraming = when (chain) {
  ItemChain.BAKERY -> ChainFraming(Color(0xFFFFF8E8), Color(0xFFF3E2BD), colors.royalGold.copy(alpha = 0.45f))
  ItemChain.DAIRY -> ChainFraming(Color(0xFFF8FBFF), Color(0xFFE3EEF9), colors.boltAzure.copy(alpha = 0.35f))
  ItemChain.TEA -> ChainFraming(Color(0xFFF1FAF4), Color(0xFFD5EDE0), colors.emeraldServe.copy(alpha = 0.45f))
  ItemChain.ORCHARD -> ChainFraming(Color(0xFFFFF4EB), Color(0xFFF9DEC9), colors.burnishedCopper.copy(alpha = 0.45f))
  ItemChain.HEARTH -> ChainFraming(Color(0xFFFDF1EC), Color(0xFFF3D2C1), colors.burnishedCopper.copy(alpha = 0.55f))
  ItemChain.CRAFT -> ChainFraming(Color(0xFFF1F6FD), Color(0xFFD9E6F8), colors.royalSapphire.copy(alpha = 0.45f))
  ItemChain.ALCHEMY -> ChainFraming(Color(0xFFF6F0FC), Color(0xFFE5D7F4), colors.plumHeirloom.copy(alpha = 0.5f))
  ItemChain.REWARD -> ChainFraming(Color(0xFFFFF6DC), Color(0xFFFBE2A2), colors.royalGold.copy(alpha = 0.7f))
  ItemChain.CUISINE -> ChainFraming(Color(0xFFFFF5EA), Color(0xFFF6DEC2), colors.burnishedCopper.copy(alpha = 0.6f))
  ItemChain.GEN_PANTRY,
  ItemChain.GEN_TEA,
  ItemChain.GEN_ORCHARD,
  ItemChain.GEN_HEARTH,
  ItemChain.GEN_TABLEWARE,
  ItemChain.GEN_CELLAR -> ChainFraming(Color(0xFFF4ECDF), Color(0xFFE2D0B4), colors.oakInlay.copy(alpha = 0.75f))
  ItemChain.PASS_POMEGRANATE,
  ItemChain.PASS_HERB_BOX -> ChainFraming(Color(0xFFEBF7EF), Color(0xFFCDE9D7), colors.emeraldServe.copy(alpha = 0.65f))
  ItemChain.APP_SKILLET,
  ItemChain.APP_MORTAR,
  ItemChain.APP_SAMOVAR,
  ItemChain.APP_OVEN,
  ItemChain.APP_KAZAN -> ChainFraming(Color(0xFFFAF0E6), Color(0xFFEDD2BE), colors.burnishedCopper.copy(alpha = 0.75f))
  null -> ChainFraming(colors.elevatedVellum, colors.agedParchment, colors.parchmentBorder)
}
