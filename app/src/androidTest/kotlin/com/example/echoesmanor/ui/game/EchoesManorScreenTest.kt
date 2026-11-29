package com.example.echoesmanor.ui.game

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.ui.theme.EchoesManorTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EchoesManorScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Before
  fun setup() {
    composeTestRule.setContent {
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
  }

  @Test
  fun boardTabsAndHud_areDisplayed() {
    composeTestRule.onNodeWithText("Doska").assertExists()
    composeTestRule.onNodeWithText("Kafe").assertExists()
    composeTestRule.onNodeWithText("Qo'llanma").assertExists()
  }
}
