# 04 — Visual, UI/UX, and Audio Direction: *Echoes Manor*

**Document Scope:** Area 4 of the Commercial GDD & Technical Architecture Plan  
**Canonical Product Identity:** **Echoes Manor** (*EN:* Royal Hearth & Mystery | *UZ:* Echoes Manor: Qirollik Oshxonasi va Sirlar)  
**Baseline Replaced:**
- Prototype procedural Compose `Canvas` art (`ItemArt.kt`, `CharacterArt.kt`, `HarborSceneCanvas.kt`), Unicode emoji UI (`EchoesManorApp.kt`, `MergeBoardScreen.kt`), light-only Material tokens (`Color.kt`, `Theme.kt`, `Type.kt`), and raw sine-wave `AudioTrack` synthesis (`SoundEffects.kt`).
- Prior `implementation_plan.md` (raw `drawable-nodpi/` multi-city dumps, `Chef Lea` modern café aesthetic) and the 3 inconsistent concept mockups (`mockup_1_kitchen_merge_1795960544990.jpg`, `mockup_2_restaurant_renovation_1795960522501.jpg`, `mockup_3_recipes_and_appliances_1795960526751.jpg`).

---

## 1. Art & Visual Direction: *Warm Storybook Royal Realism (Illustrated 2.5D)*

### 1.1 Aesthetic Pillar & Differentiation
*Echoes Manor* fuses the tactile, appetizing food readability of *Merge Cooking* with the dramatic architectural warmth and mystery atmosphere of *Gossip Harbor*, anchored in **Silk Road–inspired Royal Citadel architecture** (carved walnut beams, aged limestone masonry, burnished Samarkand-style copperware, glazed turquoise/emerald tilework, and warm hearth lighting).

| Visual Dimension | Prototype Baseline (`app/src`) | Prior Mockups (`1–3`) | Target Direction (*Echoes Manor*) |
|---|---|---|---|
| **Rendering Style** | Flat Compose `Canvas` primitives (`drawCircle`, `drawRoundRect`) + system emojis | Generic flat modern café AI renders; mismatched clip-art stickers | **Illustrated 2.5D Storybook Realism**: hand-painted WebP sprites with subtle warm rim-light, soft contact shadows, and crisp dark-umber ink outlines (`#2C1E16`) for 48 dp board legibility |
| **World Tone** | Coastal bistro pier (`HarborSceneCanvas.kt:90-141`) | Sunny tropical beach boardwalk (`mockup_2`) | **Grandfather Rustam's Ancestral Citadel**: weathered honey limestone, overgrown pomegranate vines, candlelit arched windows, copper hearths |
| **Color & Contrast** | Light-only warm paper (`#F8F3E8`, `#FFFFFDF8`) with low-contrast muted borders | Saturated neon-green buttons clashing with beige grids | **Tiered Material Luminance**: quiet parchment/stone backgrounds (`#F4ECE0` / `#E9DEC9`) framing vibrant, high-chroma culinary items and clear emerald action states |
| **Character Presence** | 42 dp geometric circle heads (`CharacterArt.kt:25-114`), neutral smile only | Static `Chef Lea` + generic unnamed modern patrons | **7 Named Cast Portraits** with **5 Emotion States** each (`Neutral`, `Happy`, `Suspicious`, `Shocked`, `Sad`), framed in heraldic medallions |

### 1.2 Master Color System (Replacing `ui/theme/Color.kt`)
All UI surfaces, board tiles, culinary items, and castle scenes pull from a single calibrated token system designed for WCAG AA text contrast (`>= 4.5:1`) and instant color-blind-safe state distinction (paired with icons/shape cues).

