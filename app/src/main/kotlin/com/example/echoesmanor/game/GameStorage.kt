package com.example.echoesmanor.game

import android.content.Context

interface GameStorage {
  fun load(): GameState?
  fun save(state: GameState)
  fun clear()
}

object GameStateCodec {
  private const val VERSION = 1

  fun encode(state: GameState): String {
    val sb = StringBuilder()
    sb.append("v=$VERSION\n")
    sb.append("lang=${state.language.name}\n")
    sb.append("energy=${state.energy}\n")
    sb.append("maxEnergy=${state.maxEnergy}\n")
    sb.append("lastTick=${state.lastEnergyTickMs}\n")
    sb.append("coins=${state.coins}\n")
    sb.append("stars=${state.stars}\n")
    sb.append("xp=${state.xp}\n")
    sb.append("level=${state.playerLevel}\n")
    sb.append("orderCount=${state.completedOrderCount}\n")
    sb.append("merges=${state.mergeCounter}\n")
    sb.append("tasks=${state.completedTaskIds.joinToString(",")}\n")
    sb.append("discovered=${state.discoveredItemIds.joinToString(",")}\n")
    val tileTokens = state.tiles.joinToString(";") { tile ->
      val id = tile.itemId ?: "-"
      val web = if (tile.cobwebbed) "1" else "0"
      "${tile.index}:$id:$web"
    }
    sb.append("tiles=$tileTokens\n")
    val orderTokens = state.activeOrders.joinToString(";") { ord ->
      listOf(
        ord.id,
        escape(ord.characterName.uz),
        escape(ord.characterName.en),
        ord.characterEmoji,
        escape(ord.quote.uz),
        escape(ord.quote.en),
        ord.requiredItemIds.joinToString(","),
        ord.rewardCoins.toString(),
        ord.rewardStars.toString(),
      ).joinToString("|")
    }
    sb.append("orders=$orderTokens\n")
    return sb.toString()
  }

  fun decode(raw: String): GameState? = runCatching {
    val map = raw.lineSequence()
      .filter { it.contains("=") }
      .associate { line ->
        val idx = line.indexOf('=')
        line.substring(0, idx) to line.substring(idx + 1)
      }

    if (map["v"]?.toIntOrNull() != VERSION) return null

    val tiles = MutableList(GameState.BOARD_SIZE) { BoardTile(it) }
    map["tiles"]?.split(";")?.filter { it.isNotBlank() }?.forEach { token ->
      val parts = token.split(":")
      if (parts.size == 3) {
        val idx = parts[0].toInt()
        val itemId = parts[1].takeIf { it != "-" && GameCatalog.findItemOrNull(it) != null }
        val cobwebbed = parts[2] == "1"
        if (idx in tiles.indices) {
          tiles[idx] = BoardTile(idx, itemId, cobwebbed)
        }
      }
    }

    val orders = map["orders"]?.split(";")?.filter { it.isNotBlank() }?.mapNotNull { token ->
      val p = token.split("|")
      if (p.size != 9) return@mapNotNull null
      val reqs = p[6].split(",").filter { GameCatalog.findItemOrNull(it) != null }
      if (reqs.isEmpty()) return@mapNotNull null
      StoryOrder(
        id = p[0],
        characterName = LocalizedText(unescape(p[1]), unescape(p[2])),
        characterEmoji = p[3],
        quote = LocalizedText(unescape(p[4]), unescape(p[5])),
        requiredItemIds = reqs,
        rewardCoins = p[7].toInt(),
        rewardStars = p[8].toInt(),
      )
    }.orEmpty().ifEmpty { GameCatalog.initialFixedOrders }

    val tasks = map["tasks"]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    val discovered = map["discovered"]?.split(",")
      ?.filter { GameCatalog.findItemOrNull(it) != null }
      ?.toSet()
      ?.ifEmpty { GameCatalog.initialState().discoveredItemIds }
      ?: GameCatalog.initialState().discoveredItemIds

    GameState(
      tiles = tiles,
      energy = map["energy"]?.toIntOrNull() ?: 50,
      maxEnergy = map["maxEnergy"]?.toIntOrNull() ?: 50,
      lastEnergyTickMs = map["lastTick"]?.toLongOrNull() ?: System.currentTimeMillis(),
      coins = map["coins"]?.toIntOrNull() ?: 40,
      stars = map["stars"]?.toIntOrNull() ?: 1,
      xp = map["xp"]?.toIntOrNull() ?: 0,
      playerLevel = map["level"]?.toIntOrNull() ?: 1,
      activeOrders = orders,
      completedOrderCount = map["orderCount"]?.toIntOrNull() ?: 0,
      completedTaskIds = tasks,
      discoveredItemIds = discovered,
      mergeCounter = map["merges"]?.toIntOrNull() ?: 0,
      language = map["lang"]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: AppLanguage.UZ,
    )
  }.getOrNull()

  private fun escape(text: String): String =
    text.replace("%", "%25")
      .replace("|", "%7C")
      .replace(";", "%3B")
      .replace("\n", "%0A")

  private fun unescape(text: String): String =
    text.replace("%0A", "\n")
      .replace("%3B", ";")
      .replace("%7C", "|")
      .replace("%25", "%")
}

class AndroidGameStorage(context: Context) : GameStorage {
  private val prefs = context.getSharedPreferences("echoes_manor_save", Context.MODE_PRIVATE)

  override fun load(): GameState? {
    val raw = prefs.getString(KEY_STATE, null) ?: return null
    return GameStateCodec.decode(raw)
  }

  override fun save(state: GameState) {
    prefs.edit().putString(KEY_STATE, GameStateCodec.encode(state)).apply()
  }

  override fun clear() {
    prefs.edit().remove(KEY_STATE).apply()
  }

  companion object {
    private const val KEY_STATE = "game_state_v1"
  }
}
