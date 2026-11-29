package com.example.echoesmanor.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.echoesmanor.game.AppLanguage
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.game.GameEngine
import com.example.echoesmanor.game.GameState
import com.example.echoesmanor.game.LocalizedText
import com.example.echoesmanor.ui.theme.AmberContainer
import com.example.echoesmanor.ui.theme.AmberGold
import com.example.echoesmanor.ui.theme.CreamBackground
import com.example.echoesmanor.ui.theme.EchoesManorTheme
import com.example.echoesmanor.ui.theme.ForestContainer
import com.example.echoesmanor.ui.theme.ForestPrimary
import com.example.echoesmanor.ui.theme.InkDark
import com.example.echoesmanor.ui.theme.InkMuted
import com.example.echoesmanor.ui.theme.IvorySurface
import com.example.echoesmanor.ui.theme.SandSurface

private enum class ManorTab(
  val emoji: String,
  val label: LocalizedText,
) {
  BOARD("🧩", LocalizedText("Doska", "Board")),
  MANOR("🏰", LocalizedText("Saroy", "Manor")),
  GUIDE("📖", LocalizedText("Qo'llanma", "Guide")),
}

@Composable
fun EchoesManorApp(viewModel: GameViewModel) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  EchoesManorScreen(
    state = state,
    onTileTap = viewModel::onTileTap,
    onTileDragDrop = viewModel::onTileDragDrop,
    onDeliverOrder = viewModel::onDeliverOrder,
    onSellSelected = viewModel::onSellSelected,
    onBuyEnergy = viewModel::onBuyEnergy,
    onCompleteTask = viewModel::onCompleteTask,
    onDismissDialogue = viewModel::onDismissDialogue,
    onToggleLanguage = viewModel::onToggleLanguage,
    onResetGame = viewModel::onResetGame,
  )
}

@Composable
fun EchoesManorScreen(
  state: GameState,
  onTileTap: (Int) -> Unit,
  onTileDragDrop: (Int, Int) -> Unit,
  onDeliverOrder: (String) -> Unit,
  onSellSelected: () -> Unit,
  onBuyEnergy: () -> Unit,
  onCompleteTask: (String) -> Unit,
  onDismissDialogue: () -> Unit,
  onToggleLanguage: () -> Unit,
  onResetGame: () -> Unit,
) {
  var currentTab by remember { mutableStateOf(ManorTab.BOARD) }
  val lang = state.language

  val readyOrderCount = remember(state.activeOrders, state.tiles) {
    state.activeOrders.count { GameEngine.canFulfillOrder(state, it) }
  }
  val affordableTaskCount = remember(state.completedTaskIds, state.stars) {
    GameCatalog.restorationTasks.count {
      GameEngine.isTaskUnlocked(state, it) && state.stars >= it.starCost
    }
  }

  Scaffold(
    containerColor = CreamBackground,
    modifier = Modifier
      .fillMaxSize()
      .safeDrawingPadding(),
    topBar = {
      GameTopHud(
        state = state,
        onBuyEnergy = onBuyEnergy,
        onToggleLanguage = onToggleLanguage,
      )
    },
    bottomBar = {
      NavigationBar(
        containerColor = IvorySurface,
        tonalElevation = 4.dp,
      ) {
        ManorTab.entries.forEach { tab ->
          val badge = when (tab) {
            ManorTab.BOARD -> readyOrderCount
            ManorTab.MANOR -> affordableTaskCount
            ManorTab.GUIDE -> 0
          }
          NavigationBarItem(
            selected = currentTab == tab,
            onClick = { currentTab = tab },
            colors = NavigationBarItemDefaults.colors(
              indicatorColor = ForestContainer,
              selectedTextColor = ForestPrimary,
              unselectedTextColor = InkMuted,
            ),
            icon = {
              Box {
                Text(text = tab.emoji, fontSize = 20.sp)
                if (badge > 0) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .size(15.dp)
                      .clip(CircleShape)
                      .background(Color(0xFFD84343)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "$badge",
                      color = Color.White,
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold,
                      lineHeight = 10.sp,
                    )
                  }
                }
              }
            },
            label = {
              Text(
                text = tab.label.get(lang),
                fontSize = 11.sp,
                fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Medium,
              )
            },
          )
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      when (currentTab) {
        ManorTab.BOARD -> MergeBoardScreen(
          state = state,
          onTileTap = onTileTap,
          onTileDragDrop = onTileDragDrop,
          onDeliverOrder = onDeliverOrder,
          onSellSelected = onSellSelected,
        )
        ManorTab.MANOR -> StoryManorScreen(
          state = state,
          onCompleteTask = onCompleteTask,
          onDismissDialogue = onDismissDialogue,
        )
        ManorTab.GUIDE -> MergeGuideScreen(
          state = state,
          onResetGame = onResetGame,
        )
      }
    }
  }
}

@Composable
private fun GameTopHud(
  state: GameState,
  onBuyEnergy: () -> Unit,
  onToggleLanguage: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // Player Level Pill
    HudPill(
      emoji = "🎖️",
      text = "Lv.${state.playerLevel}",
      bgColor = ForestContainer,
      borderColor = ForestPrimary.copy(alpha = 0.45f),
    )

    // Energy Pill + Refill
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = Color(0xFFE5F3FF),
      modifier = Modifier
        .weight(1f)
        .border(1.dp, Color(0xFF8ABAE3), RoundedCornerShape(12.dp))
        .clickable { onBuyEnergy() },
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "⚡ ${state.energy}/${state.maxEnergy}",
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
        Box(
          modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(ForestPrimary),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "+",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 13.sp,
          )
        }
      }
    }

    // Coins Pill
    HudPill(
      emoji = "🪙",
      text = "${state.coins}",
      bgColor = AmberContainer,
      borderColor = AmberGold.copy(alpha = 0.6f),
    )

    // Stars Pill
    HudPill(
      emoji = "⭐",
      text = "${state.stars}",
      bgColor = Color(0xFFF3E8FF),
      borderColor = Color(0xFF9C72C2),
    )

    // UZ / EN Toggle
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = SandSurface,
      modifier = Modifier
        .border(1.dp, Color(0xFFCCB899), RoundedCornerShape(10.dp))
        .clickable { onToggleLanguage() },
    ) {
      Text(
        text = if (state.language == AppLanguage.UZ) "UZ" else "EN",
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        color = InkDark,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      )
    }
  }
}

@Composable
private fun HudPill(
  emoji: String,
  text: String,
  bgColor: Color,
  borderColor: Color,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    modifier = Modifier.border(1.dp, borderColor, RoundedCornerShape(12.dp)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(text = emoji, fontSize = 13.sp)
      Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = InkDark,
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun EchoesManorBoardPreview() {
  EchoesManorTheme {
    EchoesManorScreen(
      state = GameCatalog.initialState(0L),
      onTileTap = {},
      onTileDragDrop = { _, _ -> },
      onDeliverOrder = {},
      onSellSelected = {},
      onBuyEnergy = {},
      onCompleteTask = {},
      onDismissDialogue = {},
      onToggleLanguage = {},
      onResetGame = {},
    )
  }
}