| Token Group | Token Name | Hex | Role & Usage |
|---|---|---|---|
| **World Neutrals** | `StoneIvory` | `#F6EFE3` | Primary screen canvas, parchment sheet surface (replaces `CreamBackground #F8F3E8`) |
| | `AgedParchment` | `#EADBC4` | Secondary cards, Chore Book rows, Recipe Atlas frames (replaces `SandSurface #EFE5D2`) |
| | `ElevatedVellum` | `#FFFDF8` | Modal sheets, dialogue panels, active order cards (replaces `IvorySurface`) |
| | `WalnutTimber` | `#5B3B26` | 7×7 merge board outer carved frame & drawer headers (replaces `BoardWoodFrame #6B4C35`) |
| | `OakInlay` | `#7E563B` | Inner board bevel & shadow trough (replaces `BoardWoodInner #8C6648`) |
| | `TileAlabaster` | `#EFE2CC` | Even checker tile background (`(row + col) % 2 == 0`) |
| | `TileSandstone` | `#E3D1B4` | Odd checker tile background (`(row + col) % 2 == 1`) |
| **Royal Accents** | `BurnishedCopper` | `#B85D34` | Kitchen appliances, skillet rims, sell/recycle confirmation accents, warmth highlights |
| | `RoyalGold` | `#D99B26` | Heirloom Stars, Crown/Coin rims, level-up frames, merge burst particles |
| | `EmeraldCourtyard` | `#237A4B` | Active `SERVE` / `Taqdim et!` CTA, fulfilled order checkmark badges, active style ring |
| | `SapphireGem` | `#1F82D6` | Hard currency (`💎`), bubble unlock badges, cooldown-skip buttons (fixes Mockup 2 purple-gem drift) |
| | `BoltAzure` | `#2B90E8` | Energy (`⚡`) fills, stamina refill buttons, generator active lightning badge |
| | `TwilightMysteryIndigo` | `#262D4A` | Clue Board backdrop, night-scene sky gradients, mystery dossier headers, locked fog overlays |
| **Typography & Semantic** | `EspressoInk` | `#231B15` | Primary headings, item counts, dialogue copy (`15.2:1` contrast on `StoneIvory`) |
| | `UmberMuted` | `#635447` | Subtitles, flavor text, timestamps (`5.9:1` contrast on `StoneIvory`) |
| | `CrimsonAlert` | `#C93B3B` | Notification badges, low-energy warnings, foreclosure countdowns |
| | `PlumHeirloom` | `#6F4796` | Heirloom Star badge container & Season 1 clue-pin highlights |

### 1.3 Lighting & Material Rules
1. **Unified Key Light (Top-Left 35°):** Every board item, appliance, crate, and character bust shares a consistent top-left warm key light (`#FFF4D6`) and soft bottom-right contact shadow (`#3B2516` at 24% alpha) so dragged items and docked tiles sit inside the same physical space.
2. **Board Readability First:** Board checker tiles stay matte (`TileAlabaster` / `TileSandstone`) with low saturation so high-saturation food/spice items and glowing generator/appliance rings pop at thumbnail scale (`44–48 dp` on a 360 dp wide phone).
3. **Atmospheric Mystery Contrast:** While the Merge Board and Restored Wings use warm sunlit/hearth tones, the **Clue Board** and un-restored castle wings shift toward `TwilightMysteryIndigo` (`#262D4A`) desaturated slate until restored, amplifying the emotional reward of every repair.

### 1.4 Typography Pairing (Fixing `ui/theme/Type.kt` & Uzbek Glyph Support)
The prototype (`Type.kt:10-20`) uses `FontFamily.Default` (Roboto) with only `bodyLarge` defined. *Echoes Manor* bundles two verified open-license font families in `app/src/main/res/font/` with explicit coverage for **Latin Extended-A/B + Spacing Modifier Letters (`U+02BB` ʻ and `U+02BC` ʼ)**:

| Role | Bundled Font Family | Weights | Usage |
|---|---|---|---|
| **Display & Royal Headers** | **Fraunces** (or **Lora** SemiBold/Bold) | `600`, `700` | Castle Wing titles, Chore Book chapter headers, Recipe Atlas banner, Clue Board evidence stamps, Dialogue speaker names |
| **UI, HUD, Body & Numerals** | **Plus Jakarta Sans** (or **Nunito**) | `500`, `600`, `700`, `800` | Top HUD counters (using `fontFeatureSettings = "tnum"` tabular numerals so `99 → 100` never jitters), `SERVE` buttons, inspector descriptions, item level tags, dialogue body |

**Mandatory Glyph Gate:** Before asset lock, both fonts are verified against the exact Uzbek test string `"Oʻzbekcha Gʻazna — Shoh qozoni, taʼmir, moʻjiza"` ensuring `U+02BB` (`ʻ`) and `U+02BC` (`ʼ`) render natively from the bundled `.ttf` without system fallback or kerning gaps.

---

## 2. Unified HUD & Navigation Spec (Explicitly Resolving All Mockup Contradictions)

### 2.1 Mockup & Prototype Contradiction Resolution Matrix
Every inconsistency identified in `teamwork_explorer_survey_2` and `teamwork_explorer_survey_1` is permanently resolved by the rules below:

| Defect Observed | Source | Resolution in *Echoes Manor* Spec |
|---|---|---|
| Energy cap shifts (`48/60` vs `45/50`) | Mockup 1 vs Mockup 2 | Single authoritative `maxEnergy = 100 + 2 * (level - 1).coerceAtMost(15)` (`100` at Lv1 → `130` at Lv16+); displayed as `X / Y` with live `mm:ss` regen countdown badge when `< maxEnergy`. |
| Gem color flips (blue vs purple) | Mockup 1 vs Mockup 2 | **Sapphire Gems (`💎`)** are strictly `SapphireGem` (`#1F82D6`) with faceted octagonal cut across HUD, bubbles, shop, and order rewards. |
| Coin icon flips (`C` emblem vs star emblem) | Mockup 1 vs Mockup 2 | **Royal Crowns / Coins (`🪙`)** use a uniform stamped **Sunburst Crown** gold emblem (`#D99B26`) everywhere. |
| Duplicate star readout (`5` inside icon + `5` text) | Mockup 2 | Single numeric label beside the **Heirloom Star (`⭐`)** icon (`18` not `5 5`). |
| All `SERVE` buttons lit green with zero matching items on board | Mockup 1 | Strict `SERVE` state gating: lit `EmeraldCourtyard` + pulse **ONLY** when `OrderEngine.canFulfillOrder` confirms all required items exist on unlocked board tiles OR in Royal Pantry slots. |
| `SERVE` pills overlap patron chests; generic café signage (`Cafe`, `Bread Menu`) with garbled AI text | Mockup 1 | Clean 2-zone order strip: top portrait + speech bubble with crisp item chips; dedicated bottom-right `SERVE` pill anchored inside card footer—never overlapping character faces/chests. Zero AI gibberish textures. |
| Bottom nav disappears completely on Renovation screen | Mockup 2 | **Persistent 5-destination Bottom Navigation Bar** remains mounted across all primary screens (hidden only during full-screen dialogue cutscenes or checkout overlays). |
| Two simultaneous green checkmarks on `Coral Classic` & `Riviera Blue` | Mockup 2 | Single exclusive active state (`selectedStyleIndex == option.index`); inactive options show muted parchment ring, active option shows `EmeraldCourtyard` ring + single checkmark. |
| Bottom style picker covers 42% of screen + pre-renovated diners seated before `Renovate` | Mockup 2 | **Collapsible 28% bottom drawer** leaving 72% castle viewport visible; wings show **genuine decay** prior to repair and populate NPCs only *after* restoration. |
| Unselected city tabs + mixed-city recipes + 2-vs-3 ingredient contradiction + fake static progress rings | Mockup 3 | **Wing-filtered Recipe Atlas** with active tab pill indicator, canonical single-source appliance formulas matching `recipes.json`, and zero fake progress rings inside static encyclopedia cards. |

### 2.2 Persistent Top HUD Specification (Mounted on All 5 Destinations)
Total height: `56.dp` (within safe-drawing top inset), single horizontal row with `6.dp` horizontal padding and `4.dp` inter-pill spacing:

```
┌───────────────────────────────────────────────────────────────────────────┐
│ [Lv Ring]  [⚡ 84/100 (+)]  [🪙 1,240]  [💎 85 (+)]  [⭐ 14]  [UZ|EN] [⚙] │
└───────────────────────────────────────────────────────────────────────────┘
```

1. **Player Level Ring** (`42.dp` touch target): Circular XP progress arc (`RoyalGold` fill over `AgedParchment` track) enclosing current level (`1..50+`). Tapping opens a lightweight **Royal Rank Popover** showing XP to next level, next `+2 Max Energy` cap bonus (up to Lv16), and upcoming **Royal Level Chest** contents.
2. **Energy Pill** (`⚡ X / 100+` + `+` button): `BoltAzure` icon, tabular numeral readout (`tnum`), subtle sub-caption `01:42` countdown timer when `energy < maxEnergy`. Tapping `+` opens the **Energy Refill Sheet** (showing capped Coin booster `50 🪙 → +25 ⚡` if `< 2/day` and `energy < maxEnergy`, Gem refill `10/20/40/80 💎 → +100 ⚡`, or capped RV ad if available).
3. **Royal Crowns / Coins Pill** (`🪙`): Stamped crown coin icon + compact formatted integer (`1,240`, `12.4K` only above `99,999`). Tapping navigates to **Royal Shop** Coins/Daily Deals tab or Chore Book if tasks are affordable.
4. **Sapphire Gems Pill** (`💎` + `+` button): Faceted `SapphireGem` icon + integer + `+` button deep-linking directly to **Royal Shop → Gem Packs**.
5. **Heirloom Stars Pill** (`⭐`): Purple-rimmed `PlumHeirloom` pill + integer. Tapping navigates to **Castle & Chore Book** active wing card.
6. **UZ / EN Toggle Pill**: Fixed minimum width `44.dp × 34.dp` segmented pill displaying active code (`UZ` / `EN`) with subtle globe micro-icon. Single tap triggers zero-restart localization switch via `LocalizationRepository`.
7. **Settings Button (`⚙`)**: Opens **Settings Modal** containing: SFX Volume slider/toggle, BGM Volume slider/toggle, Haptics toggle, Language selector (`Oʻzbekcha (Lotin)` / `English`), Notification toggles, Account/Cloud Sync status, Privacy/Support ID, and Reset Progress (behind double confirmation).

