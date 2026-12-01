package com.example.echoesmanor.ui.shop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.echoesmanor.core.model.AlbumSetDef
import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.DailyDecreeDef
import com.example.echoesmanor.core.model.LocalizedText
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.RoyalPassTierDef
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.manorColors

private enum class ShopSubTab {
  BUNDLES_GEMS,
  LIVEOPS,
}

private enum class LiveOpsSection {
  DECREES,
  ROYAL_PASS,
  ALBUM,
}

private data class BundleOfferSpec(
  val skuId: String,
  val titleKey: String,
  val priceUsd: String,
  val contents: LocalizedText,
  val badge: String,
  val spriteKey: String,
)

private data class GemPackSpec(
  val skuId: String,
  val title: LocalizedText,
  val gemsAmount: Int,
  val bonusLabel: LocalizedText,
  val priceUsd: String,
  val spriteKey: String,
)

private val BUNDLE_OFFERS = listOf(
  BundleOfferSpec(
    skuId = "sku_starter_prince",
    titleKey = "shop.sku.starter_prince",
    priceUsd = "$0.99",
    contents = LocalizedText(
      "120 💎 + 150 ⚡ + 2 × Ombor Sandigʻi (Lv2)",
      "120 💎 + 150 ⚡ + 2 × Pantry Crate (Lv2)",
    ),
    badge = "6.0×",
    spriteKey = "chest_3",
  ),
  BundleOfferSpec(
    skuId = "sku_wing_artisan",
    titleKey = "shop.sku.wing_artisan",
    priceUsd = "$4.99",
    contents = LocalizedText(
      "350 💎 + 300 ⚡ + Sandiq Lv3 + 3★ Karta",
      "350 💎 + 300 ⚡ + Chest Lv3 + 3★ Pack",
    ),
    badge = "4.5×",
    spriteKey = "chest_2",
  ),
  BundleOfferSpec(
    skuId = "sku_pantry_relief",
    titleKey = "shop.sku.pantry_relief",
    priceUsd = "$2.99",
    contents = LocalizedText(
      "220 💎 + 100 ⚡ + 50 ⚡ Idish",
      "220 💎 + 100 ⚡ + Grand Elixir",
    ),
    badge = "4.0×",
    spriteKey = "energy_4",
  ),
  BundleOfferSpec(
    skuId = "sku_festival_caravan",
    titleKey = "shop.sku.festival_caravan",
    priceUsd = "$9.99",
    contents = LocalizedText(
      "750 💎 + 600 ⚡ + 200 Karvon + 4★ Karta",
      "750 💎 + 600 ⚡ + 200 Tokens + 4★ Pack",
    ),
    badge = "4.0×",
    spriteKey = "chest_3",
  ),
  BundleOfferSpec(
    skuId = "sku_sovereign_vault",
    titleKey = "shop.sku.sovereign_vault",
    priceUsd = "$19.99",
    contents = LocalizedText(
      "1,600 💎 + 1,200 ⚡ + 2 × Sandiq Lv3 + 5★ Karta",
      "1,600 💎 + 1,200 ⚡ + 2 × Chest Lv3 + 5★ Pack",
    ),
    badge = "4.2×",
    spriteKey = "gem_4",
  ),
)

private val GEM_PACKS = listOf(
  GemPackSpec(
    skuId = "sku_gem_handful",
    title = LocalizedText("Bir Hovuch Olmos", "Handful of Sapphires"),
    gemsAmount = 100,
    bonusLabel = LocalizedText("Ilk xarid: 200 💎", "First buy: 200 💎"),
    priceUsd = "$1.99",
    spriteKey = "gem_1",
  ),
  GemPackSpec(
    skuId = "sku_gem_pouch",
    title = LocalizedText("Baxmal Olmos Xaltasi", "Velvet Pouch of Sapphires"),
    gemsAmount = 275,
    bonusLabel = LocalizedText("+10% bonus", "+10% bonus"),
    priceUsd = "$4.99",
    spriteKey = "gem_2",
  ),
  GemPackSpec(
    skuId = "sku_gem_chest",
    title = LocalizedText("Qirollik Olmos Sandigʻi", "Royal Chest of Sapphires"),
    gemsAmount = 600,
    bonusLabel = LocalizedText("+20% bonus", "+20% bonus"),
    priceUsd = "$9.99",
    spriteKey = "gem_3",
  ),
  GemPackSpec(
    skuId = "sku_gem_crown",
    title = LocalizedText("Toj Xazinasi Olmoslari", "Crown Jewel Treasury"),
    gemsAmount = 1300,
    bonusLabel = LocalizedText("+30% bonus", "+30% bonus"),
    priceUsd = "$19.99",
    spriteKey = "gem_4",
  ),
  GemPackSpec(
    skuId = "sku_gem_imperial",
    title = LocalizedText("Imperator Qalʼa Zaxirasi", "Imperial Citadel Reserve"),
    gemsAmount = 3500,
    bonusLabel = LocalizedText("+40% bonus", "+40% bonus"),
    priceUsd = "$49.99",
    spriteKey = "gem_4",
  ),
)

/**
 * Commercial Shop & LiveOps hub:
 * - Bundles & Gems sub-tab (Starter Prince Pack, Gem Packs, Pantry Expansion shortcut, capped RV / Daily Gift Box)
 * - LiveOps sub-tab (Daily Royal Decrees, Banquet Streak, 30-Day Royal Pass track, 81-Card Album + Duplicate Star Vault)
 */
