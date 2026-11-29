# 06 — Technical Architecture and Play Store Implementation Roadmap: *Echoes Manor*

**Document Scope:** Area 6 of the Commercial GDD & Technical Architecture Plan  
**Codebase Anchor:** `c:\files\bullshit` (5,010-line Kotlin + Jetpack Compose prototype, `com.example.echoesmanor`, Gradle `9.9.2`, AGP `9.5.3`, Kotlin `2.3.20`, Compose BOM `2026.03.01`, `minSdk = 26`, `compileSdk/targetSdk = 36`)  
**Mandate:** Zero code changes in this plan-only delivery; every recommendation maps directly to verified files, dependencies, and defects observed in the repository.

---

## 1. Codebase Grounding & Complete File-by-File Refactoring Map

### 1.1 Architectural Diagnosis of Current Prototype (`c:\files\bullshit`)
1. **Unused Wired Frameworks:** `app/build.gradle.kts:4, 81-83` applies `kotlin.serialization` and declares `androidx-navigation3-ui` (`1.0.1`), `androidx-navigation3-runtime` (`1.0.1`), and `androidx-lifecycle-viewmodel-navigation3` (`2.10.0`), yet `kotlinx-serialization-json` is missing and `EchoesManorApp.kt:105` routes via local `remember { mutableStateOf(HarborTab.BOARD) }`.
2. **Monolithic Data & Reducer:** `GameCatalog.kt` (980 lines) embeds all 38 items, 4 chapters, 12 tasks, and order templates in Kotlin object literals; `GameEngine.kt` (614 lines) mixes board merges, generator drops, economy, orders, and story progression in one singleton.
3. **Brittle Persistence & Wall-Clock Exploits:** `GameStorage.kt:11-172` encodes state into `SharedPreferences("echoes_harbor_save")` using custom `:;|,` splitting while `escape()` (`:140-145`) omits `:` and `,` and drops modal/selection state (`activeDialogueTaskId`, `pendingStyleTaskId`). `GameViewModel.kt:18` uses `System::currentTimeMillis()`, making energy regen trivially exploitable via device clock changes.
4. **Disabled Release Hardening & Backup Config:** `app/build.gradle.kts:20` sets `isMinifyEnabled = false`, `app/proguard-rules.pro` does not exist on disk, `backup_rules.xml` and `data_extraction_rules.xml` contain only commented-out templates, and `AndroidManifest.xml:4-11` omits `Application` class and backup attributes.
5. **Release Package Identity:** `settings.gradle.kts:33` (`"Echoes Manor"`), `app/build.gradle.kts:8,11` (`com.example.echoesmanor`), and `res/values/strings.xml:2` (`Echoes Harbor`) diverge. Before first Google Play Console upload, `applicationId` must migrate from `com.example.*` to a studio-owned ID (e.g., `uz.digitalcyber.echoesmanor`).

### 1.2 File-by-File Migration Table (All Prototype Files Accounted For)

