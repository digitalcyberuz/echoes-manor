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
    val prev = _state.value
    val next = GameEngine.tapTile(prev, index)
    if (next.mergeCounter > prev.mergeCounter) {
      SoundEffects.playMerge(next.soundEnabled)
    } else if (next.energy < prev.energy) {
      SoundEffects.playSpawn(next.soundEnabled)
    }
    updateState(next)
  }

  fun onTileDragDrop(fromIndex: Int, toIndex: Int) {
    val prev = _state.value
    val next = GameEngine.moveOrMerge(prev, fromIndex, toIndex)
    if (next.mergeCounter > prev.mergeCounter) {
      SoundEffects.playMerge(next.soundEnabled)
    }
    updateState(next)
  }

  fun onUnlockBubble(index: Int) {
    val next = GameEngine.unlockBubbleWithGems(_state.value, index)
    if (next.gems < _state.value.gems) SoundEffects.playSuccess(next.soundEnabled)
    updateState(next)
  }

  fun onPopBubbleToCoin(index: Int) {
    val next = GameEngine.popBubbleToCoin(_state.value, index)
    SoundEffects.playSpawn(next.soundEnabled)
    updateState(next)
  }

  fun onStashSelected() {
    val next = GameEngine.stashSelectedToBackpack(_state.value)
    if (next.backpack.size > _state.value.backpack.size) SoundEffects.playSpawn(next.soundEnabled)
    updateState(next)
  }

  fun onRetrieveFromBackpack(bagIndex: Int) {
    val next = GameEngine.retrieveFromBackpack(_state.value, bagIndex)
    if (next.backpack.size < _state.value.backpack.size) SoundEffects.playSpawn(next.soundEnabled)
    updateState(next)
  }

  fun onSellSelected() {
    val next = GameEngine.sellSelectedItem(_state.value)
    if (next.coins > _state.value.coins) SoundEffects.playSpawn(next.soundEnabled)
    updateState(next)
  }

  fun onDeliverOrder(orderId: String) {
    val prev = _state.value
    val next = GameEngine.deliverOrder(prev, orderId)
    if (next.completedOrderCount > prev.completedOrderCount) {
      SoundEffects.playSuccess(next.soundEnabled)
    }
    updateState(next)
  }

  fun onBuyEnergyWithCoins() {
    val next = GameEngine.buyEnergyWithCoins(_state.value)
    if (next.energy > _state.value.energy) SoundEffects.playSuccess(next.soundEnabled)
    updateState(next)
  }

  fun onCompleteTask(taskId: String) {
    val prev = _state.value
    val next = GameEngine.completeRestorationTask(prev, taskId)
    if (next.completedTaskIds.size > prev.completedTaskIds.size) {
      SoundEffects.playSuccess(next.soundEnabled)
    }
    updateState(next)
  }

  fun onDismissDialogue() {
    updateState(GameEngine.dismissDialogue(_state.value))
  }

  fun onSelectDecorStyle(taskId: String, styleIndex: Int) {
    val next = GameEngine.selectDecorStyle(_state.value, taskId, styleIndex)
    SoundEffects.playMerge(next.soundEnabled)
    updateState(next)
  }

  fun onOpenStylePicker(taskId: String) {
    updateState(GameEngine.openStylePicker(_state.value, taskId))
  }

  fun onToggleSound() {
    updateState(GameEngine.toggleSound(_state.value))
  }

  fun onToggleLanguage() {
    updateState(GameEngine.toggleLanguage(_state.value))
  }

  fun onResetGame() {
    storage?.clear()
    val current = _state.value
    updateState(
      GameCatalog.initialState(clockMs()).copy(
        language = current.language,
        soundEnabled = current.soundEnabled,
      ),
    )
  }

  class Factory(private val storage: GameStorage) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      GameViewModel(storage = storage) as T
  }
}
