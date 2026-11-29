package com.example.echoesmanor.data

import android.content.Context
import com.example.echoesmanor.core.model.AlbumLiveOpsCatalog
import com.example.echoesmanor.core.model.ApplianceDef
import com.example.echoesmanor.core.model.ApplianceTierDef
import com.example.echoesmanor.core.model.ChoreTaskDef
import com.example.echoesmanor.core.model.ClueDef
import com.example.echoesmanor.core.model.EconomyConfig
import com.example.echoesmanor.core.model.GeneratorDef
import com.example.echoesmanor.core.model.ItemDef
import com.example.echoesmanor.core.model.RecipeDef
import com.example.echoesmanor.core.model.WingsCatalog
import kotlinx.serialization.json.Json
import java.io.File

interface AssetTextSource {
  fun readText(assetPath: String): String
}

class AndroidAssetTextSource(private val context: Context) : AssetTextSource {
  override fun readText(assetPath: String): String =
    context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
}

class FileSystemAssetTextSource(private val assetsDir: File) : AssetTextSource {
  override fun readText(assetPath: String): String =
    File(assetsDir, assetPath).readText(Charsets.UTF_8)
}

data class ReverseTraceInfo(
  val targetItem: ItemDef,
  val recipe: RecipeDef?,
  val appliance: ApplianceDef?,
  val sourceGenerators: List<GeneratorDef>,
)

data class CatalogBundle(
  val items: List<ItemDef>,
  val generators: List<GeneratorDef>,
  val appliances: List<ApplianceDef>,
  val recipes: List<RecipeDef>,
  val wingsCatalog: WingsCatalog,
  val clues: List<ClueDef>,
  val albumLiveOps: AlbumLiveOpsCatalog,
  val economyConfig: EconomyConfig,
) {
  val itemsById: Map<String, ItemDef> = items.associateBy { it.id }
  val generatorsByItemId: Map<String, GeneratorDef> = generators.associateBy { it.itemId }
  val generatorsByFamilyId: Map<String, List<GeneratorDef>> = generators.groupBy { it.familyId }
  val appliancesById: Map<String, ApplianceDef> = appliances.associateBy { it.id }
  val applianceTiersByItemId: Map<String, ApplianceTierDef> =
    appliances.flatMap { it.tiers }.associateBy { it.itemId }
  val recipesById: Map<String, RecipeDef> = recipes.associateBy { it.id }
  val recipesByOutputItemId: Map<String, RecipeDef> = recipes.associateBy { it.outputItemId }
  val tasksById: Map<String, ChoreTaskDef> = wingsCatalog.tasks.associateBy { it.id }
  val cluesById: Map<String, ClueDef> = clues.associateBy { it.id }

  fun findItem(id: String): ItemDef? = itemsById[id]

  fun findGenerator(itemId: String): GeneratorDef? = generatorsByItemId[itemId]

  fun findAppliance(id: String): ApplianceDef? = appliancesById[id]

  fun findApplianceTier(itemId: String): ApplianceTierDef? = applianceTiersByItemId[itemId]

  fun findRecipeByOutput(outputItemId: String): RecipeDef? = recipesByOutputItemId[outputItemId]

  fun matchRecipe(
    applianceId: String,
    applianceLevel: Int,
    inputItemIds: List<String>,
  ): RecipeDef? {
    val sortedInputs = inputItemIds.sorted()
    return recipes.firstOrNull { recipe ->
      recipe.applianceId == applianceId &&
        recipe.minApplianceLevel <= applianceLevel &&
        recipe.inputItemIds.size == sortedInputs.size &&
        recipe.inputItemIds.sorted() == sortedInputs
    }
  }

  fun reverseTrace(itemId: String): ReverseTraceInfo? {
    val item = itemsById[itemId] ?: return null
    val recipe = recipesByOutputItemId[itemId]
    val appliance = (recipe?.applianceId ?: item.sourceApplianceId)?.let { appliancesById[it] }
    val genIds = if (recipe != null) {
      recipe.inputItemIds
        .mapNotNull { itemsById[it] }
        .flatMap { it.sourceGeneratorIds }
        .distinct()
    } else {
      item.sourceGeneratorIds
    }
    val gens = genIds.mapNotNull { famId ->
      generatorsByFamilyId[famId]?.firstOrNull { it.level == 1 }
    }
    return ReverseTraceInfo(
      targetItem = item,
      recipe = recipe,
      appliance = appliance,
      sourceGenerators = gens,
    )
  }
}

class CatalogRepository(
  private val assetSource: AssetTextSource,
  private val json: Json = DefaultJson,
) {
  @Volatile
  private var cached: CatalogBundle? = null

  fun load(): CatalogBundle {
    cached?.let { return it }
    synchronized(this) {
      cached?.let { return it }
      val bundle = CatalogBundle(
        items = json.decodeFromString<List<ItemDef>>(assetSource.readText("data/items.json")),
        generators = json.decodeFromString<List<GeneratorDef>>(assetSource.readText("data/generators.json")),
        appliances = json.decodeFromString<List<ApplianceDef>>(assetSource.readText("data/appliances.json")),
        recipes = json.decodeFromString<List<RecipeDef>>(assetSource.readText("data/recipes.json")),
        wingsCatalog = json.decodeFromString<WingsCatalog>(assetSource.readText("data/wings_tasks.json")),
        clues = json.decodeFromString<List<ClueDef>>(assetSource.readText("data/clues.json")),
        albumLiveOps = json.decodeFromString<AlbumLiveOpsCatalog>(assetSource.readText("data/album_liveops.json")),
        economyConfig = json.decodeFromString<EconomyConfig>(assetSource.readText("data/economy_config.json")),
      )
      cached = bundle
      return bundle
    }
  }

  companion object {
    val DefaultJson: Json = Json {
      ignoreUnknownKeys = true
      encodeDefaults = true
    }
  }
}