@Composable
fun RoyalShopScreen(
  state: ManorGameState,
  catalog: CatalogBundle,
  onPurchaseSku: (skuId: String) -> Unit,
  onBuyEnergyWithCoins: () -> Unit,
  onBuyEnergyWithGems: () -> Unit,
  onWatchRewardedAd: (placement: String) -> Unit,
  onExpandPantry: () -> Unit,
  onClaimDecree: (decreeId: String) -> Unit,
  onClaimDecreeBonusChest: () -> Unit,
  onClaimPassTier: (tier: Int, isPremium: Boolean) -> Unit,
  onClaimAlbumSet: (setId: String) -> Unit,
  onExchangeAlbumVault: (vaultCostStars: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = MaterialTheme.manorColors

  var activeTab by remember { mutableStateOf(ShopSubTab.BUNDLES_GEMS) }
  var liveOpsSection by remember { mutableStateOf(LiveOpsSection.DECREES) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(colors.warmParchment),
  ) {
    // Header + Main Sub-Tab Switcher
    Surface(
      color = colors.elevatedVellum,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, colors.parchmentBorder),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings["shop.title"],
            style = MaterialTheme.typography.titleLarge,
            color = colors.espressoInk,
          )
          Text(
            text = "💎 ${strings.formatNumber(state.economy.gems)} · 🪙 ${strings.formatNumber(state.economy.coins)}",
            style = ManorTextStyles.HudCounter,
            color = colors.royalSapphire,
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.agedParchment)
            .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          ShopTabPill(
            label = LocalizedText("Toʻplamlar va Olmos", "Bundles & Gems").get(strings.language),
            selected = activeTab == ShopSubTab.BUNDLES_GEMS,
            onClick = { activeTab = ShopSubTab.BUNDLES_GEMS },
            modifier = Modifier.weight(1f),
          )
          ShopTabPill(
            label = LocalizedText("Tadbirlar va Albom", "LiveOps & Album").get(strings.language),
            selected = activeTab == ShopSubTab.LIVEOPS,
            onClick = { activeTab = ShopSubTab.LIVEOPS },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (activeTab == ShopSubTab.BUNDLES_GEMS) {
      BundlesAndGemsTab(
        state = state,
        catalog = catalog,
        strings = strings,
        onPurchaseSku = onPurchaseSku,
        onBuyEnergyWithCoins = onBuyEnergyWithCoins,
        onBuyEnergyWithGems = onBuyEnergyWithGems,
        onWatchRewardedAd = onWatchRewardedAd,
        onExpandPantry = onExpandPantry,
        modifier = Modifier.weight(1f),
      )
    } else {
      LiveOpsHubTab(
        state = state,
        catalog = catalog,
        liveOpsSection = liveOpsSection,
        strings = strings,
        onSelectSection = { liveOpsSection = it },
        onPurchaseSku = onPurchaseSku,
        onClaimDecree = onClaimDecree,
        onClaimDecreeBonusChest = onClaimDecreeBonusChest,
        onClaimPassTier = onClaimPassTier,
        onClaimAlbumSet = onClaimAlbumSet,
        onExchangeAlbumVault = onExchangeAlbumVault,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun ShopTabPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) colors.royalSapphire else colors.agedParchment,
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) colors.elevatedVellum else colors.espressoInk,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
    )
  }
}

