package com.example.echoesmanor.ui.art

import androidx.annotation.DrawableRes
import com.example.echoesmanor.R

/**
 * Central, crash-safe registry mapping item IDs / spriteKeys, character IDs,
 * castle wings, style accents, clues, and board overlays to compiled @DrawableRes IDs.
 * Every lookup guarantees a valid drawable fallback if an unknown key is requested.
 */
object AssetRegistry {

  private val itemDrawables: Map<String, Int> =
    mapOf(
      // CHAIN_BAKERY (1..7)
      "bak_1" to R.drawable.bak_1,
      "bak_2" to R.drawable.bak_2,
      "bak_3" to R.drawable.bak_3,
      "bak_4" to R.drawable.bak_4,
      "bak_5" to R.drawable.bak_5,
      "bak_6" to R.drawable.bak_6,
      "bak_7" to R.drawable.bak_7,
      // CHAIN_DAIRY (1..6)
      "dai_1" to R.drawable.dai_1,
      "dai_2" to R.drawable.dai_2,
      "dai_3" to R.drawable.dai_3,
      "dai_4" to R.drawable.dai_4,
      "dai_5" to R.drawable.dai_5,
      "dai_6" to R.drawable.dai_6,
      // CHAIN_TEA (1..7)
      "tea_1" to R.drawable.tea_1,
      "tea_2" to R.drawable.tea_2,
      "tea_3" to R.drawable.tea_3,
      "tea_4" to R.drawable.tea_4,
      "tea_5" to R.drawable.tea_5,
      "tea_6" to R.drawable.tea_6,
      "tea_7" to R.drawable.tea_7,
      // CHAIN_ORCHARD (1..7)
      "orc_1" to R.drawable.orc_1,
      "orc_2" to R.drawable.orc_2,
      "orc_3" to R.drawable.orc_3,
      "orc_4" to R.drawable.orc_4,
      "orc_5" to R.drawable.orc_5,
      "orc_6" to R.drawable.orc_6,
      "orc_7" to R.drawable.orc_7,
      // CHAIN_HEARTH (1..7)
      "hea_1" to R.drawable.hea_1,
      "hea_2" to R.drawable.hea_2,
      "hea_3" to R.drawable.hea_3,
      "hea_4" to R.drawable.hea_4,
      "hea_5" to R.drawable.hea_5,
      "hea_6" to R.drawable.hea_6,
      "hea_7" to R.drawable.hea_7,
      // CHAIN_CRAFT (1..7)
      "cra_1" to R.drawable.cra_1,
      "cra_2" to R.drawable.cra_2,
      "cra_3" to R.drawable.cra_3,
      "cra_4" to R.drawable.cra_4,
      "cra_5" to R.drawable.cra_5,
      "cra_6" to R.drawable.cra_6,
      "cra_7" to R.drawable.cra_7,
      // CHAIN_ALCHEMY (1..6)
      "alc_1" to R.drawable.alc_1,
      "alc_2" to R.drawable.alc_2,
      "alc_3" to R.drawable.alc_3,
      "alc_4" to R.drawable.alc_4,
      "alc_5" to R.drawable.alc_5,
      "alc_6" to R.drawable.alc_6,
      // CHAIN_REWARD (16)
      "coin_1" to R.drawable.coin_1,
      "coin_2" to R.drawable.coin_2,
      "coin_3" to R.drawable.coin_3,
      "coin_4" to R.drawable.coin_4,
      "coin_5" to R.drawable.coin_5,
      "energy_1" to R.drawable.energy_1,
      "energy_2" to R.drawable.energy_2,
      "energy_3" to R.drawable.energy_3,
      "energy_4" to R.drawable.energy_4,
      "gem_1" to R.drawable.gem_1,
      "gem_2" to R.drawable.gem_2,
      "gem_3" to R.drawable.gem_3,
      "gem_4" to R.drawable.gem_4,
      "chest_1" to R.drawable.chest_1,
      "chest_2" to R.drawable.chest_2,
      "chest_3" to R.drawable.chest_3,
      // CHAIN_CUISINE (23 signature dishes)
      "dish_honey_non_toast" to R.drawable.dish_honey_non_toast,
      "dish_fried_eggs" to R.drawable.dish_fried_eggs,
      "dish_caramel_figs" to R.drawable.dish_caramel_figs,
      "dish_lamb_qovurma" to R.drawable.dish_lamb_qovurma,
      "dish_truffle_omelet" to R.drawable.dish_truffle_omelet,
      "dish_spice_paste" to R.drawable.dish_spice_paste,
      "dish_kaymak_pistachio" to R.drawable.dish_kaymak_pistachio,
      "dish_almond_halva" to R.drawable.dish_almond_halva,
      "dish_herbal_glaze" to R.drawable.dish_herbal_glaze,
      "dish_elixir_reduction" to R.drawable.dish_elixir_reduction,
      "dish_mint_green_tea" to R.drawable.dish_mint_green_tea,
      "dish_pomegranate_sherbet" to R.drawable.dish_pomegranate_sherbet,
      "dish_saffron_samovar_chai" to R.drawable.dish_saffron_samovar_chai,
      "dish_rosewater_cordial" to R.drawable.dish_rosewater_cordial,
      "dish_tandir_samsa" to R.drawable.dish_tandir_samsa,
      "dish_lemon_tartlet" to R.drawable.dish_lemon_tartlet,
      "dish_apricot_galette" to R.drawable.dish_apricot_galette,
      "dish_pistachio_baklava" to R.drawable.dish_pistachio_baklava,
      "dish_crown_lamb_rack" to R.drawable.dish_crown_lamb_rack,
      "dish_banquet_shurpa" to R.drawable.dish_banquet_shurpa,
      "dish_tashkent_plov" to R.drawable.dish_tashkent_plov,
      "dish_saffron_feast_platter" to R.drawable.dish_saffron_feast_platter,
      "dish_royal_sovereign_banquet" to R.drawable.dish_royal_sovereign_banquet,
      // 6 Primary Generators (Lv1..Lv6) + base aliases
      "gen_pantry" to R.drawable.gen_pantry_1,
      "gen_pantry_1" to R.drawable.gen_pantry_1,
      "gen_pantry_2" to R.drawable.gen_pantry_2,
      "gen_pantry_3" to R.drawable.gen_pantry_3,
      "gen_pantry_4" to R.drawable.gen_pantry_4,
      "gen_pantry_5" to R.drawable.gen_pantry_5,
      "gen_pantry_6" to R.drawable.gen_pantry_6,
      "gen_tea" to R.drawable.gen_tea_1,
      "gen_tea_1" to R.drawable.gen_tea_1,
      "gen_tea_2" to R.drawable.gen_tea_2,
      "gen_tea_3" to R.drawable.gen_tea_3,
      "gen_tea_4" to R.drawable.gen_tea_4,
      "gen_tea_5" to R.drawable.gen_tea_5,
      "gen_tea_6" to R.drawable.gen_tea_6,
      "gen_orchard" to R.drawable.gen_orchard_1,
      "gen_orchard_1" to R.drawable.gen_orchard_1,
      "gen_orchard_2" to R.drawable.gen_orchard_2,
      "gen_orchard_3" to R.drawable.gen_orchard_3,
      "gen_orchard_4" to R.drawable.gen_orchard_4,
      "gen_orchard_5" to R.drawable.gen_orchard_5,
      "gen_orchard_6" to R.drawable.gen_orchard_6,
      "gen_hearth" to R.drawable.gen_hearth_1,
      "gen_hearth_1" to R.drawable.gen_hearth_1,
      "gen_hearth_2" to R.drawable.gen_hearth_2,
      "gen_hearth_3" to R.drawable.gen_hearth_3,
      "gen_hearth_4" to R.drawable.gen_hearth_4,
      "gen_hearth_5" to R.drawable.gen_hearth_5,
      "gen_hearth_6" to R.drawable.gen_hearth_6,
      "gen_tableware" to R.drawable.gen_tableware_1,
      "gen_tableware_1" to R.drawable.gen_tableware_1,
      "gen_tableware_2" to R.drawable.gen_tableware_2,
      "gen_tableware_3" to R.drawable.gen_tableware_3,
      "gen_tableware_4" to R.drawable.gen_tableware_4,
      "gen_tableware_5" to R.drawable.gen_tableware_5,
      "gen_tableware_6" to R.drawable.gen_tableware_6,
      "gen_cellar" to R.drawable.gen_cellar_1,
      "gen_cellar_1" to R.drawable.gen_cellar_1,
      "gen_cellar_2" to R.drawable.gen_cellar_2,
      "gen_cellar_3" to R.drawable.gen_cellar_3,
      "gen_cellar_4" to R.drawable.gen_cellar_4,
      "gen_cellar_5" to R.drawable.gen_cellar_5,
      "gen_cellar_6" to R.drawable.gen_cellar_6,
      // 2 Passive Auto-Spawners (Lv1..Lv4) + base aliases
      "pass_pomegranate" to R.drawable.pass_pomegranate_1,
      "pass_pomegranate_1" to R.drawable.pass_pomegranate_1,
      "pass_pomegranate_2" to R.drawable.pass_pomegranate_2,
      "pass_pomegranate_3" to R.drawable.pass_pomegranate_3,
      "pass_pomegranate_4" to R.drawable.pass_pomegranate_4,
      "pass_herb_box" to R.drawable.pass_herb_box_1,
      "pass_herb_box_1" to R.drawable.pass_herb_box_1,
      "pass_herb_box_2" to R.drawable.pass_herb_box_2,
      "pass_herb_box_3" to R.drawable.pass_herb_box_3,
      "pass_herb_box_4" to R.drawable.pass_herb_box_4,
      // 5 Royal Kitchen Appliances (Lv1..Lv3) + base aliases
      "app_skillet" to R.drawable.app_skillet_1,
      "app_skillet_1" to R.drawable.app_skillet_1,
      "app_skillet_2" to R.drawable.app_skillet_2,
      "app_skillet_3" to R.drawable.app_skillet_3,
      "app_mortar" to R.drawable.app_mortar_1,
      "app_mortar_1" to R.drawable.app_mortar_1,
      "app_mortar_2" to R.drawable.app_mortar_2,
      "app_mortar_3" to R.drawable.app_mortar_3,
      "app_samovar" to R.drawable.app_samovar_1,
      "app_samovar_1" to R.drawable.app_samovar_1,
      "app_samovar_2" to R.drawable.app_samovar_2,
      "app_samovar_3" to R.drawable.app_samovar_3,
      "app_oven" to R.drawable.app_oven_1,
      "app_oven_1" to R.drawable.app_oven_1,
      "app_oven_2" to R.drawable.app_oven_2,
      "app_oven_3" to R.drawable.app_oven_3,
      "app_kazan" to R.drawable.app_kazan_1,
      "app_kazan_1" to R.drawable.app_kazan_1,
      "app_kazan_2" to R.drawable.app_kazan_2,
      "app_kazan_3" to R.drawable.app_kazan_3,
      // Crates & Overlays
      "crate_1" to R.drawable.crate_1,
      "crate_2" to R.drawable.crate_2,
      "crate_2_cracked" to R.drawable.crate_2_cracked,
      "cobweb_overlay" to R.drawable.cobweb_overlay,
      "bubble_overlay" to R.drawable.bubble_overlay,
    )

