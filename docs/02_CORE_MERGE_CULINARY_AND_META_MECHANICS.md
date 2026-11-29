# 02 — Core Merge, Culinary, and Meta-Progression Mechanics

**Document Status:** Canonical Design Specification (Area 2)  
**Companion Documents:** `00_MASTER_OVERVIEW_AND_BASELINE_DELTA.md`, `01_NARRATIVE_CAST_AND_MYSTERY_ARCS.md`, `03_ECONOMY_PACING_AND_MONETIZATION_MODEL.md`  
**Baseline Replaced:** `GameEngine.kt` (42-tile 7×6 grid, 38 items, static 2-tier generators, 0 appliances, 6-slot isolated backpack) and prior `implementation_plan.md` (4 static 2-slot appliances without cooldowns, recipes, or anti-deadlock safeguards).

---

## 1. 7×7 Merge Board Architecture

### 1.1 Grid Geometry & Baseline Upgrade
| Parameter | Prototype (`GameModels.kt`) | Echoes Manor Commercial Spec | Rationale |
|---|---|---|---|
| Grid Dimensions | `7 rows × 6 cols` (**42 tiles**) | `7 rows × 7 cols` (**49 tiles**, indices `0..48`, `row = idx / 7`, `col = idx % 7`) | Adds +7 strategic buffer tiles (+16.7% area) required to host 5 active Royal Appliances + primary generators + multi-ingredient prep without chronic grid lock. |
| Active Safe Open-Space Target | Undefined | **6–9 empty tiles** encouraged via HUD warning pulse when `< 2` free tiles remain | Mirrors *Gossip Harbor* spatial tension while giving players clear visual feedback before board saturation. |
| Coordinate Indexing | Linear `0..41` | Linear `0..48` (`BOARD_ROWS = 7`, `BOARD_COLS = 7`, `BOARD_SIZE = 49`) | Preserves deterministic row-major serialization while expanding orthogonal neighbor checks (`N: idx-7`, `S: idx+7`, `W: idx-1` if `col>0`, `E: idx+1` if `col<6`). |

### 1.2 Tile State Taxonomy (8 Canonical States)
Every `BoardTile` on the 7×7 grid occupies one mutually exclusive primary state (with optional nested payload):

1. **Empty Unlocked (`EMPTY`)**: Open tile ready to receive dropped items, generator spawns, passive auto-spawns, bubble spawns, or Royal Pantry retrievals.
2. **Unlocked Item (`ITEM`)**: Holds a regular ingredient, cooked dish, tableware craft, mergeable reward (`Coin Pouch`, `Energy Flask`, `Gem Cluster`, `Heirloom Chest`), or generator/appliance upgrade part. Eligible for drag-merge, drag-swap, Royal Pantry stashing, selling (if non-generator/non-appliance), and order delivery.
3. **Sealed Crate — 1-Hit & 2-Hit (`CRATE_1`, `CRATE_2`)**:
   - **Visual**: Weathered wooden supply crate (`CRATE_1`) or iron-banded royal cargo crate (`CRATE_2`) bearing Grandfather Rustam's faded crest; may display a faint silhouette preview of the pre-seeded cobwebbed or unlocked item inside.
   - **Unlock Rule**: Any **valid merge occurring on an orthogonal 4-neighbor tile** (`|Δrow| + |Δcol| == 1`) deals **1 crack hit**.
     - `CRATE_2` → downgrades to `CRATE_1` (splinter VFX + wood crack SFX).
     - `CRATE_1` → breaks open, revealing either an unlocked starter item or a `COBWEBBED` heirloom item.
   - **Anti-Trap Rule**: Crates never block the central 3×3 starter zone on Day 1 (`rows 2..4, cols 2..4`), guaranteeing immediate merge chains during FTUE.
4. **Cobwebbed Tile (`COBWEBBED`)**:
   - **Visual**: Translucent silver-grey cobweb mesh overlay covering a visible item ID (`itemId != null`). Cannot be dragged, sold, stashed, or used directly for orders.
   - **Unlock Rule**: Dragging (or tap-merging) an **identical unlocked `itemId`** onto the cobwebbed tile clears the cobweb AND executes the merge into `nextItemId` in a single action (+3 bonus XP).
5. **Timed Gem Bubble (`TIMED_BUBBLE`)**:
   - **Trigger**: **22% probability** when merging into any non-reward item of tier **Lv4 or higher** (or Lv3+ for rare Royal Craft/Dish chains), provided at least 1 empty tile exists on the board.
   - **Behavior**: Spawns a duplicate of the newly created item encased in an iridescent glass-blue bubble on the nearest empty tile, carrying a **90-second monotonic countdown timer** (`elapsedRealtime`).
   - **Player Choices**:
     - *Unlock with Gems*: Pay `bubbleGemCost` (`💎`) immediately to pop the bubble and keep the duplicate item.
     - *Watch Rewarded Video (RV)*: Available up to **2 times/day** for bubbles valued `<= 25 💎` (see Doc 03 §4.3).
     - *Pop Early / Auto-Expire*: Tapping "Pop" or letting the **90s timer expire** dissolves the duplicate item and leaves a **Coin Pouch Lv1 (`coin_1`, 2 🪙)** on that tile (fixing the prototype bug where bubbles never expired and cluttered boards indefinitely).
6. **Active Generator (`GENERATOR`)**: Primary producers (`gen_pantry`, `gen_tea`, `gen_orchard`, `gen_hearth`, `gen_tableware`, `gen_cellar`, Lv1–Lv6). Displays remaining charge pip ring or recharge countdown arc when depleted. Double-tap (or tap action bar `Spawn ⚡`) consumes `1 ⚡` and 1 charge to eject an item into the nearest empty tile (BFS distance from generator).
7. **Passive Auto-Spawner (`PASSIVE_SPAWNER`)**: Zero-energy horticultural/botanical fixtures (`Restored Pomegranate Planter`, `Window Herb Box`) that automatically eject free Lv1/Lv2 items into adjacent empty tiles whenever their cooldown ticks down and an adjacent (or board-wide fallback) empty tile is free.
8. **Active Appliance (`APPLIANCE`)**: Royal Kitchen & Artisan stations (`Copper Skillet`, `Stone Hearth Oven`, `Royal Samovar`, `Marble Mortar & Mixer`, `Grand Kazan`, Lv1–Lv3). Holds `2..4` ingredient slots, tracks monotonic `elapsedRealtime` cooking timers, displays an active radial progress ring + dish preview, and can be stashed into the Royal Pantry even while loaded or idle.