@Composable
private fun BundlesAndGemsTab(
  state: ManorGameState,
  catalog: CatalogBundle,
  strings: StringTable,
  onPurchaseSku: (String) -> Unit,
  onBuyEnergyWithCoins: () -> Unit,
  onBuyEnergyWithGems: () -> Unit,
  onWatchRewardedAd: (String) -> Unit,
  onExpandPantry: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  val eco = catalog.economyConfig
  val coinRefillsLeft = (eco.dailyCoinBoosterMax - state.economy.dailyCoinEnergyPurchases).coerceAtLeast(0)
  val gemCostIdx = state.economy.dailyGemEnergyPurchases.coerceAtMost(eco.gemEnergyRefillCosts.lastIndex)
  val nextGemEnergyCost = eco.gemEnergyRefillCosts.getOrElse(gemCostIdx) { 80 }
  val rvEnergyLeft = (2 - state.economy.dailyRvEnergyCount).coerceAtLeast(0)
  val rvShopLeft = (2 - state.economy.dailyRvShopCount).coerceAtLeast(0)
  val totalRvLeft = (eco.dailyRvCap - state.economy.totalDailyRvUsed).coerceAtLeast(0)

  val nextPantrySlotCost = if (state.pantry.unlockedPermanentSlots < eco.pantryMaxSlots) {
    val idx = (state.pantry.unlockedPermanentSlots - eco.pantryStartSlots).coerceAtLeast(0)
    eco.pantrySlotGemCosts.getOrNull(idx) ?: eco.pantrySlotGemCosts.lastOrNull() ?: 50
  } else {
    null
  }

  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Capped Daily Gift Box & Rewarded Ad + Energy Refill Card
    item(key = "daily_gift_energy") {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.elevatedVellum,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, colors.boltAzure, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings["shop.energy_refill_title"],
              style = MaterialTheme.typography.titleMedium,
              color = colors.espressoInk,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = colors.sapphireContainer,
            ) {
              Text(
                text = LocalizedText(
                  "Kunlik reklama: $totalRvLeft/${eco.dailyRvCap}",
                  "Daily Ads: $totalRvLeft/${eco.dailyRvCap}",
                ).get(strings.language),
                style = MaterialTheme.typography.labelSmall,
                color = colors.royalSapphire,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }

          // Coin-to-Energy (capped 2/day, blocked if energy >= maxEnergy)
          val canCoinRefill = coinRefillsLeft > 0 &&
            state.economy.coins >= eco.dailyCoinBoosterCost &&
            state.economy.energy < state.economy.maxEnergy
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = onBuyEnergyWithCoins,
              enabled = canCoinRefill,
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.royalGold,
                disabledContainerColor = colors.disabledCta,
              ),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = strings.format("shop.coin_energy_btn", "left" to coinRefillsLeft),
                style = MaterialTheme.typography.labelMedium,
                color = colors.espressoInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Button(
              onClick = onBuyEnergyWithGems,
              enabled = state.economy.gems >= nextGemEnergyCost && state.economy.energy < eco.energyOverflowHardCap,
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.royalSapphire,
                disabledContainerColor = colors.disabledCta,
              ),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = strings.format("shop.gem_energy_btn", "gems" to nextGemEnergyCost),
                style = MaterialTheme.typography.labelMedium,
                color = colors.elevatedVellum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          // Capped Rewarded Ad Energy + Daily Gift Box
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { onWatchRewardedAd("ENERGY") },
              enabled = rvEnergyLeft > 0 && totalRvLeft > 0 && state.economy.energy < state.economy.maxEnergy,
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = strings.format("shop.rv_energy_btn", "left" to rvEnergyLeft),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Button(
              onClick = { onWatchRewardedAd("SHOP_GIFT") },
              enabled = rvShopLeft > 0 && totalRvLeft > 0,
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emeraldServe,
                disabledContainerColor = colors.disabledCta,
              ),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                text = LocalizedText(
                  "🎁 Kunlik Sovgʻa ($rvShopLeft/2)",
                  "🎁 Daily Gift Box ($rvShopLeft/2)",
                ).get(strings.language),
                style = MaterialTheme.typography.labelMedium,
                color = colors.elevatedVellum,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // 1b. Gem Supply Chests (Generator Parts)
    item(key = "gem_supply_chests") {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.elevatedVellum,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, colors.parchmentBorder, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = LocalizedText(
                "🧰 Generator Sandiqlari (Olmos evaziga)",
                "🧰 Generator Supply Chests",
              ).get(strings.language),
              style = MaterialTheme.typography.titleSmall,
              color = colors.espressoInk,
            )
            Text(
              text = LocalizedText(
                "Sandiqni doskadan oching — ochilgan generator qismlari, energiya va tangalar beradi.",
                "Open on board for generator upgrade parts, energy bolts, and gold.",
              ).get(strings.language),
              style = MaterialTheme.typography.bodySmall,
              color = colors.umberMuted,
            )
          }

          listOf(
            Triple("gem_chest_1", "chest_1", 40 to LocalizedText("Yogʻoch Taʼminot Sandigʻi", "Wooden Supply Chest")),
            Triple("gem_chest_2", "chest_2", 95 to LocalizedText("Temir Qulf Sandigʻi", "Ironbound Supply Chest")),
          ).forEach { (skuId, itemId, costAndTitle) ->
            val (cost, title) = costAndTitle
            val subtitle = if (itemId == "chest_1") {
              LocalizedText("1 ta generator qismi + energiya", "1 generator part + energy")
            } else {
              LocalizedText("2 ta generator qismi + koʻproq resurs", "2 generator parts + bonus loot")
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Image(
                painter = painterResource(AssetRegistry.itemDrawable(itemId)),
                contentDescription = null,
                modifier = Modifier.size(38.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = title.get(strings.language),
                  style = MaterialTheme.typography.bodyMedium,
                  color = colors.espressoInk,
                )
                Text(
                  text = subtitle.get(strings.language),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.umberMuted,
                )
              }
              Button(
                onClick = { onPurchaseSku(skuId) },
                enabled = state.economy.gems >= cost,
                colors = ButtonDefaults.buttonColors(
                  containerColor = colors.royalSapphire,
                  disabledContainerColor = colors.disabledCta,
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              ) {
                Text(
                  text = "$cost 💎",
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.elevatedVellum,
                )
              }
            }
          }
        }
      }
    }

    // 2. Royal Pantry Expansion Shortcut
    item(key = "pantry_shortcut") {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.elevatedVellum,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, colors.parchmentBorder, RoundedCornerShape(16.dp)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(AssetRegistry.itemDrawable("gen_pantry_2")),
            contentDescription = null,
            modifier = Modifier.size(42.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.format(
                "pantry.title",
                "used" to state.pantry.entries.size,
                "cap" to state.pantry.totalCapacity,
              ),
              style = MaterialTheme.typography.titleSmall,
              color = colors.espressoInk,
            )
            Text(
              text = LocalizedText(
                "Ombor sigʻimi: ${state.pantry.unlockedPermanentSlots}/${eco.pantryMaxSlots} doimiy oʻrin",
                "Storage capacity: ${state.pantry.unlockedPermanentSlots}/${eco.pantryMaxSlots} permanent slots",
              ).get(strings.language),
              style = MaterialTheme.typography.bodySmall,
              color = colors.umberMuted,
            )
          }

          if (nextPantrySlotCost != null) {
            Button(
              onClick = onExpandPantry,
              enabled = state.economy.gems >= nextPantrySlotCost,
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.royalSapphire,
                disabledContainerColor = colors.disabledCta,
              ),
              shape = RoundedCornerShape(10.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Text(
                text = strings.format("pantry.expand", "gems" to "$nextPantrySlotCost 💎"),
                style = MaterialTheme.typography.labelMedium,
                color = colors.elevatedVellum,
              )
            }
          } else {
            Text(
              text = LocalizedText("Maksimum", "Maxed").get(strings.language),
              style = MaterialTheme.typography.labelMedium,
              color = colors.emeraldServe,
            )
          }
        }
      }
    }

    // 3. Royal Bundles (Starter Prince Pack + Progress Bundles)
    item(key = "bundles_header") {
      Text(
        text = LocalizedText("Maxsus Qirollik Toʻplamlari", "Featured Royal Bundles").get(strings.language),
        style = MaterialTheme.typography.titleMedium,
        color = colors.espressoInk,
      )
    }

    items(BUNDLE_OFFERS, key = { it.skuId }) { bundle ->
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (bundle.skuId == "sku_starter_prince") colors.goldContainer.copy(alpha = 0.7f) else colors.elevatedVellum,
        modifier = Modifier
          .fillMaxWidth()
          .border(
            width = if (bundle.skuId == "sku_starter_prince") 2.dp else 1.dp,
            color = if (bundle.skuId == "sku_starter_prince") colors.royalGold else colors.parchmentBorder,
            shape = RoundedCornerShape(16.dp),
          ),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(AssetRegistry.itemDrawable(bundle.spriteKey)),
            contentDescription = strings[bundle.titleKey],
            modifier = Modifier.size(46.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = strings[bundle.titleKey],
                style = MaterialTheme.typography.titleSmall,
                color = colors.espressoInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.crimsonAlert,
              ) {
                Text(
                  text = bundle.badge,
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.elevatedVellum,
                  modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = bundle.contents.get(strings.language),
              style = MaterialTheme.typography.bodySmall,
              color = colors.umberMuted,
            )
          }

          Button(
            onClick = { onPurchaseSku(bundle.skuId) },
            colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = bundle.priceUsd,
              style = MaterialTheme.typography.labelLarge,
              color = colors.elevatedVellum,
            )
          }
        }
      }
    }

    // 4. Sapphire Gem Store
    item(key = "gems_header") {
      Text(
        text = LocalizedText("Sapfir Olmos Xazinasi", "Sapphire Gem Packs").get(strings.language),
        style = MaterialTheme.typography.titleMedium,
        color = colors.espressoInk,
      )
    }

    items(GEM_PACKS, key = { it.skuId }) { pack ->
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.elevatedVellum,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, colors.royalSapphire.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(AssetRegistry.itemDrawable(pack.spriteKey)),
            contentDescription = null,
            modifier = Modifier.size(38.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${pack.title.get(strings.language)} · ${strings.formatNumber(pack.gemsAmount)} 💎",
              style = MaterialTheme.typography.titleSmall,
              color = colors.espressoInk,
            )
            Text(
              text = pack.bonusLabel.get(strings.language),
              style = MaterialTheme.typography.bodySmall,
              color = colors.royalSapphire,
            )
          }
          Button(
            onClick = { onPurchaseSku(pack.skuId) },
            colors = ButtonDefaults.buttonColors(containerColor = colors.royalSapphire),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Text(
              text = pack.priceUsd,
              style = MaterialTheme.typography.labelLarge,
              color = colors.elevatedVellum,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LiveOpsHubTab(
  state: ManorGameState,
  catalog: CatalogBundle,
  liveOpsSection: LiveOpsSection,
  strings: StringTable,
  onSelectSection: (LiveOpsSection) -> Unit,
  onPurchaseSku: (String) -> Unit,
  onClaimDecree: (String) -> Unit,
  onClaimDecreeBonusChest: () -> Unit,
  onClaimPassTier: (Int, Boolean) -> Unit,
  onClaimAlbumSet: (String) -> Unit,
  onExchangeAlbumVault: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors

  Column(modifier = modifier.fillMaxWidth()) {
    // LiveOps sub-navigation chips: Decrees & Streak | 30-Day Royal Pass | 81-Card Album
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(colors.agedParchment)
        .padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      LiveOpsSectionChip(
        label = strings["liveops.decrees_title"],
        selected = liveOpsSection == LiveOpsSection.DECREES,
        onClick = { onSelectSection(LiveOpsSection.DECREES) },
        modifier = Modifier.weight(1f),
      )
      LiveOpsSectionChip(
        label = strings["liveops.pass_title"],
        selected = liveOpsSection == LiveOpsSection.ROYAL_PASS,
        onClick = { onSelectSection(LiveOpsSection.ROYAL_PASS) },
        modifier = Modifier.weight(1f),
      )
      LiveOpsSectionChip(
        label = strings["liveops.album_title"],
        selected = liveOpsSection == LiveOpsSection.ALBUM,
        onClick = { onSelectSection(LiveOpsSection.ALBUM) },
        modifier = Modifier.weight(1f),
      )
    }

    when (liveOpsSection) {
      LiveOpsSection.DECREES -> DecreesAndStreakPane(
        state = state,
        catalog = catalog,
        strings = strings,
        onClaimDecree = onClaimDecree,
        onClaimDecreeBonusChest = onClaimDecreeBonusChest,
        modifier = Modifier.weight(1f),
      )
      LiveOpsSection.ROYAL_PASS -> RoyalPassTrackPane(
        state = state,
        catalog = catalog,
        strings = strings,
        onPurchaseSku = onPurchaseSku,
        onClaimPassTier = onClaimPassTier,
        modifier = Modifier.weight(1f),
      )
      LiveOpsSection.ALBUM -> CardAlbumPane(
        state = state,
        catalog = catalog,
        strings = strings,
        onClaimAlbumSet = onClaimAlbumSet,
        onExchangeAlbumVault = onExchangeAlbumVault,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun LiveOpsSectionChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) colors.burnishedCopper else colors.elevatedVellum,
    modifier = modifier
      .border(
        width = 1.dp,
        color = if (selected) colors.royalGold else colors.parchmentBorder,
        shape = RoundedCornerShape(10.dp),
      )
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = if (selected) colors.elevatedVellum else colors.espressoInk,
      textAlign = TextAlign.Center,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
    )
  }
}

@Composable
private fun DecreesAndStreakPane(
  state: ManorGameState,
  catalog: CatalogBundle,
  strings: StringTable,
  onClaimDecree: (String) -> Unit,
  onClaimDecreeBonusChest: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  val liveOps = state.liveOps
  val decrees = catalog.albumLiveOps.dailyDecrees
  val claimedCount = decrees.count { it.id in liveOps.claimedDecreeIds }
  val bonusReady = claimedCount == decrees.size && !liveOps.decreeBonusClaimed

  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Banquet Streak Tracker
    item(key = "banquet_streak") {
      val bonusLabel = when {
        liveOps.banquetStreakTier >= 5 -> "+30% 🪙 + 1 💎"
        liveOps.banquetStreakTier >= 3 -> "+20% 🪙 + 2 ⚡"
        liveOps.banquetStreakTier >= 1 -> "+10% 🪙"
        else -> LocalizedText("Buyurtmalarni topshirib zanjir boshlang", "Deliver orders to start streak").get(strings.language)
      }
      val secsLeft = (liveOps.banquetStreakRemainingMs / 1000L).toInt().coerceAtLeast(0)

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.elevatedVellum,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, colors.royalGold, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "🔥 ${strings.format("liveops.banquet_streak", "tier" to liveOps.banquetStreakTier)}",
              style = MaterialTheme.typography.titleMedium,
              color = colors.espressoInk,
            )
            if (secsLeft > 0) {
              Text(
                text = "⏱ ${strings.formatDuration(secsLeft)}",
                style = ManorTextStyles.HudTimer,
                color = colors.burnishedCopper,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            for (tier in 1..5) {
              val active = liveOps.banquetStreakTier >= tier
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .weight(1f)
                  .height(26.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (active) colors.emeraldServe else colors.agedParchment),
              ) {
                Text(
                  text = "$tier",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (active) colors.elevatedVellum else colors.umberMuted,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = bonusLabel,
              style = MaterialTheme.typography.bodySmall,
              color = colors.emeraldServe,
              fontWeight = FontWeight.SemiBold,
            )
            if (liveOps.graceShieldAvailable) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.sapphireContainer,
              ) {
                Text(
                  text = LocalizedText("🛡 Himoya Qalqoni Tayyor", "🛡 Grace Shield Active").get(strings.language),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.royalSapphire,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
              }
            }
          }
        }
      }
    }

    // 5/5 Daily Sovereign Bonus Chest
    item(key = "decree_bonus_chest") {
      val cfg = catalog.albumLiveOps
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.goldContainer,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, colors.royalGold, RoundedCornerShape(16.dp)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Image(
            painter = painterResource(AssetRegistry.itemDrawable("chest_2")),
            contentDescription = null,
            modifier = Modifier.size(40.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = LocalizedText(
                "Kunlik Oliy Sandiq ($claimedCount/${decrees.size})",
                "Daily Sovereign Chest ($claimedCount/${decrees.size})",
              ).get(strings.language),
              style = MaterialTheme.typography.titleSmall,
              color = colors.espressoInk,
            )
            Text(
              text = "+${cfg.dailyDecreeBonusChestGems} 💎 · +${cfg.dailyDecreeBonusChestEnergy} ⚡ · +${cfg.dailyDecreeBonusChestPassSeals} Seals",
              style = MaterialTheme.typography.bodySmall,
              color = colors.umberMuted,
            )
          }

          if (liveOps.decreeBonusClaimed) {
            Text(
              text = "✓",
              style = MaterialTheme.typography.titleMedium,
              color = colors.emeraldServe,
              fontWeight = FontWeight.Bold,
            )
          } else {
            Button(
              onClick = onClaimDecreeBonusChest,
              enabled = bonusReady,
              colors = ButtonDefaults.buttonColors(
                containerColor = colors.emeraldServe,
                disabledContainerColor = colors.disabledCta,
              ),
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = LocalizedText("Olish", "Claim").get(strings.language),
                style = MaterialTheme.typography.labelMedium,
                color = colors.elevatedVellum,
              )
            }
          }
        }
      }
    }

    // 5 Daily Royal Decrees
    items(decrees, key = { it.id }) { decree ->
      DailyDecreeCard(
        decree = decree,
        progress = liveOps.decreeProgress[decree.id] ?: 0,
        claimed = decree.id in liveOps.claimedDecreeIds,
        strings = strings,
        onClaim = { onClaimDecree(decree.id) },
      )
    }
  }
}

