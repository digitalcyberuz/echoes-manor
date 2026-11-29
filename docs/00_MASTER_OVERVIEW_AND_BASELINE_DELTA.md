# 00 — Master Overview & Baseline Upgrade Delta Matrix
**Product:** *Echoes Manor: Royal Hearth & Mystery* (`uz-Latn`: *Echoes Manor: Qirollik Oshxonasi va Sirlar*)  
**Document Role:** Executive Product Vision, Core/Meta Loop Synthesis, and Point-by-Point Upgrade Matrix against the `c:\files\bullshit` prototype and prior `implementation_plan.md` + mockups.

---

## 1. Executive Product Vision & Play Store Positioning

### 1.1 High-Concept Pitch
**Echoes Manor: Royal Hearth & Mystery** is a commercial-grade hybrid-casual mobile game for Android (Google Play Store) that fuses:
- **Culinary & Crafting Merge Depth (*Merge Cooking*)**: A dual-layer **7×7 (49-tile)** merge-2 board where players tap **6 tiered primary generators** (`Lv1–Lv6`, charge pools + cooldowns) and **passive orchard auto-spawners** to gather Silk Road & royal ingredients, merge them upward, and process multi-ingredient dishes and artisan crafts inside **5 upgradeable Royal Kitchen & Workshop Appliances** (*Copper Skillet*, *Stone Hearth Oven*, *Royal Samovar*, *Marble Mortar & Mixer*, *Grand Kazan*) featuring 2–4 slots, monotonic offline-safe timers, `(i)` reverse-trace lookups, and appliance-in-pantry storage.
- **Episodic Mystery, Character Drama & Castle Restoration (*Gossip Harbor* / *Happibits*)**: Players step into the boots of **Prince Timur** (26), returning after 7 years of exile when his grandfather, **Lord Sovereign Rustam** (74), mysteriously vanishes. To stop **Lord Iskandar**'s suspicious Crown Foreclosure, Timur must reopen the royal kitchens of **Qal'a-i-Noor (Echoes Manor)**, serve traveling guilds and nobles, trade **Royal Evidence Orders** with **Magistrate Kamila** and **Archivist Nigora**, connect forensic pins on the **Mystery Clue Board**, and restore **5 Castle Wings across 15 Days (90 Chore Book tasks)** with 3-style in-place architectural reveals.

### 1.2 Target Audience & Play Store Positioning
| Segment | Player Profile | Core Motivation & Hook |
|---|---|---|
| **Primary: Narrative Merge Veterans** | Ages 24–48, predominantly mobile hybrid-casual players of *Gossip Harbor*, *Merge Mansion*, *Travel Town* | Cliffhanger-driven mystery ("Who burned the banquet hall and took Grandfather Rustam?"), tactile restoration before/after reveals, tight energy & board-space optimization |
| **Secondary: Culinary Crafting Enthusiasts** | Ages 18–42, fans of *Merge Cooking*, *Cooking Diary*, *Good Pizza, Great Pizza* | Multi-slot cooking appliances, recipe discovery (`Gourmet Royal Atlas`), authentic dishes (*Tashkent Royal Plov*, *Samsa*, *Pistachio Baklava*, *Pomegranate Sherbet*) |
| **Regional Flagship: Bilingual UZ / EN Market** | Uzbekistan & Central Asian Android users + global English diaspora | Native-quality **Uzbek Latin (`uz-Latn`)** and **English (`en`)** with zero-restart in-app switching, culturally resonant Timurid/Silk Road hearth heritage, and low-end/mid-range Android optimization (`minSdk 26`, WebP atlases) |