| Prototype File (`c:\files\bullshit`) | Lines | Current Responsibility & Verified Defects | Target Architecture Destination & Action |
|---|---:|---|---|
| `settings.gradle.kts` | 35 | Single `:app` module, `rootProject.name = "Echoes Manor"` | Add modular Gradle subprojects (`:core:model`, `:core:domain`, `:core:data`, `:core:ui`, `:feature:*`) or clean package boundaries inside `:app` first, scaling to modules in Phase 1 |
| `gradle/libs.versions.toml` | 43 | Declares AGP 9.5.3, Kotlin 2.3.20, Compose BOM, Nav3 (`1.0.1`), Test libs; missing JSON/DI/Room/Media/Billing | Add `kotlinx-serialization-json`, Hilt + KSP, Room + KSP, DataStore, Coil 3, Lottie Compose, Media3, Play Billing v7, Play Integrity, Firebase BOM, WorkManager, Roborazzi |
| `app/build.gradle.kts` | 84 | `applicationId = "com.example.echoesmanor"`, `isMinifyEnabled = false`, `buildConfig = false`, unused `nav3`/`serialization` | Rename `applicationId` to `uz.digitalcyber.echoesmanor`; enable `isMinifyEnabled = true` & `isShrinkResources = true` in `release`; add `app/proguard-rules.pro`; wire new deps |
| `app/src/main/AndroidManifest.xml` | 22 | Single `MainActivity`, no `Application`, `allowBackup="true"` without rule pointers | Register `EchoesManorApplication` (`@HiltAndroidApp`), lock `screenOrientation="portrait"` (or responsive tablet bounds), wire `fullBackupContent` & `dataExtractionRules`, `configChanges="locale\|layoutDirection"` |
| `app/src/main/res/values/strings.xml` | 3 | Hardcoded `<string name="app_name">Echoes Harbor</string>` | Update to `Echoes Manor`; add OS-level notification/billing keys + create `res/values-uz/strings.xml` |
| `app/src/main/res/values/themes.xml` | 5 | Basic `Theme.Material.Light.NoActionBar` | Upgrade to `Theme.EchoesManor.Splash` (`androidx.core:core-splashscreen`) transitioning cleanly into Compose |
| `app/src/main/res/xml/backup_rules.xml` & `data_extraction_rules.xml` | 13 / 19 | Commented-out template XMLs | Include Room DB + DataStore prefs in cloud/device transfer while excluding device-bound monotonic clock anchor (`boot_anchor.pb`) |
| `MainActivity.kt` | 38 | Instantiates `AndroidGameStorage` & `GameViewModel.Factory` manually | Annotate `@AndroidEntryPoint`, install SplashScreen, host `EchoesManorRoot` with `hiltViewModel()` & `LifecycleObserver` |
| `game/GameModels.kt` | 150 | Flat `ItemDef`, `BoardTile`, `GameState` (7×6, 6-slot bag, `LocalizedText`), hardcoded constants (`:140-149`) | Split into `:core:model`: `BoardModels.kt`, `ApplianceModels.kt`, `EconomyModels.kt`, `StoryClueModels.kt`, `LiveOpsModels.kt`, `PersistenceState.kt` vs `UiModalState.kt`; expand to 7×7 (`49` tiles) |
| `game/GameCatalog.kt` | 980 | Hardcoded 38 bistro items, 4 chapters, 12 tasks, deterministic `createOrder` | **Retire Kotlin data dump** → Move into versioned `assets/data/*.json` loaded by `CatalogRepository` + `OrderGenerator`; localize text via `assets/l10n/{en,uz}.json` |
| `game/GameEngine.kt` | 614 | Monolithic reducer; no appliance timers, generator cooldowns, pantry order check, or deadlock rescue | **Decompose into 8 pure domain engines** (`BoardEngine`, `ProducerEngine`, `ApplianceEngine`, `OrderEngine`, `EconomyEngine`, `StoryEngine`, `LiveOpsEngine`, `AntiDeadlockGuard`) orchestrated by `GameReducer` |
| `game/GameStorage.kt` | 172 | `GameStateCodec` v2 custom `:;\|,` delimiter string in `SharedPreferences("echoes_harbor_save")` | **Replace** with Room (`EchoesManorDatabase` v3) + Proto/JSON DataStore + `V2ToV3Migration` one-time importer from `echoes_harbor_save` |
| `ui/game/GameViewModel.kt` | 158 | Single `StateFlow<GameState>`, `System::currentTimeMillis()`, 2s regen polling, direct `SoundEffects` static calls | Refactor to **MVI (`StateFlow<GameUiState>`, `Channel<UiEffect>`)**; inject `TimeProvider` (`elapsedRealtime`), `AudioController`, `HapticsController`, `BillingManager`, `AnalyticsTracker` |
| `ui/game/EchoesManorApp.kt` | 380 | 3-tab `HarborTab` local state, emoji HUD pills, no Shop/Clue/Settings routes | Upgrade to **Navigation 3 (`NavDisplay` + `rememberNavBackStack`)** with 5 persistent destinations (`Board`, `Castle`, `Recipes`, `Clues`, `Shop`) + unified Top HUD |
| `ui/game/MergeBoardScreen.kt` | 767 | 7×6 drag/tap board, Orders carousel (board-only check), 6-slot `BackpackDialog` | Evolve to `:feature:board`: 7×7 grid, appliance overlays, `(i)` reverse-trace sheet, strict `SERVE` gating (board + Pantry), 5–45 slot `RoyalPantryModal`, free `GeneratorWorkshopDrawer` |
| `ui/game/StoryManorScreen.kt` | 445 | 4 bistro chapters, blocking `DecorStylePickerDialog`, basic `StoryCutsceneDialog` | Evolve to `:feature:castle`: 5 Castle Wings (15 Days / 90 tasks), 72% layered parallax viewport, **collapsible 28% Style Picker drawer**, 5-emotion character dialogue overlay |
| `ui/game/MergeGuideScreen.kt` | 298 | Simple chain list + Reset button | Evolve to `:feature:recipes` (**Wing-filtered Recipe Atlas** with 2-col formulas & appliance speeds) + move Reset/Audio/Locale into dedicated **Settings Modal** |
| `ui/game/HarborSceneCanvas.kt` | 249 | 172.dp procedural `Canvas` coastal bistro | **Replace** with `CastleWingRenderer` compositing 6 WebP + Lottie layers (`L0..L5`) driven by `completedTaskIds` & `decorChoices` |
| `ui/game/ItemArt.kt` | 472 | 472 lines of `DrawScope` geometric food/gem drawings | **Replace** with `ItemSprite` backed by Coil 3 + `AtlasManager` (`2048×2048` WebP atlases) + vector overlays for crates/cobwebs/bubbles/timers |
| `ui/game/CharacterArt.kt` | 115 | 4 circular `Canvas` faces (`lina`, `sam`, `marco`, `clara`) | **Replace** with `CharacterMedallion` loading 35 WebP portraits (7 cast × 5 emotions) |
| `ui/game/SoundEffects.kt` | 72 | Spawns daemon `Thread` + `AudioTrack` sine waves + `Thread.sleep` | **Replace** with `SoundPoolManager` (OGG Vorbis SFX, pitch scaling) + `MusicPlayer` (`Media3 ExoPlayer` 3 adaptive BGM stems) |
| `ui/theme/Color.kt`, `Theme.kt`, `Type.kt` | 100 | Minimal cream/forest palette, `FontFamily.Default` | Upgrade to calibrated Royal Storybook tokens (`04_VISUAL_UIUX_AND_AUDIO_DIRECTION.md §1.2`) + bundled `Fraunces` & `Plus Jakarta Sans` font families |
| `test/.../GameEngineTest.kt` | 149 | 9 unit tests for merge, crates, generator, bag, bubble, order, task, v2 codec | Retain & expand to 120+ deterministic unit tests across all 8 engines, `v2→v3` migration, monotonic clock, and 10k-step anti-deadlock fuzzer |
| `androidTest/.../EchoesManorScreenTest.kt` | 48 | Asserts `"Doska"`, `"Kafe"`, `"Qo'llanma"` tabs exist | Expand to 5-tab Nav3 routing, live `UZ↔EN` switching without state loss, `SERVE` gating, and drag-merge gesture tests |

