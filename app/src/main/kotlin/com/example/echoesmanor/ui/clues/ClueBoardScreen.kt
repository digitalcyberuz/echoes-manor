package com.example.echoesmanor.ui.clues

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.echoesmanor.core.model.ActiveOrder
import com.example.echoesmanor.core.model.ClueDef
import com.example.echoesmanor.core.model.LocalizedText
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.OrderType
import com.example.echoesmanor.core.model.PortraitEmotion
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.components.CharacterMedallion
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.MysteryCanvasDark
import com.example.echoesmanor.ui.theme.MysteryInkLight
import com.example.echoesmanor.ui.theme.MysteryInkMuted
import com.example.echoesmanor.ui.theme.MysterySurfaceDark
import com.example.echoesmanor.ui.theme.MysterySurfaceElevatedDark
import com.example.echoesmanor.ui.theme.manorColors

private val DOSSIER_SUSPECT_IDS = listOf(
  "char_iskandar",
  "char_farhod",
  "char_yasmin",
  "char_nigora",
  "char_davron",
  "char_kamila",
)

/**
 * Mystery Clue Board displaying:
 * - Active Evidence Order callout
 * - Pin-link deduction web across the 12 forensic clues
 * - 12 Forensic Clues catalog (`AssetRegistry.clueDrawable`)
 * - 6 Suspect Dossiers (`char_iskandar`, `char_farhod`, `char_yasmin`, `char_nigora`, `char_davron`, `char_kamila`) with affinity meters
 */
@Composable
fun ClueBoardScreen(
  state: ManorGameState,
  catalog: CatalogBundle,
  onPinClue: (clueId: String) -> Unit,
  onClaimDeduction: (clueId: String) -> Unit,
  onNavigateToBoard: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = MaterialTheme.manorColors
  val clues = catalog.clues
  val evidenceOrders = remember(state.activeOrders) {
    state.activeOrders.filter { it.orderType == OrderType.EVIDENCE }
  }

  var selectedClueId by remember(clues, state.clueState.discoveredClueIds) {
    mutableStateOf(
      clues.firstOrNull { it.id in state.clueState.discoveredClueIds }?.id
        ?: clues.firstOrNull()?.id,
    )
  }

  val discoveredCount = state.clueState.discoveredClueIds.size
  val pinnedCount = state.clueState.pinnedClueIds.size

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MysteryCanvasDark),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Mystery Study Header
    item(key = "clue_header") {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MysterySurfaceDark,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, colors.brassHairline.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings["clues.title"],
              style = ManorTextStyles.MysteryStamp,
              color = MysteryInkLight,
            )
            Text(
              text = LocalizedText(
                "Qalʼa-i-Nur tergov jildi · $discoveredCount/${clues.size} dalil · $pinnedCount qadalgan",
                "Qal'a-i-Noor Case File · $discoveredCount/${clues.size} found · $pinnedCount pinned",
              ).get(strings.language),
              style = MaterialTheme.typography.bodySmall,
              color = MysteryInkMuted,
            )
          }
          Image(
            painter = painterResource(AssetRegistry.overlayDrawable("clue_pin")),
            contentDescription = null,
            modifier = Modifier.size(32.dp),
          )
        }
      }
    }

    // 2. Active Evidence Order Callout
    item(key = "evidence_callout") {
      EvidenceOrderCalloutCard(
        evidenceOrders = evidenceOrders,
        catalog = catalog,
        strings = strings,
        onNavigateToBoard = onNavigateToBoard,
      )
    }

    // 3. Interactive Pin-Link Deduction Corkboard Web
    item(key = "pin_link_web") {
      PinLinkDeductionWeb(
        clues = clues,
        selectedClueId = selectedClueId,
        state = state,
        strings = strings,
        onSelectClue = { selectedClueId = it },
      )
    }

    // 4. Focused Clue Deduction Card
    val focusedClue = clues.firstOrNull { it.id == selectedClueId }
    if (focusedClue != null) {
      item(key = "focused_clue_${focusedClue.id}") {
        FocusedClueDossierCard(
          clue = focusedClue,
          catalog = catalog,
          state = state,
          strings = strings,
          onPinClue = { onPinClue(focusedClue.id) },
          onClaimDeduction = { onClaimDeduction(focusedClue.id) },
          onSelectLinkedClue = { selectedClueId = it },
        )
      }
    }

    // 5. All 12 Forensic Clues Section
    item(key = "all_clues_header") {
      Text(
        text = LocalizedText(
          "Barcha 12 sud dalillari",
          "All 12 Forensic Clues",
        ).get(strings.language),
        style = MaterialTheme.typography.titleMedium,
        color = MysteryInkLight,
      )
    }

    items(clues, key = { it.id }) { clue ->
      ClueSummaryRowCard(
        clue = clue,
        isSelected = clue.id == selectedClueId,
        state = state,
        strings = strings,
        onClick = { selectedClueId = clue.id },
        onPinClue = { onPinClue(clue.id) },
      )
    }

    // 6. Suspect Dossiers (6 Named Characters with Affinity Meters)
    item(key = "suspects_header") {
      Text(
        text = LocalizedText(
          "Gumonlanuvchilar va Yaqinlik",
          "Suspect Dossiers & Affinity",
        ).get(strings.language),
        style = MaterialTheme.typography.titleMedium,
        color = MysteryInkLight,
        modifier = Modifier.padding(top = 4.dp),
      )
    }

    items(DOSSIER_SUSPECT_IDS, key = { it }) { charId ->
      SuspectDossierCard(
        characterId = charId,
        clues = clues,
        state = state,
        strings = strings,
      )
    }
  }
}