  private val clueDrawables: Map<String, Int> =
    mapOf(
      "clue_seal" to R.drawable.clue_seal,
      "clue_samovar_shard" to R.drawable.clue_samovar_shard,
      "clue_spice_tin" to R.drawable.clue_spice_tin,
      "clue_ash" to R.drawable.clue_ash,
      "clue_tinder_resin" to R.drawable.clue_tinder_resin,
      "clue_soil" to R.drawable.clue_soil,
      "clue_vial_stop" to R.drawable.clue_vial_stop,
      "clue_crest_fragment" to R.drawable.clue_crest_fragment,
      "clue_goblet_residue" to R.drawable.clue_goblet_residue,
      "clue_brass_key" to R.drawable.clue_brass_key,
      "clue_cipher_ledger" to R.drawable.clue_cipher_ledger,
      "clue_will_seal" to R.drawable.clue_will_seal,
      "clue_tower_map" to R.drawable.clue_tower_map,
    )

  private val characterDrawables: Map<String, Int> =
    mapOf(
      "timur" to R.drawable.char_timur,
      "char_timur" to R.drawable.char_timur,
      "farhod" to R.drawable.char_farhod,
      "char_farhod" to R.drawable.char_farhod,
      "yasmin" to R.drawable.char_yasmin,
      "char_yasmin" to R.drawable.char_yasmin,
      "iskandar" to R.drawable.char_iskandar,
      "char_iskandar" to R.drawable.char_iskandar,
      "nigora" to R.drawable.char_nigora,
      "char_nigora" to R.drawable.char_nigora,
      "davron" to R.drawable.char_davron,
      "char_davron" to R.drawable.char_davron,
      "kamila" to R.drawable.char_kamila,
      "char_kamila" to R.drawable.char_kamila,
      "guild" to R.drawable.char_guild_envoy,
      "guild_envoy" to R.drawable.char_guild_envoy,
      "char_guild_envoy" to R.drawable.char_guild_envoy,
    )