@Composable
private fun DailyDecreeCard(
  decree: DailyDecreeDef,
  progress: Int,
  claimed: Boolean,
  strings: StringTable,
  onClaim: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val clamped = progress.coerceIn(0, decree.targetCount)
  val ready = clamped >= decree.targetCount && !claimed
  val fraction = (clamped.toFloat() / decree.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (claimed) colors.emeraldContainer.copy(alpha = 0.45f) else colors.elevatedVellum,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, if (ready) colors.emeraldServe else colors.parchmentBorder, RoundedCornerShape(14.dp)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = strings[decree.titleKey],
            style = MaterialTheme.typography.titleSmall,
            color = colors.espressoInk,
          )
          Text(
            text = "$clamped/${decree.targetCount}",
            style = ManorTextStyles.HudCounter,
            color = colors.espressoInk,
          )
        }
        LinearProgressIndicator(
          progress = { fraction },
          color = colors.emeraldServe,
          trackColor = colors.agedParchment,
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp)),
        )
        val rewardsText = buildList {
          if (decree.rewardEnergy > 0) add("+${decree.rewardEnergy} ⚡")
          if (decree.rewardCoins > 0) add("+${decree.rewardCoins} 🪙")
          if (decree.rewardGems > 0) add("+${decree.rewardGems} 💎")
          if (decree.rewardXp > 0) add("+${decree.rewardXp} XP")
          if (decree.rewardCardPackStars > 0) add("${decree.rewardCardPackStars}★ Pack")
        }.joinToString(" · ")
        Text(
          text = rewardsText,
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
        )
      }

      if (claimed) {
        Text(
          text = "✓",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = colors.emeraldServe,
        )
      } else {
        Button(
          onClick = onClaim,
          enabled = ready,
          colors = ButtonDefaults.buttonColors(
            containerColor = colors.emeraldServe,
            disabledContainerColor = colors.disabledCta,
          ),
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Text(
            text = LocalizedText("Olish", "Claim").get(strings.language),
            style = MaterialTheme.typography.labelMedium,
            color = colors.elevatedVellum,
          )
        }
      }
    }
  }
}

