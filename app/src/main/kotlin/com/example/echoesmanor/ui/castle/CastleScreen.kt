package com.example.echoesmanor.ui.castle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.ChoreTaskDef
import com.example.echoesmanor.core.model.DayDef
import com.example.echoesmanor.core.model.LocalizedText
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.PortraitEmotion
import com.example.echoesmanor.core.model.StyleOptionDef
import com.example.echoesmanor.core.model.TaskType
import com.example.echoesmanor.core.model.WingDef
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.components.CharacterMedallion
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.manorColors

/**
 * Castle Restoration & Chore Book screen:
 * - Wing selector (Wings 1..5)
 * - Layered Wing Diorama viewport with style accent tint/badge and Season 1 progress (15 Days / 90 Tasks)
 * - Chore Book task list grouped by Day (coinCost / starCost, lock/unlock/done, "🎨" style button)
 * - Collapsible 28% bottom Style Picker drawer (3 Wing themes, single active checkmark)
 * - 5-Emotion Character Cutscene Overlay with dialogue choices
 */
@Composable
fun CastleScreen(
  state: ManorGameState,
  catalog: CatalogBundle,
  onCompleteTask: (taskId: String) -> Unit,
  onSelectStyle: (wingIndex: Int, styleIndex: Int) -> Unit,
  onSelectDialogueChoice: (taskId: String, choiceIndex: Int) -> Unit,
  modifier: Modifier = Modifier,
  activeCutsceneTaskId: String? = null,
  onDismissCutscene: () -> Unit = {},
  onClaimDayChest: (day: Int) -> Unit = {},
) {
  val strings = LocalStrings.current
  val colors = MaterialTheme.manorColors
  val wings = catalog.wingsCatalog.wings

  var selectedWingIndex by remember(state.currentWingIndex) {
    mutableIntStateOf(state.currentWingIndex.coerceIn(1, wings.size.coerceAtLeast(1)))
  }
  val selectedWing = wings.firstOrNull { it.index == selectedWingIndex } ?: wings.firstOrNull()

  var isStyleDrawerOpen by remember { mutableStateOf(false) }
  var isStyleDrawerCollapsed by remember { mutableStateOf(false) }
  var previewStyleIndex by remember(selectedWingIndex, state.decorChoices) {
    mutableIntStateOf(state.decorChoices[selectedWingIndex] ?: 0)
  }
  var localReplayTaskId by remember { mutableStateOf<String?>(null) }

  val totalTasks = catalog.wingsCatalog.tasks.size.coerceAtLeast(90)
  val completedTotal = state.completedTaskIds.size
  val orderedTasks = catalog.wingsCatalog.tasks
  val firstIncompleteTaskId = remember(orderedTasks, state.completedTaskIds) {
    orderedTasks.firstOrNull { it.id !in state.completedTaskIds }?.id
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(colors.warmParchment),
  ) {
    val maxScreenHeight = maxHeight
    val drawerHeightTarget = when {
      !isStyleDrawerOpen -> 0.dp
      isStyleDrawerCollapsed -> 52.dp
      else -> (maxScreenHeight * 0.28f).coerceIn(168.dp, 248.dp)
    }
    val animatedDrawerHeight by animateDpAsState(
      targetValue = drawerHeightTarget,
      animationSpec = tween(durationMillis = 240),
      label = "styleDrawerHeight",
    )

    Column(modifier = Modifier.fillMaxSize()) {
      // 1. Wing Selector (Wings 1..5)
      WingSelectorBar(
        wings = wings,
        selectedWingIndex = selectedWingIndex,
        state = state,
        tasks = orderedTasks,
        strings = strings,
        onSelectWing = { wingIdx ->
          selectedWingIndex = wingIdx
          previewStyleIndex = state.decorChoices[wingIdx] ?: 0
        },
      )

      // 2. Layered Wing Diorama + Chore Book List
      if (selectedWing != null) {
        val wingTasks = orderedTasks.filter { it.wingIndex == selectedWing.index }
        val wingCompletedCount = wingTasks.count { it.id in state.completedTaskIds }
        val isWingRestored = wingTasks.isNotEmpty() && wingCompletedCount == wingTasks.size
        val activeStyleIndex = if (isStyleDrawerOpen) {
          previewStyleIndex
        } else {
          state.decorChoices[selectedWing.index] ?: 0
        }
        val activeStyle = selectedWing.styleOptions.firstOrNull { it.index == activeStyleIndex }
          ?: selectedWing.styleOptions.firstOrNull()
        val wingDays = catalog.wingsCatalog.days.filter { it.wingIndex == selectedWing.index }

        LazyColumn(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 8.dp,
            bottom = 16.dp + animatedDrawerHeight,
          ),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item(key = "diorama_${selectedWing.index}") {
            WingDioramaCard(
              wing = selectedWing,
              isRestored = isWingRestored,
              wingCompleted = wingCompletedCount,
              wingTotal = wingTasks.size,
              seasonCompleted = completedTotal,
              seasonTotal = totalTasks,
              currentDay = state.currentDay,
              activeStyle = activeStyle,
              strings = strings,
              onOpenStyleDrawer = {
                previewStyleIndex = state.decorChoices[selectedWing.index] ?: 0
                isStyleDrawerOpen = true
                isStyleDrawerCollapsed = false
              },
            )
          }

          item(key = "chore_header_${selectedWing.index}") {
            ChoreBookSectionHeader(
              wing = selectedWing,
              completedCount = wingCompletedCount,
              totalCount = wingTasks.size,
              strings = strings,
            )
          }

          wingDays.forEach { dayDef ->
            val dayTasks = dayDef.taskIds.mapNotNull { id -> catalog.tasksById[id] }
            item(key = "day_header_${dayDef.day}") {
              DayHeaderCard(
                dayDef = dayDef,
                dayTasks = dayTasks,
                completedTaskIds = state.completedTaskIds,
                claimedDayChestDays = state.claimedDayChestDays,
                strings = strings,
                onClaimDayChest = { onClaimDayChest(dayDef.day) },
              )
            }

            items(dayTasks, key = { it.id }) { task ->
              val isDone = task.id in state.completedTaskIds
              val isUnlocked = isDone || task.id == firstIncompleteTaskId
              val canAfford = state.economy.coins >= task.coinCost && state.economy.stars >= task.starCost
              ChoreTaskCard(
                task = task,
                isDone = isDone,
                isUnlocked = isUnlocked,
                canAfford = canAfford,
                strings = strings,
                onComplete = { onCompleteTask(task.id) },
                onOpenStylePicker = {
                  previewStyleIndex = state.decorChoices[selectedWing.index] ?: 0
                  isStyleDrawerOpen = true
                  isStyleDrawerCollapsed = false
                },
                onReplayDialogue = { localReplayTaskId = task.id },
              )
            }
          }
        }
      }
    }

    // 3. Collapsible 28% Bottom Style Picker Drawer
    if (selectedWing != null && selectedWing.styleOptions.isNotEmpty() && animatedDrawerHeight > 0.dp) {
      StylePickerBottomDrawer(
        wing = selectedWing,
        committedStyleIndex = state.decorChoices[selectedWing.index] ?: 0,
        previewStyleIndex = previewStyleIndex,
        isCollapsed = isStyleDrawerCollapsed,
        drawerHeight = animatedDrawerHeight,
        strings = strings,
        onToggleCollapse = { isStyleDrawerCollapsed = !isStyleDrawerCollapsed },
        onSelectPreview = { previewStyleIndex = it },
        onConfirmStyle = {
          onSelectStyle(selectedWing.index, previewStyleIndex)
          isStyleDrawerOpen = false
          isStyleDrawerCollapsed = false
        },
        onDismiss = {
          previewStyleIndex = state.decorChoices[selectedWing.index] ?: 0
          isStyleDrawerOpen = false
          isStyleDrawerCollapsed = false
        },
        modifier = Modifier.align(Alignment.BottomCenter),
      )
    }

    // 4. 5-Emotion Character Cutscene Overlay
    val resolvedCutsceneTaskId = activeCutsceneTaskId ?: localReplayTaskId
    val cutsceneTask = resolvedCutsceneTaskId?.let { catalog.tasksById[it] }
      ?.takeIf { it.dialogueBeats.isNotEmpty() }

    AnimatedVisibility(
      visible = cutsceneTask != null,
      enter = fadeIn(tween(200)),
      exit = fadeOut(tween(180)),
      modifier = Modifier.fillMaxSize(),
    ) {
      if (cutsceneTask != null) {
        CutsceneDialogueOverlay(
          task = cutsceneTask,
          state = state,
          strings = strings,
          onSelectChoice = { choiceIdx -> onSelectDialogueChoice(cutsceneTask.id, choiceIdx) },
          onDismiss = {
            if (activeCutsceneTaskId != null) {
              onDismissCutscene()
            }
            localReplayTaskId = null
          },
        )
      }
    }
  }
}

