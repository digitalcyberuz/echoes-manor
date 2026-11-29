package com.example.echoesmanor.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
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
  onSelectDecorStyle: (String, Int) -> Unit,
  onOpenStylePicker: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lang = state.language

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 12.dp),
    contentPadding = PaddingValues(vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      HarborSceneBanner(state = state)
    }

    items(GameCatalog.chapters, key = { it.index }) { chapter ->
      val chapterTasks = GameCatalog.restorationTasks.filter { it.chapterIndex == chapter.index }
      ChapterCard(
        chapter = chapter,
        tasks = chapterTasks,
        state = state,
        onCompleteTask = onCompleteTask,
        onOpenStylePicker = onOpenStylePicker,
      )
    }
  }

  val activeTask = state.activeDialogueTaskId?.let(GameCatalog::task)
  if (activeTask != null) {
    StoryCutsceneDialog(
      task = activeTask,
      lang = lang,
      onDismiss = onDismissDialogue,
    )
  }

  val styleTask = state.pendingStyleTaskId?.let(GameCatalog::task)
  if (styleTask != null && styleTask.styleOptions.isNotEmpty()) {
    DecorStylePickerDialog(
      task = styleTask,
      selectedStyle = state.decorChoices[styleTask.id] ?: 0,
      lang = lang,
      onPickStyle = { styleIdx -> onSelectDecorStyle(styleTask.id, styleIdx) },
    )
  }
}

@Composable
private fun ChapterCard(
  chapter: StoryChapter,
  tasks: List<RestorationTask>,
  state: GameState,
  onCompleteTask: (String) -> Unit,
  onOpenStylePicker: (String) -> Unit,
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
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(chapter.accentColorHex).copy(alpha = 0.20f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "${chapter.index + 1}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = Color(chapter.accentColorHex),
          )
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
        Surface(color = SandSurface, shape = RoundedCornerShape(8.dp)) {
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
                  text = "+${task.rewardCoins}🪙  +${task.rewardEnergy}⚡  +${task.rewardGems}💎",
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Medium,
                  color = AmberGold,
                )
              }
            }

            when {
              isDone -> {
                if (task.styleOptions.isNotEmpty()) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    modifier = Modifier
                      .border(1.dp, Color(0xFFA7D9B4), RoundedCornerShape(8.dp))
                      .clickable { onOpenStylePicker(task.id) },
                  ) {
                    Text(
                      text = LocalizedText("🎨 Uslub", "🎨 Style").get(lang),
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = ForestPrimary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                  }
                } else {
                  Text(text = "✅", fontSize = 18.sp)
                }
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
                      "Ta'mir ⭐${task.starCost}",
                      "Build ⭐${task.starCost}",
                    ).get(lang),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              else -> {
                Text(text = "🔒 ⭐${task.starCost}", fontSize = 11.sp, color = InkMuted)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StoryCutsceneDialog(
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
          CharacterAvatar(characterId = currentLine.speakerId, size = 48.dp)
          Column {
            Text(
              text = currentLine.speakerName.get(lang),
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
            text = currentLine.text.get(lang),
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
            text = "+${task.rewardCoins}🪙  +${task.rewardEnergy}⚡  +${task.rewardGems}💎",
            fontSize = 11.5.sp,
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
                if (task.styleOptions.isNotEmpty()) {
                  LocalizedText("Uslub tanlash →", "Pick Style →").get(lang)
                } else {
                  LocalizedText("Ajoyib!", "Awesome!").get(lang)
                }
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

@Composable
private fun DecorStylePickerDialog(
  task: RestorationTask,
  selectedStyle: Int,
  lang: AppLanguage,
  onPickStyle: (Int) -> Unit,
) {
  Dialog(onDismissRequest = { onPickStyle(selectedStyle) }) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = IvorySurface,
      modifier = Modifier.border(2.dp, ForestPrimary, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = LocalizedText(
            "🎨 Dizayn uslubini tanlang",
            "🎨 Choose Your Bistro Style",
          ).get(lang),
          fontWeight = FontWeight.Bold,
          fontSize = 16.sp,
          color = InkDark,
        )
        Text(
          text = task.title.get(lang),
          fontSize = 12.sp,
          color = InkMuted,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          task.styleOptions.forEach { option ->
            val active = option.index == selectedStyle
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (active) Color(0xFFE7F7EC) else SandSurface,
              modifier = Modifier
                .fillMaxWidth()
                .border(
                  width = if (active) 2.dp else 1.dp,
                  color = if (active) ForestPrimary else Color(0xFFCCB899),
                  shape = RoundedCornerShape(12.dp),
                )
                .clickable { onPickStyle(option.index) },
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(option.primaryHex))
                    .border(2.dp, Color(option.accentHex), CircleShape),
                )
                Text(
                  text = option.label.get(lang),
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.5.sp,
                  color = InkDark,
                  modifier = Modifier.weight(1f),
                )
                if (active) {
                  Text(text = "✓", color = ForestPrimary, fontWeight = FontWeight.ExtraBold)
                }
              }
            }
          }
        }
      }
    }
  }
}