@Composable
private fun RoyalPassTrackPane(
  state: ManorGameState,
  catalog: CatalogBundle,
  strings: StringTable,
  onPurchaseSku: (String) -> Unit,
  onClaimPassTier: (Int, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  val liveOps = state.liveOps
  val tiers = catalog.albumLiveOps.royalPassTiers

  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "pass_banner") {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.slateMystery,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, colors.royalGold, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${strings["liveops.pass_title"]} · ${liveOps.royalPassTier}/${tiers.size}",
              style = MaterialTheme.typography.titleMedium,
              color = colors.elevatedVellum,
            )
            Text(
              text = "${liveOps.royalPassSeals} Seals",
              style = ManorTextStyles.HudCounter,
              color = colors.royalGold,
            )
          }

          if (!liveOps.royalPassPremium) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = { onPurchaseSku("sku_pass_steward") },
                colors = ButtonDefaults.buttonColors(containerColor = colors.royalGold),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  text = "${strings["shop.sku.pass_steward"]} · $4.99",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.espressoInk,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Button(
                onClick = { onPurchaseSku("sku_pass_sovereign") },
                colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  text = "${strings["shop.sku.pass_sovereign"]} · $9.99",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.elevatedVellum,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          } else {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = colors.emeraldServe,
            ) {
              Text(
                text = LocalizedText("✓ Premium Ruxsatnoma Faol (+2 Ombor oʻrni)", "✓ Premium Pass Active (+2 Pantry Slots)").get(strings.language),
                style = MaterialTheme.typography.labelMedium,
                color = colors.elevatedVellum,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      }
    }

    items(tiers, key = { it.tier }) { tierDef ->
      RoyalPassTierRow(
        tierDef = tierDef,
        currentSeals = liveOps.royalPassSeals,
        isPremiumUnlocked = liveOps.royalPassPremium,
        freeClaimed = tierDef.tier in liveOps.claimedFreePassTiers,
        premiumClaimed = tierDef.tier in liveOps.claimedPremiumPassTiers,
        strings = strings,
        onClaimFree = { onClaimPassTier(tierDef.tier, false) },
        onClaimPremium = { onClaimPassTier(tierDef.tier, true) },
      )
    }
  }
}