@Composable
private fun WingSelectorBar(
  wings: List<WingDef>,
  selectedWingIndex: Int,
  state: ManorGameState,
  tasks: List<ChoreTaskDef>,
  strings: StringTable,
  onSelectWing: (Int) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.elevatedVellum)
      .border(1.dp, colors.parchmentBorder)
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    wings.forEach { wing ->
      val wingTasks = tasks.filter { it.wingIndex == wing.index }
      val doneCount = wingTasks.count { it.id in state.completedTaskIds }
      val isSelected = wing.index == selectedWingIndex
      val isLocked = wing.index > state.currentWingIndex && doneCount == 0
      val bgColor by animateColorAsState(
        targetValue = when {
          isSelected -> colors.royalSapphire
          doneCount == wingTasks.size && wingTasks.isNotEmpty() -> colors.emeraldContainer
          else -> colors.agedParchment
        },
        label = "wingTabBg",
      )
      val textColor = if (isSelected) colors.elevatedVellum else colors.espressoInk

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = Modifier
          .border(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) colors.royalGold else colors.parchmentBorder,
            shape = RoundedCornerShape(14.dp),
          )
          .clip(RoundedCornerShape(14.dp))
          .clickable { onSelectWing(wing.index) },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (isLocked) {
            Text(
              text = "🔒",
              fontSize = 11.sp,
              color = textColor.copy(alpha = 0.8f),
            )
          }
          Column {
            Text(
              text = LocalizedText("${wing.index}-Qanot", "Wing ${wing.index}").get(strings.language),
              style = MaterialTheme.typography.labelLarge,
              color = textColor,
              maxLines = 1,
            )
            Text(
              text = "$doneCount/${wingTasks.size}",
              style = MaterialTheme.typography.labelSmall,
              color = textColor.copy(alpha = 0.85f),
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WingDioramaCard(
  wing: WingDef,
  isRestored: Boolean,
  wingCompleted: Int,
  wingTotal: Int,
  seasonCompleted: Int,
  seasonTotal: Int,
  currentDay: Int,
  activeStyle: StyleOptionDef?,
  strings: StringTable,
  onOpenStyleDrawer: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val primaryAccent = parseHexColor(activeStyle?.primaryHex, colors.royalSapphire)
  val secondaryAccent = parseHexColor(activeStyle?.accentHex, colors.royalGold)
  val progress = (wingCompleted.toFloat() / wingTotal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
  val seasonProgress = (seasonCompleted.toFloat() / seasonTotal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = colors.elevatedVellum,
    tonalElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .border(2.dp, secondaryAccent.copy(alpha = 0.85f), RoundedCornerShape(18.dp)),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(216.dp)
          .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
      ) {
        Image(
          painter = painterResource(AssetRegistry.wingDrawable(wing.index, isRestored)),
          contentDescription = strings[wing.titleKey],
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )

        // Style accent tint + gradient scrim for legible HUD overlays
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  primaryAccent.copy(alpha = if (isRestored) 0.16f else 0.28f),
                  Color.Transparent,
                  colors.slateMystery.copy(alpha = 0.78f),
                ),
              ),
            ),
        )

        // Top-left status + Day/Season progress badge
        Row(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isRestored) colors.emeraldServe else colors.slateMystery.copy(alpha = 0.86f),
          ) {
            Text(
              text = if (isRestored) {
                strings["castle.complete"]
              } else {
                LocalizedText("Taʼmir kutmoqda", "Needs Restoration").get(strings.language)
              },
              style = MaterialTheme.typography.labelMedium,
              color = colors.elevatedVellum,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.elevatedVellum.copy(alpha = 0.92f),
          ) {
            Text(
              text = LocalizedText(
                "$currentDay/15-Kun · $seasonCompleted/$seasonTotal",
                "Day $currentDay/15 · $seasonCompleted/$seasonTotal",
              ).get(strings.language),
              style = MaterialTheme.typography.labelMedium,
              color = colors.espressoInk,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }

        // Top-right Style Accent Badge + "🎨" quick trigger
        if (activeStyle != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.elevatedVellum.copy(alpha = 0.94f),
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(10.dp)
              .border(1.5.dp, secondaryAccent, RoundedCornerShape(12.dp))
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onOpenStyleDrawer),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Image(
                painter = painterResource(AssetRegistry.styleAccentDrawable(activeStyle.index)),
                contentDescription = null,
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape),
              )
              Text(
                text = "🎨",
                fontSize = 12.sp,
              )
            }
          }
        }

        // Restored Cast presence medallions (only appear once wing work has begun)
        if (wingCompleted > 0) {
          val wingCast = remember(wing.index) { castForWing(wing.index) }
          Row(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(end = 10.dp, bottom = 46.dp),
            horizontalArrangement = Arrangement.spacedBy((-6).dp),
          ) {
            wingCast.forEach { charId ->
              CharacterMedallion(
                characterId = charId,
                emotion = PortraitEmotion.HAPPY,
                size = 30.dp,
                isHighlighted = true,
              )
            }
          }
        }

        // Bottom Title & Subtitle overlay
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
          Text(
            text = strings[wing.titleKey],
            style = MaterialTheme.typography.titleLarge,
            color = colors.elevatedVellum,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = strings[wing.subtitleKey],
            style = MaterialTheme.typography.bodySmall,
            color = colors.elevatedVellum.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Progress Footer inside Diorama Card
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = activeStyle?.let { strings[it.labelKey] } ?: "",
            style = MaterialTheme.typography.labelMedium,
            color = primaryAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "$wingCompleted / $wingTotal",
            style = ManorTextStyles.HudCounter,
            color = colors.espressoInk,
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          color = colors.emeraldServe,
          trackColor = colors.agedParchment,
          modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(4.dp)),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = LocalizedText(
              "1-Mavsum umumiy jarayoni: $seasonCompleted / $seasonTotal vazifa",
              "Season 1 Progress: $seasonCompleted / $seasonTotal tasks",
            ).get(strings.language),
            style = MaterialTheme.typography.bodySmall,
            color = colors.umberMuted,
          )
          Text(
            text = "${(seasonProgress * 100).toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = colors.royalGold,
          )
        }
      }
    }
  }
}