---

## 2. Target Clean Architecture, MVI & Dependency Stack

### 2.1 Layered Architecture (MVI + Pure Domain)
```
┌─────────────────────────────────────────────────────────────────────────┐
│ PRESENTATION (:feature:board, :castle, :recipes, :clues, :shop)         │
│  Compose UI + Navigation 3 (NavDisplay) + LocalStrings (UZ/EN)          │
│  Emits: GameIntent  ───▶  GameViewModel  ───▶  StateFlow<GameUiState>   │
│                           (MVI)               Channel<UiEffect> (VFX/SFX)│
└──────────────────────────────────┬──────────────────────────────────────┘
                                   │ Calls UseCases / GameReducer
┌──────────────────────────────────▼──────────────────────────────────────┐
│ DOMAIN (:core:domain, Pure Kotlin — ZERO android.* imports)             │
│  GameReducer orchestrating 8 focused engines:                           │
│   BoardEngine · ProducerEngine · ApplianceEngine · OrderEngine          │
│   EconomyEngine · StoryEngine · LiveOpsEngine · AntiDeadlockGuard       │
└──────────────────────────────────┬──────────────────────────────────────┘
                                   │ Interfaces (Repository + TimeProvider)
┌──────────────────────────────────▼──────────────────────────────────────┐
│ DATA & PLATFORM (:core:data)                                            │
│  Room (echoes_manor.db v3) · DataStore · CatalogRepository (JSON)       │
│  LocalizationRepository (uz/en JSON) · MonotonicTimeProvider            │
│  PlayBillingManager · RewardedAdMediation · FirebaseTelemetry           │
└─────────────────────────────────────────────────────────────────────────┘
```

### 2.2 Target Dependency Additions (`gradle/libs.versions.toml` & `app/build.gradle.kts`)
All additions align with the verified baseline (`AGP 9.5.3`, `Kotlin 2.3.20`, `Compose BOM 2026.03.01`, `minSdk 26`, `targetSdk 36`):

| Category | Library / Plugin | Purpose & Justification |
|---|---|---|
| **Serialization** | `org.jetbrains.kotlinx:kotlinx-serialization-json` | Activates the already-applied `kotlin.serialization` plugin (`app/build.gradle.kts:4`) for JSON catalogs, l10n bundles, and Room TypeConverters |
| **DI** | `com.google.dagger:hilt-android` + `androidx.hilt:hilt-navigation-compose` + KSP | Clean singleton injection for Repositories, `SoundPoolManager`, `ExoPlayer`, `BillingManager`, and ViewModels |
| **Navigation** | Existing `androidx-navigation3-ui/runtime/viewmodel` (`1.0.1`) | Drives the persistent 5-tab backstack, Royal Shop sheets, Settings, and Cutscene routes |
| **Persistence** | `androidx.room:room-runtime/ktx` + KSP, `androidx.datastore:datastore-preferences` | Transactional SQLite save state (tiles, orders, tasks, album, purchase ledger) + lightweight settings/clock anchor store |
| **Art & VFX** | `io.coil-kt.coil3:coil-compose`, `com.airbnb.android:lottie-compose` | Memory-bounded WebP sprite/wing loading (`atlas_*.webp`) and lightweight vector Lottie VFX (`merge_burst`, `restoration_reveal`) |
| **Audio** | `androidx.media3:media3-exoplayer` + Android `SoundPool` | Seamless looping adaptive BGM stems (`Courtyard`, `Kitchen Rush`, `Mystery Study`) + zero-allocation SFX polyphony |
| **Monetization & Integrity** | `com.android.billingclient:billing-ktx` (v7+), `com.google.android.play:integrity`, Ad Mediation SDK (AppLovin MAX / AdMob) | Google Play IAP + server-side purchase verification + capped opt-in Rewarded Videos (`<= 8/day`, zero forced interstitials) |
| **LiveOps & Telemetry** | Firebase BOM (`firebase-analytics-ktx`, `firebase-crashlytics-ktx`, `firebase-config-ktx`), `androidx.work:work-runtime-ktx` | Funnel/economy telemetry, crash-free rate tracking (`>= 99.7%` target), remote economy emergency tuning, local energy-full notifications |
| **Testing & QA** | Existing JUnit4 / Coroutines Test + `app.cash.paparazzi` or `io.github.takahirom.roborazzi`, `androidx.benchmark:benchmark-macro-junit4` | Automated UZ/EN Compose screenshot diffs (`360 dp`, `1.3x` fontScale) and frame-pacing benchmarks |

