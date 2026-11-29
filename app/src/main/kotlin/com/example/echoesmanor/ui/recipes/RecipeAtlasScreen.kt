package com.example.echoesmanor.ui.recipes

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.echoesmanor.core.model.AppLanguage
import com.example.echoesmanor.core.model.ApplianceDef
import com.example.echoesmanor.core.model.ItemChain
import com.example.echoesmanor.core.model.ItemDef
import com.example.echoesmanor.core.model.LocalizedText
import com.example.echoesmanor.core.model.ManorGameState
import com.example.echoesmanor.core.model.RecipeDef
import com.example.echoesmanor.data.CatalogBundle
import com.example.echoesmanor.data.LocalStrings
import com.example.echoesmanor.data.StringTable
import com.example.echoesmanor.ui.art.AssetRegistry
import com.example.echoesmanor.ui.theme.ManorTextStyles
import com.example.echoesmanor.ui.theme.manorColors

private enum class AtlasMode {
  RECIPES,
  ENCYCLOPEDIA,
}

/**
 * Wing-filtered Gourmet Royal Recipe Atlas (all 23 recipes with mastery discovery state)
 * and Item Chain Encyclopedia across all 145 items.
 */
@Composable
fun RecipeAtlasScreen(
  state: ManorGameState,
  catalog: CatalogBundle,
  modifier: Modifier = Modifier,
) {
  val strings = LocalStrings.current
  val colors = MaterialTheme.manorColors

  var mode by remember { mutableStateOf(AtlasMode.RECIPES) }
  var selectedWing by remember { mutableIntStateOf(0) } // 0 = All Wings, 1..5 = specific Wing
  var inspectedItemId by remember { mutableStateOf<String?>(null) }

  val discoveredRecipesCount = remember(catalog.recipes, state.discoveredItemIds) {
    catalog.recipes.count { it.outputItemId in state.discoveredItemIds }
  }
  val discoveredItemsCount = remember(catalog.items, state.discoveredItemIds) {
    catalog.items.count { it.id in state.discoveredItemIds }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(colors.warmParchment),
  ) {
    // Header + Mode Switcher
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
            text = strings["recipes.title"],
            style = MaterialTheme.typography.titleLarge,
            color = colors.espressoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.goldContainer,
          ) {
            Text(
              text = if (mode == AtlasMode.RECIPES) {
                "$discoveredRecipesCount/${catalog.recipes.size}"
              } else {
                "$discoveredItemsCount/${catalog.items.size}"
              },
              style = ManorTextStyles.HudCounter,
              color = colors.espressoInk,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        // Segmented Sub-Tab Switcher: Recipes (23) | Item Encyclopedia (145)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.agedParchment)
            .padding(3.dp),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          AtlasModePill(
            label = LocalizedText(
              "Retseptlar (${catalog.recipes.size})",
              "Recipes (${catalog.recipes.size})",
            ).get(strings.language),
            selected = mode == AtlasMode.RECIPES,
            onClick = { mode = AtlasMode.RECIPES },
            modifier = Modifier.weight(1f),
          )
          AtlasModePill(
            label = LocalizedText(
              "Buyumlar (${catalog.items.size})",
              "Encyclopedia (${catalog.items.size})",
            ).get(strings.language),
            selected = mode == AtlasMode.ENCYCLOPEDIA,
            onClick = { mode = AtlasMode.ENCYCLOPEDIA },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    if (mode == AtlasMode.RECIPES) {
      // Wing Filter Bar
      WingFilterTabs(
        selectedWing = selectedWing,
        catalog = catalog,
        strings = strings,
        onSelectWing = { selectedWing = it },
      )

      val filteredAppliances = remember(catalog.appliances, selectedWing) {
        if (selectedWing == 0) {
          catalog.appliances
        } else {
          catalog.appliances.filter { it.unlockWing <= selectedWing }
        }
      }
      val filteredRecipes = remember(catalog.recipes, selectedWing) {
        if (selectedWing == 0) {
          catalog.recipes
        } else {
          catalog.recipes.filter { it.unlockWing == selectedWing }
        }
      }

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item(key = "appliances_header") {
          Text(
            text = LocalizedText("Qirollik Jihozlari", "Royal Kitchen Appliances").get(strings.language),
            style = MaterialTheme.typography.titleMedium,
            color = colors.espressoInk,
          )
        }

        item(key = "appliances_row") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            filteredAppliances.forEach { appliance ->
              ApplianceOverviewCard(
                appliance = appliance,
                state = state,
                strings = strings,
              )
            }
          }
        }

        item(key = "recipes_header") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = LocalizedText(
                "Maxsus Taomlar (${filteredRecipes.size})",
                "Signature Dishes (${filteredRecipes.size})",
              ).get(strings.language),
              style = MaterialTheme.typography.titleMedium,
              color = colors.espressoInk,
            )
            Text(
              text = LocalizedText(
                "Ochilgan: ${filteredRecipes.count { it.outputItemId in state.discoveredItemIds }}/${filteredRecipes.size}",
                "Discovered: ${filteredRecipes.count { it.outputItemId in state.discoveredItemIds }}/${filteredRecipes.size}",
              ).get(strings.language),
              style = MaterialTheme.typography.labelMedium,
              color = colors.umberMuted,
            )
          }
        }

        items(filteredRecipes, key = { it.id }) { recipe ->
          RecipeFormulaCard(
            recipe = recipe,
            catalog = catalog,
            state = state,
            strings = strings,
            onInspect = { inspectedItemId = recipe.outputItemId },
          )
        }
      }
    } else {
      // Item Chain Encyclopedia across all 145 items
      val chainOrder = remember { ItemChain.entries }
      val groupedItems = remember(catalog.items) {
        chainOrder.mapNotNull { chain ->
          val list = catalog.items.filter { it.chain == chain }.sortedBy { it.level }
          if (list.isEmpty()) null else chain to list
        }
      }

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item(key = "encyclopedia_progress") {
          val fraction = (discoveredItemsCount.toFloat() / catalog.items.size.coerceAtLeast(1)).coerceIn(0f, 1f)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.elevatedVellum,
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, colors.parchmentBorder, RoundedCornerShape(14.dp)),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = LocalizedText("Kashfiyot Ensiklopediyasi", "Discovery Encyclopedia").get(strings.language),
                  style = MaterialTheme.typography.titleSmall,
                  color = colors.espressoInk,
                )
                Text(
                  text = "$discoveredItemsCount / ${catalog.items.size}",
                  style = ManorTextStyles.HudCounter,
                  color = colors.emeraldServe,
                )
              }
              LinearProgressIndicator(
                progress = { fraction },
                color = colors.emeraldServe,
                trackColor = colors.agedParchment,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp)
                  .clip(RoundedCornerShape(4.dp)),
              )
            }
          }
        }

        items(groupedItems, key = { it.first.name }) { (chain, chainItems) ->
          ItemChainEncyclopediaCard(
            chain = chain,
            items = chainItems,
            discoveredIds = state.discoveredItemIds,
            strings = strings,
            onInspectItem = { inspectedItemId = it },
          )
        }
      }
    }
  }

  val targetId = inspectedItemId
  if (targetId != null) {
    ItemReverseTraceDialog(
      itemId = targetId,
      isDiscovered = targetId in state.discoveredItemIds,
      catalog = catalog,
      strings = strings,
      onDismiss = { inspectedItemId = null },
    )
  }
}