### 1.3 Initial Day-1 7×7 Board Layout (49 Tiles)
The FTUE board (replacing the 42-tile harbor layout in `GameCatalog.kt:924-953`) opens in the Gatehouse Kitchenette with a curated **2-minute onboarding path**:
- **Center Open Zone (9 tiles)**: `5` starter items (`gen_pantry_1` Lv1 at `(3,3)`, `2 × bak_1` Stone-Milled Flour at `(3,2)` & `(3,4)`, `2 × dai_1` Farm Egg at `(2,3)` & `(4,3)`) for instant first-tap merges that crack adjacent crates, plus **`4` center free tiles** at `(2,2)`, `(2,4)`, `(4,2)`, and `(4,4)`.
- **Cobwebbed Ring (10 tiles)**: Pre-seeded with `bak_1`, `bak_2`, `dai_1`, `tea_1`, and `gen_pantry_1` around the outer perimeter (`rows 0, 6` and `cols 0, 6`) so players learn cobweb clearing by merging toward the edges.
- **Sealed Crates (14 tiles)**: 10 × `CRATE_1` and 4 × `CRATE_2` framing the outer wings, concealing `gen_tea` (Lv1), `app_skillet` (Lv1), starter Coin Pouches, and Energy Flasks unlocked across Day 1 Tasks `T01–T04`.
- **Remaining Open Tiles (16 tiles)**: Unlocked empty tiles (`9 + 10 + 14 + 16 = 49` tiles total; **`20` free tiles at start** [`4` center + `16` remaining], expanding by `+24` to **`44` non-generator/appliance working tiles** once all `10` cobwebs and `14` crates clear).

### 1.4 Interaction Grammar
| Gesture / Action | Source Tile | Target Tile | Outcome |
|---|---|---|---|
| **Tap** | Any non-empty tile | — | Selects tile; populates bottom **Selected Tile Inspector** with localized item name (`uz`/`en`), tier badge (`Lv X/Y`), `(i)` info trigger, and contextual actions (`Spawn`, `Collect`, `Unlock 💎`, `Cook`, `Stash`, `Sell`). |
| **Double-Tap** | `GENERATOR` (charges > 0) | — | Spends `1 ⚡` + 1 charge; spawns rolled item on nearest empty tile (with flying arc animation). If charges == 0, opens quick Recharge modal (`Skip with 💎` or `Watch RV`). |
| **Double-Tap** | `REWARD` (`Coin Pouch`, `Energy Flask`, `Gem Cluster`) | — | Claims reward immediately into HUD wallet (`Energy Flasks` can intentionally push `energy` above `maxEnergy` up to a hard overflow cap of `500 ⚡` so players can hoard for bursts; tapping an `Energy Flask` at `500 ⚡` is blocked with a cap tooltip). |
| **Double-Tap** | `APPLIANCE` (`READY`) | — | Claims cooked dish onto nearest empty tile (if board full, keeps dish safely inside appliance output buffer until a tile opens!). |
| **Drag-Merge** | `ITEM` (Lv `k`) | `ITEM` or `COBWEBBED` (identical `itemId`, `k < maxLevel`) | Combines into `nextItemId` (Lv `k+1`) at target tile; cracks orthogonal `CRATE_1`/`CRATE_2`; triggers 22% `TIMED_BUBBLE` roll if `k+1 >= 4`. |
| **Drag-Load** | `ITEM` (valid ingredient) | `APPLIANCE` (`IDLE` or `LOADING` with open slot) | Inserts ingredient into next free slot of the appliance. If the inserted combination matches a valid recipe in the Recipe Matrix, the **Cook** trigger auto-starts (or illuminates green `Cook!` button for multi-option recipes). |
| **Drag-Swap** | `ITEM` / `GENERATOR` / `APPLIANCE` | Different unlocked `ITEM` / `GENERATOR` / `APPLIANCE` | Atomically swaps tile positions without consuming energy or breaking appliance timers. |
| **Drag-Stash** | Unlocked `ITEM` / `APPLIANCE` | **Royal Pantry** dock button | Moves item (including loaded/cooking `APPLIANCE`!) into first free Pantry slot. |
| **Tap `(i)` Icon** | Any Order, Recipe Card, or Selected Item | — | Opens the **Reverse-Trace Supply Tree Modal** showing: `Primary Generator (icon + Wing)` → `Merge Chain Path` → `Required Appliance + Slots + Cook Time` → `Target Item`. |

---

## 2. Primary Generators & Passive Auto-Spawners

### 2.1 Primary Generator Architecture (6 Chains, Lv1–Lv6)
Unlike the prototype (`GameEngine.kt:82-139`), where generators had unlimited instant taps for `1 ⚡`, commercial pacing enforces **charge pools + recharge cooldowns** per generator. This creates natural session rhythm, rewards upgrading generators from Lv1 → Lv6, and gives value to the **Generator Workshop Drawer** and Gem/RV timer skips.

- **Tap Cost**: `1 ⚡` per tap (at Lv6, 10% chance for a *Double Drop* yielding 2 items for `1 ⚡`).
- **Charge Pool Recovery**: When a generator hits `0` charges, its monotonic cooldown (`SystemClock.elapsedRealtime()` + wall-clock offline anchor) runs; upon completion, **full charge pool** restores (`charges = maxCharges`).
- **Gem Skip Formula**: `skipCostGems = max(2, ceil(remainingSeconds / 180))` (i.e., `1 💎` per 3 minutes remaining, minimum `2 💎`).

#### Master Generator Progression Table (Lv1–Lv6)

| Tier | Charge Pool | Cooldown (depleted) | Max Gem Skip | Drop Tier Weights (Ingredient Pool) | Bonus Drop Rates (per tap) |
|---|---:|---:|---:|---|---|
| **Lv1** | 8 taps | 12 min (`720s`) | `4 💎` | 82% Lv1, 14% Lv2, 0% Lv3 | 2.5% `coin_1`, 1.5% `energy_1` |
| **Lv2** | 12 taps | 16 min (`960s`) | `6 💎` | 68% Lv1, 24% Lv2, 4% Lv3 | 2.5% `coin_1`, 1.5% `energy_1` |
| **Lv3** | 16 taps | 20 min (`1,200s`) | `7 💎` | 54% Lv1, 32% Lv2, 10% Lv3 | 2.5% `coin_1`, 1.5% `energy_1` |
| **Lv4** | 22 taps | 25 min (`1,500s`) | `9 💎` | 40% Lv1, 36% Lv2, 16% Lv3, 3% Lv4 | 3.0% `coin_1`, 2.0% `energy_1` |
| **Lv5** | 28 taps | 30 min (`1,800s`) | `10 💎` | 28% Lv1, 38% Lv2, 22% Lv3, 7% Lv4 | 3.0% `coin_2`, 2.0% `energy_1` |
| **Lv6** | 36 taps | 35 min (`2,100s`) | `12 💎` | 18% Lv1, 36% Lv2, 28% Lv3, 12% Lv4 | 3.5% `coin_2`, 2.5% `energy_2` + **10% Double Drop** |