### 2.3 Server-Validated Play Billing v7 & Play Integrity Architecture
1. **Local-First Single-Player + Secure Storefront:** Core merge gameplay works 100% offline using local Room + monotonic timers.
2. **Play Billing v7 Flow:**
   - Query `ProductDetails` for consumable Gem Packs (`sku_gem_handful`, `sku_gem_pouch`, `sku_gem_chest`, `sku_gem_crown`, `sku_gem_imperial`), segmented/event bundles (`sku_starter_prince`, `sku_wing_artisan`, `sku_pantry_relief`, `sku_festival_caravan`, `sku_sovereign_vault`), and 30-day Royal Pass tiers (`sku_pass_steward`, `sku_pass_sovereign`).
   - On `PurchasesUpdatedListener` success, **never grant entitlements before verification**: send `(purchaseToken, productId, PlayIntegrityToken)` to a lightweight Cloud Function / backend verifier (`purchases.products.get` via Google Play Developer API).
   - Backend returns signed entitlement receipt → Room `PurchaseLedgerEntity` marks `consumed = true` / `acknowledged = true` idempotently (preventing duplicate grants on network retry) → `acknowledgePurchase` / `consumeAsync` completes.

---

## 3. Domain Engine Decomposition & Externalized Data Schemas

### 3.1 Splitting `GameEngine` (614 Lines) into 8 Pure Domain Engines
Every engine is a pure Kotlin class accepting immutable state + `TimeProvider` / deterministic `Random` and returning `EngineResult(newState, domainEvents)`—zero Android framework dependencies, 100% unit-testable:

| Engine | Owned State & Responsibilities |
|---|---|
| **`BoardEngine`** | 7×7 (`49`-tile) move/swap/2-merge; 1-hit & 2-hit Sealed Crate orthogonal cracking; Cobweb matching unlock; 90s Timed Gem Bubble spawn (22% on Lv4+ merge), gem unlock, or auto-pop to `coin_1` on expiry; non-generator Sell/Recycle |
| **`ProducerEngine`** | 6 Primary Generators (`gen_pantry`, `gen_tea`, `gen_orchard`, `gen_hearth`, `gen_tableware`, `gen_cellar`) with Lv1–Lv6 charge pools (`8–36` taps) and recharge cooldowns; Passive Auto-Spawners (e.g., *Restored Pomegranate Planter*, *Window Herb Box*); free **Generator Workshop Drawer** (`stashPart`, `retrievePart`, `mergePartsInDrawer`) |
| **`ApplianceEngine`** | 5 Royal Kitchen Appliances (`Copper Skillet`, `Stone Hearth Oven`, `Royal Samovar`, `Marble Mortar & Mixer`, `Grand Kazan`, Lv1–Lv3) with `2–4` ingredient slots, monotonic `cookingEndsAtElapsedMs`, `finishNowWithGems`, `collectFinishedDish`, and stashing loaded/idle appliances in Royal Pantry |
| **`OrderEngine`** | Evaluates `canFulfillOrder` across **both** unlocked Board tiles AND 5–45 Royal Pantry slots; consumes items prioritizing Board before Pantry; builds `(i)` reverse-trace dependency graph (`itemId → recipe → appliance → ingredients → generator`); manages standard guild orders + Magistrate Kamila's **Royal Evidence Orders** + `rerollOrder` (1 free/day + gem/RV) |
| **`EconomyEngine`** | Energy (`100` base + `+2/lvl` up to `130` at Lv16, `1 ⚡ / 120s`); XP curve (`round(100 * level^1.25)` + Level-Up Energy Refill + Royal Level Chest); Coin Pouch / Gem Cluster / Star merges; capped Coin→Energy (`50 🪙 → +25 ⚡`, max 2/day, blocked when `energy >= maxEnergy`); escalating Gem Energy (`10, 20, 40, 80 💎 → +100 ⚡`); Pantry expansion (`5 → 45` slots at `50, 60, 75, 95, 120... 💎`) |
| **`StoryEngine`** | Manages 5 Wings, 15 Days, 90 Chore Book tasks (`coinCost` / `starCost` gating), 3-style decor selections (`decorChoices`), Clue Board evidence pinning & suspect dossier deductions, and character emotion dialogue progression |
| **`LiveOpsEngine`** | Daily Royal Decrees (5 rotating daily tasks + streak chest), Banquet Win-Streak multiplier, Weekend Silk Road Festival event schedule, **Royal Chronicle Card Album** (9 sets × 9 = 81 cards, duplicate star-vault exchange), and 30-day **Royal Pass** |
| **`AntiDeadlockGuard`** | Runs as a post-condition / pre-order invariant on every state transition (detailed in §3.2) |