### 2.3 Persistent 5-Destination Bottom Navigation Bar
Replaces the 3-tab `HarborTab` (`EchoesManorApp.kt:52-59`) and fixes Mockup 1's cramped bar and Mockup 2's missing bar. Height: `68.dp`, `ElevatedVellum` background with `1.dp` top `RoyalGold` hairline:

| Index | Route ID | EN Label | UZ Label (`uz-Latn`) | Custom Vector Icon | Dynamic Badge Rule |
|---|---|---|---|---|---|
| 1 | `board` | `Board` | `Doska` | Golden copper grid & whisk | Emerald count badge: number of **ready-to-serve** orders (`canFulfillOrder == true`, board + Pantry) |
| 2 | `castle` | `Castle` | `Qasr` | Turret & Chore Book quill | Gold count badge: number of **affordable** unlocked Chore Book tasks (`stars >= task.starCost` or `coins >= task.coinCost`) |
| 3 | `recipes` | `Recipes` | `Retseptlar` | Open embossed culinary atlas | Red dot ONLY when a **new recipe or item tier** was unlocked since last visit |
| 4 | `clues` | `Clues` | `Dalillar` | Magnifying glass over wax seal | Indigo dot when a **new clue pin or suspect dossier** is ready to inspect/assemble |
| 5 | `shop` | `Shop` | `Doʻkon` | Royal velvet chest & gem | Emerald dot when **Daily Freebie / Free RV / Milestone Pack** is claimable |

**Label Safety:** `maxLines = 1`, `autoSize` (`11.sp` → `9.5.sp`), `minWidth = 64.dp` per tab on 360 dp viewports so `"Retseptlar"` and `"Dalillar"` never wrap or truncate.

### 2.4 Merge Board Screen Layout, `SERVE` Gating & Modals
The Merge Board (`MergeBoardScreen` evolution) splits cleanly across a standard `9:16` / `9:20` mobile viewport:

1. **Royal Serving Counter & Orders Strip (~22% height):**
   - Horizontal `LazyRow` of up to 4 active order cards (3 standard guild/guest orders + 1 priority **Evidence / Royal Decree Order** when unlocked).
   - **Card Anatomy:** `236.dp` wide, `ElevatedVellum` fill. Top row: `38.dp` expressive character medallion + character name + reward chips (`+🪙`, `+⭐`, optional `+💎` or `🔍 Clue`). Bottom row: 1–3 item requirement chips (`38.dp`) with `(i)` micro-badge on tap + right-aligned `SERVE` / `Taqdim et!` button.
   - **Strict `SERVE` State Gating:**
     - **Ready State** (`OrderEngine.canFulfillOrder(state, order) == true`, checking unlocked board tiles AND 5–45 Royal Pantry slots): Card border glows `EmeraldCourtyard` (`2.dp`), fulfilled chips show green `✓` badges (with subtle `🎒` mini-tag if sourced from Pantry), and `SERVE` pill renders in solid `EmeraldCourtyard` with gentle 1.0→1.04 scale pulse (1400 ms loop).
     - **Incomplete State:** Card border is matte `AgedParchment`, unfulfilled chips are desaturated with neutral border, and the `SERVE` CTA is **muted/disabled** (`#C9BEB0`, non-pulsing, `enabled = false`)—never lit green like Mockup 1.
