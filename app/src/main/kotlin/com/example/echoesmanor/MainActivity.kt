package com.example.echoesmanor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.echoesmanor.audio.AudioController
import com.example.echoesmanor.audio.HapticController
import com.example.echoesmanor.data.AndroidAssetTextSource
import com.example.echoesmanor.data.AndroidSystemClockSource
import com.example.echoesmanor.data.CatalogRepository
import com.example.echoesmanor.data.LocalizationRepository
import com.example.echoesmanor.data.ManorPersistence
import com.example.echoesmanor.data.MonotonicTimeProvider
import com.example.echoesmanor.ui.app.EchoesManorRoot
import com.example.echoesmanor.ui.app.ManorViewModel
import com.example.echoesmanor.ui.theme.EchoesManorTheme
import com.example.echoesmanor.ui.theme.manorColors

class MainActivity : ComponentActivity() {
  private lateinit var audioController: AudioController
  private lateinit var hapticController: HapticController

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val assetSource = AndroidAssetTextSource(applicationContext)
    val catalogRepository = CatalogRepository(assetSource)
    val catalog = catalogRepository.load()
    val localizationRepository = LocalizationRepository(assetSource)
    val timeProvider = MonotonicTimeProvider(AndroidSystemClockSource(applicationContext))
    val persistence = ManorPersistence.createAndroid(applicationContext, catalog)

    audioController = AudioController(applicationContext)
    hapticController = HapticController(applicationContext)
    lifecycle.addObserver(audioController)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
      navigationBarStyle = SystemBarStyle.light(
        android.graphics.Color.TRANSPARENT,
        android.graphics.Color.TRANSPARENT,
      ),
    )
    setContent {
      EchoesManorTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.manorColors.warmParchment,
        ) {
          val manorViewModel: ManorViewModel = viewModel(
            factory = ManorViewModel.Factory(
              catalogRepository = catalogRepository,
              localizationRepository = localizationRepository,
              timeProvider = timeProvider,
              persistence = persistence,
            ),
          )
          EchoesManorRoot(
            viewModel = manorViewModel,
            audioController = audioController,
            hapticController = hapticController,
          )
        }
      }
    }
  }
}