@Composable
private fun RoyalPassTierRow(
  tierDef: RoyalPassTierDef,
  currentSeals: Int,
  isPremiumUnlocked: Boolean,
  freeClaimed: Boolean,
  premiumClaimed: Boolean,
  strings: StringTable,
  onClaimFree: () -> Unit,
  onClaimPremium: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val unlocked = currentSeals >= tierDef.requiredSeals

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (unlocked) colors.elevatedVellum else colors.agedParchment.copy(alpha = 0.7f),
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, if (unlocked) colors.royalGold else colors.parchmentBorder, RoundedCornerShape(12.dp)),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = if (unlocked) colors.royalGold else colors.disabledCta,
        modifier = Modifier.size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "${tierDef.tier}",
            style = ManorTextStyles.HudCounter,
            color = colors.espressoInk,
          )
        }
      }

      // Free Track Slot
      PassRewardButton(
        label = formatPassReward(tierDef.freeRewardType, tierDef.freeRewardAmount),
        unlocked = unlocked,
        claimed = freeClaimed,
        lockedByPremium = false,
        strings = strings,
        onClick = onClaimFree,
        modifier = Modifier.weight(1f),
      )

      // Premium Track Slot
      PassRewardButton(
        label = formatPassReward(tierDef.premiumRewardType, tierDef.premiumRewardAmount),
        unlocked = unlocked && isPremiumUnlocked,
        claimed = premiumClaimed,
        lockedByPremium = !isPremiumUnlocked,
        strings = strings,
        onClick = onClaimPremium,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun PassRewardButton(
  label: String,
  unlocked: Boolean,
  claimed: Boolean,
  lockedByPremium: Boolean,
  strings: StringTable,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = when {
      claimed -> colors.emeraldContainer
      unlocked -> colors.goldContainer
      else -> colors.agedParchment
    },
    modifier = modifier
      .border(
        1.dp,
        if (unlocked && !claimed) colors.emeraldServe else colors.parchmentBorder,
        RoundedCornerShape(10.dp),
      )
      .clip(RoundedCornerShape(10.dp))
      .clickable(enabled = unlocked && !claimed, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.espressoInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      when {
        claimed -> Text(
          text = "✓",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = colors.emeraldServe,
        )
        lockedByPremium -> Text(
          text = "🔒",
          style = MaterialTheme.typography.labelSmall,
          color = colors.umberMuted,
        )
        unlocked -> Text(
          text = LocalizedText("Olish", "Get").get(strings.language),
          style = MaterialTheme.typography.labelSmall,
          color = colors.emeraldServe,
        )
      }
    }
  }
}