2. **Event / LiveOps Ticker Pill (Optional 28.dp slim bar):** Shows active Banquet Win-Streak multiplier (`🔥 3x`) or Weekend Silk Road Festival progress without pushing the 7×7 board off-screen.
3. **7×7 Royal Merge Board (~54% height, `aspectRatio(1f)`):**
   - Framed in `WalnutTimber` + `OakInlay` with subtle corner brass brackets.
   - **49 tiles (`7×7`)** with `TileAlabaster` / `TileSandstone` checkerboard.
   - **Tile Visual States:**
     - *Standard Item:* Illustrated WebP sprite + bottom-right dark pill level badge (`1..7`). Green top-left `✓` dot if needed by any active order.
     - *Primary Generator (6 chains):* Top-right `⚡` golden crest + subtle radial charge dots (`4/12` taps left) or circular `TwilightMysteryIndigo` cooldown sweep overlay (`01:15`) when exhausted.
     - *Passive Auto-Spawner (e.g., Restored Pomegranate Planter, Window Herb Box):* Leafy emerald aura + periodic drop timer arc; drops automatically onto empty orthogonal tiles.
     - *Royal Kitchen Appliance (5 types, Lv1–Lv3):* Distinct copper/stone/samovar silhouette + **2–4 mini ingredient slot dots** along bottom edge + live radial burnished-amber timer ring with `mm:ss` text when cooking + pulsing emerald halo when dish is ready to tap-collect.
     - *Sealed Crate (1-hit & 2-hit):* Standard strapped timber crate (1-hit) vs. iron-banded royal chest crate (2-hit with visible crack state after 1st adjacent merge).
     - *Cobwebbed Tile:* Semi-transparent frosted silk lattice over silhouetted item; glows softly when player drags a matching item.
     - *Timed Gem Bubble:* Iridescent blue sphere with top-right `💎X` badge and bottom `88s` shrinking arc countdown (90s total; pops to `coin_1` on expiry).
4. **Action Dock & Selected Tile Inspector (~14% height):**
   - **Left Utility Stack:**
     - **Royal Pantry (`🎒 X/5..45`)**: Opens the **5-to-45 Slot Royal Pantry Modal** (grid of stored dishes/appliances/items, lockable expansion slots showing exact `💎50, 💎60, 💎75...` unlock cost, and 1-tap `Place on Board` action).
     - **Generator Workshop Drawer (`🔧 X`)**: Free dedicated modal drawer strictly holding unmerged `Lv1–Lv2` generator parts (`gen_pantry_1`, `gen_tea_1`, etc.) with one-tap `Retrieve` and direct in-drawer `Merge Parts` prompt when 2 matching parts are present—eliminating generator grid-lock.
   - **Right Selected Tile Inspector Card:**
     - Shows item thumbnail, localized name + `(Lv X/Y)`, `(i)` **Reverse-Trace Info button**, and contextual primary actions:
       - Generator: `Spawn (1 ⚡)` or `Skip Cooldown (💎X / 📺 RV)`
       - Appliance: `Slots (1/3)` visual tray + `Cook` / `Finish Now (💎X)` / `Collect Dish`
       - Bubble: `Unlock (💎X)` | `Pop (+2 🪙)`
       - Standard Item: `Stash (🎒)` | `Sell (+X 🪙)`

### 2.5 `(i)` Reverse-Trace Popover & Wing-Filtered Recipe Atlas
1. **`(i)` Reverse-Trace Popover:** Tapping `(i)` on *any* Order requirement chip, Inspector header, or locked Recipe card opens a crisp bottom-aligned diagnostic card showing the exact 3-step lineage:
   - `[Primary Generator Icon + Name]` → `[Ingredient Merge Chain Lv1..LvK]` → `[Required Appliance Icon + Cook Time + Slot Formula]` → `[Final Dish]`.
   - Includes a `"Locate Generator"` button that highlights/pulses the matching generator on the board (or inside the Generator Workshop Drawer) so players never guess where an item originates.
2. **Wing-Filtered Recipe Atlas (Replacing Mockup 3):**
   - Top horizontal **Wing Filter Tabs** (`Wing 1: Tea Pavilion`, `Wing 2: Hearth Kitchen`, `Wing 3: Conservatory`, `Wing 4: Banquet Hall`, `Wing 5: Alchemy Cellar`) with clear **active tab highlight** (`BurnishedCopper` fill + `ElevatedVellum` bold text + bottom indicator bar).
   - Selecting a Wing tab filters **both** the *Royal Appliances* section (showing only appliances unlocked in or before that Wing, with their tier `Lv1–Lv3` speeds and zero fake progress rings) and the *Signature Recipe Cards* below (2-column wide cards, minimum `156.dp` width each for Uzbek text safety, displaying exact `2–4` slot formulas verified against `recipes.json` and `???` silhouettes for undiscovered recipes).

---

## 3. Ruin-to-Restoration Scene & Style Picker UX