@Composable
private fun AtlasModePill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) colors.burnishedCopper else colors.agedParchment,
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
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
    )
  }
}

@Composable
private fun WingFilterTabs(
  selectedWing: Int,
  catalog: CatalogBundle,
  strings: StringTable,
  onSelectWing: (Int) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.agedParchment)
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 10.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    WingFilterChip(
      label = strings["recipes.wing_filter_all"],
      selected = selectedWing == 0,
      onClick = { onSelectWing(0) },
    )
    catalog.wingsCatalog.wings.forEach { wing ->
      WingFilterChip(
        label = "${wing.index}. ${strings[wing.titleKey]}",
        selected = selectedWing == wing.index,
        onClick = { onSelectWing(wing.index) },
      )
    }
  }
}

@Composable
private fun WingFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (selected) colors.burnishedCopper else colors.elevatedVellum,
    modifier = Modifier
      .border(
        width = 1.dp,
        color = if (selected) colors.royalGold else colors.parchmentBorder,
        shape = RoundedCornerShape(12.dp),
      )
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) colors.elevatedVellum else colors.espressoInk,
        maxLines = 1,
      )
      if (selected) {
        Spacer(modifier = Modifier.height(2.dp))
        Box(
          modifier = Modifier
            .width(24.dp)
            .height(2.dp)
            .background(colors.royalGold, RoundedCornerShape(1.dp)),
        )
      }
    }
  }
}

