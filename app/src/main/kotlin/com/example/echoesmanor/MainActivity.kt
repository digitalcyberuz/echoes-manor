package com.example.echoesmanor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.echoesmanor.game.AndroidGameStorage
import com.example.echoesmanor.ui.game.EchoesManorApp
import com.example.echoesmanor.ui.game.GameViewModel
import com.example.echoesmanor.ui.theme.CreamBackground
import com.example.echoesmanor.ui.theme.EchoesManorTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val storage = AndroidGameStorage(applicationContext)

    enableEdgeToEdge()
    setContent {
      EchoesManorTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = CreamBackground,
        ) {
          val gameViewModel: GameViewModel = viewModel(
            factory = GameViewModel.Factory(storage),
          )
          EchoesManorApp(viewModel = gameViewModel)
        }
      }
    }
  }
}
