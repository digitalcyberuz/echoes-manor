# 05 — Bilingual Localization Architecture (`uz-Latn` & `en`): *Echoes Manor*

**Document Scope:** Area 5 of the Commercial GDD & Technical Architecture Plan  
**Baseline Replaced:** Prototype inline `LocalizedText(uz, en)` inside Kotlin objects (`GameModels.kt:8-17`, `GameCatalog.kt:11-978`, `GameEngine.kt:42-559`), single-locale `app/src/main/res/values/strings.xml` (`Echoes Harbor` hardcoded), missing `res/values-uz/`, and Uzbek-only `implementation_plan.md`.

---

## 1. Language Policy & Coverage Mandate

### 1.1 Supported Locales & Default Behavior
- **Primary Locales:**
  - **Uzbek Latin (`uz-Latn`, BCP-47 tag `uz` / `uz-Latn-UZ`)**
  - **English (`en`, BCP-47 tag `en` / `en-US`)**
- **First-Launch Locale Resolution:** On fresh install (`userSelectedLanguage == null`), inspect `LocaleListCompat.getAdjustedDefault()`: if primary language is `"uz"`, initialize `AppLanguage.UZ`; otherwise initialize `AppLanguage.EN`. Once the player explicitly taps the `UZ`/`EN` toggle in the Top HUD or Settings, persist their override (`userSelectedLanguage`) in DataStore so OS locale changes never overwrite an explicit in-app choice.
- **100% Parity Surfaces (Zero Untranslated Keys Allowed):**
  1. **System & Storefront Chrome:** `app_name`, notification channels, reminders (`Energy full!`), Play Billing SKU titles/descriptions, Google Play Store listing metadata.
  2. **Core UI & HUD:** Persistent Top HUD tooltips, 5-tab Bottom Nav labels, `SERVE` buttons, Selected Tile Inspector, Royal Pantry & Generator Workshop modals, Royal Shop, Settings.
  3. **FTUE & Interactive Tutorials:** Guided hand-pointer overlays, first merge callout, crate-cracking tooltip, first appliance cook prompt, `(i)` reverse-trace lineage diagrams.
  4. **Items, Generators, Appliances & Recipes:** All 6 primary generator chains, 5 royal appliances, `145 ItemDefs` (`86` items + `59` producer/appliance tiers), signature Silk Road & continental dishes, Recipe Atlas formulas.
  5. **Narrative, Chore Book & Clue Board:** All 5 Castle Wings, 15 Days, 90 Chore Book tasks, 3-style decor options, 7-character dialogue lines (including emotion-contextual quips), and Mystery Clue Board dossiers.
  6. **LiveOps & Economy Popups:** Daily Royal Decrees, Banquet Streak banners, Weekend Silk Road Festival, Royal Chronicle Card Album set/card names, Royal Pass milestones, and segmented bundle labels.

### 1.2 Why `uz-Latn` (and Extensibility to `uz-Cyrl`)
Modern Uzbekistan Play Store releases standardize on **Uzbek Latin (`uz-Latn`)**. All localization keys and JSON structures treat language codes as typed enum/BCP-47 identifiers (`uz-Latn`, `en`), keeping `LocalizationRepository` decoupled so adding `uz-Cyrl` or `ru` later requires only dropping a new `assets/l10n/<tag>.json` bundle and `res/values-<tag>/strings.xml` without refactoring UI or engine code.

---

## 2. Uzbek Typography, Unicode Orthography & Formatting Standards

### 2.1 Mandatory Unicode Normalization (`U+02BB` vs. `U+02BC` vs. ASCII `'`)
In the current prototype (`GameCatalog.kt:13, 27`, `MergeGuideScreen.kt:28, 106`, `EchoesManorScreenTest.kt:46`), every Uzbek apostrophe uses ASCII apostrophe `'` (`U+0027`)—for example `"Qo'llanma"`, `"O'yinni"`, `"ta'mir"`, `"bo'ldi"`. In commercial Uzbek Latin typography, ASCII `'` breaks word wrapping, causes ugly kerning gaps, and violates official orthography.

*Echoes Manor* enforces strict Unicode separation across all `assets/l10n/uz.json` and `res/values-uz/strings.xml` strings:

| Character | Unicode Code Point | Official Role | Correct Usage Examples | Forbidden Prototype Usage |
|---|---|---|---|---|
| **ʻ** (*Modifier Letter Turned Comma*) | **`U+02BB`** | Forms the distinct Uzbek letters **`Oʻ / oʻ`** and **`Gʻ / gʻ`** | `Oʻzbekcha`, `Qoʻllanma`, `Doʻkon`, `Gʻazna`, `Toʻliq`, `Boʻsh`, `Qoʻshildi` | `O'zbekcha`, `Qo'llanma`, `Do'kon`, `G'azna` (`U+0027` or `` ` `` `U+0060`) |
| **ʼ** (*Modifier Letter Apostrophe*) | **`U+02BC`** | Official *tutuq belgisi* (glottal/syllable separator) | `Taʼmir`, `Maʼlumot`, `Qalʼa`, `Moʻjiza` (note `oʻ` uses `U+02BB`), `Sanʼat` | `Ta'mir`, `Ma'lumot`, `Qal'a` (`U+0027`) |
| **Straight ASCII `'`** | **`U+0027`** | **Banned in Uzbek prose** (allowed only in English contractions like `"Grandfather's"`, `"Let's"`) | English only (`"Prince's"`, `"Don't"`) | Any occurrence inside `uz.json` or `values-uz/strings.xml` fails CI lint |

**Line-Break Safety:** Neither `U+02BB` nor `U+02BC` is treated as a soft word-break delimiter by Skia/HarfBuzz when bundled with proper Latin-Extended fonts, preventing orphaned `"O\nʻyin"` wraps that occur with ASCII `'`.

### 2.2 Font Verification Checklist
Every bundled typeface (`Fraunces` / `Lora` for display headers, `Plus Jakarta Sans` / `Nunito` for UI & numerals—stored in `app/src/main/res/font/`) must pass a pre-commit verification script checking:
1. Presence of glyphs `U+02BB` (`ʻ`), `U+02BC` (`ʼ`), `U+2014` (`—`), `U+00AB`/`U+00BB` (`«»`), and tabular numerals (`0–9` with `tnum`).
2. Compose `Text` visual screenshot inspection at `10.sp`, `12.sp`, `16.sp`, and `22.sp` confirming `Oʻ` and `Gʻ` sit tightly beside the base vowel/consonant without fallback to `DroidSans`.
3. Currency/emoji alignment: use dedicated Vector Drawable inline icons (`InlineTextContent`) for `⚡`, `🪙`, `💎`, `⭐` inside HUD pills and reward lines rather than relying on OEM-divergent system color emojis (fixing inconsistent diamond/coin shapes across Samsung/Xiaomi/Pixel ROMs).

### 2.3 Numbers, Plurals, Dates & Time Formatting
- **Numeric Separators:**
  - `en`: Comma thousands (`1,240`), decimal dot (`2.5x`), 12h/24h respectful (`02:15`).
  - `uz-Latn`: Non-breaking space (`\u00A0`) thousands (`1\u00A0240`), decimal comma (`2,5x`), 24h (`14:30`). Implemented via a locale-aware `LocaleFormatter` injected alongside `LocalizationRepository`.
- **Pluralization Strategy:**
  - Uzbek nouns stay singular after numerals (`"1 ta quti"`, `"3 ta yulduz"`, `"5 ta buyurtma"`—never `"yulduzlar"` after a specific count), whereas English inflects (`"1 crate"` vs `"3 crates"`).
  - Therefore, `uz.json` and `en.json` use explicit ICU-style named plural maps (`zero`, `one`, `other`) rather than naive `%d` concatenation:
    ```json
    "crate_cracked_banner": {
      "one": "1 ta muhrlangan quti ochildi! {itemName} hosil boʻldi.",
      "other": "{count} ta muhrlangan quti ochildi! {itemName} hosil boʻldi."
    }
    ```
  - Note also **word order differences**: Uzbek is SOV (*Subject–Object–Verb*), so parameterized templates must ALWAYS use **named placeholders** (`{count}`, `{itemName}`, `{cost}`, `{character}`)—never positional `%1$s %2$d` assumptions baked into Kotlin string interpolation like `GameEngine.kt:135` (`"${spawnedDef.name.uz} tayyor bo'ldi!"` vs `"Spawned ${spawnedDef.name.en}!"`).
- **Duration Formatting:** Compact HUD/appliance timers use universal `mm:ss` (`01:45`) and prose durations use localized suffixes (`"2 daq"`, `"2 min"`, `"1 s 30 daq"`, `"1h 30m"`).

---

## 3. Runtime Zero-Restart Switching Architecture

### 3.1 Preserving Instant Switching While Eliminating Inline Kotlin Coupling
The prototype's strongest UX feature is instant runtime `UZ` ↔ `EN` toggling (`EchoesManorApp.kt:310-324` → `GameEngine.toggleLanguage` at `GameEngine.kt:591-594`) with zero Activity recreation or lost board state. However, keeping `LocalizedText(uz, en)` inside `GameCatalog.kt` (980 lines) and `GameEngine.kt` (614 lines) does not scale to 90 Chore Book tasks, `145 ItemDefs`, and 7-character mystery dialogue.

Target architecture splits static localization cleanly into **externalized JSON + reactive Compose state + OS locale sync**:

```
assets/l10n/en.json ──┐
assets/l10n/uz.json ──┼──▶ LocalizationRepository (Singleton @Hilt)
DataStore (lang pref) ┘         │
                                │ StateFlow<StringTable> (immutable snapshot)
                                ▼
                    CompositionLocalProvider(LocalStrings provides stringTable)
                                │
        ┌───────────────────────┴───────────────────────┐
        ▼                                               ▼
Compose UI Screens (recompose in <16ms,         AppCompatDelegate.setApplicationLocales(
zero Activity restart, preserves drag/scroll)   LocaleListCompat.forLanguageTags(tag))
                                                → syncs res/values-uz/strings.xml for
                                                  notifications, OS app title, widgets
```

### 3.2 File Structure & Schema Contract
1. **In-Game Content & UI Strings (`app/src/main/assets/l10n/`):**
   - `en.json` and `uz.json` organized into deterministic namespaces:
     - `hud.*`, `nav.*`, `board.*`, `appliance.*`, `pantry.*`, `workshop.*`, `orders.*`, `castle.*`, `clues.*`, `shop.*`, `settings.*`, `ftue.*`, `liveops.*`, `errors.*`
     - `items.<itemId>.name` / `items.<itemId>.desc`
     - `wings.<wingId>.title` / `wings.<wingId>.subtitle`
     - `tasks.<taskId>.title` / `tasks.<taskId>.desc` / `tasks.<taskId>.styles.<idx>`
     - `dialogue.<taskId>.<lineIdx>`
     - `clues.<clueId>.title` / `clues.<clueId>.summary`
2. **Android System Resources (`app/src/main/res/values/` & `values-uz/`):**
   - `res/values/strings.xml` (English `app_name`: `Echoes Manor`, notification channels: `"Energy Refilled"`, `"Banquet Event"`, Play Billing fallback messages).
   - `res/values-uz/strings.xml` (Uzbek `app_name`: `Echoes Manor`, notification channels: `"Quvvat toʻldi"`, `"Saroy ziyofati"`).
3. **Pure Domain Decoupling (`GameEngine` emits Typed Events/Keys, NOT Raw Prose):**
   - Replaces `lastBanner: LocalizedText?` (`GameModels.kt:134`) with **`BannerEvent`** sealed interface:
     ```kotlin
     sealed interface BannerEvent {
       data class CrateCracked(val count: Int, val resultItemId: String) : BannerEvent
       data class MergedItem(val resultItemId: String, val isDiscovery: Boolean) : BannerEvent
       data object InsufficientEnergy : BannerEvent
       data class InsufficientCurrency(val currency: CurrencyType, val needed: Int) : BannerEvent
     }
     ```
   - `UiBannerMapper` resolves `BannerEvent` + `LocalStrings` at presentation time—making domain unit tests language-agnostic and guaranteeing `UZ`↔`EN` switch updates even an already-visible banner immediately!
4. **Zero-Restart `AppCompatDelegate` & State-Preserving Recreate Guard:**
   - `MainActivity` handles `locale` and `layoutDirection` via reactive `LocalStrings` (`StateFlow<StringTable>`) + `AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))` without tearing down the Activity or losing Compose UI state during in-app `UZ ↔ EN` switches.
   - In `AndroidManifest.xml`, declare `android:configChanges="locale|layoutDirection"` on `MainActivity` **and** persist all navigation backstack, modal flags (`pendingStyleTaskId`, `activeDialogueTaskId`), and board interaction state in `ViewModel` `SavedStateHandle` + Room/DataStore rather than Activity-local `remember` state—guaranteeing zero Compose state loss even if a system configuration update (e.g., `density`, `fontScale`, or `uiMode` alongside OS locale sync) recreates `MainActivity`.

---

## 4. +35–40% Expansion-Safe UI Contract

Uzbek Latin phrasing is systematically **25% to 40% longer** than concise English labels (e.g., `"Serve!"` = 6 chars vs. `"Taqdim et!"` = 10 chars; `"Storage"` = 7 chars vs. `"Omborxona"` = 9 chars; `"Recipe Book"` = 11 chars vs. `"Retseptlar kitobi"` = 17 chars; `"Unlock"` = 6 chars vs. `"Ochish"` / `"Qulfni ochish"` = 13 chars).

The prototype currently breaks under expansion due to `maxLines = 1, overflow = TextOverflow.Ellipsis` on banners (`MergeBoardScreen.kt:128`), item names (`MergeBoardScreen.kt:585`), and encyclopedia tiles (`MergeGuideScreen.kt:286`). Mockups 1 and 3 similarly use tight single-line pills (`New York`, `Storage Backpack`, `Mystery Locked Recipe`).

### Mandatory Layout Contracts Across Every Screen

| UI Component | Expansion Vulnerability | Mandatory Layout Contract |
|---|---|---|
| **Top HUD Pills** | Text-heavy labels (`Level 12`, `Energy`) | **Icon + Numerals Only** inside Top HUD (`Lv 12`, `84/100`, `1,240`, `85`, `14`); zero prose words in HUD bar. Only `UZ`/`EN` toggle has 2-char code. |
| **5-Tab Bottom Nav** | `"Castle & Chore Book"` or `"Retseptlar kitobi"` clipping | Strict 1-word canonical nav labels (`Board`/`Doska`, `Castle`/`Qasr`, `Recipes`/`Retseptlar`, `Clues`/`Dalillar`, `Shop`/`Doʻkon`), `minWidth = 64.dp`, `maxLines = 1`, `BasicText` auto-scale `11.sp → 9.sp`. |
| **Order `SERVE` CTA** | `"Serve!"` vs. `"Taqdim et!"` button wrap | `widthIn(min = 76.dp, max = 108.dp)`, horizontal padding `10.dp`, `maxLines = 1`, `autoSize(12.sp → 9.5.sp)`. Never placed inside a fixed-width overlay over character art. |
| **Selected Tile Inspector** | Long Uzbek dish names (`"Shohona zaʼfaronli palov"`) | Item title allows **`maxLines = 2`** with `lineHeight = 15.sp`; description allows `maxLines = 2` with expandable `(i)` popover for full lore; action buttons (`🎒`, `Spawn`, `Sell`) use icon-first compact chips so text column keeps `>= 140.dp`. |
| **Recipe Atlas Cards** | Mockup 3's 3-column grid (`~104.dp` wide) truncates Uzbek titles | Use **2-column wide cards** (`>= 156.dp` per card on 360 dp viewport), `maxLines = 2` title with fixed `minHeight = 32.dp` alignment so card bottoms stay flush. |
| **Wing Filter Tabs** | 5 Wing names overflow horizontally | Scrollable `LazyRow` pill strip (`horizontalArrangement = spacedBy(8.dp)`) with intrinsic `wrapContentWidth()`, `maxLines = 1`, never squeezed into equal `weight(1f)` columns. |
| **Chore Book Task Rows** | Multi-word task titles + `Build ⭐3` CTA | Task title column uses `weight(1f)` with `maxLines = 2`; CTA button uses `widthIn(min = 84.dp)` with compact icon+cost (`⭐3` / `🪙120`) and concise verb (`Qurish` / `Build`). |
| **Dialogue & Clue Cards** | Varying SOV sentence lengths | Dialogue box uses `wrapContentHeight()` (`minHeight = 96.dp`, `maxHeight = 200.dp` with internal vertical scroll fallback) + `FontScale` up to `1.3x` tested for accessibility compliance. |

---

## 5. Transcreation Style Guide & Core Glossary

### 5.1 Tone & Transcreation Principles
1. **No Machine-Literal Translation:** Translate intent, warmth, and royal culinary craft—not English word order.
   - *Bad (literal):* `"Xizmat qiling!"` or `"Qasr va Vazifa Kitobi"`
   - *Good (transcreated):* `"Taqdim et!"` (for royal dish serving) / `"Qasr"` (nav tab) & `"Taʼmir daftari"` (Chore Book).
2. **Cultural Culinary Authenticity:** Uzbek cuisine names (`Tosh tandir`, `Shoh qozoni`, `Shohona Toshkent palovi`, `Oltin tandir somsasi`, `Pistali paxlava`, `Yoqut anor sharbati`, `Zaʼfaronli samovar choyi`) carry natural prestige in `uz-Latn` and evocative Silk Road flavor in `en` (*Stone Hearth Oven*, *Grand Kazan*, *Tashkent Royal Plov*, *Golden Tandoor Samsa*, *Pistachio Baklava*, *Pomegranate Sherbet*, *Saffron Samovar Chai*).
3. **Register & Honorifics:**
   - **Prince Timur** addresses elders (**Master Steward Farhod**, **Chef Davron**) politely using `Siz` in Uzbek; **Farhod** addresses Timur respectfully as `Shahzodam` (*My Prince*); **Lord Iskandar** uses formal, barbed courtly phrasing; **Lady Yasmin** uses warm `Sen` (childhood friend).

### 5.2 Canonical Bilingual Glossary (Single Source of Truth)

| Category | Key / ID | English (`en`) | Uzbek Latin (`uz-Latn`) |
|---|---|---|---|
| **Product** | `app_title` | Echoes Manor: Royal Hearth & Mystery | Echoes Manor: Qirollik Oshxonasi va Sirlar |
| **Nav Tabs** | `nav_board` | Board | Doska |
| | `nav_castle` | Castle | Qasr |
| | `nav_recipes` | Recipes | Retseptlar |
| | `nav_clues` | Clues | Dalillar |
| | `nav_shop` | Shop | Doʻkon |
| **Currencies** | `cur_energy` | Royal Energy | Quvvat |
| | `cur_coins` | Royal Crowns | Qirollik Tangalari |
| | `cur_gems` | Sapphire Gems | Yoqut Olmoslar *(Sapfir; distinct from culinary `Yoqut Anor`)* |
| | `cur_stars` | Heirloom Stars | Meros Yulduzlari |
| **Core Actions** | `act_serve` | Serve! | Taqdim et! |
| | `act_build` | Restore | Taʼmirla |
| | `act_spawn` | Craft | Tayyorla |
| | `act_cook` | Cook | Pishir |
| | `act_collect` | Collect | Yigʻib ol |
| | `act_sell` | Sell | Sotish |
| | `act_pantry` | Royal Pantry | Qirollik Ombori |
| | `act_workshop` | Generator Workshop Drawer | Generator Ustaxonasi |
| | `act_reroll` | New Order | Yangi buyurtma |
| **Obstacles** | `obs_crate` | Sealed Royal Crate | Muhrlangan qirollik sandigʻi |
| | `obs_cobweb` | Forgotten Cobweb | Chang bosgan oʻrgimchak toʻri |
| | `obs_bubble` | Crystal Bubble | Billur pufakcha |
| **Appliances** | `app_skillet` | Copper Skillet | Mis tova |
| | `app_tandir` | Stone Hearth Oven | Tosh tandir |
| | `app_samovar` | Royal Samovar | Shoh samovari |
| | `app_mortar` | Marble Mortar & Mixer | Marmar hovoncha |
| | `app_kazan` | Grand Kazan | Shoh qozoni |
| **Signature Dishes** | `dish_plov` | Royal Tashkent Plov | Shohona Toshkent palovi |
| | `dish_tandir_samsa` | Golden Tandoor Samsa | Oltin Tandir Somsasi |
| | `dish_baklava` | Pistachio Baklava | Pistali paxlava |
| | `dish_pomegranate_sherbet` | Pomegranate Sherbet | Yoqut Anor Sharbati |
| | `dish_saffron_tea` | Royal Saffron Tea | Zaʼfaronli shohona choy |
| | `dish_roast_rack` | Spiced Crown Rack | Ziravorli shohona qovurgʻa |
| **Castle Wings** | `wing_1` | Gatehouse & Tea Pavilion | Darvozaxona va Choy Ayvoni |
| | `wing_2` | Grand Hearth Kitchen | Katta Oʻchoqli Oshxona |
| | `wing_3` | Sunlit Conservatory & Orchard | Quyoshli Issiqxona va Anorzor |
| | `wing_4` | Crimson Banquet Hall | Qirmizi Ziyofat Zali |
| | `wing_5` | Secret Study & Alchemy Cellar | Sirli Kabinet va Alkimyo Yertoʻlasi |
| **Meta Systems** | `meta_chore_book` | Royal Chore Book | Taʼmir Daftari |
| | `meta_clue_board` | Mystery Clue Board | Sirlar va Dalillar Taxtasi |
| | `meta_card_album` | Royal Chronicle Album | Saroy Solnomasi Albomi |
| | `meta_decrees` | Daily Royal Decrees | Kundalik Farmonlar |
| **FTUE Beats** | `ftue_merge` | Drag matching ingredients together to craft higher tiers! | Yuqori darajali masalliq olish uchun bir xillarini birlashtiring! |
| | `ftue_crate` | Merge next to a Sealed Crate to crack its lock open! | Muhrlangan sandiqni ochish uchun uning yonida birlashtiring! |
| | `ftue_appliance` | Drop prepared ingredients into the Copper Skillet to cook! | Tayyor masalliqlarni pishirish uchun Mis tovaga soling! |

---

## 6. Automated Bilingual QA & CI Pipeline

Before any PR or Play Store release candidate merges, Gradle CI executes four automated localization gates:

1. **Key-Parity & Placeholder Validator (`validateL10nParity` Gradle task):**
   - Parses `assets/l10n/en.json` and `assets/l10n/uz.json` (plus `res/values/strings.xml` and `res/values-uz/strings.xml`).
   - Fails build if: (a) any key exists in only one locale; (b) any value is empty; (c) named placeholders (`{count}`, `{itemName}`) differ between `en` and `uz`; or (d) any catalog ID in `assets/data/*.json` lacks a matching localization key.
2. **Uzbek Unicode Orthography Linter (`lintUzbekOrthography`):**
   - Scans `uz.json` and `values-uz/strings.xml` with regex rejecting any `U+0027` (`'`), `U+2018` (`‘`), `U+2019` (`’`), or `` U+0060 `` (`` ` ``) characters in Uzbek words, verifying `U+02BB` (`ʻ`) for `Oʻ`/`oʻ`/`Gʻ`/`gʻ` and `U+02BC` (`ʼ`) for *tutuq belgisi*.
3. **Pseudo-Expansion & Font-Scale Compose Screenshot Tests (Paparazzi / Roborazzi):**
   - Renders `MergeBoardScreen`, `CastleScreen`, `RecipeAtlasScreen`, `ClueBoardScreen`, `ShopScreen`, and `SettingsDialog` on a narrow **`360×780 dp` MDPI** phone under:
     - `en` at `1.0f` font scale
     - `uz-Latn` at `1.0f` font scale
     - `uz-Latn` at **`1.3f` accessibility font scale** + a `+40%` pseudo-expansion stress fixture
   - Asserts zero text truncation (`hasVisualOverflow == false` on critical CTAs/titles) and zero overlapping bounding boxes (`SERVE` pill vs. character portrait).
4. **Runtime Switch Instrumentation Test (`EchoesManorLocaleSwitchTest`):**
   - Evolves `EchoesManorScreenTest.kt:42-47` (which currently checks only `"Doska"`, `"Kafe"`, `"Qo'llanma"`): toggles `UZ → EN → UZ` mid-session while a modal/selection is open, asserting all 5 bottom nav tabs, active banner, and open dialog labels update instantaneously without resetting board tiles or scroll position.