@Composable
private fun EvidenceOrderCalloutCard(
  evidenceOrders: List<ActiveOrder>,
  catalog: CatalogBundle,
  strings: StringTable,
  onNavigateToBoard: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val primaryOrder = evidenceOrders.firstOrNull()

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MysterySurfaceElevatedDark,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.5.dp, colors.plumHeirloom, RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = colors.plumHeirloom,
        ) {
          Text(
            text = strings["orders.evidence_tag"],
            style = MaterialTheme.typography.labelMedium,
            color = colors.elevatedVellum,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        if (primaryOrder != null && primaryOrder.rewardStars > 0) {
          Text(
            text = "+${primaryOrder.rewardStars} ⭐  +${primaryOrder.rewardCoins} 🪙",
            style = MaterialTheme.typography.labelMedium,
            color = colors.royalGold,
          )
        }
      }

      if (primaryOrder != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CharacterMedallion(
            characterId = primaryOrder.characterId,
            emotion = PortraitEmotion.SUSPICIOUS,
            size = 46.dp,
            showEmotionBadge = true,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings["characters.${normalizeCharKey(primaryOrder.characterId)}.name"],
              style = MaterialTheme.typography.titleSmall,
              color = MysteryInkLight,
            )
            Text(
              text = strings[primaryOrder.quoteKey],
              style = MaterialTheme.typography.bodySmall,
              color = MysteryInkMuted,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            primaryOrder.requiredItemIds.forEach { itemId ->
              val item = catalog.findItem(itemId)
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MysterySurfaceDark,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Image(
                    painter = painterResource(AssetRegistry.itemDrawable(item?.spriteKey ?: itemId)),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                  )
                  Text(
                    text = item?.let { strings[it.nameKey] } ?: itemId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MysteryInkLight,
                    maxLines = 1,
                  )
                }
              }
            }
          }

          Button(
            onClick = onNavigateToBoard,
            colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              text = strings["nav.board"],
              style = MaterialTheme.typography.labelMedium,
              color = colors.elevatedVellum,
            )
          }
        }
      } else {
        Text(
          text = LocalizedText(
            "Hozirda faol dalil buyurtmasi yoʻq. Qasr vazifalarini bajarishda davom eting!",
            "No active Evidence Order right now. Complete Chore Book tasks to trigger the next investigation.",
          ).get(strings.language),
          style = MaterialTheme.typography.bodySmall,
          color = MysteryInkMuted,
        )
      }
    }
  }
}

