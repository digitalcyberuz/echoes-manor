package com.example.echoesmanor.data

import java.io.File

internal object TestAssets {
  fun findAssetsDir(): File {
    val candidates = listOf(
      File("src/main/assets"),
      File("app/src/main/assets"),
    )
    return candidates.firstOrNull { it.isDirectory }
      ?: error("Could not locate src/main/assets from ${File(".").absolutePath}")
  }

  fun findValuesUzFile(): File {
    val candidates = listOf(
      File("src/main/res/values-uz/strings.xml"),
      File("app/src/main/res/values-uz/strings.xml"),
    )
    return candidates.firstOrNull { it.isFile }
      ?: error("Could not locate values-uz/strings.xml from ${File(".").absolutePath}")
  }

  fun createCatalogRepository(): CatalogRepository =
    CatalogRepository(FileSystemAssetTextSource(findAssetsDir()))

  fun createLocalizationRepository(): LocalizationRepository =
    LocalizationRepository(FileSystemAssetTextSource(findAssetsDir()))
}