*Note:* All ingredient weights + bonus drop rates sum to **100.0%** at every tier (e.g., Lv1: `82 + 14 + 2.5 + 1.5 = 100%`; Lv6: `18 + 36 + 28 + 12 + 3.5 + 2.5 = 100%`).

#### The 6 Primary Generator Chains (`Lv1–Lv6`)

| Generator ID | EN Name (Lv1 → Lv6) | UZ Name (Lv1 → Lv6) | Unlock Wing / Trigger | Spawned Item Chains & Split |
|---|---|---|---|---|
| `gen_pantry` | **Royal Pantry Crate** (*Wicker Flour Basket* → *Grand Royal Larder*) | **Qirollik Ombor Qutisi** (*Un Savati* → *Buyuk Qirollik Ombori*) | **Wing 1 — Day 1 (`T01`)** | **70% `CHAIN_BAKERY`** (`bak_1..bak_4`: Flour, Dough, Butter Pastry, Non) / **30% `CHAIN_DAIRY`** (`dai_1..dai_3`: Farm Egg, Butter, Kaymak; Lv1–3 drop only `dai_1..dai_2`) |
| `gen_tea` | **Samovar & Tea Chest** (*Tin Tea Caddy* → *Imperial Caravan Tea Vault*) | **Samovar va Choy Sandigʻi** (*Choy Qutisi* → *Shohona Karvon Choy Ombori*) | **Wing 1 — Day 1 (`T04`)** | **100% `CHAIN_TEA`** (`tea_1..tea_4`: Mint Leaf, Green Kok-Choy, Black Tea, Wildflower Honey; Lv4+ adds rare `tea_5` Rosewater & `tea_6` Saffron at 4%/1% sub-weights) |
| `gen_orchard` | **Orchard Harvest Basket** (*Woven Fruit Satchel* → *Sovereign Orchard Pavilion Chest*) | **Bogʻ Hosili Savati** (*Meva Xaltasi* → *Shohona Bogʻ Sandigʻi*) | **Wing 1 — Day 2 (`T07`)** | **100% `CHAIN_ORCHARD`** (`orc_1..orc_4`: Sunlit Apricot, Honey Fig, Zesty Lemon, Ruby Pomegranate; `orc_5` Pistachio via merge or Lv5+ 5% sub-weight) |
| `gen_hearth` | **Butcher & Spice Rack** (*Iron Spice Tray* → *Grand Royal Butcher's Arsenal*) | **Qassob va Ziravorlar Javoni** (*Ziravor Patnisi* → *Buyuk Qassob Javoni*) | **Wing 2 — Day 4 (`T19`)** | **100% `CHAIN_HEARTH`** (`hea_1..hea_4`: Onion & Garlic, Cumin & Herbs, Devzira Rice, Golden Broth; `hea_5` Lamb Cuts via merge or Lv4+ 6% sub-weight) |
| `gen_tableware` | **Royal Artisan Trunk** (*Potter's Clay Satchel* → *Imperial Guild Master Chest*) | **Hunarmand Sandigʻi** (*Kulol Xaltasi* → *Shohona Ustaxona Sandigʻi*) | **Wing 3 — Day 7 (`T37`)** | **100% `CHAIN_CRAFT`** (`cra_1..cra_4`: River Clay, Cobalt Glaze Bowl, Copper Cup, Silk Napkin) |
| `gen_cellar` | **Cellar Icebox & Alchemy Crate** (*Chilled Stone Box* → *Grand Alchemist's Vault*) | **Yertoʻla Muzxonasi va Kimyo Qutisi** (*Sovutkich Tosh Quti* → *Buyuk Kimyogar Xazinasi*) | **Wing 4 — Day 10 (`T55`)** | **45% `CHAIN_DAIRY` (`dai_3..dai_5`: Kaymak, Mountain Cheese, Truffle Cream)** / **55% `CHAIN_ALCHEMY`** (`alc_1..alc_4`: Mineral Vial, Pomegranate Peel, Truffle Shavings, Amber Essence) |

### 2.2 Passive Auto-Spawners (0 ⚡ Energy Cost)
Passive Auto-Spawners reward structural restoration with steady, energy-free board income (modeled on *Gossip Harbor*'s Orange Tree) while strictly bounded so they cannot flood the 7×7 grid:

| Spawner ID | EN / UZ Name | Unlock Milestone | Tiers & Mechanics | Drop Table & Anti-Flood Cap |
|---|---|---|---|---|
| `pass_pomegranate` | **Restored Pomegranate Planter** / *Tiklangan Anor Niholi* | **Wing 1 — Day 3 (`T15`)** | **Lv1–Lv4** (upgraded via Wing 3 Sunlit Conservatory tasks). Cooldown: `25m / 20m / 16m / 12m`. | Auto-drops **1** item (`75% orc_1 Apricot`, `20% orc_2 Fig`, `5% orc_4 Pomegranate`) into an **adjacent empty tile** (8-neighbor ring). **Max queued drops = 3** (`maxStack = 3`); pauses silently if all 8 neighbors are occupied (zero board clog). |
| `pass_herb_box` | **Window Herb Box** / *Deraza Koʻkat Qutisi* | **Wing 2 — Day 5 (`T27`)** | **Lv1–Lv4** (upgraded via Wing 2/3 tasks). Cooldown: `22m / 18m / 14m / 10m`. | Auto-drops **1** item (`60% tea_1 Mint Leaf`, `30% hea_1 Onion & Garlic`, `10% hea_2 Cumin & Herbs`) into an **adjacent empty tile**. **Max queued drops = 3**; pauses silently if all 8 neighbors are occupied. |

---

## 3. Royal Kitchen & Artisan Appliances (*Merge Cooking* Synthesis)

### 3.1 The 5 Canonical Appliances (`Lv1–Lv3`)
Every appliance acts as a **stateful multi-slot processor** (`IDLE` → `LOADING` → `COOKING` → `READY`). Unlike the prototype's non-existent cooking loop and the prior plan's hardcoded 2-slot 5–15s tiles, Echoes Manor supports variable **2–4 ingredient slots**, **Lv1–Lv3 upgrade tiers**, **monotonic `elapsedRealtime` timers**, and **Appliance-as-Storage in the Royal Pantry**.

| Appliance ID | EN / UZ Name | Unlock Trigger | Slot Range (Lv1 → Lv3) | Base Cook Time Range | Upgrade Tier Scaling (Lv1 / Lv2 / Lv3) |
|---|---|---|---|---|---|
| `app_skillet` | **Copper Skillet** / *Mis Tova* | **Day 1 (`T03`)** | **2 slots** (`Lv1: 2`, `Lv2: 2`, `Lv3: 2`) | **5s – 20s** | **Lv1:** `1.00×` speed \| **Lv2:** `1.25×` speed (`-20%` time), `8%` bonus `coin_1` \| **Lv3:** `1.50×` speed (`-33.3%` time), `12%` bonus `coin_1`/`energy_1` |
| `app_mortar` | **Marble Mortar & Mixer** / *Marmar Hovoncha* | **Day 4 (`T22`)** | **2–4 slots** (`Lv1: 2`, `Lv2: 3`, `Lv3: 4`) | **10s – 45s** | **Lv1:** `1.00×` speed \| **Lv2:** `1.25×` speed + 3rd slot \| **Lv3:** `1.50×` speed + 4th slot, `12%` bonus `coin_1`/`energy_1` |
| `app_samovar` | **Royal Samovar** / *Shoh Samovari* | **Day 1 (`T05`)** | **2–3 slots** (`Lv1: 2`, `Lv2: 3`, `Lv3: 3`) | **8s – 30s** | **Lv1:** `1.00×` speed \| **Lv2:** `1.25×` speed + 3rd slot \| **Lv3:** `1.50×` speed, `12%` bonus `coin_1`/`energy_1` |
| `app_oven` | **Stone Hearth Oven** / *Tosh Tandir* | **Day 4 (`T20`)** | **2–3 slots** (`Lv1: 2`, `Lv2: 3`, `Lv3: 3`) | **15s – 60s** | **Lv1:** `1.00×` speed \| **Lv2:** `1.25×` speed + 3rd slot \| **Lv3:** `1.50×` speed, `12%` bonus `coin_1`/`energy_1` |
| `app_kazan` | **Grand Kazan** / *Shoh Qozoni* | **Day 6 (`T32`)** | **3–4 slots** (`Lv1: 3`, `Lv2: 4`, `Lv3: 4`) | **30s – 120s** | **Lv1:** `1.00×` speed \| **Lv2:** `1.25×` speed + 4th slot \| **Lv3:** `1.50×` speed, `15%` bonus `coin_2`/`energy_1` |

*Tier Gating Rule & Upgrade Sources:* 3-slot Oven/Samovar/Mortar recipes and 4-slot Kazan/Mortar recipes are locked from dynamic order generation until the player upgrades the corresponding appliance to **Lv2 / Lv3**. Every recipe-gating upgrade core is deterministically awarded via Chore Book `Appliance Core` milestones—`app_skillet Lv2` (`T33`), `app_oven Lv2` (`T35`), `app_mortar Lv2` (`T40`), `app_samovar Lv2` (`T46`), `app_kazan Lv2` (`T53`), `app_kazan Lv3` (`T70`), and `app_mortar Lv3` (`T79`)—guaranteeing **zero impossible orders** across all 23 recipes. Non-recipe-gating `Lv3` speed/bonus cores for `app_skillet`, `app_samovar`, and `app_oven` drop from `chest_3` (Royal Sapphire Coffers) and Royal Pass milestones.

### 3.2 Monotonic `elapsedRealtime` Timers & Instant-Finish Economics
- **Clock-Tamper Proofing**: Replacing the prior plan's vulnerable `System.currentTimeMillis()` (`cookingEndsAtMs`), each cooking appliance records:
  - `startedElapsedRealtimeMs: Long` (device uptime monotonic clock)
  - `durationMs: Long` (base recipe cook time ÷ tier speed multiplier)
  - `anchorWallClockMs: Long` (verified server/last-known monotonic wall-clock delta across cold process reboots, clamped `>= 0` so setting the device clock forward never skips timers).
- **Gem Instant-Finish Cost**: `instantFinishGems = max(1, ceil(remainingSeconds / 30))` (e.g., `20s` → `1 💎`, `60s` → `2 💎`, `120s` → `4 💎`).
- **Rewarded Video Instant-Finish**: Up to **2 RVs/day** shared with Generator cooldown skips for any timer `<= 120s`.

### 3.3 Appliance-as-Storage & `(i)` Recipe Atlas Reverse-Trace
- **Appliance-as-Storage in Royal Pantry**:
  - Players may drag **any** `APPLIANCE` (whether `IDLE`, `LOADING` with partial ingredients, `COOKING`, or `READY`) into a Royal Pantry slot.
  - While inside the Royal Pantry: (a) loaded ingredients stay preserved inside the appliance (freeing 2–4 board tiles equal to loaded slots!), (b) an active `COOKING` timer **continues counting down normally**, and (c) the Pantry slot displays a miniature status badge (e.g., `2/3` loaded, `00:18` ticking, or green `READY` dot).
  - **Guardrail**: Players cannot stash the *last* active copy of an appliance required by a currently pinned tutorial task; non-tutorial appliances can always be stashed and retrieved freely.
- **`(i)` Reverse-Trace Tooltip & Recipe Atlas**:
  - Tapping `(i)` on any **Order Card**, **Board Item**, or **Recipe Atlas Entry** displays the full deterministic path:
    `[Generator(s)] → [Merge Tiers Required] → [Appliance + Min Level + Exact Slots] → [Cook Duration] → [Output Dish]`.
  - Undiscovered recipes display their required appliance silhouette and **ingredient chain icons with `?` tier hints** once the appliance is unlocked, eliminating blind trial-and-error. If a player inserts an invalid ingredient combination into an appliance, the UI shakes gently (`300ms` invalid-combo feedback) and lets the player **tap an inserted slot to eject the ingredient back onto an empty board tile** (zero lost ingredients!).

---

## 4. Complete Item & Recipe Catalog

### 4.1 Item Chain Catalog (`86` Craftable/Mergeable/Reward Items + `59` Producer/Appliance Tiers = `145` Total `ItemDef`s)

#### Chain 1: `CHAIN_BAKERY` (7 Tiers — Source: `gen_pantry`)
| ID | Lv | EN Name | UZ Name (`uz-Latn`) | Sell (`🪙`) | Bubble (`💎`) |
|---|---:|---|---|---:|---:|
| `bak_1` | 1 | Stone-Milled Flour | Tegirmon Uni | 1 | 0 |
| `bak_2` | 2 | Kneaded Dough | Xamir Zuvalasi | 2 | 0 |
| `bak_3` | 3 | Layered Butter Pastry | Qatlama Xamir | 5 | 4 |
| `bak_4` | 4 | Warm Hearth Non | Issiq Tandir Non | 10 | 8 |
| `bak_5` | 5 | Golden Honey Brioche | Asalli Bulochka | 22 | 16 |
| `bak_6` | 6 | Royal Almond Tart | Shohona Bodom Torti | 48 | 30 |
| `bak_7` | 7 | Crown Sovereign Cake | Tojli Shohona Tort | 105 | 55 |

#### Chain 2: `CHAIN_DAIRY` (6 Tiers — Source: `gen_pantry` / `gen_cellar`)
| ID | Lv | EN Name | UZ Name (`uz-Latn`) | Sell (`🪙`) | Bubble (`💎`) |
|---|---:|---|---|---:|---:|
| `dai_1` | 1 | Farm Egg | Qishloq Tuxumi | 1 | 0 |
| `dai_2` | 2 | Churned Butter | Sariyogʻ | 3 | 0 |
| `dai_3` | 3 | Clotted Kaymak | Qaymoq | 6 | 5 |
| `dai_4` | 4 | Aged Mountain Cheese | Togʻ Pishlogʻi | 14 | 10 |
| `dai_5` | 5 | Truffle Cream | Tryufelli Qaymoq | 30 | 20 |
| `dai_6` | 6 | Royal Reserve Cheese Wheel | Shohona Pishloq Gʻildiragi | 65 | 38 |

#### Chain 3: `CHAIN_TEA` (7 Tiers — Source: `gen_tea` / `pass_herb_box`)
| ID | Lv | EN Name | UZ Name (`uz-Latn`) | Sell (`🪙`) | Bubble (`💎`) |
|---|---:|---|---|---:|---:|
| `tea_1` | 1 | Fresh Mint Leaf | Yangi Yalpiz Bargi | 1 | 0 |
| `tea_2` | 2 | Green Kok-Choy Leaves | Koʻk Choy Barglari | 2 | 0 |
| `tea_3` | 3 | Roasted Black Tea | Qora Choy | 5 | 4 |
| `tea_4` | 4 | Wildflower Honey Jar | Togʻ Asali | 11 | 9 |
| `tea_5` | 5 | Damascus Rosewater | Atirgul Suvi | 24 | 18 |
| `tea_6` | 6 | Crimson Saffron Threads | Qizil Zaʼfaron | 52 | 32 |
| `tea_7` | 7 | Grand Caravan Spice Coffer | Buyuk Karvon Ziravor Sandigʻi | 112 | 60 |

#### Chain 4: `CHAIN_ORCHARD` (7 Tiers — Source: `gen_orchard` / `pass_pomegranate`)
| ID | Lv | EN Name | UZ Name (`uz-Latn`) | Sell (`🪙`) | Bubble (`💎`) |
|---|---:|---|---|---:|---:|
| `orc_1` | 1 | Sunlit Apricot | Oftobli Oʻrik | 1 | 0 |
| `orc_2` | 2 | Honey Fig | Shirin Anjir | 3 | 0 |
| `orc_3` | 3 | Zesty Lemon | Xushboʻy Limon | 6 | 5 |
| `orc_4` | 4 | Ruby Pomegranate | Yoqut Anor | 13 | 10 |
| `orc_5` | 5 | Roasted Pistachio | Qovurilgan Pista | 28 | 20 |
| `orc_6` | 6 | Candied Fruit Medley | Shakarlangan Meva Tarelka | 60 | 35 |
| `orc_7` | 7 | Imperial Orchard Cornucopia | Shohona Bogʻ Savati | 125 | 65 |

#### Chain 5: `CHAIN_HEARTH` (7 Tiers — Source: `gen_hearth` / `pass_herb_box`)
| ID | Lv | EN Name | UZ Name (`uz-Latn`) | Sell (`🪙`) | Bubble (`💎`) |
|---|---:|---|---|---:|---:|
| `hea_1` | 1 | Sweet Onion & Garlic | Piyoz va Sarimsoq | 1 | 0 |
| `hea_2` | 2 | Cumin & Herb Bundle | Zira va Koʻkat | 3 | 0 |
| `hea_3` | 3 | Long-Grain Devzira Rice | Devzira Guruch | 7 | 5 |
| `hea_4` | 4 | Simmered Golden Broth | Oltin Bulyon | 15 | 11 |
| `hea_5` | 5 | Marbled Lamb Cuts | Sarxil Qoʻy Goʻshti | 32 | 22 |
| `hea_6` | 6 | Smoked Rib Crown | Dudlangan Qovurgʻa | 68 | 40 |
| `hea_7` | 7 | Sovereign Butcher's Roast | Shohona Goʻsht Toʻplami | 140 | 72 |

#### Chain 6: `CHAIN_CRAFT` (7 Tiers — Source: `gen_tableware`)
| ID | Lv | EN Name | UZ Name (`uz-Latn`) | Sell (`🪙`) | Bubble (`💎`) |
|---|---:|---|---|---:|---:|
| `cra_1` | 1 | River Clay | Sopol Loyi | 1 | 0 |
| `cra_2` | 2 | Cobalt Glaze Bowl | Zangori Kosa | 3 | 0 |
| `cra_3` | 3 | Hammered Copper Cup | Mis Piyola | 7 | 5 |
| `cra_4` | 4 | Silk Embroidered Napkin | Ipak Dastroʻmol | 16 | 12 |
| `cra_5` | 5 | Gilded Samovar Tray | Zarhal Patnis | 34 | 24 |
| `cra_6` | 6 | Heraldic Wax-Sealed Decanter | Gerbli Koʻza | 72 | 42 |
| `cra_7` | 7 | Royal Coat-of-Arms Goblet | Qirollik Gerbli Qadah | 150 | 78 |

#### Chain 7: `CHAIN_ALCHEMY` (6 Tiers — Source: `gen_cellar`, Wing 4+)
| ID | Lv | EN Name | UZ Name (`uz-Latn`) | Sell (`🪙`) | Bubble (`💎`) |
|---|---:|---|---|---:|---:|
| `alc_1` | 1 | Dewdrop Mineral Vial | Buloq Suvi Shishasi | 2 | 0 |
| `alc_2` | 2 | Crushed Pomegranate Peel | Anor Poʻsti Kukuni | 5 | 0 |
| `alc_3` | 3 | Black Truffle Shavings | Qora Tryufel | 12 | 9 |
| `alc_4` | 4 | Amber Botanical Essence | Kahrabo Oʻsimlik Essensiyasi | 26 | 18 |
| `alc_5` | 5 | Distilled Sovereign Tonic | Shohona Eliksir | 58 | 36 |
| `alc_6` | 6 | Grandfather's Golden Elixir | Boboning Oltin Eliksiri | 130 | 70 |

#### Chain 8: `CHAIN_REWARD` (16 Mergeable Reward Items)
- **Coin Pouches (`coin_1..5`)**: `coin_1` Copper Penny Pouch (*Mis Tanga Xaltasi*, `2 🪙`) → `coin_2` Silver Crown Pile (*Kumush Tanga Toʻplami*, `6 🪙`) → `coin_3` Guild Gold Satchel (*Oltin Tanga Xaltasi*, `15 🪙`) → `coin_4` Royal Crown Chestlet (*Qirollik Tanga Qutisi*, `38 🪙`) → `coin_5` Sovereign Treasury Coffer (*Shohona Xazina Sandigʻi*, `95 🪙`).
- **Energy Flasks (`energy_1..4`)**: `energy_1` Energy Sip (*Quvvat Tomchisi*, `2 ⚡`) → `energy_2` Small Energy Vial (*Kichik Quvvat Shishasi*, `6 ⚡`) → `energy_3` Royal Energy Flask (*Shohona Quvvat Kolbasi*, `18 ⚡`) → `energy_4` Grand Elixir Decanter (*Buyuk Quvvat Koʻzasi*, `50 ⚡`).
- **Gem Clusters (`gem_1..4`)**: `gem_1` Sapphire Shard (*Yoqut Parchasi*, `1 💎`) → `gem_2` Cut Gem Trio (*Uch Yoqut Tosh*, `3 💎`) → `gem_3` Royal Gem Brooch (*Yoqut Toʻgʻnogʻich*, `8 💎`) → `gem_4` Crown Jewel Cluster (*Toj Yoqut Majmuasi*, `22 💎`).
- **Heirloom Chests (`chest_1..3`)**: `chest_1` Wooden Supply Chest (*Yogʻoch Taʼminot Sandigʻi*, `30m` unlock → 4 drops) → `chest_2` Brass Manor Chest (*Mis Qasr Sandigʻi*, `2h` unlock → 7 drops) → `chest_3` Royal Sapphire Coffer (*Shohona Yoqut Sandiq*, `4h` unlock → 11 drops).

*(Note: `CHAIN_CUISINE` adds the 23 explicit cooked dishes defined in §4.2 below, bringing craftable/mergeable/reward items to `7+6+7+7+7+7+6+16+23 = 86` items, plus `36` primary generator tiers, `8` passive spawner tiers, and `15` appliance tiers = `145` total `ItemDef`s.)*

---

### 4.2 Complete Multi-Ingredient Recipe Matrix (23 Royal & Silk Road Dishes)

Every recipe below unites Uzbek royal hearth heritage with continental royal palace cuisine, specifies exact ingredient IDs, minimum appliance tier, monotonic cook time, sell value, XP on claim, and order valuation benchmark.

| Dish ID | EN Dish Name | UZ Dish Name (`uz-Latn`) | Appliance (Min Tier) | Exact Ingredient Slots | Cook Time | Sell (`🪙`) | Claim XP | Order Benchmark (`🪙`) |
|---|---|---|---|---|---:|---:|---:|---:|
| `dish_honey_non_toast` | Honey Butter Non | Asalli Sariyogʻli Non | `app_skillet` (Lv1) | `bak_2` + `dai_2` | 8s | 8 | 4 | 18 |
| `dish_fried_eggs` | Hearth-Seared Farm Eggs | Tovada Qovurilgan Tuxum | `app_skillet` (Lv1) | `dai_1` + `dai_2` | 6s | 7 | 4 | 16 |
| `dish_caramel_figs` | Caramelized Honey Figs | Asalli Qovurilgan Anjir | `app_skillet` (Lv1) | `orc_2` + `tea_4` | 12s | 18 | 6 | 38 |
| `dish_lamb_qovurma` | Spiced Lamb Qovurma | Ziravorli Qoʻzi Qovurmasi | `app_skillet` (Lv1) | `hea_5` + `hea_1` | 18s | 42 | 9 | 88 |
| `dish_truffle_omelet` | Royal Truffle Omelet | Shohona Tryufelli Omlet | `app_skillet` (Lv2) | `dai_1` + `dai_5` | 20s | 45 | 10 | 95 |
| `dish_spice_paste` | Aromatic Hearth Paste | Xushboʻy Ziravor Pastasi | `app_mortar` (Lv1) | `hea_1` + `hea_2` | 10s | 7 | 4 | 16 |
| `dish_kaymak_pistachio` | Whipped Pistachio Kaymak | Pistali Koʻpirtirilgan Qaymoq | `app_mortar` (Lv1) | `dai_3` + `orc_5` | 18s | 42 | 9 | 88 |
| `dish_almond_halva` | Royal Honey Halva | Shohona Asalli Xolva | `app_mortar` (Lv2) | `bak_1` + `tea_4` + `orc_5` | 28s | 50 | 10 | 108 |
| `dish_herbal_glaze` | Botanist's Herbal Glaze | Bogʻbonning Koʻkatli Glazuri | `app_mortar` (Lv2) | `tea_1` + `orc_3` + `hea_2` | 25s | 18 | 7 | 42 |
| `dish_elixir_reduction` | Sovereign Alchemy Reduction | Shohona Kimyo Ekstrakti | `app_mortar` (Lv3) | `alc_1` + `alc_2` + `alc_4` + `tea_6` | 45s | 105 | 14 | 220 |
| `dish_mint_green_tea` | Fresh Mint Kok-Choy | Yalpizli Koʻk Choy | `app_samovar` (Lv1) | `tea_1` + `tea_2` | 8s | 6 | 4 | 15 |
| `dish_pomegranate_sherbet` | Ruby Pomegranate Sherbet | Yoqut Anor Sharbati | `app_samovar` (Lv1) | `orc_4` + `orc_3` | 14s | 24 | 7 | 52 |
| `dish_saffron_samovar_chai` | Saffron Samovar Chai | Zaʼfaronli Samovar Choyi | `app_samovar` (Lv2) | `tea_3` + `tea_4` + `tea_6` | 24s | 82 | 12 | 175 |
| `dish_rosewater_cordial` | Imperial Rosewater Cordial | Shohona Atirgul Sharbati | `app_samovar` (Lv2) | `tea_5` + `orc_4` + `alc_1` | 30s | 52 | 11 | 112 |
| `dish_tandir_samsa` | Golden Hearth Samsa | Oltin Tandir Somsasi | `app_oven` (Lv1) | `bak_3` + `hea_5` | 22s | 46 | 10 | 98 |
| `dish_lemon_tartlet` | Glazed Royal Lemon Tartlet | Limonli Qirollik Pishirigʻi | `app_oven` (Lv1) | `bak_3` + `orc_3` | 18s | 16 | 6 | 36 |
| `dish_apricot_galette` | Sunlit Apricot Galette | Oʻrikli Oltin Galeta | `app_oven` (Lv2) | `bak_3` + `orc_1` + `tea_4` | 35s | 28 | 8 | 62 |
| `dish_pistachio_baklava` | Royal Pistachio Baklava | Shohona Pistali Paxlava | `app_oven` (Lv2) | `bak_3` + `orc_5` + `tea_4` | 48s | 56 | 11 | 120 |
| `dish_crown_lamb_rack` | Roasted Crown Lamb Rack | Tandirda Pishgan Qirollik Qovurgʻasi | `app_oven` (Lv2) | `hea_6` + `hea_2` + `dai_2` | 60s | 92 | 14 | 195 |
| `dish_banquet_shurpa` | Hearth Banquet Shurpa | Qasr Bazm Shoʻrvasi | `app_kazan` (Lv1) | `hea_4` + `hea_5` + `hea_1` | 40s | 62 | 12 | 132 |
| `dish_tashkent_plov` | Tashkent Royal Plov | Toshkent Shohona Oshi | `app_kazan` (Lv1) | `hea_3` + `hea_5` + `hea_2` | 55s | 55 | 12 | 118 |
| `dish_saffron_feast_platter` | Saffron Feast Platter | Zaʼfaronli Bazm Lagani | `app_kazan` (Lv2) | `hea_3` + `hea_5` + `tea_6` + `cra_5` | 90s | 145 | 18 | 310 |
| `dish_royal_sovereign_banquet` | Grandfather's Sovereign Banquet | Boboning Shohona Dasturxoni | `app_kazan` (Lv3) | `dish_tashkent_plov` + `dish_tandir_samsa` + `cra_6` + `alc_4` | 120s | 210 | 24 | 440 |

*Key Integrity Check:* Every dish uses **only** ingredients from generators/appliances unlocked at or before that dish's Wing, and every slot count (`2..4`) matches the appliance's tier capacity.

---

## 5. Storage & Anti-Deadlock Engine

The prototype had zero deadlock protection (`canFulfillOrder` ignored the backpack, no order reroll existed, no generator storage existed, and a full 42/42 board with unmergeable items soft-locked the player). Echoes Manor eliminates every deadlock vector via **five interlocking guarantees**:

### 5.1 Expandable Royal Pantry (5 → 45 Slots)
- **Starting Capacity**: **5 free slots** (matching *Gossip Harbor* discipline).
- **Expansion Cap**: Expandable up to **45 permanent slots** using Sapphire Gems (`💎`) (plus **+1 Permanent Pantry Slot** unlocked at the Wing 3 Milestone (`T54`), and **+2 Temporary Seasonal Pantry Slots** while Royal Pass is active; when a season ends, any items in expired temporary slots stay safely retrievable in read-only overflow until moved).
- **Expansion Cost Curve**: First 5 expansions (`6→10`): `50, 60, 75, 95, 120 💎`; next 10 (`11→20`): `150 + 25*(slot-11) 💎` (`150..375 💎`); slots `21→45`: `400 + 30*(slot-21) 💎` (`400..1,120 💎`).
- **Contents Allowed**: Any unlocked `ITEM` (ingredients, cooked dishes, tableware, reward items) AND any `APPLIANCE` (idle, loading, cooking, or ready).

### 5.2 Free Dedicated Generator Workshop Drawer
- **Purpose**: Low-tier generator & appliance upgrade parts (`Lv1–Lv2`) no longer consume board tiles or Pantry slots while waiting for a matching pair.
- **Capacity**: **12 free dedicated slots** unlocked immediately in Day 1 (`T01`).
- **Behavior**: Tapping/dragging a Lv1–Lv2 generator/appliance upgrade part onto the Workshop icon stores it for free; whenever a matching part exists on the board or inside the Workshop Drawer, a shimmering green badge alerts the player and allows **one-tap direct merge** inside the drawer!

### 5.3 Pantry-Aware Order Fulfillment (`canFulfillOrder`)
Fixing `GameEngine.kt:408-422`:
- `canFulfillOrder(state, order)` aggregates counts across **both**:
  1. Unlocked, non-bubble `BoardTile`s (`!it.isLocked && !it.isBubble && it.itemId != null`)
  2. `state.pantrySlots` (`itemId` directly stored in Pantry; *note:* ingredients locked *inside* a cooking appliance are NOT consumed until claimed).
- On `deliverOrder`, items are consumed **Board-first** (freeing board space), then **Pantry** if remaining units are needed. Both Board and Pantry items trigger green `SERVE` pulse affordances on Order Cards.

### 5.4 Dynamic Order Feasibility Validator
Every generated order (Normal, Rush, or Evidence) passes `OrderFeasibilityValidator.validate(order, unlockedGenerators, unlockedAppliances, applianceTiers)`:
1. Every required item's **Primary Generator** must already be unlocked (`genId in state.unlockedGenerators`).
2. If the required item is a `CHAIN_CUISINE` dish, its **Appliance** must be unlocked AND `state.applianceMaxTier[appId] >= recipe.minTier`.
3. **Max Complexity Cap by Day**:
   - Days 1–2: Max 1 dish/item per order, max ingredient tier Lv3.
   - Days 3–6: Up to 2 items per order, max tier Lv5.
   - Days 7–15: Up to 3 items per order (1 centerpiece dish/craft + 1–2 medium items), max tier Lv7.

### 5.5 Safe Sell / Recycle, Order Reroll & 49/49 Emergency Board Rescue
- **Safe Sell / Recycle**: Any unlocked `ITEM` that is **not** an active `GENERATOR` (`Lv1–Lv6` — ALL active `GENERATOR` tiers explicitly protected from deletion), `PASSIVE_SPAWNER`, `APPLIANCE`, or unique `Evidence Clue` can be sold for `item.sellValue` (`🪙`) from the Selected Tile Inspector. Selling items ≥ Lv5 triggers a 1-tap `"Confirm Sell?"` guard to prevent accidental loss of high-tier crafts.
- **Order Reroll System**:
  - **1 Free Reroll / day** (resets at `00:00` local/UTC anchor) on any **Normal** order slot (cannot reroll active Tutorial or Special Evidence Orders).
  - Additional rerolls cost `10 💎` (or `1 RV` if daily RV cap allows), regenerating a valid order from a different item chain.
- **Emergency 49/49 Board-Full Rescue Protocol**:
  - Whenever `board.count { it.itemId == null } == 0` (49/49 full):
    1. First, auto-highlight any valid merge pair on the board (after `3s` idle) or suggest stashing into empty Pantry slots.
    2. **True Deadlock Trigger**: If `emptyTiles == 0` AND `validMergesOnBoard == 0` AND `pantryFreeSlots == 0` AND `sellableBoardItems == 0` (e.g., player filled all 49 tiles + Pantry with non-sellable generators, appliances, clues, crates, and `Lv2+` cobwebbed tiles):
       - The engine grants **up to `2` Temporary Emergency Grace Buffer Slots** (visible as a golden floating overflow tray above the board) **plus free temporary Pantry swaps** whenever synthesizing a `Lv2+` item is required to clear a `49/49` + full-Pantry cobweb lock, allowing the player to temporarily park non-sellable generators/appliances or stage `2 × Lv1` spawns to merge into `Lv2+` until board space recovers, after which the grace buffer closes automatically. *(Board Cap & Future-Season Hardening: Season 1 pre-seeded board cobwebs are strictly capped at **`<= Lv2`**, guaranteeing `2` Emergency Grace Buffer Slots + free temporary Pantry swaps always suffice; in any future season featuring `Lv3+` cobwebs, `AntiDeadlockGuard` scales Emergency Grace Buffer capacity dynamically up to **`3` slots**.)*

---

## 6. Order & Meta-Progression Loop

### 6.1 4-Slot Dynamic Order Queue
Upgrading the prototype's 3 flat order cards (`GameCatalog.kt:828-914`), Echoes Manor displays **3–4 concurrent Order Cards** in the top Castle Courtyard Counter:

| Slot Type | Active Slots | Requester Cast / Guests | Timing & Rewards |
|---|---:|---|---|
| **Normal Noble & Guild Orders** | 2–3 slots (3rd unlocks at Day 2) | Visiting Guild Merchants, Royal Gardeners, Kitchen Apprentices, Lady Yasmin, Chef Davron | Unlimited duration. Rewards **Royal Crowns (`🪙`)** + **Player XP** + occasional **Heirloom Chest Lv1** (every 5th order). |
| **Timed Rush Orders** | 1 rotating slot (unlocks Day 3, spawns every 4h or after 4 Normal orders) | Traveling Silk Road Envoys & Court Messengers | **15-minute** or **30-minute** countdown (`elapsedRealtime`). Completing before expiry grants **+35% Bonus Coins (`🪙`)** + **Card Pack (1–2 cards)**! On expiry, gracefully converts to a standard Normal Order (zero punishment). |
| **Special Evidence Orders** | 1 pinned slot (2 per Day = **30 across Season 1**) | **Magistrate Kamila** & **Archivist Nigora** | Narrative-gated orders tied to current Day's mystery (e.g., *Day 2: Fresh Mint Kok-Choy [`dish_mint_green_tea`]*; *Day 10: Heraldic Wax-Sealed Decanter + Royal Truffle Omelet [`cra_6` + `dish_truffle_omelet`]*). Rewards **Coins (`🪙`)** + **+2 Heirloom Stars (`⭐`)** + **Clue Dossier Pin** for the Mystery Clue Board. |

### 6.2 Dynamic Difficulty Pacing
Order difficulty smoothly adapts to player state via an **Energy-Equivalent Budget (`EEB`)**:
- Each item tier has an empirical `EEB` (mean `⚡` taps required to synthesize it).
- **Order Generator Algorithm**:
  - *Easy Slot (Slot 1)*: Targets `12–25 ⚡` EEB (quick 1–2 min dopamine hit, keeps Banquet Streak alive).
  - *Medium Slot (Slot 2)*: Targets `30–65 ⚡` EEB (uses 1 cooked dish or Lv4–5 chain item).
  - *Anchor/High Slot (Slot 3)*: Targets `75–160 ⚡` EEB (multi-slot Oven/Kazan dish + craft item; high Coin payout + Chest/Card Pack reward).
  - *Anti-Repeat Guard*: Never requests the exact same primary dish across two adjacent orders in the same slot.

### 6.3 Castle Restoration & Chore Book Synergy
1. **Earn Coins (`🪙`) & Stars (`⭐`) on the Board**: Normal/Rush Orders mint `🪙`; Special Evidence Orders mint `🪙` + `⭐` + Clues.
2. **Spend Coins (`🪙`) in the Chore Book**: Each of the **15 Days** has **6 Chore Book Tasks** (**90 Tasks total** across 5 Wings). Players spend Coins (`🪙`) to clear rubble, repair arches, choose **3-Style Castle Decor** (previewed live via a collapsible 28% bottom drawer rather than a full-blocking modal), and question suspects in crisp 2–4 line dialogue beats.
3. **Earn & Spend Heirloom Stars (`⭐`) Across Chore Book, Day Chests & Evidence Orders**: Starting from a **`0 ⭐` starter balance** (with `T01 = 0 ⭐`), players earn **`180 ⭐` in Season 1** (`12 ⭐/day`: **`90 ⭐`** from Chore Book tasks + **`30 ⭐`** from 15 Day Completion Chests awarded *after* task 6 of each Day + **`60 ⭐`** from 30 Special Evidence Orders). Across Wings 1–5, players spend **`178 ⭐`** (`30 + 34 + 34 + 36 + 44`, with `T90` costing **`16 ⭐`** so it is reachable *before* Day 15's Completion Chest), leaving **`+2 ⭐` from the Day 15 Completion Chest** as the **Season 2 Northern Towers starter carry-over**.
4. **Spend Heirloom Stars (`⭐`) on Wing Unlocks & Grand Reveal Ceremonies**: Spending accumulated `⭐` unlocks Wings 2–5 and triggers each Wing's full-screen before→after **Grand Reveal Ceremony**, unveiling new generators, appliances, passive auto-spawners, and the truth behind Grandfather Rustam's disappearance.