@Composable
private fun PinLinkDeductionWeb(
  clues: List<ClueDef>,
  selectedClueId: String?,
  state: ManorGameState,
  strings: StringTable,
  onSelectClue: (String) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val rows = remember(clues) { clues.chunked(4) }
  val selectedClue = clues.firstOrNull { it.id == selectedClueId }
  val linkedSet = selectedClue?.linksToClueIds?.toSet() ?: emptySet()

  // Normalized (x, y) anchor coordinates inside the 3x4 corkboard matrix for thread lines
  val nodePositions = remember(clues) {
    val map = mutableMapOf<String, Pair<Float, Float>>()
    clues.forEachIndexed { idx, clue ->
      val row = idx / 4
      val col = idx % 4
      val xFrac = (col + 0.5f) / 4f
      val yFrac = (row + 0.5f) / 3f
      map[clue.id] = xFrac to yFrac
    }
    map
  }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MysterySurfaceDark,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, colors.brassHairline.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = LocalizedText("Bogʻliq Dalillar Xaritasi", "Pin-Link Deduction Web").get(strings.language),
        style = MaterialTheme.typography.titleSmall,
        color = colors.royalGold,
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(MysteryCanvasDark.copy(alpha = 0.7f))
          .border(1.dp, colors.parchmentBorder.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
      ) {
        // Draw yarn/thread connection lines between linked clues
        Canvas(modifier = Modifier.fillMaxSize()) {
          val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
          clues.forEach { source ->
            val from = nodePositions[source.id] ?: return@forEach
            source.linksToClueIds.forEach { targetId ->
              if (source.id < targetId) {
                val to = nodePositions[targetId] ?: return@forEach
                val bothPinned = source.id in state.clueState.pinnedClueIds &&
                  targetId in state.clueState.pinnedClueIds
                val isHighlighted = source.id == selectedClueId || targetId == selectedClueId
                val lineColor = when {
                  bothPinned -> colors.emeraldServe
                  isHighlighted -> colors.royalGold
                  else -> colors.plumHeirloom.copy(alpha = 0.45f)
                }
                drawLine(
                  color = lineColor,
                  start = Offset(from.first * size.width, from.second * size.height),
                  end = Offset(to.first * size.width, to.second * size.height),
                  strokeWidth = if (bothPinned || isHighlighted) 4f else 2f,
                  pathEffect = if (bothPinned) null else dash,
                )
              }
            }
          }
        }

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp, horizontal = 6.dp),
          verticalArrangement = Arrangement.SpaceEvenly,
        ) {
          rows.forEach { rowClues ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              rowClues.forEach { clue ->
                val discovered = clue.id in state.clueState.discoveredClueIds
                val pinned = clue.id in state.clueState.pinnedClueIds
                val isSelected = clue.id == selectedClueId
                val isLinkedToSelected = clue.id in linkedSet
                val borderColor = when {
                  isSelected -> colors.royalGold
                  pinned -> colors.emeraldServe
                  isLinkedToSelected -> colors.plumHeirloom
                  else -> Color.White.copy(alpha = 0.22f)
                }
                val silhouetteFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (discovered) MysterySurfaceElevatedDark else MysterySurfaceDark)
                    .border(if (isSelected || pinned) 2.dp else 1.dp, borderColor, CircleShape)
                    .clickable { onSelectClue(clue.id) },
                ) {
                  Image(
                    painter = painterResource(AssetRegistry.clueDrawable(clue.spriteKey)),
                    contentDescription = if (discovered) strings[clue.titleKey] else "???",
                    colorFilter = if (discovered) null else silhouetteFilter,
                    modifier = Modifier
                      .size(34.dp)
                      .alpha(if (discovered) 1f else 0.35f),
                  )
                  if (pinned) {
                    Image(
                      painter = painterResource(AssetRegistry.overlayDrawable("clue_pin")),
                      contentDescription = null,
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp),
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
}

@Composable
private fun FocusedClueDossierCard(
  clue: ClueDef,
  catalog: CatalogBundle,
  state: ManorGameState,
  strings: StringTable,
  onPinClue: () -> Unit,
  onClaimDeduction: () -> Unit,
  onSelectLinkedClue: (String) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val isDiscovered = clue.id in state.clueState.discoveredClueIds
  val isPinned = clue.id in state.clueState.pinnedClueIds
  val isDeductionClaimed = clue.id in state.clueState.claimedDeductionClueIds
  val linkedPinnedCount = clue.linksToClueIds.count { it in state.clueState.pinnedClueIds }
  val canClaimDeduction = isPinned && !isDeductionClaimed &&
    (clue.linksToClueIds.isEmpty() || linkedPinnedCount > 0)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = colors.elevatedVellum,
    modifier = Modifier
      .fillMaxWidth()
      .border(2.dp, colors.royalGold, RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(AssetRegistry.clueDrawable(clue.spriteKey)),
          contentDescription = null,
          modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.agedParchment)
            .padding(6.dp)
            .alpha(if (isDiscovered) 1f else 0.4f),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isDiscovered) strings[clue.titleKey] else "???",
            style = MaterialTheme.typography.titleMedium,
            color = colors.espressoInk,
          )
          Text(
            text = "${strings["clues.suspect_label"]}: ${strings["characters.${normalizeCharKey(clue.suspectId)}.name"]}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.burnishedCopper,
          )
          Text(
            text = "${clue.sourceTaskId} · ${strings.format("castle.day_label", "day" to clue.evidenceOrderTriggerDay)}",
            style = MaterialTheme.typography.labelSmall,
            color = colors.umberMuted,
          )
        }
      }

      if (isDiscovered) {
        Text(
          text = strings[clue.summaryKey],
          style = MaterialTheme.typography.bodyMedium,
          color = colors.espressoInk,
        )

        if (isPinned) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.plumContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = strings[clue.deductionKey],
              style = MaterialTheme.typography.bodyMedium,
              color = colors.espressoInk,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(10.dp),
            )
          }
        }

        // Linked clues row
        if (clue.linksToClueIds.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            clue.linksToClueIds.forEach { linkId ->
              val linkedClue = catalog.cluesById[linkId]
              val linkPinned = linkId in state.clueState.pinnedClueIds
              val linkDiscovered = linkId in state.clueState.discoveredClueIds
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (linkPinned) colors.emeraldContainer else colors.agedParchment,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { onSelectLinkedClue(linkId) },
              ) {
                Text(
                  text = if (linkDiscovered && linkedClue != null) {
                    "${if (linkPinned) "📌 " else ""}${strings[linkedClue.titleKey]}"
                  } else {
                    "???"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.espressoInk,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (!isPinned) {
            Button(
              onClick = onPinClue,
              colors = ButtonDefaults.buttonColors(containerColor = colors.plumHeirloom),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = strings["clues.pin_action"],
                style = MaterialTheme.typography.labelLarge,
                color = colors.elevatedVellum,
              )
            }
          } else if (!isDeductionClaimed) {
            Button(
              onClick = onClaimDeduction,
              enabled = canClaimDeduction,
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emeraldServe,
                disabledContainerColor = colors.disabledCta,
              ),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = "${strings["clues.claim_deduction"]} (+${clue.deductionRewardGems} 💎)",
                style = MaterialTheme.typography.labelLarge,
                color = colors.elevatedVellum,
              )
            }
          } else {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = colors.emeraldContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "✓",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = colors.emeraldServe,
                )
                Text(
                  text = LocalizedText("Xulosa olindi", "Deduction Claimed").get(strings.language),
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.emeraldServe,
                )
              }
            }
          }
        }
      } else {
        Text(
          text = LocalizedText(
            "Bu dalil hali topilmagan (${clue.sourceTaskId} vazifasini yoki dalil buyurtmasini bajaring).",
            "Clue not yet uncovered (complete ${clue.sourceTaskId} or its Evidence Order).",
          ).get(strings.language),
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
        )
      }
    }
  }
}