### 3.2 `AntiDeadlockGuard` Invariants
1. **Feasibility Validator:** `OrderEngine` / `OrderGenerator` may ONLY select target items whose `(generatorId in unlockedGenerators || generatorId in workshopDrawer)` AND `(requiredApplianceId == null || requiredApplianceId in unlockedAppliances)`. An impossible order can never spawn.
2. **Minimum Sellable Guarantee:** All active `GENERATOR`s (`Lv1–Lv6`), `PASSIVE_SPAWNER`s, `APPLIANCE`s, and unique `Evidence Clue` items cannot be deleted permanently, whereas every spawned ingredient, crafted dish, tableware craft, and coin/gem/energy pickup has `sellValue > 0`.
3. **49/49 Emergency Board Rescue:** Season 1 strictly caps all pre-seeded board cobwebs at `<= Lv2`, ensuring `2` Emergency Grace Buffer Slots plus free temporary Pantry swaps always suffice to break any lock. If all `49` board tiles are occupied AND `BoardEngine.findAvailableMerges(state)` is empty AND `Pantry` is full AND zero sellable items exist (an edge case guarded against by #2, e.g., board and Pantry filled with non-sellables and `Lv2` cobweb locks), `AntiDeadlockGuard` temporarily opens **up to `2` Emergency Grace Buffer Slots** in Season 1—and scales dynamically up to `3` grace slots if a `Lv3+` cobweb appears in future seasons—via a golden floating overflow tray above the board, while permitting free temporary Pantry swaps so the player can park generators/appliances, synthesize cobweb-clearing pairs, and restore open board space; once space recovers, the grace slots close automatically.

### 3.3 Externalized Content Schemas (`app/src/main/assets/data/*.json`)
Replacing the 980-line `GameCatalog.kt` object literal with `@Serializable` schemas validated at build time:

| Asset File | Root Schema | Key Fields |
|---|---|---|
| `items.json` | `List<ItemSchema>` | `id`, `chain`, `level`, `maxLevel`, `nextItemId`, `sellValue`, `bubbleGemCost`, `spriteAtlas`, `spriteKey`, `nameKey`, `descKey` |
| `generators.json` | `List<GeneratorSchema>` | `itemId`, `maxCharges`, `cooldownSec`, `energyCost`, `dropTable: Map<String, Float>`, `isPassiveSpawner`, `autoIntervalSec` |
| `appliances.json` | `List<ApplianceSchema>` | `id`, `level`, `maxLevel`, `slotCount`, `speedMultiplier`, `unlockWing`, `nextTierId` |
| `recipes.json` | `List<RecipeSchema>` | `id`, `applianceId`, `minApplianceLevel`, `inputItemIds`, `outputItemId`, `cookDurationSec`, `unlockTaskId` |
| `wings_tasks.json` | `WingsCatalogSchema` | `wings[1..5]`, `days[1..15]`, `tasks[1..90]` (`id`, `day`, `starCost`, `coinCost`, `unlocksItemId`, `styleOptions[0..2]`, `clueId`, `dialogueBeats[]` with `speakerId`, `emotion`, `lineKey`) |
| `clues.json` | `List<ClueSchema>` | `id`, `wingIndex`, `suspectId`, `evidenceOrderItemId`, `titleKey`, `summaryKey`, `linksToClueIds` |
| `album_liveops.json` | `LiveOpsCatalogSchema` | `albumSets[1..9]` (`cards[1..9]`, `rarity`, `setReward`), `dailyDecreeTemplates`, `royalPassTiers[1..30]` |
| `economy_config.json` | `EconomyConfigSchema` | `schemaVersion`, `baseEnergyCap: 100`, `energyPerLevel: 2`, `maxLevelEnergyBonus: 15`, `regenIntervalSec: 120`, `bubbleDurationSec: 90`, `pantryStartSlots: 5`, `pantryMaxSlots: 45`, `pantrySlotGemCosts[]`, `dailyCoinBoosterMax: 2`, `dailyRvCap: 8` |

---

## 4. Persistence, `v2 → v3` Migration & Anti-Tamper Monotonic Timers

### 4.1 Room Database (`echoes_manor.db`, Schema v3) + DataStore
Replaces `GameStateCodec` (`GameStorage.kt:11-172`).

| Storage Engine | Entities / Keys | Why Separated |
|---|---|---|
| **Room (SQLite WAL)** | `PlayerProgressEntity` (singleton row: currencies, XP, level, day, streak, daily counters, `migratedFromV2`)<br>`BoardTileEntity` (`index` 0..48, `itemId`, `crateHitsRemaining`, `cobwebbed`, `bubbleGemCost`, `bubbleExpiresElapsedMs`, `bubbleRemainingMs`, `genCharges`, `genCooldownEndsElapsedMs`, `genCooldownRemainingMs`, `applianceSlotItemsJson`, `applianceCookEndsElapsedMs`, `applianceCookRemainingMs`, `applianceOutputItemId`)<br>`PantrySlotEntity` (`slotIndex`, `itemId`, `savedMetadataJson`)<br>`WorkshopPartEntity` (`id`, `partItemId`)<br>`ActiveOrderEntity` (`orderId`, `slotIndex`, `isEvidenceOrder`, `characterId`, `requiredItemIdsJson`, `rewardsJson`)<br>`TaskStateEntity` (`taskId`, `completed`, `selectedStyleIndex`)<br>`ClueStateEntity`, `DiscoveryEntity`, `AlbumCardEntity`, `PurchaseLedgerEntity` | Atomic SQLite transactions prevent partial save corruption on crash or force-close; querying unlocked items/orders or album duplicates is O(1)/indexed instead of rewriting a giant concatenated string on every 2-second energy tick |
| **DataStore (`user_prefs.pb`)** | `languageCode` (`uz-Latn`/`en`/unset), `sfxVolume`, `bgmVolume`, `hapticsEnabled`, `lastKnownBootCount`, `lastKnownElapsedRealtimeMs` (`lastMonotonicMs`), `lastKnownWallUtcMs`, `lastVerifiedServerUtcMs` | Lightweight reactive preferences & anti-tamper clock anchors read synchronously/immediately at splash screen |

### 4.2 Safe `v2 → v3` Migration From `echoes_harbor_save`
On first launch of v3 (`PlayerProgressEntity` absent):
1. Check `context.getSharedPreferences("echoes_harbor_save", MODE_PRIVATE).getString("game_state_v2", null)`.
2. If present, run legacy `LegacyV2Codec.decode(raw)` (fixing delimiter tolerance cleanly in read-only parser) inside a single Room `withTransaction` block:
   - Carry forward `language` (`UZ`/`EN`), `soundEnabled`, `gems`, `coins` (plus a **"Royal Heirloom Welcome Bonus"** if `completedTaskIds.isNotEmpty()` so prototype testers aren't penalized for the coastal-bistro→castle story reboot), and initialize the new 7×7 Prince Timur Starter Board at Day 1 Task 1.
   - Persist `v2_migrated = true` in DataStore *before* clearing `game_state_v2` so a crash mid-migration is cleanly retryable.

### 4.3 Anti-Tamper Monotonic Timers (Fixing Wall-Clock Exploit)
Prototype `GameViewModel.kt:18` uses `System::currentTimeMillis()`, allowing any player to advance device system time +4 hours in Android Settings, refill Energy to full, and reset the clock back.

**Target `MonotonicTimeProvider` Architecture:**
1. **Primary Clock (`SystemClock.elapsedRealtime()`):** Counts milliseconds since device boot, **completely unaffected by user wall-clock or timezone changes**. All active durations—Energy regen (`120_000 ms`), Generator cooldowns, Passive Auto-Spawner intervals, Appliance cook end-times, and 90s Bubble expirations—store deadlines as boot-relative `targetElapsedMs` alongside a persisted `remainingMs = max(0L, targetElapsedMs - nowElapsedMs)` checkpoint written on every save/pause.
2. **Reboot Continuity & Deadline Re-Basing (`BOOT_COUNT` Reconciliation):**
   - On every save/pause (`ON_STOP`) and timer mutation, persist the checkpoint `(remainingMs, lastMonotonicMs, lastBootCount, lastWallUtcMs)` across Room (`remainingMs` + `targetElapsedMs`) and DataStore (`lastBootCount`, `lastMonotonicMs`, `lastWallUtcMs`).
   - On app resume (`ON_START`), read current `(nowElapsedMs, nowBootCount, nowWallUtcMs)`:
     - **Same Boot (`nowBootCount == lastBootCount && nowElapsedMs >= lastMonotonicMs`):** `deltaMs = nowElapsedMs - lastMonotonicMs` (100% immune to wall-clock tampering; persisted `targetElapsedMs` deadlines remain directly valid without re-anchoring).
     - **Device Rebooted (`nowBootCount != lastBootCount`) or Same-Boot Monotonic Anomaly (`nowBootCount == lastBootCount && nowElapsedMs < lastMonotonicMs`):** `elapsedRealtime()` resets to `0` (or regresses on rare OEM counter anomalies), so stale `targetElapsedMs` values MUST be re-based inside a single Room transaction:
       1. Compute bounded offline progress: on a true reboot (`nowBootCount != lastBootCount`), `offlineDeltaMs = (nowWallUtcMs - lastWallUtcMs).coerceIn(0L, 86_400_000L)` (capped at `24h` offline credit); on a rare same-boot monotonic anomaly (`nowBootCount == lastBootCount && nowElapsedMs < lastMonotonicMs`), apply the same `offlineDeltaMs = 0L` re-anchor fallback so anomalous regressions grant zero offline skip.
       2. Advance energy regen and active timers by `offlineDeltaMs`.
       3. **Re-anchor every persisted Room `targetElapsedMs` deadline** relative to the current boot's clock: `remainingMs = max(0L, remainingMs - offlineDeltaMs)` and `targetElapsedMs = nowElapsedMs + remainingMs`, then update `(lastMonotonicMs = nowElapsedMs, lastBootCount = nowBootCount, lastWallUtcMs = nowWallUtcMs)`.
     - **Backward Wall-Clock Edge Case (`nowWallUtcMs < lastWallUtcMs` on reboot):** If a reboot sees `nowWallUtcMs < lastWallUtcMs` (e.g., legitimate NITZ/timezone/NTP backward adjustment or clock rollback), clamp **only that reboot's** `offlineDeltaMs` to `0L` while still re-anchoring `targetElapsedMs = nowElapsedMs + remainingMs` and advancing `lastMonotonicMs` normally—**never freezing subsequent same-boot `SystemClock.elapsedRealtime()` monotonic ticking or regen**.
     - **Online Server Cross-Check:** On the **first online session** (and every subsequent online sync), cross-check `nowWallUtcMs`, `lastWallUtcMs`, and any accumulated offline `offlineDeltaMs` against signed server time / Play Integrity attestation (`lastVerifiedServerUtcMs`) to detect and neutralize offline-reboot forward clock-advance spoofing so spoofed progress cannot persist across online syncs.
3. **LiveOps Daily Reset & Event Integrity:** Daily Royal Decrees, 2/day Coin-to-Energy booster reset, and Weekend Silk Road Festival windows verify against server-signed UTC timestamps (Firebase Remote Config / lightweight `/time` endpoint) whenever online, falling back to monotonic accumulation while offline.

---

## 5. Phased Play Store Implementation Roadmap & QA Strategy

### 5.1 Four-Phase Engineering Roadmap

| Phase | Duration Target | Engineering Scope & Deliverables | Hard Exit Criteria (Definition of Done) |
|---|---|---|---|
| **Phase 1: Foundation, DI, Persistence & Localization Core** | Weeks 1–3 | • Update `applicationId`, `strings.xml` + `values-uz/strings.xml`, `themes.xml` splash, `proguard-rules.pro`<br>• Wire `kotlinx-serialization-json`, Hilt, Room (`v3` + `v2→v3` migration), DataStore, `MonotonicTimeProvider`, Navigation 3 (5 persistent destinations)<br>• Build `LocalizationRepository` (`assets/l10n/{en,uz}.json`, `U+02BB`/`U+02BC` enforcement, `LocalStrings`) & `CatalogRepository` (`assets/data/*.json`) | • `v2` prototype save migrates cleanly to Room `v3`<br>• Instant `UZ↔EN` switch updates all 5 Nav3 screens with zero Activity restart<br>• CI `validateL10nParity` & `lintUzbekOrthography` pass 100% |
| **Phase 2: Core Merge, Appliances, Orders & Anti-Deadlock** | Weeks 4–7 | • Split `GameEngine` into 8 pure engines (`BoardEngine`..`AntiDeadlockGuard`) on 7×7 grid (`49` tiles)<br>• Implement 6 generator chains (charge pools/cooldowns), passive auto-spawners, free `GeneratorWorkshopDrawer`, 5–45 slot `RoyalPantryModal`, and 5 multi-slot `Appliance` stations<br>• Implement `(i)` reverse-trace popover, strict `SERVE` gating (board + Pantry), Evidence Orders, Order Reroll, and Emergency Board Rescue | • 120+ JUnit domain tests pass<br>• 10,000-step randomized **Anti-Deadlock Fuzz Test** completes with 0 soft-locks<br>• Manual & automated verification that changing device wall-clock does not grant instant energy/cook skips |
| **Phase 3: Castle Restoration, Clue Board, Art & Audio Pipeline** | Weeks 8–11 | • Build `CastleWingRenderer` (`L0..L5` WebP + Lottie parallax) across all 5 Wings (15 Days, 90 Chore Book tasks)<br>• Build **collapsible 28% Style Picker drawer** with live preview & single checkmark<br>• Build `ClueBoardScreen`, 35 WebP 5-emotion portraits, `2048×2048` item atlases via Coil 3, Wing-filtered `RecipeAtlasScreen`, `SoundPoolManager`, `Media3` adaptive BGM, and tiered Haptics | • Zero `Canvas` placeholder art left from `ItemArt.kt` / `CharacterArt.kt` / `HarborSceneCanvas.kt`<br>• Base AAB `<= 65 MB`, active bitmap heap `<= 96 MB`, `< 16.6 ms` P95 frame time during drag-merge on mid-tier Android (`Snapdragon 680` / API 26+) |
| **Phase 4: Economy, LiveOps, Monetization & Play Store Hardening** | Weeks 12–15 | • Wire `RoyalShopScreen`, Play Billing v7 + Play Integrity server verification, capped RV mediation (`<= 8/day`, zero forced interstitials)<br>• Implement Day-1 LiveOps (`Daily Royal Decrees`, `Banquet Streak`, `Weekend Silk Road Festival`, 81-card `Royal Chronicle Album`, `Royal Pass`)<br>• Wire Firebase Analytics/Crashlytics, WorkManager reminders, R8 release builds, and Play Console compliance | • Closed beta soak (D1/D7 economy curve check, crash-free `>= 99.7%`)<br>• Roborazzi UZ/EN screenshot tests (`360 dp`, `1.3x` fontScale) pass with zero clipping<br>• Play Store internal → closed → 10%→100% staged rollout checklist green |

### 5.2 Commercial QA & Automated Verification Strategy
1. **Pure Domain Unit Suite (`src/test`):**
   - Deterministically tests every merge rule, 1-hit/2-hit crate cracking, 90s bubble expiry, generator charge exhaustion, appliance recipe matching, Board+Pantry order consumption, XP `round(100 * level^1.25)`, capped daily Coin→Energy, and `V2ToV3Migration`.
2. **10,000-Step Anti-Deadlock Soak / Fuzz Harness (`AntiDeadlockFuzzTest`):**
   - Simulates 10,000 random valid player actions (spawn, merge, cook, stash, sell, reroll, fulfill) across Wings 1–5 starting from Day 1, asserting after *every* step that either a merge exists, a sellable item exists, an order is deliverable, or `AntiDeadlockGuard` unlocks up to `2` temporary grace buffer slots in Season 1 (scaling dynamically up to `3` if a `Lv3+` cobweb appears in future seasons) plus free Pantry swaps—proving zero mathematical soft-locks.
3. **Bilingual & Responsive UI Screenshot Suite (Roborazzi / Paparazzi):**
   - Snapshots all 5 primary screens + modals (`StylePickerDrawer`, `RoyalPantryModal`, `GeneratorWorkshopDrawer`, `ReverseTracePopover`, `StoryCutsceneOverlay`) at `360×780 dp` (`mdpi`) and `412×915 dp` (`xxhdpi`) in both `en` (`1.0x`) and `uz-Latn` (`1.0x` and `1.3x` font scale), asserting zero overlap and zero clipped labels.
4. **Instrumented & Benchmark Tests (`src/androidTest` + `:benchmark`):**
   - Real touch drag-and-drop gestures across 7×7 grid, live `UZ ↔ EN` mid-modal switching (`EchoesManorLocaleSwitchTest`), lifecycle background/foreground BGM pause & monotonic timer preservation, and Macrobenchmark cold-start (`< 1.8s` TTID) + scroll/drag frame timing (`JankStats`).

### 5.3 Google Play Console Release Checklist
- [ ] **Package & Signing:** Studio `applicationId` (`uz.digitalcyber.echoesmanor`) finalized; Play App Signing enabled; upload key secured outside repository.
- [ ] **SDK & Build:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, R8 `isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-rules.pro` keeping `@Serializable`, Room, Hilt, Billing, and Lottie models; mapping file (`mapping.txt`) uploaded to Play Console & Crashlytics.
- [ ] **Store & Policy Compliance:** Play Billing v7 `acknowledgePurchase`/`consumeAsync` server-verified; IAP probability disclosures for Royal Chronicle Card Album packs; Data Safety form matching Firebase + Ad Mediation SDKs; IARC age rating (`PEGI 3 / Everyone` mild mystery); localized `en-US` and `uz` store listings, screenshots, and privacy policy URL.
- [ ] **Staged Rollout:** Internal Track → Closed Beta (Uzbekistan + English cohort, 14-day D1/D7 retention & crash validation) → Production 10% → 25% → 50% → 100%.
