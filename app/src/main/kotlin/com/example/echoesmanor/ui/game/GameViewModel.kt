package com.example.echoesmanor.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.echoesmanor.game.GameCatalog
import com.example.echoesmanor.game.GameEngine
import com.example.echoesmanor.game.GameState
import com.example.echoesmanor.game.GameStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(
  private val storage: GameStorage? = null,
  private val clockMs: () -> Long = System::currentTimeMillis,
) : ViewModel() {
  private val _state = MutableStateFlow(loadInitialState())
  val state: StateFlow<GameState> = _state.asStateFlow()

  init {
    viewModelScope.launch {
      while (true) {
        delay(2_000L)
        val current = _state.value
        val ticked = GameEngine.tickEnergy(current, clockMs())
        if (ticked !== current) {
          updateState(ticked)
        }
      }
    }
  }

  private fun loadInitialState(): GameState {
    val saved = storage?.load() ?: return GameCatalog.initialState(clockMs())
    return GameEngine.tickEnergy(saved, clockMs())
  }

  private fun updateState(newState: GameState) {
    _state.value = newState
    storage?.save(newState)
  }

  fun onTileTap(index: Int) {
    updateState(GameEngine.tapTile(_state.value, index))
  }

  fun onTileDragDrop(fromIndex: Int, toIndex: Int) {
    updateState(GameEngine.moveOrMerge(_state.value, fromIndex, toIndex))
  }

  fun onSellSelected() {
    updateState(GameEngine.sellSelectedItem(_state.value))
  }

  fun onDeliverOrder(orderId: String) {
    updateState(GameEngine.deliverOrder(_state.value, orderId))
  }

  fun onBuyEnergy() {
    updateState(GameEngine.buyEnergyRefill(_state.value))
  }

  fun onCompleteTask(taskId: String) {
    updateState(GameEngine.completeRestorationTask(_state.value, taskId))
  }

  fun onDismissDialogue() {
    updateState(GameEngine.dismissDialogue(_state.value))
  }

  fun onToggleLanguage() {
    updateState(GameEngine.toggleLanguage(_state.value))
  }

  fun onResetGame() {
    storage?.clear()
    val currentLang = _state.value.language
    updateState(GameCatalog.initialState(clockMs()).copy(language = currentLang))
  }

  class Factory(private val storage: GameStorage) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      GameViewModel(storage = storage) as T
  }
}
