package com.example.echoesmanor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ManorExtendedColors(
  val warmParchment: Color,
  val agedParchment: Color,
  val elevatedVellum: Color,
  val walnutTimber: Color,
  val oakInlay: Color,
  val tileAlabaster: Color,
  val tileSandstone: Color,
  val burnishedCopper: Color,
  val royalGold: Color,
  val emeraldServe: Color,
  val royalSapphire: Color,
  val boltAzure: Color,
  val slateMystery: Color,
  val espressoInk: Color,
  val umberMuted: Color,
  val crimsonAlert: Color,
  val plumHeirloom: Color,
  val brassHairline: Color,
  val parchmentBorder: Color,
  val keyLightRim: Color,
  val disabledCta: Color,
  val emeraldContainer: Color,
  val goldContainer: Color,
  val sapphireContainer: Color,
  val copperContainer: Color,
  val plumContainer: Color,
  val indigoContainer: Color,
)

private val LightManorExtendedColors =
  ManorExtendedColors(
    warmParchment = StoneIvory,
    agedParchment = AgedParchment,
    elevatedVellum = ElevatedVellum,
    walnutTimber = WalnutTimber,
    oakInlay = OakInlay,
    tileAlabaster = TileAlabaster,
    tileSandstone = TileSandstone,
    burnishedCopper = BurnishedCopper,
    royalGold = RoyalGold,
    emeraldServe = EmeraldCourtyard,
    royalSapphire = SapphireGem,
    boltAzure = BoltAzure,
    slateMystery = TwilightMysteryIndigo,
    espressoInk = EspressoInk,
    umberMuted = UmberMuted,
    crimsonAlert = CrimsonAlert,
    plumHeirloom = PlumHeirloom,
    brassHairline = BrassHairline,
    parchmentBorder = ParchmentBorder,
    keyLightRim = KeyLightRim,
    disabledCta = DisabledCtaStone,
    emeraldContainer = EmeraldContainer,
    goldContainer = GoldContainer,
    sapphireContainer = SapphireContainer,
    copperContainer = CopperContainer,
    plumContainer = PlumContainer,
    indigoContainer = IndigoContainer,
  )

private val DarkMysteryExtendedColors =
  ManorExtendedColors(
    warmParchment = MysteryCanvasDark,
    agedParchment = MysterySurfaceDark,
    elevatedVellum = MysterySurfaceElevatedDark,
    walnutTimber = WalnutTimber,
    oakInlay = OakInlay,
    tileAlabaster = TileAlabaster,
    tileSandstone = TileSandstone,
    burnishedCopper = CopperDark,
    royalGold = GoldDark,
    emeraldServe = EmeraldDark,
    royalSapphire = SapphireGem,
    boltAzure = BoltAzure,
    slateMystery = TwilightMysteryIndigo,
    espressoInk = MysteryInkLight,
    umberMuted = MysteryInkMuted,
    crimsonAlert = CrimsonAlert,
    plumHeirloom = PlumHeirloom,
    brassHairline = BrassHairline,
    parchmentBorder = Color(0xFF475178),
    keyLightRim = KeyLightRim,
    disabledCta = Color(0xFF4B526B),
    emeraldContainer = EmeraldContainerDark,
    goldContainer = GoldContainerDark,
    sapphireContainer = Color(0xFF15385A),
    copperContainer = CopperContainerDark,
    plumContainer = Color(0xFF3E2957),
    indigoContainer = MysterySurfaceElevatedDark,
  )

val LocalManorColors = staticCompositionLocalOf { LightManorExtendedColors }

private val ManorLightColorScheme =
  lightColorScheme(
    primary = EmeraldCourtyard,
    onPrimary = ElevatedVellum,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EspressoInk,
    secondary = RoyalGold,
    onSecondary = EspressoInk,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = EspressoInk,
    tertiary = BurnishedCopper,
    onTertiary = ElevatedVellum,
    tertiaryContainer = CopperContainer,
    onTertiaryContainer = EspressoInk,
    background = StoneIvory,
    onBackground = EspressoInk,
    surface = ElevatedVellum,
    onSurface = EspressoInk,
    surfaceVariant = AgedParchment,
    onSurfaceVariant = UmberMuted,
    outline = ParchmentBorder,
    error = CrimsonAlert,
    onError = ElevatedVellum,
    errorContainer = CrimsonContainer,
    onErrorContainer = EspressoInk,
  )

private val ManorDarkMysteryColorScheme =
  darkColorScheme(
    primary = EmeraldDark,
    onPrimary = EspressoInk,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = MysteryInkLight,
    secondary = GoldDark,
    onSecondary = EspressoInk,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = MysteryInkLight,
    tertiary = CopperDark,
    onTertiary = EspressoInk,
    tertiaryContainer = CopperContainerDark,
    onTertiaryContainer = MysteryInkLight,
    background = MysteryCanvasDark,
    onBackground = MysteryInkLight,
    surface = MysterySurfaceDark,
    onSurface = MysteryInkLight,
    surfaceVariant = MysterySurfaceElevatedDark,
    onSurfaceVariant = MysteryInkMuted,
    outline = Color(0xFF475178),
    error = CrimsonAlert,
    onError = ElevatedVellum,
    errorContainer = CrimsonContainer,
    onErrorContainer = EspressoInk,
  )

val MaterialTheme.manorColors: ManorExtendedColors
  @Composable
  @ReadOnlyComposable
  get() = LocalManorColors.current

@Composable
fun EchoesManorTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) ManorDarkMysteryColorScheme else ManorLightColorScheme
  val extendedColors = if (darkTheme) DarkMysteryExtendedColors else LightManorExtendedColors

  CompositionLocalProvider(LocalManorColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content,
    )
  }
}