@Composable
private fun ApplianceOverviewCard(
  appliance: ApplianceDef,
  state: ManorGameState,
  strings: StringTable,
) {
  val colors = MaterialTheme.manorColors
  val isUnlocked = appliance.id in state.unlockedApplianceIds || appliance.unlockTaskId in state.completedTaskIds
  val currentTierLevel = (state.applianceMaxTier[appliance.id] ?: 1).coerceIn(1, 3)
  val tierDef = appliance.tier(currentTierLevel) ?: appliance.tiers.firstOrNull()

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = if (isUnlocked) colors.elevatedVellum else colors.agedParchment.copy(alpha = 0.7f),
    modifier = Modifier
      .width(164.dp)
      .border(
        width = 1.dp,
        color = if (isUnlocked) colors.burnishedCopper.copy(alpha = 0.7f) else colors.parchmentBorder,
        shape = RoundedCornerShape(14.dp),
      ),
  ) {
    Column(
      modifier = Modifier.padding(10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Image(
          painter = painterResource(AssetRegistry.itemDrawable(tierDef?.itemId ?: appliance.id)),
          contentDescription = strings[appliance.nameKey],
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.copperContainer)
            .padding(3.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings[appliance.nameKey],
            style = MaterialTheme.typography.titleSmall,
            color = colors.espressoInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = if (isUnlocked) {
              "Lv$currentTierLevel/${appliance.tiers.size}"
            } else {
              strings.format("recipes.locked_hint", "wing" to appliance.unlockWing)
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isUnlocked) colors.emeraldServe else colors.umberMuted,
          )
        }
      }

      if (tierDef != null) {
        Text(
          text = LocalizedText(
            "${tierDef.slotCount} oʻrin · ${tierDef.speedMultiplier}x tezlik",
            "${tierDef.slotCount} slots · ${tierDef.speedMultiplier}x speed",
          ).get(strings.language),
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
          maxLines = 1,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeFormulaCard(
  recipe: RecipeDef,
  catalog: CatalogBundle,
  state: ManorGameState,
  strings: StringTable,
  onInspect: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val isDiscovered = recipe.outputItemId in state.discoveredItemIds
  val isUnlocked = recipe.unlockTaskId in state.completedTaskIds
  val appliance = catalog.findAppliance(recipe.applianceId)
  val silhouetteFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (isDiscovered) colors.elevatedVellum else colors.agedParchment.copy(alpha = 0.78f),
    modifier = Modifier
      .fillMaxWidth()
      .border(
        width = if (isDiscovered) 1.5.dp else 1.dp,
        color = if (isDiscovered) colors.royalGold else colors.parchmentBorder,
        shape = RoundedCornerShape(16.dp),
      )
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onInspect),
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
          text = if (isDiscovered) strings[recipe.nameKey] else "???",
          style = MaterialTheme.typography.titleMedium,
          color = if (isDiscovered) colors.espressoInk else colors.umberMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        Surface(
          shape = RoundedCornerShape(8.dp),
          color = when {
            isDiscovered -> colors.emeraldContainer
            isUnlocked -> colors.goldContainer
            else -> colors.indigoContainer
          },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = if (isDiscovered) "✓" else "🔒",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (isDiscovered) colors.emeraldServe else colors.umberMuted,
            )
            Text(
              text = when {
                isDiscovered -> LocalizedText("Ochilgan", "Mastered").get(strings.language)
                isUnlocked -> "???"
                else -> strings.format("recipes.locked_hint", "wing" to recipe.unlockWing)
              },
              style = MaterialTheme.typography.labelSmall,
              color = if (isDiscovered) colors.emeraldServe else colors.espressoInk,
            )
          }
        }
      }

      // Formula row: Inputs + Appliance -> Output Dish
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        recipe.inputItemIds.forEachIndexed { idx, inputId ->
          val inputItem = catalog.findItem(inputId)
          val inputDiscovered = inputId in state.discoveredItemIds
          FormulaTokenChip(
            spriteKey = inputItem?.spriteKey ?: inputId,
            label = if (inputDiscovered || isUnlocked) {
              inputItem?.let { strings[it.nameKey] } ?: inputId
            } else {
              "???"
            },
            masked = !inputDiscovered && !isUnlocked,
          )
          if (idx < recipe.inputItemIds.lastIndex) {
            Text(
              text = "+",
              style = MaterialTheme.typography.titleSmall,
              color = colors.umberMuted,
              modifier = Modifier.align(Alignment.CenterVertically),
            )
          }
        }

        Text(
          text = "→",
          style = MaterialTheme.typography.titleSmall,
          color = colors.burnishedCopper,
          modifier = Modifier.align(Alignment.CenterVertically),
        )

        // Required Appliance badge
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = colors.copperContainer,
          modifier = Modifier.border(1.dp, colors.burnishedCopper.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Image(
              painter = painterResource(AssetRegistry.itemDrawable("${recipe.applianceId}_${recipe.minApplianceLevel}")),
              contentDescription = null,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "${appliance?.let { strings[it.nameKey] } ?: recipe.applianceId} (${strings.format("recipes.min_tier", "level" to recipe.minApplianceLevel)})",
              style = MaterialTheme.typography.labelSmall,
              color = colors.espressoInk,
              maxLines = 1,
            )
          }
        }

        Text(
          text = "→",
          style = MaterialTheme.typography.titleSmall,
          color = colors.emeraldServe,
          modifier = Modifier.align(Alignment.CenterVertically),
        )

        // Output Dish
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (isDiscovered) colors.emeraldContainer else colors.disabledCta.copy(alpha = 0.45f),
          modifier = Modifier.border(
            1.dp,
            if (isDiscovered) colors.emeraldServe else colors.parchmentBorder,
            RoundedCornerShape(10.dp),
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Image(
              painter = painterResource(AssetRegistry.itemDrawable(recipe.outputItemId)),
              contentDescription = null,
              colorFilter = if (isDiscovered) null else silhouetteFilter,
              modifier = Modifier
                .size(26.dp)
                .alpha(if (isDiscovered) 1f else 0.45f),
            )
            Text(
              text = if (isDiscovered) strings[recipe.nameKey] else "???",
              style = MaterialTheme.typography.labelMedium,
              color = colors.espressoInk,
              maxLines = 1,
            )
          }
        }
      }

      // Cook duration + Sell + XP metadata
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "⏱ ${strings.formatDuration(recipe.cookDurationSec)}",
          style = MaterialTheme.typography.bodySmall,
          color = colors.umberMuted,
        )
        Text(
          text = "${recipe.sellValue} 🪙",
          style = MaterialTheme.typography.bodySmall,
          color = colors.espressoInk,
        )
        Text(
          text = "+${recipe.claimXp} XP",
          style = MaterialTheme.typography.bodySmall,
          color = colors.royalSapphire,
        )
      }
    }
  }
}

