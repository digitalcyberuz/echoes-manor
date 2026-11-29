# Echoes Manor: Royal Hearth & Mystery
### *Echoes Manor: Qirollik Oshxonasi va Sirlar* (Android — Kotlin & Jetpack Compose)

> **Status:** Commercial-Grade Game Design Document (GDD) & Technical Architecture Plan (`docs/00`–`docs/06`) layered atop a playable **5,010-line Kotlin + Jetpack Compose Android prototype** (`app/`).  
> **Repository:** [`https://github.com/digitalcyberuz/echoes-manor`](https://github.com/digitalcyberuz/echoes-manor)

---

## English Overview

**Echoes Manor: Royal Hearth & Mystery** is a hybrid-casual mobile game design and technical architecture blueprint for Android (Google Play Store), synthesizing:
1. **Deep Culinary & Crafting Merge (*Merge Cooking*)**: A **7×7 (49-tile)** board combining **6 tiered primary generators** (`Lv1–Lv6`, charge pools + cooldowns), passive orchard auto-spawners, and **5 upgradeable Royal Kitchen & Artisan Appliances** (*Copper Skillet*, *Stone Hearth Oven*, *Royal Samovar*, *Marble Mortar & Mixer*, *Grand Kazan*) with 2–4 ingredient slots, monotonic timers, `(i)` reverse-trace tooltips, and appliance-in-inventory storage.
2. **Episodic Mystery, Character Drama & Castle Restoration (*Gossip Harbor* / *Happibits*)**: **Prince Timur** (26) returns after 7 years of exile when his grandfather, **Lord Sovereign Rustam** (74), vanishes under suspicious circumstances. Amid forged Crown debt deeds, sabotaged hearths, and blighted royal orchards, Timur must reopen the manor's kitchens, fulfill Guild & Noble orders, solve forensic **Evidence Orders** on the **Mystery Clue Board**, and restore **5 Castle Wings across 15 Days (90 Chore Book tasks)** before the Crown Foreclosure deadline.
3. **Full Bilingual Support (`uz-Latn` / `en`)**: Instant, zero-restart in-app switching between **Uzbek Latin (`uz-Latn`)** and **English (`en`)** across HUD, tutorials, recipe atlas, Clue Board, and episodic dialogue, backed by culturally authentic Silk Road & Royal Timurid cuisine (*Tashkent Royal Plov*, *Samsa*, *Pistachio Baklava*, *Pomegranate Sherbet*, *Saffron Samovar Chai*).

---

## Oʻzbekcha Qisqacha Tavsif (`uz-Latn`)

**Echoes Manor: Qirollik Oshxonasi va Sirlar** — bu **Merge Cooking** uslubidagi chuqur oshpazlik va hunarmandchilik birlashtirish (*merge*) mexanikasi hamda **Gossip Harbor** / **Happibits** uslubidagi epizodik detektiv drama va qasrni qayta tiklash siklini birlashtiruvchi Android (Google Play Store) oʻyini loyihasi:
- **Bosh qahramon va syujet:** **Shahzoda Timur** (26 yosh) 7 yillik surgundan soʻng bobosi **Rustam bobo** (74 yosh) sirli ravishda gʻoyib boʻlgach, xarobaga aylangan **Qalʼa-i-Nur (Echoes Manor)** qasriga qaytadi. Soxta qarz hujjatlari, oʻt qoʻyilgan oshxona va zaharlangan anor bogʻlari ortidagi sirni ochish uchun Timur qirollik oshxonasini qayta ishga tushirishi, 7 nafar qahramon bilan bogʻliq dalillarni **Sirlar Doskasi (Mystery Clue Board)** da yigʻishi va 1-fasl davomida **5 ta qasr qanotini (15 kun, 90 ta Vazifalar Kitobi topshirigʻi)** tiklashi kerak.
- **Asosiy mexanika:** **7×7 (49 katak)** doska, 6 ta zaryadli asosiy generator, 5 ta koʻp slotli qirollik jihozi (*Mis Tova*, *Tosh Tandir*, *Shoh Samovari*, *Marmar Hovoncha*, *Shoh Qozoni*), anti-deadlock himoyasi, bepul **Generator Ustaxonasi** tortmasi va kengaytiriladigan **Qirollik Ombori (5 → 45 slot)**.
- **Ikki tilli tizim (`UZ` ↔ `EN`):** Oʻyin ichida qayta yuklashsiz bir zumda oʻzbek (lotin, `Oʻ`/`Gʻ` toʻliq qoʻllab-quvvatlangan) va ingliz tillariga oʻtish.

---

## Planning & Architecture Documentation (`docs/`)

| Document | Focus Area | Key Contents |
|---|---|---|
| [`docs/00_MASTER_OVERVIEW_AND_BASELINE_DELTA.md`](docs/00_MASTER_OVERVIEW_AND_BASELINE_DELTA.md) | **Executive Vision & Baseline Delta** | Play Store positioning, target KPIs, unified core/meta loop diagram, and point-by-point upgrade matrix against the `c:\files\bullshit` prototype (`Echoes Harbor`), prior `implementation_plan.md`, and 3 mockups |
| [`docs/01_NARRATIVE_CAST_AND_MYSTERY_ARCS.md`](docs/01_NARRATIVE_CAST_AND_MYSTERY_ARCS.md) | **Area 1: Narrative, Cast & Mystery Arcs** | Qal'a-i-Noor lore, 7 named character dossiers & relationship web, Season 1 (5 Wings, 15 Days, all **90 explicit Chore Book tasks**), 3-style decor themes per wing, Clue Board & Evidence Orders, bilingual dialogue standards & sample scenes |
| [`docs/02_CORE_MERGE_CULINARY_AND_META_MECHANICS.md`](docs/02_CORE_MERGE_CULINARY_AND_META_MECHANICS.md) | **Area 2: Core Merge, Culinary & Meta Mechanics** | 7×7 grid rules, 6 generator chains + passive spawners, 5 Royal Kitchen Appliances (2–4 slots, monotonic timers, `(i)` trace, pantry storage), Order Feasibility Validator & 4-tier anti-deadlock guarantees, Pantry & Workshop Drawer |
| [`docs/03_ECONOMY_PACING_AND_MONETIZATION_MODEL.md`](docs/03_ECONOMY_PACING_AND_MONETIZATION_MODEL.md) | **Area 3: Economy, Pacing & Monetization** | Unified HUD currencies (`⚡`, `🪙`, `💎`, `⭐`, XP/Level 1–16), energy/coin/gem/star tables & sinks, Day 1–15 session pacing, Day-1 LiveOps (*Daily Royal Decrees*, *Banquet Streak*, *Royal Chronicle Card Album*, *Royal Pass*), ethical hybrid monetization |
| [`docs/04_VISUAL_UIUX_AND_AUDIO_DIRECTION.md`](docs/04_VISUAL_UIUX_AND_AUDIO_DIRECTION.md) | **Area 4: Visual, UI/UX & Audio Direction** | Timurid-Royal visual bible, layered WebP castle restoration scenes, collapsible 28% style drawer, strict `SERVE` affordance gating, typography (`Oʻ`/`Gʻ` U+02BB), VFX/haptics, `SoundPool` + adaptive BGM audio pipeline |
| [`docs/05_BILINGUAL_LOCALIZATION_ARCHITECTURE_UZ_EN.md`](docs/05_BILINGUAL_LOCALIZATION_ARCHITECTURE_UZ_EN.md) | **Area 5: Bilingual UZ / EN Architecture** | `uz-Latn` + `en` zero-restart switching (`StateFlow` + `AppCompatDelegate`), externalized `assets/l10n/{uz,en}.json` + `values-uz/strings.xml`, +35–40% UI expansion budgets, cultural culinary glossary, automated localization QA |
| [`docs/06_TECHNICAL_ARCHITECTURE_AND_ROADMAP.md`](docs/06_TECHNICAL_ARCHITECTURE_AND_ROADMAP.md) | **Area 6: Technical Architecture & Roadmap** | Modularization from monolithic `GameCatalog`/`GameEngine` (`5,010` LOC), `kotlinx.serialization` + DataStore/Room save migration (`v2 → v3`), Navigation 3 routes, Play Billing/AdMob/Firebase readiness, phased implementation & verification roadmap |

---

## Current Prototype Baseline (`app/`)

The repository currently contains a working **5,010-line** Android prototype (**17 main `.kt` files**, **2 test files / 197 lines**) under `com.example.echoesmanor` (*Echoes Harbor*):

- **Stack**: Gradle `9.9.2`, AGP `9.5.3`, Kotlin `2.3.20`, Jetpack Compose BOM `2026.03.01`, `compileSdk = 36`, `minSdk = 26`, `targetSdk = 36`, Java 17 toolchain.
- **Playable Prototype Features**:
  - **7×6 Merge Board** (42 tiles) with 38 items (`COFFEE`, `SEAFOOD`, `DECOR`, `GENERATOR`, `REWARD`), sealed crates, cobwebbed tiles, and non-expiring gem bubbles.
  - **6-Slot Backpack**, 3-slot order carousel, 4-chapter / 12-task renovation track (49 Stars total, 14 dialogue lines, 3-style `Canvas` harbor banner).
  - **Procedural Graphics & Audio**: Compose `Canvas` items/portraits/harbor scene, daemon-thread sine-wave `AudioTrack` SFX, and inline `LocalizedText(uz, en)` runtime toggle.
- **Known Prototype Gaps Addressed by `docs/`**: Bistro premise mismatch (vs. Prince Timur & Grandfather Rustam's castle), lack of cooking appliances/cooldowns, coin inflation blocking gem energy purchases, flat `GameStateCodec` v2 persistence, and unused `navigation3` / `kotlin.serialization` build declarations.

---

## Quick-Start Build & Test (Prototype Baseline)

Verify the existing prototype compiles and passes its baseline unit test suite (`GameEngineTest.kt`, 9 tests):

```powershell
# Windows (PowerShell) — using Android Studio bundled JBR
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

```bash
# macOS / Linux
./gradlew testDebugUnitTest assembleDebug --no-daemon
```

### Repository Structure
```text
echoes-manor/
├── README.md                  # Project index, bilingual summary & quick-start
├── docs/                      # Commercial-grade GDD & Technical Architecture (00–06)
├── app/
│   ├── build.gradle.kts       # Single-module Compose app (com.example.echoesmanor)
│   └── src/
│       ├── main/kotlin/       # 17 Kotlin source files (prototype GameEngine/Catalog/UI)
│       ├── test/kotlin/       # Unit tests (GameEngineTest.kt)
│       └── androidTest/       # Compose UI smoke test (EchoesManorScreenTest.kt)
├── gradle/                    # Version catalog (libs.versions.toml) & wrapper (9.9.2)
└── settings.gradle.kts        # rootProject.name = "Echoes Manor"
```
