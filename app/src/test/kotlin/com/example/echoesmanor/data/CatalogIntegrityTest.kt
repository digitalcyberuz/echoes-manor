package com.example.echoesmanor.data

import com.example.echoesmanor.core.model.ItemCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogIntegrityTest {
  private val bundle = TestAssets.createCatalogRepository().load()

  @Test
  fun catalogCounts_matchCommercialGddSpec() {
    assertEquals(145, bundle.items.size)
    assertEquals(36, bundle.items.count { it.category == ItemCategory.GENERATOR })
    assertEquals(8, bundle.items.count { it.category == ItemCategory.PASSIVE_SPAWNER })
    assertEquals(15, bundle.items.count { it.category == ItemCategory.APPLIANCE })
    assertEquals(86, bundle.items.count {
      it.category != ItemCategory.GENERATOR &&
        it.category != ItemCategory.PASSIVE_SPAWNER &&
        it.category != ItemCategory.APPLIANCE
    })

    assertEquals(44, bundle.generators.size)
    assertEquals(5, bundle.appliances.size)
    assertEquals(23, bundle.recipes.size)
    assertEquals(5, bundle.wingsCatalog.wings.size)
    assertEquals(15, bundle.wingsCatalog.days.size)
    assertEquals(90, bundle.wingsCatalog.tasks.size)
    assertEquals(12, bundle.clues.size)
    assertEquals(9, bundle.albumLiveOps.albumSets.size)
    assertEquals(81, bundle.albumLiveOps.albumSets.sumOf { it.cards.size })
    assertEquals(5, bundle.albumLiveOps.dailyDecrees.size)
    assertEquals(30, bundle.albumLiveOps.royalPassTiers.size)
  }

  @Test
  fun generatorDropTables_sumToOneAndReferenceValidItems() {
    for (gen in bundle.generators) {
      assertNotNull("Missing generator item ${gen.itemId}", bundle.findItem(gen.itemId))
      val sum = gen.dropWeights.values.sum()
      assertEquals("Drop weights sum mismatch for ${gen.itemId}", 1.0, sum, 0.0005)
      for (dropItemId in gen.dropWeights.keys) {
        assertNotNull("Unknown drop item $dropItemId in ${gen.itemId}", bundle.findItem(dropItemId))
      }
    }
  }

  @Test
  fun recipes_referenceValidAppliancesInputsAndOutputs() {
    for (recipe in bundle.recipes) {
      val app = bundle.findAppliance(recipe.applianceId)
      assertNotNull("Unknown appliance ${recipe.applianceId}", app)
      val tier = app!!.tier(recipe.minApplianceLevel)
      assertNotNull("Missing tier ${recipe.minApplianceLevel} for ${recipe.applianceId}", tier)
      assertTrue(
        "Recipe ${recipe.id} inputs exceed slotCount ${tier!!.slotCount}",
        recipe.inputItemIds.size <= tier.slotCount,
      )
      assertNotNull("Missing output ${recipe.outputItemId}", bundle.findItem(recipe.outputItemId))
      for (inputId in recipe.inputItemIds) {
        assertNotNull("Missing input $inputId in ${recipe.id}", bundle.findItem(inputId))
      }
      assertNotNull("Missing unlockTaskId ${recipe.unlockTaskId}", bundle.tasksById[recipe.unlockTaskId])
    }

    val plovTrace = bundle.reverseTrace("dish_tashkent_plov")
    assertNotNull(plovTrace)
    assertEquals("app_kazan", plovTrace!!.appliance?.id)
    assertTrue(plovTrace.sourceGenerators.any { it.familyId == "gen_hearth" })
  }

  @Test
  fun season1EconomyAndStarMath_haveZeroDeadlocksAndLeaveTwoCarryOverStars() {
    val eco = bundle.economyConfig
    assertEquals(100, eco.baseEnergyCap)
    assertEquals(130, eco.maxEnergyCap)
    assertEquals(120, eco.regenIntervalSec)
    assertEquals(180, eco.season1StarsEarned)
    assertEquals(178, eco.season1StarsSpent)
    assertEquals(19_700, eco.season1ChoreCoinTotal)
    assertEquals(5, eco.pantryStartSlots)
    assertEquals(45, eco.pantryMaxSlots)
    assertEquals(40, eco.pantrySlotGemCosts.size)

    val tasks = bundle.wingsCatalog.tasks
    assertEquals(19_700, tasks.sumOf { it.coinCost })
    assertEquals(178, tasks.sumOf { it.starCost })
    assertEquals(90, tasks.sumOf { it.rewardStars })

    var cumEarned = 0
    var cumSpent = 0
    for (dayDef in bundle.wingsCatalog.days.sortedBy { it.day }) {
      val dayTasks = tasks.filter { it.day == dayDef.day }
      assertEquals(6, dayTasks.size)
      val preChestEarned = dayTasks.sumOf { it.rewardStars } +
        (dayDef.evidenceOrderCount * dayDef.evidenceOrderStarsEach)
      val daySpend = dayTasks.sumOf { it.starCost }
      assertTrue(
        "Star deadlock on Day ${dayDef.day}: earned=$cumEarned+$preChestEarned, spent=$cumSpent+$daySpend",
        cumEarned + preChestEarned >= cumSpent + daySpend,
      )
      cumEarned += preChestEarned + dayDef.completionChestStars
      cumSpent += daySpend
    }
    assertEquals(180, cumEarned)
    assertEquals(178, cumSpent)
    assertEquals(2, cumEarned - cumSpent)
  }

  @Test
  fun cluesAndStyles_haveValidReferences() {
    for (wing in bundle.wingsCatalog.wings) {
      assertEquals(3, wing.styleOptions.size)
    }
    for (clue in bundle.clues) {
      assertNotNull("Unknown source task ${clue.sourceTaskId}", bundle.tasksById[clue.sourceTaskId])
      assertNotNull("Unknown reward item ${clue.deductionRewardItemId}", bundle.findItem(clue.deductionRewardItemId))
      for (linked in clue.linksToClueIds) {
        assertNotNull("Unknown linked clue $linked in ${clue.id}", bundle.cluesById[linked])
      }
    }
  }
}
