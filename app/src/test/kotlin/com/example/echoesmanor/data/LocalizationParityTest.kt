package com.example.echoesmanor.data

import com.example.echoesmanor.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalizationParityTest {
  private val catalog = TestAssets.createCatalogRepository().load()
  private val l10nRepo = TestAssets.createLocalizationRepository()
  private val enTable = l10nRepo.tableFor(AppLanguage.EN)
  private val uzTable = l10nRepo.tableFor(AppLanguage.UZ)

  @Test
  fun enAndUzBundles_haveExactKeyAndPlaceholderParity() {
    assertEquals(enTable.strings.keys, uzTable.strings.keys)
    val placeholderRegex = Regex("\\{[a-zA-Z0-9_]+\\}")

    for ((key, enVal) in enTable.strings) {
      val uzVal = uzTable.strings.getValue(key)
      assertTrue("Empty EN value for $key", enVal.isNotBlank())
      assertTrue("Empty UZ value for $key", uzVal.isNotBlank())
      assertFalse("[TBD] found in EN key $key", enVal.contains("[TBD]"))
      assertFalse("[TBD] found in UZ key $key", uzVal.contains("[TBD]"))

      val enPlaceholders = placeholderRegex.findAll(enVal).map { it.value }.toSet()
      val uzPlaceholders = placeholderRegex.findAll(uzVal).map { it.value }.toSet()
      assertEquals("Placeholder mismatch on $key", enPlaceholders, uzPlaceholders)
    }
  }

  @Test
  fun allCatalogReferencedKeys_existInBothLocales() {
    val requiredKeys = mutableSetOf<String>()
    catalog.items.forEach {
      requiredKeys += it.nameKey
      requiredKeys += it.descKey
    }
    catalog.appliances.forEach { app ->
      requiredKeys += app.nameKey
      app.tiers.forEach {
        requiredKeys += it.nameKey
        requiredKeys += it.descKey
      }
    }
    catalog.recipes.forEach { requiredKeys += it.nameKey }
    catalog.wingsCatalog.wings.forEach { wing ->
      requiredKeys += wing.titleKey
      requiredKeys += wing.subtitleKey
      requiredKeys += wing.cliffhangerKey
      wing.styleOptions.forEach { requiredKeys += it.labelKey }
    }
    catalog.wingsCatalog.days.forEach { requiredKeys += it.titleKey }
    catalog.wingsCatalog.tasks.forEach { task ->
      requiredKeys += task.titleKey
      requiredKeys += task.descKey
      task.dialogueBeats.forEach { beat ->
        requiredKeys += beat.lineKey
        beat.choices.forEach { ch ->
          requiredKeys += ch.labelKey
          requiredKeys += ch.responseKey
        }
      }
    }
    catalog.clues.forEach {
      requiredKeys += it.titleKey
      requiredKeys += it.summaryKey
      requiredKeys += it.deductionKey
    }
    catalog.albumLiveOps.albumSets.forEach { set ->
      requiredKeys += set.titleKey
      set.cards.forEach { requiredKeys += it.nameKey }
    }
    catalog.albumLiveOps.dailyDecrees.forEach { requiredKeys += it.titleKey }

    for (key in requiredKeys) {
      assertTrue("Missing EN key $key", enTable.contains(key))
      assertTrue("Missing UZ key $key", uzTable.contains(key))
    }
  }

  @Test
  fun uzbekStrings_useStrictU02BBAndU02BCWithZeroAsciiApostrophes() {
    val forbidden = listOf('\'', '\u2018', '\u2019', '`')
    val wrongOgRegex = Regex("[OoGg]\\u02BC")
    val wrongTutuqRegex = Regex("[^OoGg\\s«]\\u02BB")

    for ((key, value) in uzTable.strings) {
      for (bad in forbidden) {
        assertFalse("Forbidden char '$bad' in UZ key $key: $value", bad in value)
      }
      assertFalse("O/G uses U+02BC instead of U+02BB in $key: $value", wrongOgRegex.containsMatchIn(value))
      assertFalse("Glottal stop uses U+02BB instead of U+02BC in $key: $value", wrongTutuqRegex.containsMatchIn(value))
    }

    val xmlUz = TestAssets.findValuesUzFile().readText(Charsets.UTF_8)
    for (bad in forbidden) {
      assertFalse("Forbidden char '$bad' in values-uz/strings.xml", bad in xmlUz)
    }
  }

  @Test
  fun stringTableFormattingAndLiveToggle_workAsExpected() {
    assertEquals("1,240", enTable.formatNumber(1240))
    assertEquals("1\u00A0240", uzTable.formatNumber(1240))

    assertEquals(
      "1 sealed crate cracked! Warm Hearth Non revealed.",
      enTable.plural("banner.crate_cracked", 1, "itemName" to "Warm Hearth Non"),
    )
    assertEquals(
      "3 ta muhrlangan sandiq ochildi! Issiq Tandir Non hosil bo\u02BBldi.",
      uzTable.plural("banner.crate_cracked", 3, "itemName" to "Issiq Tandir Non"),
    )

    assertEquals(AppLanguage.UZ, l10nRepo.currentLanguage.value)
    assertEquals("Doska", l10nRepo.currentStrings.value["nav.board"])
    l10nRepo.toggleLanguage()
    assertEquals(AppLanguage.EN, l10nRepo.currentLanguage.value)
    assertEquals("Board", l10nRepo.currentStrings.value["nav.board"])
  }
}