@Composable
private fun FormulaTokenChip(
  spriteKey: String,
  label: String,
  masked: Boolean,
) {
  val colors = MaterialTheme.manorColors
  val silhouetteFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = colors.tileAlabaster,
    modifier = Modifier.border(1.dp, colors.parchmentBorder, RoundedCornerShape(10.dp)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Image(
        painter = painterResource(AssetRegistry.itemDrawable(spriteKey)),
        contentDescription = label,
        colorFilter = if (masked) silhouetteFilter else null,
        modifier = Modifier
          .size(22.dp)
          .alpha(if (masked) 0.4f else 1f),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (masked) colors.umberMuted else colors.espressoInk,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemChainEncyclopediaCard(
  chain: ItemChain,
  items: List<ItemDef>,
  discoveredIds: Set<String>,
  strings: StringTable,
  onInspectItem: (String) -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val discoveredInChain = items.count { it.id in discoveredIds }
  val silhouetteFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = colors.elevatedVellum,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, colors.parchmentBorder, RoundedCornerShape(16.dp)),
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
          text = chainTitle(chain, strings.language),
          style = MaterialTheme.typography.titleSmall,
          color = colors.espressoInk,
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (discoveredInChain == items.size) colors.emeraldContainer else colors.agedParchment,
        ) {
          Text(
            text = "$discoveredInChain/${items.size}",
            style = MaterialTheme.typography.labelSmall,
            color = if (discoveredInChain == items.size) colors.emeraldServe else colors.espressoInk,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items.forEach { item ->
          val discovered = item.id in discoveredIds
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .width(74.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(if (discovered) colors.tileAlabaster else colors.agedParchment.copy(alpha = 0.6f))
              .border(
                width = 1.dp,
                color = if (discovered) colors.royalGold.copy(alpha = 0.7f) else colors.parchmentBorder,
                shape = RoundedCornerShape(10.dp),
              )
              .clickable { onInspectItem(item.id) }
              .padding(6.dp),
          ) {
            Box {
              Image(
                painter = painterResource(AssetRegistry.itemDrawable(item.spriteKey)),
                contentDescription = if (discovered) strings[item.nameKey] else "???",
                colorFilter = if (discovered) null else silhouetteFilter,
                modifier = Modifier
                  .size(36.dp)
                  .alpha(if (discovered) 1f else 0.35f),
              )
              Surface(
                shape = CircleShape,
                color = colors.walnutTimber,
                modifier = Modifier.align(Alignment.BottomEnd),
              ) {
                Text(
                  text = "${item.level}",
                  style = ManorTextStyles.TileLevelBadge,
                  color = colors.elevatedVellum,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = if (discovered) strings[item.nameKey] else "???",
              style = MaterialTheme.typography.labelSmall,
              color = if (discovered) colors.espressoInk else colors.umberMuted,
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

@Composable
private fun ItemReverseTraceDialog(
  itemId: String,
  isDiscovered: Boolean,
  catalog: CatalogBundle,
  strings: StringTable,
  onDismiss: () -> Unit,
) {
  val colors = MaterialTheme.manorColors
  val trace = remember(itemId) { catalog.reverseTrace(itemId) }
  val item = trace?.targetItem ?: return

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.elevatedVellum,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Image(
          painter = painterResource(AssetRegistry.itemDrawable(item.spriteKey)),
          contentDescription = null,
          modifier = Modifier.size(40.dp),
        )
        Column {
          Text(
            text = if (isDiscovered) strings[item.nameKey] else "???",
            style = MaterialTheme.typography.titleMedium,
            color = colors.espressoInk,
          )
          Text(
            text = "Lv${item.level}/${item.maxLevel} · ${chainTitle(item.chain, strings.language)}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.umberMuted,
          )
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = if (isDiscovered) {
            strings[item.descKey]
          } else {
            LocalizedText(
              "Bu buyum hali kashf etilmagan.",
              "This item has not been discovered yet.",
            ).get(strings.language)
          },
          style = MaterialTheme.typography.bodyMedium,
          color = colors.espressoInk,
        )

        if (trace.sourceGenerators.isNotEmpty() || trace.appliance != null) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.agedParchment,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = strings["appliance.reverse_trace_title"],
                style = MaterialTheme.typography.labelLarge,
                color = colors.espressoInk,
              )
              if (trace.sourceGenerators.isNotEmpty()) {
                val genNames = trace.sourceGenerators.joinToString(", ") { gen ->
                  catalog.findItem(gen.itemId)?.let { strings[it.nameKey] } ?: gen.familyId
                }
                Text(
                  text = "• $genNames",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.umberMuted,
                )
              }
              if (trace.appliance != null) {
                Text(
                  text = "• ${strings[trace.appliance.nameKey]}",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.burnishedCopper,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text(
          text = LocalizedText("Yopish", "Close").get(strings.language),
          color = colors.emeraldServe,
          fontWeight = FontWeight.Bold,
        )
      }
    },
  )
}

private fun chainTitle(chain: ItemChain, language: AppLanguage): String = when (chain) {
  ItemChain.BAKERY -> LocalizedText("Non va Shirinliklar", "Royal Bakery")
  ItemChain.DAIRY -> LocalizedText("Sut va Qaymoq", "Mountain Dairy")
  ItemChain.TEA -> LocalizedText("Choy va Ziravorlar", "Silk Road Tea & Saffron")
  ItemChain.ORCHARD -> LocalizedText("Bogʻ Mevalari", "Pomegranate Orchard")
  ItemChain.HEARTH -> LocalizedText("Oʻchoq va Goʻsht", "Hearth & Spices")
  ItemChain.CRAFT -> LocalizedText("Sopol va Idishlar", "Heraldic Tableware")
  ItemChain.ALCHEMY -> LocalizedText("Alximik Essensiyalar", "Botanical Alchemy")
  ItemChain.REWARD -> LocalizedText("Mukofot Sandiqlari", "Treasury Rewards")
  ItemChain.CUISINE -> LocalizedText("Shohona Taomlar (23)", "Signature Cuisine (23)")
  ItemChain.GEN_PANTRY -> LocalizedText("Ombor Generatorlari", "Pantry Generators")
  ItemChain.GEN_TEA -> LocalizedText("Choy Generatorlari", "Tea Generators")
  ItemChain.GEN_ORCHARD -> LocalizedText("Bogʻ Generatorlari", "Orchard Generators")
  ItemChain.GEN_HEARTH -> LocalizedText("Oʻchoq Generatorlari", "Hearth Generators")
  ItemChain.GEN_TABLEWARE -> LocalizedText("Sopol Generatorlari", "Tableware Generators")
  ItemChain.GEN_CELLAR -> LocalizedText("Yertoʻla Generatorlari", "Cellar Generators")
  ItemChain.PASS_POMEGRANATE -> LocalizedText("Anor Koʻchati", "Pomegranate Planter")
  ItemChain.PASS_HERB_BOX -> LocalizedText("Koʻkat Qutisi", "Window Herb Box")
  ItemChain.APP_SKILLET -> LocalizedText("Mis Tova", "Copper Skillet")
  ItemChain.APP_MORTAR -> LocalizedText("Marmar Hovoncha", "Marble Mortar")
  ItemChain.APP_SAMOVAR -> LocalizedText("Qirollik Samovari", "Royal Samovar")
  ItemChain.APP_OVEN -> LocalizedText("Tosh Tandir", "Stone Hearth Oven")
  ItemChain.APP_KAZAN -> LocalizedText("Shoh Qozon", "Grand Kazan")
}.get(language)
