package com.example.echoesmanor.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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

private enum class HarborTab(
  val emoji: String,
  val label: LocalizedText,
) {
  BOARD("🧩", LocalizedText("Doska", "Board")),
  HARBOR("🏖️", LocalizedText("Kafe", "Harbor")),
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
    onUnlockBubble = viewModel::onUnlockBubble,
    onPopBubbleToCoin = viewModel::onPopBubbleToCoin,
    onStashSelected = viewModel::onStashSelected,
    onRetrieveFromBackpack = viewModel::onRetrieveFromBackpack,
    onSellSelected = viewModel::onSellSelected,
    onBuyEnergy = viewModel::onBuyEnergyWithCoins,
    onCompleteTask = viewModel::onCompleteTask,
    onDismissDialogue = viewModel::onDismissDialogue,
    onSelectDecorStyle = viewModel::onSelectDecorStyle,
    onOpenStylePicker = viewModel::onOpenStylePicker,
    onToggleSound = viewModel::onToggleSound,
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
  onUnlockBubble: (Int) -> Unit,
  onPopBubbleToCoin: (Int) -> Unit,
  onStashSelected: () -> Unit,
  onRetrieveFromBackpack: (Int) -> Unit,
  onSellSelected: () -> Unit,
  onBuyEnergy: () -> Unit,
  onCompleteTask: (String) -> Unit,
  onDismissDialogue: () -> Unit,
  onSelectDecorStyle: (String, Int) -> Unit,
  onOpenStylePicker: (String) -> Unit,
  onToggleSound: () -> Unit,
  onToggleLanguage: () -> Unit,
  onResetGame: () -> Unit,
) {
  var currentTab by remember { mutableStateOf(HarborTab.BOARD) }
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
        onToggleSound = onToggleSound,
        onToggleLanguage = onToggleLanguage,
      )
    },
    bottomBar = {
      NavigationBar(
        containerColor = IvorySurface,
        tonalElevation = 4.dp,
      ) {
        HarborTab.entries.forEach { tab ->
          val badge = when (tab) {
            HarborTab.BOARD -> readyOrderCount
            HarborTab.HARBOR -> affordableTaskCount
            HarborTab.GUIDE -> 0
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
        HarborTab.BOARD -> MergeBoardScreen(
          state = state,
          onTileTap = onTileTap,
          onTileDragDrop = onTileDragDrop,
          onDeliverOrder = onDeliverOrder,
          onUnlockBubble = onUnlockBubble,
          onPopBubbleToCoin = onPopBubbleToCoin,
          onStashSelected = onStashSelected,
          onRetrieveFromBackpack = onRetrieveFromBackpack,
          onSellSelected = onSellSelected,
        )
        HarborTab.HARBOR -> StoryManorScreen(
          state = state,
          onCompleteTask = onCompleteTask,
          onDismissDialogue = onDismissDialogue,
          onSelectDecorStyle = onSelectDecorStyle,
          onOpenStylePicker = onOpenStylePicker,
        )
        HarborTab.GUIDE -> MergeGuideScreen(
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
  onToggleSound: () -> Unit,
  onToggleLanguage: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 8.dp, vertical = 7.dp),
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    HudPill(
      emoji = "🎖️",
      text = "${state.playerLevel}",
      bgColor = ForestContainer,
      borderColor = ForestPrimary.copy(alpha = 0.45f),
    )

    Surface(
      shape = RoundedCornerShape(12.dp),
      color = Color(0xFFE5F3FF),
      modifier = Modifier
        .weight(1f)
        .border(1.dp, Color(0xFF8ABAE3), RoundedCornerShape(12.dp))
        .clickable { onBuyEnergy() },
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "⚡${state.energy}/${state.maxEnergy}",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          color = InkDark,
        )
        Box(
          modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(ForestPrimary),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "+",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 12.sp,
          )
        }
      }
    }

    HudPill(
      emoji = "🪙",
      text = "${state.coins}",
      bgColor = AmberContainer,
      borderColor = AmberGold.copy(alpha = 0.6f),
    )

    HudPill(
      emoji = "💎",
      text = "${state.gems}",
      bgColor = Color(0xFFE0F4FF),
      borderColor = Color(0xFF42A5F5),
    )

    HudPill(
      emoji = "⭐",
      text = "${state.stars}",
      bgColor = Color(0xFFF3E8FF),
      borderColor = Color(0xFF9C72C2),
    )

    Surface(
      shape = RoundedCornerShape(10.dp),
      color = SandSurface,
      modifier = Modifier
        .border(1.dp, Color(0xFFCCB899), RoundedCornerShape(10.dp))
        .clickable { onToggleSound() },
    ) {
      Text(
        text = if (state.soundEnabled) "🔊" else "🔇",
        fontSize = 12.sp,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
      )
    }

    Surface(
      shape = RoundedCornerShape(10.dp),
      color = SandSurface,
      modifier = Modifier
        .border(1.dp, Color(0xFFCCB899), RoundedCornerShape(10.dp))
        .clickable { onToggleLanguage() },
    ) {
      Text(
        text = if (state.language == AppLanguage.UZ) "UZ" else "EN",
        fontSize = 10.5.sp,
        fontWeight = FontWeight.ExtraBold,
        color = InkDark,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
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
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(text = emoji, fontSize = 11.sp)
      Text(
        text = text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = InkDark,
      )
    }
  }
}

@Preview(showBackground = true)
@Composable
private fun EchoesHarborPreview() {
  EchoesManorTheme {
    EchoesManorScreen(
      state = GameCatalog.initialState(0L),
      onTileTap = {},
      onTileDragDrop = { _, _ -> },
      onDeliverOrder = {},
      onUnlockBubble = {},
      onPopBubbleToCoin = {},
      onStashSelected = {},
      onRetrieveFromBackpack = {},
      onSellSelected = {},
      onBuyEnergy = {},
      onCompleteTask = {},
      onDismissDialogue = {},
      onSelectDecorStyle = { _, _ -> },
      onOpenStylePicker = {},
      onToggleSound = {},
      onToggleLanguage = {},
      onResetGame = {},
    )
  }
}
