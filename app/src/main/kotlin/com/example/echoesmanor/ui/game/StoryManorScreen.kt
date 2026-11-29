package com.example.echoesmanor.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.echoesmanor.game.AppLanguage
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.game.GameEngine
import com.example.echoesmanor.game.GameState
import com.example.echoesmanor.game.LocalizedText
import com.example.echoesmanor.game.RestorationTask
import com.example.echoesmanor.game.StoryChapter
import com.example.echoesmanor.ui.theme.AmberGold
import com.example.echoesmanor.ui.theme.ForestPrimary
import com.example.echoesmanor.ui.theme.InkDark
import com.example.echoesmanor.ui.theme.InkMuted
import com.example.echoesmanor.ui.theme.IvorySurface
import com.example.echoesmanor.ui.theme.SandSurface

@Composable
fun StoryManorScreen(
  state: GameState,
  onCompleteTask: (String) -> Unit,
  onDismissDialogue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.language
  val totalTasks = GameCatalog.restorationTasks.size
  val doneCount = state.completedTaskIds.size

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 12.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      ManorSceneBanner(
        completedTaskIds = state.completedTaskIds,
        doneCount = doneCount,
        totalCount = totalTasks,
        lang = lang,
      )
    }

    items(GameCatalog.chapters, key = { it.index }) { chapter ->
      val chapterTasks = GameCatalog.restorationTasks.filter { it.chapterIndex == chapter.index }
      ChapterCard(
        chapter = chapter,
        tasks = chapterTasks,
        state = state,
        onCompleteTask = onCompleteTask,
      )
    }
  }

  val activeTask = state.activeDialogueTaskId?.let(GameCatalog::task)
  if (activeTask != null) {
    StoryDialogueDialog(
      task = activeTask,
      lang = lang,
      onDismiss = onDismissDialogue,
    )
  }
}