### 1.3 Target Commercial KPIs (Play Store Soft-Launch Benchmarks)
| Metric | Target Range (Soft Launch → Global) | Architectural Driver in This GDD |
|---|---|---|
| **Day 1 Retention (D1)** | **42% – 48%** | Fast FTUE (< 90s to first merge, first appliance cook, first restoration reveal, and Day 1 Cliffhanger), zero deadlocks, generous Day 1 energy via level-ups |
| **Day 7 Retention (D7)** | **18% – 23%** | 5-Wing mystery escalation (Banquet Fire in Wing 2, Blighted Roots in Wing 3), Day-1 LiveOps (*Daily Royal Decrees*, *Banquet Streak*, *Royal Chronicle Card Album*) |
| **Day 30 Retention (D30)** | **7.5% – 10.5%** | 15-day Season 1 arc (`90` tasks, `180 ⭐ earned / 178 ⭐ spent` [`30 + 34 + 34 + 36 + 44`], leaving `+2 ⭐` from Day 15's Completion Chest as Season 2 Northern Towers starter carry-over), 81-card Album chase, Weekend Silk Road Festivals, Season 2 Royal Towers hook |
| **Sessions / Day & Avg Length** | **3.5 – 5.0 sessions/day**, **11 – 16 min/session** | `100` base Energy (`130` max at Lv16) regenerating `1 ⚡ / 120s` (200-minute full refill) + appliance timers (`5s–120s`) |
| **Crash-Free Sessions** | **≥ 99.7%** | Pure state reducers, `kotlinx.serialization` + DataStore/Room atomic persistence, lifecycle-safe `SoundPool` & monotonic `elapsedRealtime` clocks |
| **ARPDAU / Hybrid Mix** | **$0.14 – $0.24 ARPDAU** | ~60% Segmented Starter/Progress/Event Bundles, ~20% Royal Pass, ~12% Direct Gems, ~8% Capped Opt-In RV (max 8/day; **0 forced interstitials**) |

---

## 2. High-Level Core & Meta Loop Synthesis

```mermaid
flowchart TB
    subgraph CORE["CORE LOOP (7x7 Board & Royal Kitchen — Seconds to Minutes)"]
        E["Energy Pool<br/>100–130 ⚡ (1 ⚡ / 120s)"] --> GEN["6 Primary Generators (Lv1–Lv6)<br/>Charge Pools + Cooldowns"]
        PASS["Passive Auto-Spawners<br/>(Orchard Planter / Herb Box)"] --> BOARD
        GEN --> BOARD["7x7 Merge Board (49 Tiles)<br/>Merge-2, Crates, Cobwebs, 90s Bubbles"]
        BOARD <--> PANTRY["Royal Pantry (5–45 Slots)<br/>+ Free Generator Workshop Drawer"]
        BOARD --> APP["5 Royal Kitchen Appliances<br/>(2–4 Slots, Lv1–Lv3, Monotonic Timers)"]
        APP --> BOARD
        BOARD --> ORDERS["3–4 Active Order Slots<br/>(Standard Noble/Guild + Evidence Orders)"]
        PANTRY -.->|"canFulfillOrder checks<br/>Board + Pantry"| ORDERS
    end

    subgraph META["META LOOP (Castle Restoration & Mystery — Minutes to Weeks)"]
        ORDERS -->|"Royal Crowns (🪙) + XP"| CHORE["Chore Book (15 Days / 90 Tasks)<br/>Repair, 3-Style Decor, Story Beats"]
        ORDERS -->|"Evidence Orders → Clues + ⭐"| CLUE["Mystery Clue Board<br/>Forensic Pins & Suspect Deductions"]
        CHORE -->|"Milestones + Wing Reveals"| STARS["Heirloom Stars (⭐)<br/>180 ⭐ Earned / 178 ⭐ Spent<br/>(+2 ⭐ Day 15 Chest Season 2 Carry-Over)"]
        STARS --> WINGS["5 Castle Wings Unlocked<br/>28% Collapsible Style Drawer + Scene Reveal"]
        WINGS -->|"New Generators, Appliances & Cast"| CORE
        CLUE -->|"Narrative Revelations & Affinity"| CHORE
    end

    subgraph LIVEOPS["DAY-1 LIVEOPS & RETENTION LAYER"]
        ORDERS --> STREAK["Banquet Streak Multiplier"]
        CHORE --> DECREE["Daily Royal Decrees (5 Quests/Day)"]
        ORDERS --> ALBUM["Royal Chronicle Card Album (9x9 = 81 Cards)"]
        DECREE --> PASS_TRACK["30-Day Royal Pass + Weekend Festivals"]
        ALBUM -->|"Jackpot ⚡ / 💎 / Chests"| CORE
        PASS_TRACK -->|"Boosters, Gems, Cosmetics"| CORE
    end
```

### Loop Synchronization Guarantees
1. **Board-to-Meta Tight Coupling**: Every merge feeds either an active **Order** (`🪙` / `⭐` / Clues) or a **Mergeable Resource Chain** (`Coin Pouch Lv1–Lv5`, `Energy Flask Lv1–Lv4`, `Sapphire Gem Cluster Lv1–Lv4`), eliminating dead taps.
2. **Appliance-to-Space Relief**: Loading 2–4 raw ingredients into an appliance frees board tiles immediately, and stashing a loaded or idle appliance into the **Royal Pantry** protects board liquidity during peak merges.
3. **Dual Order Cadence**: Standard **Noble/Guild Orders** supply **Royal Crowns (`🪙`)** to clear Chore Book steps continuously, while **Evidence Orders** from Magistrate Kamila & Archivist Nigora award **Forensic Clues** and **Heirloom Stars (`⭐`)** required for Wing Unlocks and Grand Reveal Ceremonies.

---

## 3. Point-by-Point Baseline Upgrade Delta Matrix

This matrix explicitly documents every upgrade from **(A) Current Prototype (`c:\files\bullshit`)** and **(B) Prior `implementation_plan.md` + 3 Mockups** to **(C) Commercial Architecture (`docs/01`–`docs/06`)**.

### 3.1 Pillar 1 — Story, Setting, Cast & Episodic Mystery

| Dimension | (A) Current Prototype (`c:\files\bullshit`) | (B) Prior `implementation_plan.md` + 3 Mockups | (C) Commercial Architecture (`docs/01`) |
|---|---|---|---|
| **Core Premise & Setting** | Coastal bistro arson plot (*Echoes Harbor*): Lina rebuilds Aunt Evelyn's cafe (`GameCatalog.kt:451-824`), conflicting with `settings.gradle.kts` (`Echoes Manor`) | Copies *Merge Cooking* World Tour (`Chef Lea` in `New York → Tokyo → Bangkok → Paris` restaurants; `implementation_plan.md:1-3, 28`) | **Echoes Manor (Qal'a-i-Noor)**: Estranged **Prince Timur** (26) returns after 7 years to restore his missing grandfather **Rustam**'s ancestral hill-castle under threat of Crown Foreclosure |
| **Cast Depth** | 4 characters (`lina`, `sam`, `marco`, `clara`) with flat avatars (`CharacterArt.kt:30-36`); `GameCatalog.kt:872` reuses `lina` avatar for `"Guest Maya"` | `Chef Lea` + unnamed modern restaurant diners (`mockup_1`, `mockup_2`); zero character bios, secrets, or relationships | **7 named characters** (*Prince Timur*, *Master Steward Farhod*, *Lady Yasmin*, *Lord Iskandar*, *Archivist Nigora*, *Chef Davron*, *Magistrate Kamila*) with motives, 5-emotion portraits, affinity states, and a 7×7 relationship matrix |
| **Episodic Structure** | 4 shallow chapters, **12 linear tasks**, **14 total dialogue lines** (`GameCatalog.kt:451-824`), no cliffhangers | No story chapters or dialogue system; Mockup 2 has 1 static line (`"Let's make this waterfront terrace sparkle!"`) | **Season 1: 5 Castle Wings, 15 Days, 90 explicit Chore Book tasks** (6 tasks/Day) with opening hooks, mid-day reveals, and serialized end-of-day cliffhangers leading into Season 2 |
| **Mystery & Player Agency** | Linear task completion; zero clues, zero suspect tracking, zero dialogue choices | None | **Mystery Clue Board** with forensic artifacts (`clue_seal`, `clue_ash`, `clue_soil`, etc.), **Evidence Orders**, suspect-to-clue pin connections, and periodic dialogue choices affecting affinity & flavor dialogue |
| **Renovation Choice Quality** | 7 tasks pick 1 of 3 color-pair `StyleOption`s (`DecorStylePickerDialog`) on a 172.dp Canvas strip | Mockup 2 shows a pre-renovated, diner-filled terrace *before* tapping `Renovate (3 Stars)` and marks 2 styles checked simultaneously | True **Ruined → Cleared → Restored** progression across all 5 Wings; 3 distinct architectural themes per Wing previewed live via a collapsible 28% bottom drawer |