@Composable
private fun CardAlbumPane(
  state: ManorGameState,
  catalog: CatalogBundle,
  strings: StringTable,
  onClaimAlbumSet: (String) -> Unit,
  onExchangeAlbumVault: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  val album = catalog.albumLiveOps
  val liveOps = state.liveOps
  val totalCards = album.albumSets.sumOf { it.cards.size }
  val collectedTotal = liveOps.collectedCardIds.size
  var expandedSetId by remember { mutableStateOf(album.albumSets.firstOrNull()?.id) }

  LazyColumn(
    modifier = modifier.fillMaxWidth(),
    contentPadding = PaddingValues(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Grand Album Progress + Duplicate Star Vault Exchange
    item(key = "album_overview") {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.elevatedVellum,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.5.dp, colors.royalGold, RoundedCornerShape(16.dp)),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${strings["liveops.album_title"]} ($collectedTotal/$totalCards)",
              style = MaterialTheme.typography.titleMedium,
              color = colors.espressoInk,
            )
            Text(
              text = "+${album.grandAlbumRewardGems} 💎 · +${album.grandAlbumRewardEnergy} ⚡",
              style = MaterialTheme.typography.labelSmall,
              color = colors.royalSapphire,
            )
          }

          LinearProgressIndicator(
            progress = { (collectedTotal.toFloat() / totalCards.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = colors.emeraldServe,
            trackColor = colors.agedParchment,
            modifier = Modifier
              .fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(4.dp)),
          )

          HorizontalDivider(color = colors.parchmentBorder)

          Text(
            text = LocalizedText(
              "Dublikat Yulduz Xazinasi: ${liveOps.albumDuplicateStars} ★",
              "Duplicate Star Vault: ${liveOps.albumDuplicateStars} ★",
            ).get(strings.language),
            style = MaterialTheme.typography.titleSmall,
            color = colors.plumHeirloom,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            album.duplicateVaultTiers.entries.sortedBy { it.key }.forEach { (costStars, rewardCode) ->
              val canExchange = liveOps.albumDuplicateStars >= costStars
              Button(
                onClick = { onExchangeAlbumVault(costStars) },
                enabled = canExchange,
                colors = ButtonDefaults.buttonColors(
                  containerColor = colors.plumHeirloom,
                  disabledContainerColor = colors.disabledCta,
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "$costStars ★",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.elevatedVellum,
                  )
                  Text(
                    text = vaultRewardLabel(rewardCode),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.elevatedVellum.copy(alpha = 0.9f),
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 9 Album Sets (9 x 9 = 81 cards)
    items(album.albumSets, key = { it.id }) { setDef ->
      AlbumSetCard(
        setDef = setDef,
        collectedIds = liveOps.collectedCardIds,
        isSetClaimed = setDef.id in liveOps.claimedAlbumSetIds,
        expanded = expandedSetId == setDef.id,
        strings = strings,
        onToggleExpand = { expandedSetId = if (expandedSetId == setDef.id) null else setDef.id },
        onClaimSet = { onClaimAlbumSet(setDef.id) },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlbumSetCard(
  setDef: AlbumSetDef,
  collectedIds: Set<String>,
  isSetClaimed: Boolean,
  expanded: Boolean,
  strings: StringTable,
  onToggleExpand: () -> Unit,
  onClaimSet: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val collectedInSet = setDef.cards.count { it.id in collectedIds }
  val isComplete = collectedInSet == setDef.cards.size && setDef.cards.isNotEmpty()

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.elevatedVellum,
    modifier = Modifier
      .fillMaxWidth()
      .border(
        width = if (isComplete) 1.5.dp else 1.dp,
        color = if (isComplete) colors.emeraldServe else colors.parchmentBorder,
        shape = RoundedCornerShape(14.dp),
      )
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onToggleExpand),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${setDef.index}. ${strings[setDef.titleKey]}",
            style = MaterialTheme.typography.titleSmall,
            color = colors.espressoInk,
          )
          Text(
            text = "$collectedInSet/${setDef.cards.size} · +${setDef.rewardGems} 💎 +${setDef.rewardEnergy} ⚡",
            style = MaterialTheme.typography.bodySmall,
            color = colors.umberMuted,
          )
        }

        if (isSetClaimed) {
          Text(
            text = "✓",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.emeraldServe,
          )
        } else if (isComplete) {
          Button(
            onClick = onClaimSet,
            colors = ButtonDefaults.buttonColors(containerColor = colors.emeraldServe),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Text(
              text = LocalizedText("Olish", "Claim").get(strings.language),
              style = MaterialTheme.typography.labelSmall,
              color = colors.elevatedVellum,
            )
          }
        }
      }

      if (expanded) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          setDef.cards.forEach { card ->
            val owned = card.id in collectedIds
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (owned) colors.goldContainer else colors.agedParchment.copy(alpha = 0.65f),
              modifier = Modifier
                .width(98.dp)
                .border(
                  1.dp,
                  if (owned) colors.royalGold else colors.parchmentBorder,
                  RoundedCornerShape(10.dp),
                ),
            ) {
              Column(
                modifier = Modifier.padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Text(
                  text = "★".repeat(card.rarityStars),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.royalGold,
                )
                Text(
                  text = if (owned) strings[card.nameKey] else "???",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (owned) colors.espressoInk else colors.umberMuted,
                  textAlign = TextAlign.Center,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Settings modal dialog:
 * - UZ / EN instant language switch
 * - Sound Effects toggle & volume slider
 * - Background Music toggle & volume slider
 * - Haptics toggle
 * - Confirm High Gem Spend (30+) toggle
 * - Reset Progress with double confirmation
 */
@Composable
fun SettingsDialog(
  state: ManorGameState,
  onSelectLanguage: (AppLanguage) -> Unit,
  onToggleSound: (Boolean) -> Unit,
  onSfxVolumeChange: (Float) -> Unit,
  onBgmVolumeChange: (Float) -> Unit,
  onToggleHaptics: (Boolean) -> Unit,
  onToggleConfirmGemSpend: (Boolean) -> Unit,
  onResetProgress: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  val colors = MaterialTheme.manorColors
  var showResetConfirm by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = colors.elevatedVellum,
      tonalElevation = 8.dp,
      modifier = Modifier
        .fillMaxWidth()
        .border(2.dp, colors.royalGold, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings["settings.title"],
            style = MaterialTheme.typography.titleLarge,
            color = colors.espressoInk,
          )
          IconButton(onClick = onDismiss) {
            Text(
              text = "✕",
              style = MaterialTheme.typography.titleMedium,
              color = colors.umberMuted,
            )
          }
        }

        // Language Instant Switch (UZ / EN)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = strings["settings.language"],
            style = MaterialTheme.typography.titleSmall,
            color = colors.espressoInk,
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(colors.agedParchment)
              .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            ShopTabPill(
              label = "Oʻzbekcha (UZ)",
              selected = state.language == AppLanguage.UZ,
              onClick = { onSelectLanguage(AppLanguage.UZ) },
              modifier = Modifier.weight(1f),
            )
            ShopTabPill(
              label = "English (EN)",
              selected = state.language == AppLanguage.EN,
              onClick = { onSelectLanguage(AppLanguage.EN) },
              modifier = Modifier.weight(1f),
            )
          }
        }

        HorizontalDivider(color = colors.parchmentBorder)

        // Sound Effects Toggle & Slider
        SettingsSwitchRow(
          title = strings["settings.sound"],
          checked = state.soundEnabled,
          onCheckedChange = onToggleSound,
        )
        Slider(
          value = state.sfxVolume,
          onValueChange = onSfxVolumeChange,
          enabled = state.soundEnabled,
          colors = SliderDefaults.colors(
            thumbColor = colors.emeraldServe,
            activeTrackColor = colors.emeraldServe,
          ),
        )

        // Background Music Volume
        Text(
          text = "${strings["settings.music"]} (${(state.bgmVolume * 100).toInt()}%)",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.espressoInk,
        )
        Slider(
          value = state.bgmVolume,
          onValueChange = onBgmVolumeChange,
          enabled = state.soundEnabled,
          colors = SliderDefaults.colors(
            thumbColor = colors.royalGold,
            activeTrackColor = colors.royalGold,
          ),
        )

        // Haptics Toggle
        SettingsSwitchRow(
          title = strings["settings.haptics"],
          checked = state.hapticsEnabled,
          onCheckedChange = onToggleHaptics,
        )

        // Confirm High Gem Spend Toggle
        SettingsSwitchRow(
          title = strings["settings.confirm_gem_spend"],
          checked = state.confirmHighGemSpend,
          onCheckedChange = onToggleConfirmGemSpend,
        )

        HorizontalDivider(color = colors.parchmentBorder)

        // Reset Progress
        Button(
          onClick = { showResetConfirm = true },
          colors = ButtonDefaults.buttonColors(containerColor = colors.crimsonAlert),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = strings["settings.reset_progress"],
            style = MaterialTheme.typography.labelLarge,
            color = colors.elevatedVellum,
          )
        }
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = colors.elevatedVellum,
      title = {
        Text(
          text = strings["settings.reset_progress"],
          style = MaterialTheme.typography.titleMedium,
          color = colors.crimsonAlert,
        )
      },
      text = {
        Text(
          text = LocalizedText(
            "Barcha saqlangan oʻyin jarayoni (doska, qasr, dalillar va albom) boshlangʻich holatga qaytadi. Ishonchingiz komilmi?",
            "All saved board, castle restoration, clue, and album progress will be permanently reset. Continue?",
          ).get(strings.language),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.espressoInk,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showResetConfirm = false
            onResetProgress()
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = colors.crimsonAlert),
        ) {
          Text(
            text = LocalizedText("Tasdiqlash", "Reset").get(strings.language),
            color = colors.elevatedVellum,
          )
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text(
            text = LocalizedText("Bekor qilish", "Cancel").get(strings.language),
            color = colors.espressoInk,
          )
        }
      },
    )
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.espressoInk,
      modifier = Modifier.weight(1f),
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = colors.elevatedVellum,
        checkedTrackColor = colors.emeraldServe,
      ),
    )
  }
}

private fun formatPassReward(type: String, amount: Int): String = when (type) {
  "ENERGY" -> "+$amount ⚡"
  "COINS" -> "+$amount 🪙"
  "GEMS" -> "+$amount 💎"
  "CHEST" -> "Sandiq ×$amount"
  "CARD_PACK" -> "${amount}★ Karta"
  "WILD_CARD_5" -> "5★ Wild!"
  else -> "$type ×$amount"
}

private fun vaultRewardLabel(code: String): String = when (code) {
  "energy_60_pack_2" -> "+60 ⚡ + 2★"
  "energy_150_pack_4" -> "+150 ⚡ + 4★"
  "energy_300_wild_5" -> "+300 ⚡ + 5★"
  else -> code
}
