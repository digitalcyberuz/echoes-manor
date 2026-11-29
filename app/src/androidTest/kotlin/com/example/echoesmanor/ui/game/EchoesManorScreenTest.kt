package com.example.echoesmanor.ui.game

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.echoesmanor.data.AndroidAssetTextSource
import com.example.echoesmanor.data.CatalogRepository
import com.example.echoesmanor.data.InMemoryKeyValueStore
import com.example.echoesmanor.data.LocalizationRepository
import com.example.echoesmanor.data.ManorPersistence
import com.example.echoesmanor.data.MonotonicTimeProvider
import com.example.echoesmanor.data.SystemClockSource
import com.example.echoesmanor.ui.app.EchoesManorRoot
import com.example.echoesmanor.ui.app.ManorViewModel
import com.example.echoesmanor.ui.theme.EchoesManorTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EchoesManorScreenTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var viewModel: ManorViewModel

  @Before
  fun setup() {
    val context = composeTestRule.activity.applicationContext
    val assetSource = AndroidAssetTextSource(context)
    val catalogRepo = CatalogRepository(assetSource)
    val catalog = catalogRepo.load()
    val localizationRepo = LocalizationRepository(assetSource)
    val timeProvider = MonotonicTimeProvider(
      object : SystemClockSource {
        override fun elapsedRealtimeMs(): Long = 10_000L
        override fun currentWallUtcMs(): Long = 1_760_000_000_000L
        override fun bootCount(): Long = 1L
      },
    )
    val persistence = ManorPersistence(
      v3Store = InMemoryKeyValueStore(),
      clockStore = InMemoryKeyValueStore(),
      legacyStore = null,
      atomicFileDir = null,
      catalog = catalog,
    )
    viewModel = ManorViewModel(
      catalogRepository = catalogRepo,
      localizationRepository = localizationRepo,
      timeProvider = timeProvider,
      persistence = persistence,
      enableTicker = false,
    )

    composeTestRule.setContent {
      EchoesManorTheme {
        EchoesManorRoot(viewModel = viewModel)
      }
    }
  }

  @Test
  fun nav3FiveTabsAndBoard_areDisplayedInUzbekByDefault() {
    composeTestRule.onNodeWithText("Doska").assertIsDisplayed()
    composeTestRule.onNodeWithText("Qasr").assertIsDisplayed()
    composeTestRule.onNodeWithText("Retseptlar").assertIsDisplayed()
    composeTestRule.onNodeWithText("Dalillar").assertIsDisplayed()
    composeTestRule.onNodeWithText("Doʻkon").assertIsDisplayed()
    composeTestRule.onNodeWithText("UZ").assertIsDisplayed()
    composeTestRule.onNodeWithText("Qirollik Ombori").assertIsDisplayed()
    composeTestRule.onNodeWithText("Generator Ustaxonasi").assertIsDisplayed()
  }

  @Test
  fun liveLanguageToggle_switchesBetweenUzAndEnWithoutRestart() {
    composeTestRule.onNodeWithText("UZ").performClick()

    composeTestRule.onNodeWithText("EN").assertIsDisplayed()
    composeTestRule.onNodeWithText("Board").assertIsDisplayed()
    composeTestRule.onNodeWithText("Castle").assertIsDisplayed()
    composeTestRule.onNodeWithText("Recipes").assertIsDisplayed()
    composeTestRule.onNodeWithText("Clues").assertIsDisplayed()
    composeTestRule.onNodeWithText("Shop").assertIsDisplayed()

    composeTestRule.onNodeWithText("EN").performClick()
    composeTestRule.onNodeWithText("UZ").assertIsDisplayed()
    composeTestRule.onNodeWithText("Doska").assertIsDisplayed()
  }

  @Test
  fun bottomNavigationTabs_navigateAcrossAllFiveDestinations() {
    composeTestRule.onNodeWithText("Qasr").performClick()
    composeTestRule.onNodeWithText("Retseptlar").performClick()
    composeTestRule.onNodeWithText("Dalillar").performClick()
    composeTestRule.onNodeWithText("Doʻkon").performClick()
    composeTestRule.onNodeWithText("Doska").performClick()
    composeTestRule.onNodeWithText("Qirollik Ombori").assertIsDisplayed()
  }
}