@Composable
private fun ChoreBookSectionHeader(
  wing: WingDef,
  completedCount: Int,
  totalCount: Int,
  strings: StringTable,
) {
  val colors = MaterialTheme.manorColors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "${strings["castle.chore_book"]} · ${strings[wing.titleKey]}",
      style = MaterialTheme.typography.titleMedium,
      color = colors.espressoInk,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = colors.goldContainer,
    ) {
      Text(
        text = "$completedCount/$totalCount",
        style = MaterialTheme.typography.labelMedium,
        color = colors.espressoInk,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      )
    }
  }
}

@Composable
private fun DayHeaderCard(
  dayDef: DayDef,
  dayTasks: List<ChoreTaskDef>,
  completedTaskIds: Set<String>,
  claimedDayChestDays: Set<Int>,
  strings: StringTable,
  onClaimDayChest: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val allDayDone = dayTasks.isNotEmpty() && dayTasks.all { it.id in completedTaskIds }
  val chestClaimed = dayDef.day in claimedDayChestDays

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = colors.agedParchment,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, colors.parchmentBorder, RoundedCornerShape(12.dp)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "${strings.format("castle.day_label", "day" to dayDef.day)} — ${strings[dayDef.titleKey]}",
          style = MaterialTheme.typography.titleSmall,
          color = colors.espressoInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = strings.format("castle.day_chest", "day" to dayDef.day),
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (allDayDone) {
        if (chestClaimed) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.emeraldContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                text = "+${dayDef.completionChestStars} ⭐",
                style = MaterialTheme.typography.labelMedium,
                color = colors.emeraldServe,
              )
            }
          }
        } else {
          Button(
            onClick = onClaimDayChest,
            colors = ButtonDefaults.buttonColors(containerColor = colors.royalGold),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = "+${dayDef.completionChestStars} ⭐",
              style = MaterialTheme.typography.labelLarge,
              color = colors.espressoInk,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChoreTaskCard(
  task: ChoreTaskDef,
  isDone: Boolean,
  isUnlocked: Boolean,
  canAfford: Boolean,
  strings: StringTable,
  onComplete: () -> Unit,
  onOpenStylePicker: () -> Unit,
  onReplayDialogue: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val typeColor = when (task.type) {
    TaskType.STORY -> colors.royalSapphire
    TaskType.REPAIR -> colors.burnishedCopper
    TaskType.DECOR -> colors.royalGold
    TaskType.EVIDENCE -> colors.plumHeirloom
  }
  val typeContainer = when (task.type) {
    TaskType.STORY -> colors.sapphireContainer
    TaskType.REPAIR -> colors.copperContainer
    TaskType.DECOR -> colors.goldContainer
    TaskType.EVIDENCE -> colors.plumContainer
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = when {
      isDone -> colors.emeraldContainer.copy(alpha = 0.45f)
      isUnlocked -> colors.elevatedVellum
      else -> colors.agedParchment.copy(alpha = 0.65f)
    },
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (isUnlocked || isDone) 1f else 0.72f)
      .border(
        width = if (isUnlocked && !isDone) 1.5.dp else 1.dp,
        color = when {
          isDone -> colors.emeraldServe.copy(alpha = 0.5f)
          isUnlocked -> colors.royalGold
          else -> colors.parchmentBorder
        },
        shape = RoundedCornerShape(14.dp),
      ),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = typeContainer,
        ) {
          Text(
            text = "${task.id} · ${taskTypeLabel(task.type, strings.language)}",
            style = MaterialTheme.typography.labelSmall,
            color = typeColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (task.unlocksItemId != null) {
          Image(
            painter = painterResource(AssetRegistry.itemDrawable(task.unlocksItemId)),
            contentDescription = null,
            modifier = Modifier
              .size(26.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(colors.agedParchment)
              .padding(2.dp),
          )
        }
        if (task.clueId != null) {
          Image(
            painter = painterResource(AssetRegistry.clueDrawable(task.clueId)),
            contentDescription = null,
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape),
          )
        }
      }

      Text(
        text = strings[task.titleKey],
        style = MaterialTheme.typography.titleMedium,
        color = colors.espressoInk,
      )
      Text(
        text = strings[task.descKey],
        style = MaterialTheme.typography.bodyMedium,
        color = colors.umberMuted,
      )

      // Reward summary row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RewardPill("+${task.rewardXp} XP", colors.agedParchment, colors.espressoInk)
        if (task.rewardStars > 0) {
          RewardPill("+${task.rewardStars} ⭐", colors.plumContainer, colors.plumHeirloom)
        }
        if (task.rewardGems > 0) {
          RewardPill("+${task.rewardGems} 💎", colors.sapphireContainer, colors.royalSapphire)
        }
        if (task.rewardEnergy > 0) {
          RewardPill("+${task.rewardEnergy} ⚡", colors.sapphireContainer, colors.boltAzure)
        }
        if (task.rewardCoins > 0) {
          RewardPill("+${task.rewardCoins} 🪙", colors.goldContainer, colors.espressoInk)
        }
        if (task.rewardCardPackStars > 0) {
          RewardPill("${task.rewardCardPackStars}★ Pack", colors.goldContainer, colors.espressoInk)
        }
      }

      // Action bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isDone) {
          if (task.dialogueBeats.isNotEmpty()) {
            OutlinedButton(
              onClick = onReplayDialogue,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.padding(end = 6.dp),
            ) {
              Text(
                text = "▶",
                style = MaterialTheme.typography.labelSmall,
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = LocalizedText("Hikoya", "Story").get(strings.language),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }

          if (task.hasStyleChoice) {
            OutlinedButton(
              onClick = onOpenStylePicker,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.padding(end = 8.dp),
            ) {
              Text(
                text = "🎨 ${LocalizedText("Uslub", "Style").get(strings.language)}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.espressoInk,
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.emeraldServe,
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
                color = colors.elevatedVellum,
              )
              Text(
                text = strings["castle.complete"],
                style = MaterialTheme.typography.labelMedium,
                color = colors.elevatedVellum,
              )
            }
          }
        } else if (isUnlocked) {
          val costText = buildString {
            if (task.coinCost > 0) append("${strings.formatNumber(task.coinCost)} 🪙")
            if (task.starCost > 0) {
              if (isNotEmpty()) append(" · ")
              append("${task.starCost} ⭐")
            }
            if (isEmpty()) append(LocalizedText("Bepul", "Free").get(strings.language))
          }
          Button(
            onClick = onComplete,
            enabled = canAfford,
            colors = ButtonDefaults.buttonColors(
              containerColor = colors.emeraldServe,
              disabledContainerColor = colors.disabledCta,
            ),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          ) {
            Text(
              text = "${strings["castle.restore"]} · $costText",
              style = MaterialTheme.typography.labelLarge,
              color = colors.elevatedVellum,
              maxLines = 1,
            )
          }
        } else {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.disabledCta.copy(alpha = 0.55f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "🔒",
                fontSize = 11.sp,
                color = colors.umberMuted,
              )
              Text(
                text = LocalizedText("Yopiq", "Locked").get(strings.language),
                style = MaterialTheme.typography.labelMedium,
                color = colors.umberMuted,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StylePickerBottomDrawer(
  wing: WingDef,
  committedStyleIndex: Int,
  previewStyleIndex: Int,
  isCollapsed: Boolean,
  drawerHeight: Dp,
  strings: StringTable,
  onToggleCollapse: () -> Unit,
  onSelectPreview: (Int) -> Unit,
  onConfirmStyle: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors

  Surface(
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    color = colors.elevatedVellum,
    shadowElevation = 10.dp,
    modifier = modifier
      .fillMaxWidth()
      .height(drawerHeight)
      .border(
        width = 1.5.dp,
        color = colors.royalGold,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
      ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 14.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Handle + Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .weight(1f)
            .clickable(onClick = onToggleCollapse),
        ) {
          Text(
            text = if (isCollapsed) "▲" else "▼",
            style = MaterialTheme.typography.labelMedium,
            color = colors.espressoInk,
          )
          Text(
            text = "🎨 ${strings["castle.style_prompt"]}",
            style = MaterialTheme.typography.titleSmall,
            color = colors.espressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(28.dp),
        ) {
          Text(
            text = "✕",
            style = MaterialTheme.typography.labelLarge,
            color = colors.umberMuted,
          )
        }
      }

      if (!isCollapsed) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          wing.styleOptions.forEach { option ->
            // Single exclusive active checkmark (never dual checkmarks)
            val isSelected = previewStyleIndex == option.index
            val primaryColor = parseHexColor(option.primaryHex, colors.royalSapphire)
            val accentColor = parseHexColor(option.accentHex, colors.royalGold)

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (isSelected) colors.emeraldContainer.copy(alpha = 0.55f) else colors.agedParchment,
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 4.dp)
                .border(
                  width = if (isSelected) 2.dp else 1.dp,
                  color = if (isSelected) colors.emeraldServe else colors.parchmentBorder,
                  shape = RoundedCornerShape(14.dp),
                )
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectPreview(option.index) },
            ) {
              Box(modifier = Modifier.fillMaxSize()) {
                Column(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.Center,
                ) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .border(2.dp, accentColor, CircleShape)
                      .background(primaryColor.copy(alpha = 0.25f)),
                  ) {
                    Image(
                      painter = painterResource(AssetRegistry.styleAccentDrawable(option.index)),
                      contentDescription = strings[option.labelKey],
                      modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                    )
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = strings[option.labelKey],
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.espressoInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                if (isSelected) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(4.dp)
                      .size(18.dp)
                      .clip(CircleShape)
                      .background(colors.emeraldServe),
                  ) {
                    Text(
                      text = "✓",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = colors.elevatedVellum,
                    )
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (committedStyleIndex == previewStyleIndex) {
            Text(
              text = LocalizedText("Faol uslub", "Active Style").get(strings.language),
              style = MaterialTheme.typography.labelMedium,
              color = colors.emeraldServe,
              modifier = Modifier.padding(end = 10.dp),
            )
          }
          Button(
            onClick = onConfirmStyle,
            colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          ) {
            Text(
              text = LocalizedText("Tasdiqlash", "Confirm Style").get(strings.language),
              style = MaterialTheme.typography.labelLarge,
              color = colors.elevatedVellum,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CutsceneDialogueOverlay(
  task: ChoreTaskDef,
  state: ManorGameState,
  strings: StringTable,
  onSelectChoice: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  var beatIndex by remember(task.id) { mutableIntStateOf(0) }
  var selectedChoiceIndex by remember(task.id, beatIndex) {
    mutableStateOf(state.clueState.dialogueChoiceSelections[task.id])
  }

  val beats = task.dialogueBeats
  val currentBeat = beats[beatIndex.coerceIn(0, beats.lastIndex)]
  val emotionColor = when (currentBeat.emotion) {
    PortraitEmotion.NEUTRAL -> colors.royalGold
    PortraitEmotion.HAPPY -> colors.emeraldServe
    PortraitEmotion.SUSPICIOUS -> colors.slateMystery
    PortraitEmotion.SHOCKED -> colors.crimsonAlert
    PortraitEmotion.SAD -> colors.umberMuted
  }
  val emotionLabel = when (currentBeat.emotion) {
    PortraitEmotion.NEUTRAL -> LocalizedText("Xotirjam", "Neutral")
    PortraitEmotion.HAPPY -> LocalizedText("Mamnun", "Happy")
    PortraitEmotion.SUSPICIOUS -> LocalizedText("Shubhali", "Suspicious")
    PortraitEmotion.SHOCKED -> LocalizedText("Hayratda", "Shocked")
    PortraitEmotion.SAD -> LocalizedText("Mahzun", "Sad")
  }.get(strings.language)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.slateMystery.copy(alpha = 0.86f))
      .clickable(onClick = {})
      .padding(16.dp),
    contentAlignment = Alignment.BottomCenter,
  ) {
    AnimatedVisibility(
      visible = true,
      enter = slideInVertically { it / 2 } + fadeIn(),
      exit = slideOutVertically { it / 2 } + fadeOut(),
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.elevatedVellum,
        tonalElevation = 8.dp,
        modifier = Modifier
          .fillMaxWidth()
          .border(2.dp, emotionColor, RoundedCornerShape(22.dp)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Header: CharacterMedallion (5-emotion framed) + Name + Role + Beat indicator
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              CharacterMedallion(
                characterId = currentBeat.speakerId,
                emotion = currentBeat.emotion,
                size = 72.dp,
                showEmotionBadge = true,
                isHighlighted = true,
                contentDescription = strings["characters.${currentBeat.speakerId}.name"],
              )
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = emotionColor,
              ) {
                Text(
                  text = emotionLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.elevatedVellum,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = strings["characters.${currentBeat.speakerId}.name"],
                style = MaterialTheme.typography.titleLarge,
                color = colors.espressoInk,
              )
              Text(
                text = strings["characters.${currentBeat.speakerId}.role"],
                style = MaterialTheme.typography.bodySmall,
                color = colors.umberMuted,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "${strings[task.titleKey]} · ${beatIndex + 1}/${beats.size}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.royalGold,
              )
            }

            IconButton(onClick = onDismiss) {
              Text(
                text = "✕",
                style = MaterialTheme.typography.titleMedium,
                color = colors.umberMuted,
              )
            }
          }

          // Dialogue Speech Bubble
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.agedParchment.copy(alpha = 0.7f),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, colors.parchmentBorder, RoundedCornerShape(14.dp)),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = strings[currentBeat.lineKey],
                style = MaterialTheme.typography.bodyLarge,
                color = colors.espressoInk,
              )

              val pickedChoice = selectedChoiceIndex?.let { idx ->
                currentBeat.choices.firstOrNull { it.index == idx }
              }
              if (pickedChoice != null) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = colors.emeraldContainer,
                ) {
                  Text(
                    text = strings[pickedChoice.responseKey],
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.emeraldServe,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }
            }
          }

          // Interactive 3-Option Dialogue Choices (if present on this beat and not yet picked)
          if (currentBeat.choices.isNotEmpty() && selectedChoiceIndex == null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              currentBeat.choices.forEach { choice ->
                OutlinedButton(
                  onClick = {
                    selectedChoiceIndex = choice.index
                    onSelectChoice(choice.index)
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = strings[choice.labelKey],
                      style = MaterialTheme.typography.bodyMedium,
                      color = colors.espressoInk,
                      modifier = Modifier.weight(1f),
                    )
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = colors.goldContainer,
                    ) {
                      Text(
                        text = "+${choice.affinityDelta}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.espressoInk,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
              }
            }
          } else {
            val isLastBeat = beatIndex >= beats.lastIndex
            Button(
              onClick = {
                if (isLastBeat) {
                  onDismiss()
                } else {
                  beatIndex += 1
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = if (isLastBeat) {
                  LocalizedText("Yopish", "Continue").get(strings.language)
                } else {
                  LocalizedText("Keyingi", "Next").get(strings.language)
                },
                style = MaterialTheme.typography.labelLarge,
                color = colors.elevatedVellum,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun RewardPill(
  text: String,
  containerColor: Color,
  textColor: Color,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = containerColor,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = textColor,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
    )
  }
}

private fun taskTypeLabel(type: TaskType, language: AppLanguage): String = when (type) {
  TaskType.STORY -> LocalizedText("Hikoya", "Story").get(language)
  TaskType.REPAIR -> LocalizedText("Taʼmir", "Repair").get(language)
  TaskType.DECOR -> LocalizedText("Bezak", "Decor").get(language)
  TaskType.EVIDENCE -> LocalizedText("Dalil", "Evidence").get(language)
}

private fun castForWing(wingIndex: Int): List<String> = when (wingIndex) {
  1 -> listOf("char_timur", "char_farhod", "char_nigora")
  2 -> listOf("char_timur", "char_davron", "char_farhod")
  3 -> listOf("char_timur", "char_yasmin", "char_kamila")
  4 -> listOf("char_timur", "char_kamila", "char_iskandar")
  else -> listOf("char_timur", "char_farhod", "char_yasmin", "char_nigora")
}

private fun parseHexColor(hex: String?, fallback: Color): Color {
  if (hex.isNullOrBlank()) return fallback
  return runCatching {
    Color(android.graphics.Color.parseColor(hex))
  }.getOrDefault(fallback)
}
