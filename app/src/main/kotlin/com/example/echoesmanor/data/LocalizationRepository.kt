package com.example.echoesmanor.data

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.echoesmanor.core.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class StringTable(
  val language: AppLanguage,
  val strings: Map<String, String>,
) {
  operator fun get(key: String): String = strings[key] ?: "[$key]"

  fun contains(key: String): Boolean = key in strings

  fun format(key: String, vararg args: Pair<String, Any>): String {
    var result = get(key)
    for ((name, value) in args) {
      result = result.replace("{$name}", value.toString())
    }
    return result
  }

  fun plural(baseKey: String, count: Int, vararg args: Pair<String, Any>): String {
    val key = if (count == 1 && "$baseKey.one" in strings) "$baseKey.one" else "$baseKey.other"
    val allArgs = buildList {
      add("count" to count)
      addAll(args)
    }.toTypedArray()
    return format(key, *allArgs)
  }

  fun formatNumber(value: Int): String {
    val symbols = DecimalFormatSymbols(Locale.US).apply {
      groupingSeparator = if (language == AppLanguage.UZ) '\u00A0' else ','
    }
    return DecimalFormat("#,###", symbols).format(value)
  }

  fun formatDuration(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return if (mins > 0 && secs == 0) {
      if (language == AppLanguage.UZ) "$mins daq" else "$mins min"
    } else {
      String.format(Locale.US, "%02d:%02d", mins, secs)
    }
  }
}

val LocalStrings = staticCompositionLocalOf {
  StringTable(language = AppLanguage.UZ, strings = emptyMap())
}

class LocalizationRepository(
  private val assetSource: AssetTextSource,
  initialLanguage: AppLanguage = AppLanguage.UZ,
  private val json: Json = CatalogRepository.DefaultJson,
) {
  private val tablesByLanguage: Map<AppLanguage, StringTable> by lazy {
    mapOf(
      AppLanguage.EN to loadTable(AppLanguage.EN, "l10n/en.json"),
      AppLanguage.UZ to loadTable(AppLanguage.UZ, "l10n/uz.json"),
    )
  }

  private val _currentLanguage = MutableStateFlow(initialLanguage)
  val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

  private val _currentStrings = MutableStateFlow(tableFor(initialLanguage))
  val currentStrings: StateFlow<StringTable> = _currentStrings.asStateFlow()

  fun tableFor(language: AppLanguage): StringTable =
    tablesByLanguage.getValue(language)

  fun setLanguage(language: AppLanguage) {
    if (_currentLanguage.value == language) return
    _currentLanguage.value = language
    _currentStrings.value = tableFor(language)
  }

  fun toggleLanguage(): AppLanguage {
    val next = if (_currentLanguage.value == AppLanguage.UZ) AppLanguage.EN else AppLanguage.UZ
    setLanguage(next)
    return next
  }

  private fun loadTable(language: AppLanguage, path: String): StringTable {
    val map = json.decodeFromString<Map<String, String>>(assetSource.readText(path))
    return StringTable(language = language, strings = map)
  }
}