  private val overlayDrawables: Map<String, Int> =
    mapOf(
      "crate_1" to R.drawable.crate_1,
      "crate_2" to R.drawable.crate_2,
      "crate_2_cracked" to R.drawable.crate_2_cracked,
      "cobweb" to R.drawable.cobweb_overlay,
      "cobweb_overlay" to R.drawable.cobweb_overlay,
      "bubble" to R.drawable.bubble_overlay,
      "bubble_overlay" to R.drawable.bubble_overlay,
      "coin" to R.drawable.icon_coin,
      "icon_coin" to R.drawable.icon_coin,
      "gem" to R.drawable.icon_gem,
      "icon_gem" to R.drawable.icon_gem,
      "energy" to R.drawable.icon_energy,
      "icon_energy" to R.drawable.icon_energy,
      "star" to R.drawable.icon_star,
      "icon_star" to R.drawable.icon_star,
      "clue_pin" to R.drawable.clue_pin,
    )

  @DrawableRes
  fun itemDrawable(spriteKey: String?): Int {
    if (spriteKey.isNullOrBlank()) return R.drawable.item_fallback
    val normalized = spriteKey.trim().lowercase()
    return itemDrawables[normalized]
      ?: clueDrawables[normalized]
      ?: overlayDrawables[normalized]
      ?: resolveFamilyPrefixFallback(normalized)
      ?: R.drawable.item_fallback
  }