### 3.1 Layered 2.5D Parallax Castle Wing Architecture
Replacing `HarborSceneCanvas.kt` (single flat `172.dp` coastal bistro box) and Mockup 2's pre-renovated waterfront terrace:
- Each of the **5 Castle Wings** (`Gatehouse & Tea Pavilion`, `Grand Hearth Kitchen`, `Sunlit Conservatory & Orchard`, `Crimson Banquet Hall`, `Secret Study & Alchemy Cellar`) is rendered inside a rich **Castle Viewport** (`72%` screen height during inspection/style picking; `240.dp` hero header in Chore Book scroll mode) composed of **6 composited WebP + Lottie layers**:
  1. `L0_sky_distant`: Time-of-day sky & distant mountain citadel silhouettes (shifts subtly with Wing mood—misty dawn for Wing 1, hearth twilight for Wing 2, golden orchard sun for Wing 3, candlelit crimson for Wing 4, starlit indigo for Wing 5).
  2. `L1_architecture_base`: Wing masonry walls, arched windows, and stone floors.
  3. `L2_ruin_overlay`: **Genuine visual decay** visible on uncompleted tasks—cracked mortar, charred hearth soot, torn canvas tarps, rusted iron gates, dead/blighted pomegranate vines, and scattered rubble crates. Each completed Chore Book task dissolves its corresponding `L2_ruin_overlay` sub-mask!
  4. `L3_restored_props`: Task-bound furniture/decor slots (`3` style variants per decor task: `Style 0`, `Style 1`, `Style 2`), dynamically swapping the exact WebP layer matching `decorChoices[taskId]`.
  5. `L4_characters_and_life`: Named cast NPCs (Timur, Farhod, Yasmin, Davron, Nigora, Kamila, Iskandar) positioned at logical anchors—**never seated as dining patrons on un-renovated rubble** (fixing Mockup 2). Idle breathing sway + hearth glow.
  6. `L5_vfx_foreground`: Dust motes, chimney smoke, floating pomegranate blossoms, and Lottie `dust_to_sparkle` transition bursts on task completion.

### 3.2 Collapsible 28% Bottom Style Picker Drawer
Fixes Mockup 2's 42% blocking card, dual checkmarks, and absent navigation:
- **Height:** Strictly **28% of viewport height** (`~220.dp` on standard 800 dp screen), anchored at the bottom above the persistent 5-tab navigation bar (which remains visible and interactive) or with a top drag-handle to collapse to a `56.dp` peek bar so players can admire 90%+ of the restored Wing.
- **Live In-Scene Preview:** Tapping any of the 3 circular style swatches (`Timurid Azure Royal`, `Sunlit Silk Road`, `Obsidian Velvet`) **immediately swaps `L3_restored_props` in the 72% castle scene above** with a 250 ms cross-fade—before confirming!
- **Single Exclusive Selection:** Exactly one swatch displays the `EmeraldCourtyard` ring + single white `✓` checkmark (`selectedStyleIndex == option.index`), eliminating Mockup 2's dual-checkmark bug.
- **Footer Actions:** `[Preview Toggle (Eye Icon)]` | `[Confirm Style / Tasdiqlash]` (`EmeraldCourtyard` pill). Re-customizing any previously completed decor task later is free via the `"🎨 Style"` chip in the Chore Book.

---

## 4. Art Production & Optimization Pipeline

### 4.1 Asset Architecture (Eliminating Canvas Primitives & Bloated Raw PNGs)
1. **No Raw `drawable-nodpi` PNG Dumps:** Rejects `implementation_plan.md:37`'s approach of stuffing multi-MB uncompressed `.png` city backgrounds into `drawable-nodpi/`.
2. **Vector-First UI Chrome + Lossy/Lossless WebP Sprites:**
   - **UI Icons, HUD Badges, Nav Icons, Lock/Crack Overlays:** Android Vector Drawables (`res/drawable/ic_*.xml`, `< 4 KB` each) for resolution independence.
   - **Board Items, Appliances, Generators, Crates (`145 ItemDefs`: `86` items + `59` producer/appliance tiers):** Authored at `512×512 px` master PSD/PNG, exported as **WebP (lossless/near-lossless quality 90)** at `192×192 px` inside **`assets/art/items/`** or packed into **2048×2048 Texture Atlases** (`atlas_items_core.webp`, `atlas_appliances.webp`, `atlas_rewards_obstacles.webp`) with accompanying JSON UV coordinate maps (`atlas_*.json`), loaded via **Coil 3** + `ImageBitmap` atlas region slicing.
   - **Castle Wing Layers (`L0..L4`):** Exported at `1080×960 px` max width using **lossy WebP (quality 82–85, alpha preserved)**, organized per Wing (`assets/art/wings/wing_1/..wing_5/`). Wings 1–2 ship in the base AAB; Wings 3–5 can optionally use **Play Asset Delivery (`install-time` / `fast-follow`)** once total asset pack exceeds 45 MB.