---

### 3.2 Pillar 2 — Core Merge, Culinary & Meta Mechanics

| Dimension | (A) Current Prototype (`c:\files\bullshit`) | (B) Prior `implementation_plan.md` + 3 Mockups | (C) Commercial Architecture (`docs/02`) |
|---|---|---|---|
| **Board Size & Obstacles** | **7×6 (42 tiles)** (`GameModels.kt:141-143`); 5 sealed crates, 6 cobwebs, non-expiring gem bubbles (`GameCatalog.kt:924-953`) | **7×7 grid** in Mockup 1, but zero cobwebs, zero primary generators visible, static cardboard boxes, and contradictory bubble types | **7×7 (49 tiles)** with 1-hit & 2-hit **Sealed Crates**, **Cobwebbed Tiles**, and **90-second Timed Gem Bubbles** (22% on Lv4+ merges; unlock with Gems or auto-pop to `Coin Pouch Lv1`) |
| **Generators & Spawners** | 3 static `Lv1–Lv2` generators (`gen_coffee`, `gen_seafood`, `gen_decor`); unlimited taps (no charge pools or cooldowns) | Zero primary generator mechanics specified in `implementation_plan.md` or shown in Mockup 1 | **6 Primary Generator Chains (`Lv1–Lv6`)** with charge pools + recharge cooldowns (`gen_pantry`, `gen_tea`, `gen_orchard`, `gen_hearth`, `gen_tableware`, `gen_cellar`) + **Passive Auto-Spawners** (Orchard Planter, Window Herb Box) |
| **Culinary Appliances** | None (`GameEngine.kt` has zero cooking/crafting mechanics) | 4 static board tiles (`Frying Pan`, `Oven`, `Blender`, `Shaker`) with rigid 2 slots, `5–15s` `System.currentTimeMillis()` timers, contradictory 2-vs-3 ingredient recipes in Mockup 3 | **5 Upgradeable Royal Stations (`Lv1–Lv3`)**: *Copper Skillet*, *Stone Hearth Oven*, *Royal Samovar*, *Marble Mortar & Mixer*, *Grand Kazan* — 2–4 slots, monotonic `elapsedRealtime` timers, `(i)` reverse-trace lookup, storable in Pantry |
| **Item Depth** | **38 items** across 3 ingredient chains + rewards (`GameCatalog.kt:4-443`) | Unspecified full item catalog; Mockup 3 lists ~10 ad-hoc dishes | **145 ItemDefs** (`86` craftable/dish/reward items + `59` producer/spawner/appliance tiers) across 6 ingredient chains, 1 alchemy chain, multi-tier processed culinary dishes, artisan crafts, and 4 mergeable reward chains (`Coin`, `Energy`, `Gem`, `Chest`) |
| **Storage & Pantry** | 6-slot `BackpackDialog` (`GameModels.kt:144`); **invisible to `canFulfillOrder`** (`GameEngine.kt:408-422`); generators cannot be stored | `Storage Backpack [3]` button in Mockup 1 nav bar with no capacity, unlock cost, or generator-part drawer rules | **Royal Pantry** (5 free slots, expandable to **45 slots** via Gems) checked by `canFulfillOrder` alongside board tiles + **free Generator Workshop Drawer (*Generator Ustaxonasi*)** dedicated to Lv1–Lv2 unmerged generator parts |
| **Anti-Deadlock Safeguards** | None (no board-full rescue, no order feasibility check against appliances, no order reroll) | None (4 permanent appliances + generators on 7×7 without sell/reroll risks permanent soft-lock) | **4-Tier Anti-Deadlock Guarantee**: (1) Sell/Recycle all non-generator unlocked items; (2) Order Feasibility Validator checking unlocked chains/appliances; (3) Order Reroll (1 free/day + Gem/RV); (4) Emergency Grace Buffer Slot on 49/49 lock |