@Composable
private fun ManorSceneBanner(
  completedTaskIds: Set<String>,
  doneCount: Int,
  totalCount: Int,
  lang: AppLanguage,
) {
  val progress = (doneCount.toFloat() / totalCount.coerceAtLeast(1)).coerceIn(0f, 1f)
  val gateCleared = "task_1_1" in completedTaskIds
  val lanternsLit = "task_1_2" in completedTaskIds
  val rosesPlanted = "task_1_3" in completedTaskIds
  val domeFixed = "task_2_1" in completedTaskIds
  val clockWound = "task_3_3" in completedTaskIds
  val goldenTree = "task_4_3" in completedTaskIds

  Surface(
    shape = RoundedCornerShape(18.dp),
    tonalElevation = 3.dp,
    shadowElevation = 3.dp,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.5.dp, Color(0xFFD5C3A5), RoundedCornerShape(18.dp)),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(146.dp),
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val w = size.width
          val h = size.height

          // Sky transitions from twilight blue-slate to warm golden-hour as progress grows
          val topSky = if (progress >= 0.5f) Color(0xFF284866) else Color(0xFF394B59)
          val bottomSky = if (goldenTree) Color(0xFFFFCF7D) else Color(0xFFE7BA8C)
          drawRect(
            brush = Brush.verticalGradient(listOf(topSky, bottomSky)),
            size = size,
          )

          // Stars or sun glow
          drawCircle(
            color = if (goldenTree) Color(0xFFFFF3B0) else Color(0xFFFFE7A3).copy(alpha = 0.7f),
            radius = 22.dp.toPx(),
            center = Offset(w * 0.82f, h * 0.24f),
          )

          // Rolling garden hill
          drawRect(
            color = if (gateCleared) Color(0xFF4F8755) else Color(0xFF5A6D53),
            topLeft = Offset(0f, h * 0.68f),
            size = Size(w, h * 0.32f),
          )

          // Manor main body
          val manorLeft = w * 0.24f
          val manorWidth = w * 0.52f
          val manorTop = h * 0.35f
          val manorHeight = h * 0.38f
          drawRoundRect(
            color = Color(0xFFF3E4CA),
            topLeft = Offset(manorLeft, manorTop),
            size = Size(manorWidth, manorHeight),
            cornerRadius = CornerRadius(6.dp.toPx()),
          )

          // Roof
          val roof = Path().apply {
            moveTo(manorLeft - 10.dp.toPx(), manorTop + 2.dp.toPx())
            lineTo(w * 0.5f, h * 0.14f)
            lineTo(manorLeft + manorWidth + 10.dp.toPx(), manorTop + 2.dp.toPx())
            close()
          }
          drawPath(roof, color = Color(0xFF7D4337))

          // Conservatory dome on right wing
          drawArc(
            color = if (domeFixed) Color(0xFFB3E5FC) else Color(0xFF7E9199),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(manorLeft + manorWidth - 6.dp.toPx(), h * 0.42f),
            size = Size(w * 0.16f, h * 0.56f),
          )

          // Windows (light up as tasks complete)
          val windowColor = if (domeFixed || lanternsLit) Color(0xFFFFD56B) else Color(0xFF474E56)
          val winW = 14.dp.toPx()
          val winH = 18.dp.toPx()
          listOf(0.32f, 0.62f).forEach { xRatio ->
            drawRoundRect(
              color = windowColor,
              topLeft = Offset(w * xRatio, manorTop + 14.dp.toPx()),
              size = Size(winW, winH),
              cornerRadius = CornerRadius(3.dp.toPx()),
            )
          }

          // Grand Clock medallion
          drawCircle(
            color = if (clockWound) Color(0xFFFFE082) else Color(0xFF9E9488),
            radius = 9.dp.toPx(),
            center = Offset(w * 0.5f, h * 0.28f),
          )

          // Door & Gate
          drawRoundRect(
            color = Color(0xFF6B4226),
            topLeft = Offset(w * 0.47f, manorTop + manorHeight - 24.dp.toPx()),
            size = Size(w * 0.06f, 24.dp.toPx()),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
          )

          // Lanterns beside gate
          if (lanternsLit) {
            listOf(w * 0.42f, w * 0.58f).forEach { lx ->
              drawCircle(
                color = Color(0x66FFD54F),
                radius = 12.dp.toPx(),
                center = Offset(lx, h * 0.72f),
              )
              drawCircle(
                color = Color(0xFFFFCA28),
                radius = 4.dp.toPx(),
                center = Offset(lx, h * 0.72f),
              )
            }
          }

          // Welcome Roses
          if (rosesPlanted) {
            listOf(0.18f, 0.24f, 0.76f, 0.82f).forEach { rx ->
              drawCircle(
                color = Color(0xFFD8436B),
                radius = 4.5.dp.toPx(),
                center = Offset(w * rx, h * 0.80f),
              )
            }
          }

          // Legendary Golden Tree
          if (goldenTree) {
            drawRect(
              color = Color(0xFF6D4C41),
              topLeft = Offset(w * 0.12f - 4.dp.toPx(), h * 0.52f),
              size = Size(8.dp.toPx(), h * 0.22f),
            )
            drawCircle(
              color = Color(0xFFFFD54F),
              radius = 18.dp.toPx(),
              center = Offset(w * 0.12f, h * 0.47f),
            )
          }
        }

        Surface(
          color = Color(0xCC231F1B),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
        ) {
          Text(
            text = LocalizedText(
              "Echoes Saroyi • $doneCount/$totalCount",
              "Echoes Manor • $doneCount/$totalCount",
            ).get(lang),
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

@Composable
private fun ChapterCard(
  chapter: StoryChapter,
  tasks: List<RestorationTask>,
  state: GameState,
  onCompleteTask: (String) -> Unit,
) {
  val lang = state.language
  val doneInChapter = tasks.count { it.id in state.completedTaskIds }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = IvorySurface,
    tonalElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, Color(0xFFDDCFB8), RoundedCornerShape(16.dp)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(chapter.accentColorHex).copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = chapter.iconEmoji, fontSize = 20.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = chapter.title.get(lang),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = InkDark,
          )
          Text(
            text = chapter.subtitle.get(lang),
            fontSize = 11.sp,
            color = InkMuted,
          )
        }
        Surface(
          color = SandSurface,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "$doneInChapter/${tasks.size}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = InkDark,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      tasks.forEach { task ->
        val isDone = task.id in state.completedTaskIds
        val isUnlocked = GameEngine.isTaskUnlocked(state, task)
        val canAfford = state.stars >= task.starCost

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = when {
            isDone -> Color(0xFFEAF6EE)
            isUnlocked -> Color(0xFFFFFBF2)
            else -> Color(0xFFF3EDE2)
          },
          modifier = Modifier
            .fillMaxWidth()
            .border(
              width = 1.dp,
              color = when {
                isDone -> Color(0xFFA7D9B4)
                isUnlocked && canAfford -> ForestPrimary
                else -> Color(0xFFE0D4C0)
              },
              shape = RoundedCornerShape(12.dp),
            ),
        ) {
          Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = task.title.get(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (isDone || isUnlocked) InkDark else InkMuted,
              )
              Text(
                text = task.description.get(lang),
                fontSize = 11.sp,
                color = InkMuted,
              )
              if (!isDone) {
                Text(
                  text = "+${task.rewardCoins} 🪙  +${task.rewardEnergy} ⚡",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                  color = AmberGold,
                )
              }
            }

            when {
              isDone -> {
                Text(
                  text = "✅",
                  fontSize = 18.sp,
                )
              }
              isUnlocked -> {
                Button(
                  onClick = { onCompleteTask(task.id) },
                  enabled = canAfford,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = ForestPrimary,
                    disabledContainerColor = Color(0xFFCFC6B8),
                  ),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text(
                    text = LocalizedText(
                      "Tiklash ⭐${task.starCost}",
                      "Restore ⭐${task.starCost}",
                    ).get(lang),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              else -> {
                Text(
                  text = "🔒 ⭐${task.starCost}",
                  fontSize = 11.sp,
                  color = InkMuted,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StoryDialogueDialog(
  task: RestorationTask,
  lang: AppLanguage,
  onDismiss: () -> Unit,
) {
  var lineIndex by remember(task.id) { mutableIntStateOf(0) }
  val lines = task.dialogueLines
  val currentLine = lines.getOrElse(lineIndex) { lines.last() }
  val isLastLine = lineIndex >= lines.lastIndex

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = IvorySurface,
      tonalElevation = 6.dp,
      modifier = Modifier.border(2.dp, AmberGold, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(46.dp)
              .clip(CircleShape)
              .background(SandSurface),
            contentAlignment = Alignment.Center,
          ) {
            Text(text = task.dialogueEmoji, fontSize = 26.sp)
          }
          Column {
            Text(
              text = task.dialogueSpeaker.get(lang),
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              color = InkDark,
            )
            Text(
              text = task.title.get(lang),
              fontSize = 12.sp,
              color = ForestPrimary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Surface(
          color = SandSurface,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = currentLine.get(lang),
            fontSize = 14.sp,
            color = InkDark,
            lineHeight = 20.sp,
            modifier = Modifier.padding(14.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "+${task.rewardCoins} 🪙  +${task.rewardEnergy} ⚡",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = AmberGold,
          )

          Button(
            onClick = {
              if (isLastLine) onDismiss() else lineIndex += 1
            },
            colors = ButtonDefaults.buttonColors(containerColor = ForestPrimary),
            shape = RoundedCornerShape(10.dp),
          ) {
            Text(
              text = if (isLastLine) {
                LocalizedText("Ajoyib!", "Awesome!").get(lang)
              } else {
                LocalizedText("Keyingi →", "Next →").get(lang)
              },
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