  @DrawableRes
  fun characterDrawable(characterId: String?): Int {
    if (characterId.isNullOrBlank()) return R.drawable.char_guild_envoy
    val normalized = characterId.trim().lowercase()
    return characterDrawables[normalized] ?: R.drawable.char_guild_envoy
  }

  @DrawableRes
  fun wingDrawable(wingNumber: Int, restored: Boolean): Int {
    return when (wingNumber.coerceIn(1, 5)) {
      1 -> if (restored) R.drawable.wing_1_restored else R.drawable.wing_1_ruined
      2 -> if (restored) R.drawable.wing_2_restored else R.drawable.wing_2_ruined
      3 -> if (restored) R.drawable.wing_3_restored else R.drawable.wing_3_ruined
      4 -> if (restored) R.drawable.wing_4_restored else R.drawable.wing_4_ruined
      else -> if (restored) R.drawable.wing_5_restored else R.drawable.wing_5_ruined
    }
  }

  @DrawableRes
  fun wingDrawable(wingId: String?, restored: Boolean): Int {
    val num = wingId?.filter { it.isDigit() }?.toIntOrNull() ?: 1
    return wingDrawable(num, restored)
  }

  @DrawableRes
  fun styleAccentDrawable(styleIndex: Int): Int {
    return when (styleIndex.coerceIn(0, 2)) {
      0 -> R.drawable.style_timurid_azure
      1 -> R.drawable.style_sunlit_silk
      else -> R.drawable.style_obsidian_velvet
    }
  }

  @DrawableRes
  fun clueDrawable(clueId: String?): Int {
    if (clueId.isNullOrBlank()) return R.drawable.clue_pin
    val normalized = clueId.trim().lowercase()
    val prefixed = if (normalized.startsWith("clue_")) normalized else "clue_$normalized"
    return clueDrawables[normalized] ?: clueDrawables[prefixed] ?: R.drawable.clue_pin
  }

  @DrawableRes
  fun overlayDrawable(key: String?): Int {
    if (key.isNullOrBlank()) return R.drawable.item_fallback
    return overlayDrawables[key.trim().lowercase()] ?: R.drawable.item_fallback
  }

  private fun resolveFamilyPrefixFallback(key: String): Int? {
    val base = key.substringBeforeLast('_', missingDelimiterValue = "")
    if (base.isNotEmpty()) {
      itemDrawables[base]?.let { return it }
    }
    return when {
      key.startsWith("bak_") -> R.drawable.bak_1
      key.startsWith("dai_") -> R.drawable.dai_1
      key.startsWith("tea_") -> R.drawable.tea_1
      key.startsWith("orc_") -> R.drawable.orc_1
      key.startsWith("hea_") -> R.drawable.hea_1
      key.startsWith("cra_") -> R.drawable.cra_1
      key.startsWith("alc_") -> R.drawable.alc_1
      key.startsWith("coin_") -> R.drawable.coin_1
      key.startsWith("energy_") -> R.drawable.energy_1
      key.startsWith("gem_") -> R.drawable.gem_1
      key.startsWith("chest_") -> R.drawable.chest_1
      key.startsWith("dish_") -> R.drawable.dish_tashkent_plov
      key.startsWith("clue_") -> R.drawable.clue_pin
      else -> null
    }
  }

  fun registeredItemCount(): Int = itemDrawables.size
}