---

### 3.3 Pillar 3 — Economy, Balance, Pacing & Monetization

| Dimension | (A) Current Prototype (`c:\files\bullshit`) | (B) Prior `implementation_plan.md` + 3 Mockups | (C) Commercial Architecture (`docs/03`) |
|---|---|---|---|
| **Energy System** | `maxEnergy = 60`, `1 ⚡ / 20s` (`GameModels.kt:146-148`, `GameViewModel.kt:24-33`); coin purchase uncapped above `maxEnergy` (`GameEngine.kt:471`) | Mockup 1 shows `48/60`; Mockup 2 shows `45/50` (contradictory); no regen rate or refill pricing in `implementation_plan.md` | **Base Cap `100 ⚡`** (+2/level up to **`130 ⚡`** at Lv16), `1 ⚡ / 120s` (200-min refill); capped Coin booster (`50 🪙 → +25 ⚡`, max 2/day, blocked if `energy >= maxEnergy`); escalating Gem refill (`10/20/40/80 💎`) |
| **Currency Integrity & Sinks** | Coins have only 1 sink (`buyEnergyWithCoins`), causing runaway inflation that makes `buyEnergyWithGems` **unreachable whenever `coins >= 25`** (`GameEngine.kt:467-469`) | Coins & Stars shown in Mockup 1/2 with inconsistent icons (`C` vs. star coin; duplicate `5 5` stars) and zero spending math | Clear separation: **Royal Crowns (`🪙`)** fund all 90 Chore Book tasks + capped Energy boost; **Heirloom Stars (`⭐`)** fund Wing Unlocks & Grand Reveals (**180 ⭐ earned / 178 ⭐ spent** across Wings 1–5 [`30 + 34 + 34 + 36 + 44`], leaving **+2 ⭐ from Day 15's Completion Chest** as Season 2 Northern Towers starter carry-over); **Sapphire Gems (`💎`)** fund Bubbles, Pantry slots (50–120+ 💎), Cooldown Skips, Instant Cook, Rerolls, Shop |
| **Player XP & Leveling** | Linear `1 + xp/30` (`GameEngine.kt:244`); **zero gameplay effect** | Mockup 2 shows level `12` badge; zero progression formula or rewards | `100 * level^1.25` XP curve; every level increases Max Energy (+2 up to Lv16), refills Energy to cap, and awards a **Royal Level Chest** (`💎`, `⚡`, Card Pack) |
| **Mergeable Pickups** | Fixed-tap `coin_1..4`, `energy_1..3`, `gem_1..3`, `star_1..2` | Only 1 static diamond bubble in Mockup 1 | Super-linear mergeable pickups: Coin Pouches (`2, 6, 15, 38, 95 🪙`), Energy Flasks (`2, 6, 18, 50 ⚡`), Gem Clusters (`1, 3, 8, 22 💎`) incentivizing board-space patience |
| **LiveOps & Monetization** | **Zero** Shop UI, **zero** Play Billing/IAP, **zero** RV ads, **zero** daily quests/events/albums | **Zero** LiveOps, Shop, or monetization spec in `implementation_plan.md` or mockups | **Day-1 LiveOps**: *Daily Royal Decrees* (5 quests/day), *Banquet Streak*, *Weekend Silk Road Festival*, *Royal Chronicle Card Album* (9×9 = 81 cards), *30-Day Royal Pass*; **Ethical Hybrid Monetization** (~60% Segmented Bundles, ~20% Royal Pass, ~12% Gem Packs, ~8% capped RV ≤ 8/day, **0 forced interstitials**) |

---

### 3.4 Pillar 4 — Visual, UI/UX & Audio Direction

| Dimension | (A) Current Prototype (`c:\files\bullshit`) | (B) Prior `implementation_plan.md` + 3 Mockups | (C) Commercial Architecture (`docs/04`) |
|---|---|---|---|
| **HUD Consistency** | 3-tab `Scaffold` + clean HUD (`EchoesManorApp.kt`), using Unicode emojis (`⚡`, `🪙`, `💎`, `⭐`) and light-only Material theme | Mockup 1 vs. Mockup 2 conflict on energy cap (`60` vs. `50`), gem color (blue vs. purple), coin emblem (`C` vs. star), and duplicate star text; Mockup 2 deletes all navigation | **Single Unified Top HUD** across all screens: `Level Ring` \| `Energy (X/100+)` \| `Royal Crowns` \| `Sapphire Gems` \| `Heirloom Stars` \| `UZ/EN Pill` \| `Settings`; 5-destination Bottom Navigation Bar (`Board`, `Castle`, `Recipes`, `Clues`, `Shop`) |
| **Interactive Affordances** | `canFulfillOrder` gates serve button (`MergeBoardScreen.kt`), but ignores backpack | Mockup 1 lights all 3 `SERVE` pills bright green while 0 requested dishes are on board; Mockup 3 shows unexplained 75% progress rings inside a static Atlas | Strict **3-State `SERVE` Gating** (Disabled Muted Slate / Partial Progress Ring / Active Emerald Pulse **only** when Board + Pantry contain all required items); unobstructed portrait framing; `(i)` trace modal |
| **Art Pipeline & Castle View** | 100% procedural Compose `Canvas` (`ItemArt.kt`, `CharacterArt.kt`, `HarborSceneCanvas.kt`, 172.dp strip) | Unpacked `drawable-nodpi/*.png` dumps (`implementation_plan.md:37`) risking APK/RAM bloat; Mockup 2 hides 42% of screen under style sheet | **Layered WebP + Vector Asset Pipeline** (multi-layer Castle Wing diorama with Ruined/Cleared/Restored states + 3-theme parallax overlays, 5-emotion character busts, Lottie/particle merge bursts); **28% collapsible bottom style drawer** |
| **Audio & Haptics** | `SoundEffects.kt`: raw sine-wave PCM generated on daemon `Thread` + `Thread.sleep` (3 chimes, no music) | No audio or haptic specification at all | **`SoundPool` Low-Latency SFX Bank** (13 SFX channels with pitched merge/cook/clue/celebration cues) + **Adaptive Media3/Ogg BGM** (Castle Courtyard vs. Hearth Kitchen stems) + distinct `HapticFeedback` signatures |

---

### 3.5 Cross-Cutting Pillars — Bilingual UZ/EN & Technical Architecture

| Dimension | (A) Current Prototype (`c:\files\bullshit`) | (B) Prior `implementation_plan.md` + 3 Mockups | (C) Commercial Architecture (`docs/05` & `docs/06`) |
|---|---|---|---|
| **Bilingual Localization (`uz-Latn` / `en`)** | Inline `LocalizedText(uz, en)` hardcoded in `GameCatalog.kt`/`GameEngine.kt`; zero `values-uz/`, zero pluralization, zero font glyph spec | `implementation_plan.md` written only in informal Uzbek; Mockups 1–3 only in English with tight fixed pills that clip under Uzbek expansion | Zero-restart `UZ ↔ EN` toggle (`StateFlow` + `AppCompatDelegate`), externalized `assets/l10n/{uz,en}.json` + `values-uz/strings.xml`, verified `Oʻ`/`Gʻ` (`U+02BB`) font stack, **+35–40% UI expansion budgets**, ICU plurals, automated CI parity checks |
| **Architecture & Persistence** | Monolithic `GameCatalog` (980 LOC) & `GameEngine` (614 LOC); brittle `GameStateCodec` v2 (`:;\|,` text splits missing `:`/`,` escaping) in `SharedPreferences`; unused `nav3` & missing `kotlinx-serialization-json` | Proposes adding `ApplianceEngine` fields into monolithic `GameModels`/`GameEngine` using tamperable `System.currentTimeMillis()` | Multi-module/layered clean architecture (`BoardEngine`, `ProducerEngine`, `ApplianceEngine`, `OrderEngine`, `EconomyEngine`, `StoryEngine`, `ClueEngine`), `kotlinx.serialization` JSON + **DataStore/Room (`v2 → v3` migration)**, `elapsedRealtime` monotonic timers, Navigation 3 routes, Play Billing/Firebase/CI readiness |

---

## 4. Document Navigation & Cross-Reference Index

| Area | Document | Primary Owner |
|---|---|---|
| **1. Narrative, Cast & Mystery Arcs** | [`01_NARRATIVE_CAST_AND_MYSTERY_ARCS.md`](01_NARRATIVE_CAST_AND_MYSTERY_ARCS.md) | Lore, 7 Cast Dossiers, 5 Wings / 15 Days / 90 Chore Book Tasks, Clue Board, Bilingual Dialogue |
| **2. Core Merge, Culinary & Meta Mechanics** | [`02_CORE_MERGE_CULINARY_AND_META_MECHANICS.md`](02_CORE_MERGE_CULINARY_AND_META_MECHANICS.md) | 7×7 Grid, 6 Generators, 5 Appliances, Recipes, Pantry/Workshop Drawer, 4-Tier Anti-Deadlock |
| **3. Economy, Pacing & Monetization** | [`03_ECONOMY_PACING_AND_MONETIZATION_MODEL.md`](03_ECONOMY_PACING_AND_MONETIZATION_MODEL.md) | Currencies (`⚡`,`🪙`,`💎`,`⭐`, XP), Sinks/Sources, Session Pacing, Day-1 LiveOps, Hybrid IAP/RV |
| **4. Visual, UI/UX & Audio Direction** | [`04_VISUAL_UIUX_AND_AUDIO_DIRECTION.md`](04_VISUAL_UIUX_AND_AUDIO_DIRECTION.md) | Timurid-Royal Palette, Unified HUD, Collapsible Style Drawer, WebP/Lottie Pipeline, Audio/Haptics |
| **5. Bilingual Localization (`uz-Latn` / `en`)** | [`05_BILINGUAL_LOCALIZATION_ARCHITECTURE_UZ_EN.md`](05_BILINGUAL_LOCALIZATION_ARCHITECTURE_UZ_EN.md) | `uz-Latn` Typography, JSON/XML Hybrid Store, Instant Switcher, Expansion Rules, Culinary Glossary |
| **6. Technical Architecture & Roadmap** | [`06_TECHNICAL_ARCHITECTURE_AND_ROADMAP.md`](06_TECHNICAL_ARCHITECTURE_AND_ROADMAP.md) | Codebase Refactor Plan, `v2→v3` Migration, Navigation 3, Offline Security, Play Store QA Milestones |