@Composable
private fun ClueSummaryRowCard(
  clue: ClueDef,
  isSelected: Boolean,
  state: ManorGameState,
  strings: StringTable,
  onClick: () -> Unit,
  onPinClue: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val isDiscovered = clue.id in state.clueState.discoveredClueIds
  val isPinned = clue.id in state.clueState.pinnedClueIds

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isSelected) MysterySurfaceElevatedDark else MysterySurfaceDark,
    modifier = Modifier
      .fillMaxWidth()
      .border(
        width = if (isSelected) 1.5.dp else 1.dp,
        color = if (isSelected) colors.royalGold else Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
      )
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Image(
        painter = painterResource(AssetRegistry.clueDrawable(clue.spriteKey)),
        contentDescription = null,
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(MysteryCanvasDark)
          .padding(4.dp)
          .alpha(if (isDiscovered) 1f else 0.35f),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (isDiscovered) strings[clue.titleKey] else "???",
          style = MaterialTheme.typography.titleSmall,
          color = if (isDiscovered) MysteryInkLight else MysteryInkMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${strings["characters.${normalizeCharKey(clue.suspectId)}.name"]} · ${clue.sourceTaskId}",
          style = MaterialTheme.typography.bodySmall,
          color = MysteryInkMuted,
          maxLines = 1,
        )
      }

      when {
        isPinned -> {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.emeraldServe,
          ) {
            Text(
              text = "📌",
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        isDiscovered -> {
          Button(
            onClick = onPinClue,
            colors = ButtonDefaults.buttonColors(containerColor = colors.plumHeirloom),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = strings["clues.pin_action"],
              style = MaterialTheme.typography.labelSmall,
              color = colors.elevatedVellum,
            )
          }
        }
        else -> {
          Text(
            text = "🔒",
            style = MaterialTheme.typography.labelMedium,
            color = MysteryInkMuted,
          )
        }
      }
    }
  }
}