3. **5-Emotion Character Portrait Sheets (`7 Cast Members × 5 Expressions = 35 Portraits`):**
   - Characters: `timur`, `farhod`, `yasmin`, `iskandar`, `nigora`, `davron`, `kamila` (+ 3 silhouette/guild visitor badges for standard repeatable orders).
   - Expressions per character: `neutral`, `happy`, `suspicious`, `shocked`, `sad`.
   - Exported as `320×320 px` WebP half-bust portraits with transparent alpha, framed inside `CharacterMedallion` with emotion-tinted rim highlights (`RoyalGold` for `happy`, `TwilightMysteryIndigo` for `suspicious`, `CrimsonAlert` for `shocked`, `UmberMuted` for `sad`).

### 4.2 Lottie VFX & Motion Choreography
Using **Lottie Compose (`lottie-compose`)** for lightweight vector-plus-keyframe JSON animations (`< 35 KB` each) paired with Compose `Animatable` physics:

| VFX ID | Trigger | Duration & Feel | Technical Implementation |
|---|---|---|---|
| `vfx_merge_burst.json` | Any 2-item merge | 380 ms golden radial burst + 1.0→1.14→1.0 spring pop | Replaces `MergeBoardScreen.kt:463-472` single stroke circle; overlaid at target tile coordinates |
| `vfx_crate_crack.json` | Orthogonal merge cracks 1-hit/2-hit crate | 420 ms wood splinters + dust puff | Triggered per cracked adjacent tile |
| `vfx_appliance_steam.json` | Appliance actively cooking | Seamless 1800 ms loop (gentle rising steam/embers) | Plays inside active appliance tile; pauses when app backgrounds (`LifecycleResumeEffect`) |
| `vfx_currency_flight` | Order `SERVE` / Reward tap | 520 ms Bezier arc flight from source tile/card to Top HUD pill + pill bounce | Compose `Animatable` particle pool (max 8 coins / 4 stars per burst, zero allocations during drag) |
| `vfx_restoration_reveal.json` | Chore Book task completion | 900 ms golden dust sweep clearing cobweb/rubble mask into sparkle shimmer | Layered above `L2_ruin_overlay` cross-fade in Castle Viewport |
| `vfx_bubble_pop.json` | Gem unlock or timer expiry | 320 ms iridescent droplet scatter | Plays on bubble tile before revealing item or `coin_1` |

### 4.3 APK Size & Runtime Memory Budgets
| Budget Category | Target Limit | Enforcement Rule |
|---|---|---|
| **Base Download AAB Size (Play Store)** | `<= 65 MB` (Wing 1–2 + Core UI + Audio) | WebP Q82-85 backgrounds, 192 px item atlases, OGG Vorbis SFX, R8 `isMinifyEnabled = true` + `isShrinkResources = true` |
| **Total Installed Footprint (All 5 Wings)** | `<= 115 MB` | Wings 3–5 delivered via Play Asset Delivery (`fast-follow` pack) or tight WebP atlas compression |
| **Java/Native Bitmap Heap (Active Board)** | `<= 96 MB` on 3 GB RAM devices | Coil 3 memory cache capped at 18% of app heap; decode Castle Wing layers at exact viewport `IntSize` (`inSampleSize` / Coil `Size`); recycle/evict inactive Wing textures when switching away from Castle tab |
| **Frame Pacing (60 FPS Target)** | `< 16.6 ms` frame time during drag-merge | Zero bitmap allocation inside `Modifier.pointerInput` drag loop; pre-cached `ImageBitmap` atlas references via `remember(itemId)` |

---

## 5. Audio & Haptic Direction

### 5.1 Multi-Channel `SoundPool` SFX Architecture (Replacing `SoundEffects.kt`)
`SoundEffects.kt:27-71` currently spawns an unmanaged daemon `Thread`, synthesizes a raw sine-wave PCM `ShortArray`, creates an `AudioTrack`, and calls `Thread.sleep(...)`—which causes thread churn, zero polyphony control, and metallic beep timbre.

Target architecture uses Android **`SoundPool`** (`maxStreams = 8`, `USAGE_GAME`, `CONTENT_TYPE_SONIFICATION`) backed by pre-loaded **44.1 kHz mono OGG Vorbis** assets in `app/src/main/res/raw/`:

