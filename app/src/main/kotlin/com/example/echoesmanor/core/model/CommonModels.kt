package com.example.echoesmanor.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage(val tag: String) {
  UZ("uz-Latn"),
  EN("en"),
}

@Serializable
enum class CurrencyType {
  ENERGY,
  COINS,
  GEMS,
  STARS,
  XP,
}

@Serializable
enum class ItemCategory {
  INGREDIENT,
  CUISINE,
  CRAFT,
  ALCHEMY,
  REWARD,
  GENERATOR,
  PASSIVE_SPAWNER,
  APPLIANCE,
}

@Serializable
enum class ItemChain {
  BAKERY,
  DAIRY,
  TEA,
  ORCHARD,
  HEARTH,
  CRAFT,
  ALCHEMY,
  REWARD,
  CUISINE,
  GEN_PANTRY,
  GEN_TEA,
  GEN_ORCHARD,
  GEN_HEARTH,
  GEN_TABLEWARE,
  GEN_CELLAR,
  PASS_POMEGRANATE,
  PASS_HERB_BOX,
  APP_SKILLET,
  APP_MORTAR,
  APP_SAMOVAR,
  APP_OVEN,
  APP_KAZAN,
}

@Serializable
enum class RewardKind {
  COINS,
  ENERGY,
  GEMS,
  CHEST,
}

@Serializable
enum class PortraitEmotion {
  NEUTRAL,
  HAPPY,
  SUSPICIOUS,
  SHOCKED,
  SAD,
}

@Serializable
enum class TaskType {
  STORY,
  REPAIR,
  DECOR,
  EVIDENCE,
}

@Serializable
enum class OrderType {
  NORMAL,
  RUSH,
  EVIDENCE,
}

@Serializable
enum class ApplianceState {
  IDLE,
  LOADING,
  COOKING,
  READY,
}

@Serializable
enum class TileKind {
  EMPTY,
  ITEM,
  CRATE_1,
  CRATE_2,
  COBWEBBED,
  TIMED_BUBBLE,
  GENERATOR,
  PASSIVE_SPAWNER,
  APPLIANCE,
}

@Serializable
data class LocalizedText(
  val uz: String,
  val en: String,
) {
  fun get(language: AppLanguage): String = when (language) {
    AppLanguage.UZ -> uz
    AppLanguage.EN -> en
  }
}

sealed interface BannerEvent {
  data class CrateCracked(val count: Int, val resultItemId: String) : BannerEvent
  data class MergedItem(val resultItemId: String, val isDiscovery: Boolean) : BannerEvent
  data class DishCooked(val dishItemId: String) : BannerEvent
  data class OrderDelivered(val rewardCoins: Int, val rewardStars: Int) : BannerEvent
  data class TaskCompleted(val taskId: String) : BannerEvent
  data class CluePinned(val clueId: String) : BannerEvent
  data object InsufficientEnergy : BannerEvent
  data class InsufficientCurrency(val currency: CurrencyType, val needed: Int) : BannerEvent
  data object BoardFullRescue : BannerEvent
  data object V2Migrated : BannerEvent
}