@Composable
private fun SuspectDossierCard(
  characterId: String,
  clues: List<ClueDef>,
  state: ManorGameState,
  strings: StringTable,
) {
  val colors = MaterialTheme.manorColors
  val charKey = normalizeCharKey(characterId)
  val affinity = state.clueState.characterAffinity[charKey]
    ?: state.clueState.characterAffinity[characterId]
    ?: 0
  val maxAffinity = 45
  val fraction = (affinity.toFloat() / maxAffinity.toFloat()).coerceIn(0f, 1f)
  val linkedClues = clues.filter { normalizeCharKey(it.suspectId) == charKey }
  val foundLinked = linkedClues.count { it.id in state.clueState.discoveredClueIds }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MysterySurfaceDark,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, colors.brassHairline.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      CharacterMedallion(
        characterId = characterId,
        emotion = if (affinity >= 15) PortraitEmotion.HAPPY else PortraitEmotion.NEUTRAL,
        size = 54.dp,
        showEmotionBadge = affinity > 0,
      )

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings["characters.$charKey.name"],
            style = MaterialTheme.typography.titleSmall,
            color = MysteryInkLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = LocalizedText(
              "Dalillar: $foundLinked/${linkedClues.size}",
              "Clues: $foundLinked/${linkedClues.size}",
            ).get(strings.language),
            style = MaterialTheme.typography.labelSmall,
            color = colors.royalGold,
          )
        }
        Text(
          text = strings["characters.$charKey.role"],
          style = MaterialTheme.typography.bodySmall,
          color = MysteryInkMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LinearProgressIndicator(
            progress = { fraction },
            color = colors.emeraldServe,
            trackColor = MysteryCanvasDark,
            modifier = Modifier
              .weight(1f)
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
          )
          Text(
            text = LocalizedText("Ishonch $affinity/$maxAffinity", "Affinity $affinity/$maxAffinity").get(strings.language),
            style = MaterialTheme.typography.labelSmall,
            color = MysteryInkLight,
            textAlign = TextAlign.End,
          )
        }
      }
    }
  }
}

private fun normalizeCharKey(raw: String): String =
  raw.removePrefix("char_").trim().lowercase()