| Sound ID | Trigger Event | Pitch / Dynamic Rule | Acoustic Design |
|---|---|---|---|
| `sfx_tap_select` | Tap board tile / UI button | Fixed `1.0f` | Crisp warm walnut wood tap (35 ms) |
| `sfx_gen_spawn` | Tap generator (`1 ⚡`) | Slight pitch jitter `0.95f–1.05f` | Ceramic/linen pop + soft sparkle tail |
| `sfx_merge_step` | Merge items (`Lv1→Lv7`) | **7-note ascending pentatonic pitch scale** (`1.00f`, `1.06f`, `1.12f`, `1.20f`, `1.26f`, `1.34f`, `1.42f`) mapped to `upgradedDef.level` (`1..7`) or rapid combo streak | Glassy chime + warm marimba harmonic |
| `sfx_crate_crack` | Sealed crate hit / open | `0.95f` (1st hit) → `1.10f` (break) | Dry timber snap + treasure shimmer |
| `sfx_cobweb_clear` | Merge onto cobwebbed tile | Fixed `1.0f` | Airy harp brush + crystal chime |
| `sfx_cook_start` | Place final ingredient in appliance | Variant per appliance (`skillet`, `tandir`, `samovar`, `mortar`, `kazan`) | Copper sizzle / hearth whoosh / kettle whistle / stone grind |
| `sfx_cook_ready` | Appliance timer finishes | Fixed `1.0f` | Warm brass dinner bell ding |
| `sfx_bubble_spawn` / `sfx_bubble_pop` | Bubble appears / expires | `1.15f` / `0.90f` | Water-droplet bloop / crisp soap pop |
| `sfx_order_serve` | Tap `SERVE` on order | Fixed `1.0f` | Porcelain plate set-down + royal coin clink |
| `sfx_star_fanfare` | Task build / Wing reveal / Level up | Fixed `1.0f` | Warm harp + strings arpeggio (1.2s) |
| `sfx_clue_pin` | Clue pinned on Mystery Clue Board | Fixed `1.0f` | Wax seal press + low cello mystery pluck |
| `sfx_ui_denied` | Locked tile / insufficient currency | Fixed `1.0f` | Soft muted wooden thud (never harsh buzzer) |

### 5.2 Adaptive `Media3 ExoPlayer` BGM Architecture
Using **`androidx.media3:media3-exoplayer`** (seamless looping OGG Vorbis streams at 128 kbps in `res/raw/` or `assets/audio/bgm/`, `<= 2.2 MB` per track):

| BGM Track | Active Context | Instrumentation & Mood | Transition Rule |
|---|---|---|---|
| `bgm_courtyard_hearth` | Default Merge Board & Castle Restoration | Acoustic oud/tanbur plucks, gentle harp, warm pizzicato strings (84 BPM, D Dorian) | 800 ms equal-power cross-fade |
| `bgm_kitchen_rush` | Weekend Banquet / LiveOps / Streak `>= 3x` | Adds light frame-drum (*doira*) pulse and bright marimba ostinato | Cross-fades seamlessly on beat when streak activates |
| `bgm_mystery_study` | Clue Board, Dialogue Cutscenes with `suspicious` / `shocked` beats, Wing 5 Cellar | Velvet cello sustains, celesta chimes, restrained bassoon pulse | Ducks -6 dB during voice/dialogue chime beats; pauses automatically on `ON_STOP` via `ProcessLifecycleOwner` |

**Audio Focus & Ducking:** Requests `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` or respects `AudioManager` focus loss (pauses BGM if user plays Spotify/podcasts; keeps muted cleanly when `soundEnabled == false` or BGM slider == 0).

### 5.3 Tiered Android `HapticFeedback` Matrix
Expands `MergeBoardScreen.kt:408, 428` (`TextHandleMove`, `LongPress`) into an intentional tactile hierarchy (respecting system haptics + in-game Haptics toggle, using API 26+ `VibrationEffect` fallback where Compose `HapticFeedbackType` lacks nuance):

| Interaction | Feedback Tier | Implementation |
|---|---|---|
| Drag pickup / Tile tap select | Subtle Tick (`10 ms`, light amplitude) | `HapticFeedbackType.TextHandleMove` |
| Hover over valid merge target | Crisp Snap (`12 ms`, medium) | `HapticFeedbackType.SegmentTick` (API 34+) / subtle `TextHandleMove` |
| Successful Merge (`Lv1–Lv4`) | Medium Pulse (`20 ms`) | `HapticFeedbackType.LongPress` / `VibrationEffect.createOneShot(20, 140)` |
| High-Tier Merge (`Lv5+`) / Crate Crack | Double Crisp Pulse (`18 ms + 30 ms gap + 28 ms`) | `VibrationEffect.createWaveform` |
| Order `SERVE` / Task Restoration Reveal | Celebratory Crescendo (`3 taps` ascending intensity) | `VibrationEffect.createWaveform` |
| Invalid drop / Locked tile tap | Short Blunt Thud (`15 ms` low) | `HapticFeedbackType.Reject` (API 30+) / `LongPress` fallback |
