# 03 — Economy, Pacing, LiveOps, and Monetization Model

**Document Status:** Canonical Design Specification (Area 3)  
**Companion Documents:** `00_MASTER_OVERVIEW_AND_BASELINE_DELTA.md`, `02_CORE_MERGE_CULINARY_AND_META_MECHANICS.md`  
**Baseline Replaced:** Prototype `GameEngine.kt` (`maxEnergy = 60`, `20s` regen, uncapped `25 🪙 → +25 ⚡` blocking `10 💎 → +50 ⚡`, 49-star flat track, cosmetic XP, zero shop/LiveOps/monetization) and prior `implementation_plan.md` (zero economy math, contradictory `48/60` vs. `45/50` energy HUDs).

---

## 1. Unified Currency Architecture & Prototype Bug Resolutions

### 1.1 Canonical 5-Currency & Progression Matrix
All screens share one invariant Top HUD (`Level Ring | Energy X/Cap | Royal Crowns 🪙 | Sapphire Gems 💎 | Heirloom Stars ⭐ | UZ/EN Pill | Settings`).

| Currency / Metric | Starting Balance | Cap / Formula | Primary Faucets (Sources) | Primary Sinks (Drains) |
|---|---|---|---|---|
| **Energy (`⚡`)** | `100 / 100` | Base cap `100` (`+2` per Player Level from Lv2 to Lv16 → max **`130 ⚡`**). Regen: **`1 ⚡ / 120s`** (full `100` in `200m`; `130` in `260m`). Overflow hard cap from flasks/IAP: `500 ⚡`. | Passive regen, Level-Up full refill, Energy Flasks (`2 / 6 / 18 / 50 ⚡`), Daily Royal Decrees, Capped Coin-to-Energy (`50 🪙 → +25 ⚡`), Gem Refills (`+100 ⚡`), RV (`2 × +25 ⚡/day`), Bundles/Pass. | Generator taps (`1 ⚡ / tap`). Passive Auto-Spawners & Appliances cost `0 ⚡` once ingredients are spawned. |
| **Royal Crowns / Coins (`🪙`)** | `60 🪙` | Uncapped integer wallet | Normal & Rush Orders (`15–440 🪙`), Evidence Orders, Coin Pouches (`2 / 6 / 15 / 38 / 95 🪙`), Safe Sell/Recycle, Timed Bubble expiry (`coin_1 = 2 🪙`), Daily Shop Coin Freebie. | **Chore Book Story & Renovation Tasks** (primary sink: `19,700 🪙` across Season 1), Capped Coin-to-Energy booster (`50 🪙 × max 2/day = 100 🪙/day`), Daily Shop low-tier ingredient deals. |
| **Sapphire Gems (`💎`)** | `25 💎` | Uncapped integer wallet | Gem Clusters (`1 / 3 / 8 / 22 💎`), Level-Up Royal Chests, Daily Royal Decrees, Card Album set jackpots, Royal Pass milestones, Direct Gem Packs & Bundles. | Royal Pantry expansion (`50..1,120 💎`), Timed Bubble unlocks (`4..78 💎`), Generator Cooldown skips (`2..12 💎`), Appliance Instant Finish (`1..4 💎`), Escalating Energy Refills (`10/20/40/80 💎`), Extra Order Rerolls (`10 💎`). |
| **Heirloom Stars (`⭐`)** | `0 ⭐` | Season 1 total earned: **`180 ⭐`** (`178 ⭐` S1 spend + `+2 ⭐` S2 carry-over) | Chore Book Tasks (`90 ⭐`, `6 ⭐/day` across 15 Days), Day Completion Chests (`15 × 2 = 30 ⭐`, awarded after task 6 of each Day), Special Evidence Orders (`30 × 2 = 60 ⭐`). *(Zero Star drops on board.)* | **Wing Unlocks & Grand Reveal Ceremonies** (`30 + 34 + 34 + 36 + 44 = 178 ⭐` across Wings 1–5; `T01 = 0 ⭐`, daily spends `4..18 ⭐`, leaving `+2 ⭐` from Day 15 Chest for Season 2 Northern Towers). |
| **Player XP & Level** | `0 XP` (Lv1) | `XP_next(L) = round(100 × L^1.25)` | Merges (`1–4 XP` + `+2` crate crack, `+3` cobweb clear, `+5` discovery), Appliance claims (`4–24 XP`), Orders (`15–50 XP`), Chore Tasks (`25–60 XP`). | Unlocks `+2 Max Energy` per level (Lv2–16, max `130 ⚡`), instant refill to `maxEnergy`, and a **Royal Level Chest**. |

### 1.2 Explicit Prototype Economy Bug Fixes
1. **Unreachable Gem Energy Refill (`GameEngine.kt:466-497`)**:
   - *Prototype Flaw*: `buyEnergyWithCoins` checked `if (state.coins < 25) return buyEnergyWithGems(state)`, making Gem energy purchases impossible whenever `coins >= 25`, and allowed buying energy above `maxEnergy` infinitely with cheap coins (`25 🪙`).
   - *Canonical Fix*: Separate explicit UI buttons inside the **Energy Refill Sheet** (tapping `+` on the Energy pill):
     - **Coin-to-Energy Booster**: Costs `50 🪙 → +25 ⚡`, strictly capped at **2 purchases per day** (`dailyCoinEnergyPurchases < 2`) AND **blocked whenever `energy >= maxEnergy`** (with clear bilingual tooltip explaining full cap / daily limit).
     - **Gem Energy Refill**: Always directly selectable regardless of Coin balance; grants **`+100 ⚡`** (can push above `maxEnergy` up to `500 ⚡` hard cap) at daily escalating cost **`10 💎 → 20 💎 → 40 💎 → 80 💎`** (resets at `00:00` daily; 5th+ daily purchase remains `80 💎`).
     - **Rewarded Video Refill**: Separate button (`Watch Ad → +25 ⚡`, max `2/day`, blocked if `energy >= maxEnergy`).
2. **Cosmetic Player Level (`GameEngine.kt:244, 456, 552`)**:
   - *Prototype Flaw*: `playerLevel = 1 + (totalXp / 30)` had zero gameplay reward.
   - *Canonical Fix*: Geometric XP curve (`100 × level^1.25`), `+2 Max Energy` per level up to Lv16 (`130 ⚡`), full energy refill on level-up (if `energy < newMaxEnergy`, sets `energy = newMaxEnergy`; if already above via flasks, adds `+25 ⚡` bonus), and spawns a **Royal Level Chest** onto the board or Reward Tray.
3. **49-Star Flat Cap & Coin Inflation (`GameCatalog.kt:490-824`)**:
   - *Prototype Flaw*: Orders paid Stars AND Coins while Tasks only consumed Stars, leaving Coins with a single `25 🪙` sink.
   - *Canonical Fix*: **Coins (`🪙`) pay for all 90 Chore Book Tasks** (`19,700 🪙` sink), while **Heirloom Stars (`⭐`) are strictly gated to Chore Book progression + Evidence Orders** (`180 ⭐` total) to unlock Castle Wings & Grand Reveals.

---

## 2. Quantitative Faucet vs. Sink Tables & Pacing Simulation

### 2.1 Player Level XP & Max Energy Progression Table (Lv1–Lv16)
Formula: $\text{XP}_{\text{req}}(L \to L+1) = \text{round}(100 \times L^{1.25})$

| Level | Max Energy (`⚡`) | XP to Next Level | Cumulative XP | Level-Up Royal Chest Contents |
|---:|---:|---:|---:|---|
| **1** | 100 | 100 | 0 | Starter state (`100 ⚡`, `60 🪙`, `25 💎`) |
| **2** | 102 | 238 | 100 | Refill to `102 ⚡` + `5 💎` + `1 × gen_pantry` Lv1 part |
| **3** | 104 | 395 | 338 | Refill to `104 ⚡` + `6 💎` + `1 × energy_2` (`6 ⚡`) + `1 × coin_2` (`6 🪙`) |
| **4** | 106 | 566 | 733 | Refill to `106 ⚡` + `8 💎` + `1 × chest_1` (Wooden Supply Chest) |
| **5** | 108 | 748 | 1,299 | Refill to `108 ⚡` + `10 💎` + `1 × gen_tea` Lv1 part + Card Pack (2-card) |
| **6** | 110 | 939 | 2,047 | Refill to `110 ⚡` + `10 💎` + `1 × energy_3` (`18 ⚡`) |
| **7** | 112 | 1,139 | 2,986 | Refill to `112 ⚡` + `12 💎` + `1 × chest_2` (Brass Manor Chest) |
| **8** | 114 | 1,345 | 4,125 | Refill to `114 ⚡` + `12 💎` + `1 × gen_orchard` Lv1 part + Card Pack (3-card) |
| **9** | 116 | 1,559 | 5,470 | Refill to `116 ⚡` + `15 💎` + `1 × energy_3` (`18 ⚡`) |
| **10** | 118 | 1,778 | 7,029 | Refill to `118 ⚡` + `15 💎` + `1 × chest_2` + Card Pack (3-card) |
| **11** | 120 | 2,003 | 8,807 | Refill to `120 ⚡` + `18 💎` + `1 × gen_hearth` Lv1 part |
| **12** | 122 | 2,233 | 10,810 | Refill to `122 ⚡` + `20 💎` + `1 × chest_3` (Royal Sapphire Coffer) |
| **13** | 124 | 2,468 | 13,043 | Refill to `124 ⚡` + `22 💎` + `1 × energy_4` (`50 ⚡`) |
| **14** | 126 | 2,708 | 15,511 | Refill to `126 ⚡` + `25 💎` + `1 × gen_tableware` Lv2 part + Card Pack (4-card) |
| **15** | 128 | 2,952 | 18,219 | Refill to `128 ⚡` + `28 💎` + `1 × chest_3` |
| **16** | **130** | — (cap) | **21,171** | Refill to `130 ⚡` + `35 💎` + **1 × Grand Elixir + 5-Card Royal Pack** |

*Note:* Levels 17+ require `3,200 + 250*(L-16)` XP, hold `maxEnergy` at `130 ⚡`, and continue granting full energy refills + `25 💎` + `chest_3`.

### 2.2 Per-Action & Mergeable Reward Valuation Formulas
- **Merge XP Formula**: $\text{XP}_{\text{merge}}(k) = 1 + \lfloor (k - 1)/3 \rfloor + 2\cdot\text{cracks} + 3\cdot\text{cobweb} + 5\cdot\text{firstDiscovery}$ (where $k$ is resulting item tier).
- **Super-Linear Mergeable Reward Curves**:
  - **Coin Pouches (`coin_1..5`)**: `2 → 6 → 15 → 38 → 95 🪙` (efficiency rises from `2.00` to `5.94 🪙` per Lv1 unit, rewarding patience and board-space management).
  - **Energy Flasks (`energy_1..4`)**: `2 → 6 → 18 → 50 ⚡` (`2.00` to `6.25 ⚡` per Lv1 unit).
  - **Gem Clusters (`gem_1..4`)**: `1 → 3 → 8 → 22 💎` (`1.00` to `2.75 💎` per Lv1 unit).
- **Order Coin Valuation Formula**:
  $$\text{OrderCoins} = \text{round}\left(\sum_{i \in \text{items}} \text{EEB}(i) \times \text{TierFactor}(i) \times \text{RushMult}\right)$$
  where baseline `Coins / ⚡` conversion is **`0.95 🪙/⚡`** on Day 1 (quick onboarding) scaling smoothly to **`1.85–2.25 🪙/⚡`** for complex multi-appliance Lv2–Lv3 dishes by Days 10–15 (`RushMult = 1.35` for Timed Rush Orders).

### 2.3 Story Day 1–15 Mathematical Balance (Faucets vs. Sinks)
The table below models **every Story Day (Days 1–15)** across all 5 Wings, verifying exact Coin, Energy, Star, Gem, and XP equilibrium.

| Story Day (Wing) | Avg Orders Cleared | Energy Spent (`⚡`) | Coins Earned (`🪙` Orders+Pouches+Bonus) | Chore Book Cost (`🪙`) | Coin-to-Energy + Shop Sink (`🪙`) | Net Coin Delta (`🪙`) | Stars Earned / Wing Spend (`⭐`) | XP Earned |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **Day 1 (W1)** | 13 | 360 | 430 | 380 | 50 | 0 *(+60 start)* | +12 / **-4** *(T01:0, T06:4; Cum 12/4, Net +8)* | 780 |
| **Day 2 (W1)** | 15 | 420 | 540 | 480 | 50 | +10 | +12 / **-8** *(T12:8; Cum 24/12, Net +12)* | 920 |
| **Day 3 (W1)** | 17 | 480 | 670 | 600 | 50 | +20 | +12 / **-18** *(T18:18, W1 Reveal; Cum 36/30, Net +6)* | 1,080 |
| **Day 4 (W2)** | 18 | 520 | 810 | 720 | 100 | -10 | +12 / **-12** *(T19:6, T24:6; Cum 48/42, Net +6)* | 1,180 |
| **Day 5 (W2)** | 19 | 560 | 960 | 850 | 100 | +10 | +12 / **-8** *(T30:8; Cum 60/50, Net +10)* | 1,290 |
| **Day 6 (W2)** | 20 | 600 | 1,100 | 980 | 100 | +20 | +12 / **-14** *(T36:14, W2 Reveal; Cum 72/64, Net +8)* | 1,410 |
| **Day 7 (W3)** | 21 | 650 | 1,240 | 1,120 | 100 | +20 | +12 / **-14** *(T37:8, T42:6; Cum 84/78, Net +6)* | 1,520 |
| **Day 8 (W3)** | 22 | 700 | 1,380 | 1,260 | 100 | +20 | +12 / **-8** *(T48:8; Cum 96/86, Net +10)* | 1,640 |
| **Day 9 (W3)** | 23 | 740 | 1,520 | 1,400 | 100 | +20 | +12 / **-12** *(T54:12, W3 Reveal; Cum 108/98, Net +10)* | 1,750 |
| **Day 10 (W4)** | 24 | 780 | 1,690 | 1,560 | 100 | +30 | +12 / **-16** *(T55:10, T60:6; Cum 120/114, Net +6)* | 1,860 |
| **Day 11 (W4)** | 25 | 820 | 1,850 | 1,720 | 100 | +30 | +12 / **-8** *(T66:8; Cum 132/122, Net +10)* | 1,980 |
| **Day 12 (W4)** | 26 | 860 | 2,010 | 1,880 | 100 | +30 | +12 / **-12** *(T72:12, W4 Reveal; Cum 144/134, Net +10)* | 2,090 |
| **Day 13 (W5)** | 27 | 900 | 2,190 | 2,060 | 100 | +30 | +12 / **-18** *(T73:10, T78:8; Cum 156/152, Net +4)* | 2,210 |
| **Day 14 (W5)** | 28 | 940 | 2,380 | 2,240 | 100 | +40 | +12 / **-10** *(T84:10; Cum 168/162, Net +6)* | 2,320 |
| **Day 15 (W5)** | 30 | 980 | 2,590 | 2,450 | 100 | +40 | +12 / **-16** *(T90:16, W5 Climax; Pre-Chest Cum 178/178 [D15: 16/16] → Post-Chest 180/178, Net +2 ⭐ S2)* | 2,460 |
| **Season 1 Total** | **328** | **10,310 ⚡** | **21,360 🪙** | **19,700 🪙** | **1,350 🪙** | **+310 🪙** *(+60 start = 370)* | **+180 / -178 ⭐** *(30+34+34+36+44; +2 ⭐ S2 carry-over)* | **24,490 XP** *(Lv17)* |

*Self-Check Verification:*
- Energy sum: `360+420+480+520+560+600+650+700+740+780+820+860+900+940+980 = 10,310 ⚡` (exact).
- Coins Earned sum: `430+540+670+810+960+1100+1240+1380+1520+1690+1850+2010+2190+2380+2590 = 21,360 🪙` (exact).
- Chore Book Cost sum: `380+480+600+720+850+980+1120+1260+1400+1560+1720+1880+2060+2240+2450 = 19,700 🪙` (exact).
- Coin-to-Energy + Shop Sink sum: `50+50+50+100*12 = 1,350 🪙` (exact).
- Net Coins: `21,360 - 19,700 - 1,350 = +310 🪙` (exact, preventing coin inflation while preserving a `~370 🪙` tactical buffer).
- Stars: `15 × 12 = +180 ⭐` earned (`90 ⭐` Chore tasks + `30 ⭐` from 15 Day Completion Chests awarded *after* task 6 of each Day + `60 ⭐` Evidence Orders, `0 ⭐` starter balance, `T01 = 0 ⭐`); daily Chore Book spends `4+8+18 + 12+8+14 + 14+8+12 + 16+8+12 + 18+10+16 = 178 ⭐` across Wings 1–5 (`30 + 34 + 34 + 36 + 44 = 178 ⭐`, with `T90 = 16 ⭐`). This proves `Cum Earned (pre-chest) >= Cum Spent` on all 15 Days including `T90` (`178 >= 178` before Day 15's Chest), leaving **`+2 ⭐` from the Day 15 Completion Chest** as the **Season 2 Northern Towers starter carry-over** (zero-deadlock balance).
- XP: `24,490 XP` crosses Lv16 (`21,171 XP`, unlocking the final `130 ⚡` Energy cap) and finishes Day 15 at **Player Level 17 (`24,371 XP` threshold)**!
- **XP Source Breakdown (`24,490 XP` across Days 1–15, `780–2,460 XP/day`)**:
  - **Chore Book Tasks (`25–60 XP`)**: `170–340 XP/day` (`3,975 XP` total across 90 Season 1 tasks).
  - **Orders (`15–50 XP`)**: `13–30 orders/day` (`~210–780 XP/day`).
  - **Merges, Cracks, Cobwebs, First Discoveries & Appliance Claims (`1–24 XP`)**: remaining `~400–1,340 XP/day` generated from `360–980 ⚡/day` (`20,515 XP` combined from Orders + board/appliance actions across Season 1).
  - *Balanced Day Benchmarks*: **Day 1**: `170 + 210 + 400 = 780 XP` (`170` Chore Tasks + `210` from 13 Orders + `400` from `360 ⚡` merges/cracks/cobwebs/claims); **Day 15**: `340 + 780 + 1,340 = 2,460 XP` (`340` Chore Tasks + `780` from 30 Orders + `1,340` from `980 ⚡` merges/claims).

### 2.4 D1 / D3 / D7 / D14 / D30 Retention & Cohort Pacing Model
Daily F2P Energy Budget breakdown (Engaged 4 sessions/day, no IAP):
- **Passive Regen Capture**: ~`320 ⚡/day` (morning full cap `100–130` + 3 spaced sessions).
- **Board Flasks + Chests**: ~`55 ⚡/day`.
- **Coin-to-Energy (`2 × 25`) + Decrees + Level Refills**: ~`65–85 ⚡/day`.
- **Optional Rewarded Ads (`2 × 25`)**: `0–50 ⚡/day` (mean `~35 ⚡`).
- **Total Active Daily Budget**: `~290 ⚡/day` (Casual, 2 sessions), `~485 ⚡/day` (Engaged, 4 sessions), `~610 ⚡/day` (Minnow), `~900 ⚡/day` (Dolphin).

| Cohort | D1 Milestone | D3 Milestone | D7 Milestone | D14 Milestone | D30 Milestone |
|---|---|---|---|---|---|
| **F2P Casual** *(2 sess/day, ~290 ⚡)* | Story Day 1 (`T05`) · Lv2 | Story Day 2 (`T11`) · Lv4 | **Wing 1 Reveal** + Story Day 4 · Lv7 | **Wing 2 Reveal** + Story Day 8 · Lv11 | **Wing 4 Reveal / Day 13–14** · Lv15 + 1st Card Set |
| **F2P Engaged** *(4 sess/day, ~485 ⚡)* | **Story Day 1 Complete** (`T06`) · Lv3 | **Wing 1 Reveal** (Day 3 Complete) · Lv6 | **Wing 2 Reveal** + Story Day 7 (`T39`) · Lv10 | **Wing 4 Unlock** (Day 11–12) · Lv13 | **Season 1 Climax (D21)** → Season 2 Prologue + **6/9 Card Sets** · Lv18 |
| **Minnow** *($5–$15/mo, Royal Pass + Starter)* | Story Day 2 (`T09`) · Lv4 | **Wing 2 Unlock** (Day 4) · Lv7 | **Wing 3 Unlock** (Day 8) · Lv11 | **Wing 5 Unlock** (Day 13–14) · Lv15 | **Season 1 Complete** + Season 2 Wing 6 + **8/9 Card Sets** · Lv20 |
| **Dolphin** *($30–$75/mo, Pass + Bundles + Refills)* | Story Day 2 Complete · Lv5 | **Wing 2 Mid** (Day 5) · Lv8 | **Wing 3 Reveal** (Day 9–10) · Lv12 | **Season 1 Complete** (Day 15 Climax cleared D12) · Lv16+ | **All 9/9 Card Sets Complete** + Leaderboard Top 5% · Lv24 |

### 2.5 Inflation Guards & Faucet/Sink Circuit Breakers
1. **Coin Inflation Guard**: High-tier orders never scale faster than Chore Book costs; if a player's `coins > 2.5 × currentDayChoreCost`, the **Daily Guild Merchant Shop** dynamically surfaces `1` high-value `🪙` sink offer (e.g., `Chest Lv1` or `Generator Part` for `250–600 🪙`) to keep coins meaningful.
2. **Energy Hoarding Guard**: Hard overflow cap of `500 ⚡` on Energy Flasks/Purchases prevents infinite multi-thousand energy banking that trivializes Weekend Events.
3. **Gem Sinks Scale with Progression**: Pantry slots (`50..1,120 💎`), Bubble unlocks (`4..78 💎`), and escalating Energy Refills (`10/20/40/80 💎`) ensure late-game gem balances remain actively demanded.

---

## 3. Day-1 LiveOps & Retention Systems

Echoes Manor ships with **five interlocked Day-1+ LiveOps loops** so players experience a "less stop, more go" cadence from session 1 rather than waiting for post-launch patches:

### 3.1 Daily Royal Decrees (5 Tiered Quests + Bonus Chest)
Resets every 24h (`00:00 UTC` / local rollover lock). Completing all 5 grants the **Daily Sovereign Chest**:
1. *Merge Mastery*: Perform `25 / 50` merges → `+15 ⚡`, `+20 🪙`
2. *Hearth Craft*: Cook `3` dishes in Royal Appliances → `+30 🪙`, `+25 XP`
3. *Court Service*: Fulfill `5` Orders → `+2 💎`, `+1 × 1-Star Card Pack`
4. *Treasury Builder*: Claim `2` Coin Pouches (Lv2+) or crack/clear `2` obstacles → `+20 ⚡`
5. *Manor Steward*: Complete `2` Chore Book Tasks → `+4 💎`, `+1 × energy_3` (`18 ⚡`)
- **5/5 Milestone Bonus Chest**: `+10 💎`, `+25 ⚡`, `+1 × 2-Star Card Pack`, `+100 Royal Pass Points`.

### 3.2 Banquet Win-Streak (Consecutive Order Multiplier)
- Unlocks at **Story Day 2**. Every Order delivered within a **4-hour rolling window** increments the **Banquet Streak Meter (`Tier 1 → Tier 5`)**:
  - Streak 1–2: `+10% Coins`
  - Streak 3–4: `+20% Coins` + `+1 bonus energy_1`
  - Streak 5 (Max): `+30% Coins` + drops `1 × gem_1` (`1 💎`) on board per order!
- Missing the 4-hour window drops the streak back 1 tier (never punishingly wiped to zero from a single sleep cycle if the player wakes within 8h via a **"Royal Grace Shield"** once per week).

### 3.3 Weekend Silk Road Festival (Friday 16:00 – Monday 04:00)
- **Structure**: A seasonal **3-day side event** featuring a dedicated **6×6 Silk Road Caravan Board** (shared `⚡` pool or dedicated *Caravan Tokens* earned from main-board orders — specifically **1 Caravan Token per `10 ⚡` spent on the main board**, keeping the main board primary!).
- **Milestone Track (12 Tiers)**: Rewards **Exclusive Wing Decor Banner**, **Generator Parts**, **Energy Flasks Lv4**, **4-Star & 5-Star Card Packs**, and a **Grand Festival Trophy** (`+75 💎` + `+100 ⚡` at Tier 12).

### 3.4 Royal Chronicle Card Album (9 Sets × 9 Cards = 81 Cards)
- **Season Length**: 45-day album season running concurrently with Wings 1–5+.
- **Structure**: **9 Thematic Sets × 9 Cards = 81 Collectible Cards** (e.g., *Set 1: Grandfather's Recipes*, *Set 2: Samarkand Ceramics*, *Set 3: Blighted Orchard Clues*, *Set 4: Royal Kitchen Relics*, ..., *Set 9: The True Will & Signet*), rated `1★` to `5★` rarity.
- **Duplicate Star-Exchange**: Duplicate cards automatically convert into **Chronicle Duplicates (`1★=1, 2★=2, 3★=4, 4★=8, 5★=15`)**, redeemable in the **Vault Exchange** for `150 dupes → +60 ⚡ + 2★ Pack`, `350 dupes → +150 ⚡ + 4★ Pack`, `750 dupes → +300 ⚡ + Guaranteed New 5★ Wild Card`.
- **Set Completion Jackpots**: Each of the 9 sets pays **`+50 to +200 💎`** + **`+50 to +150 ⚡`**; completing all **81/81 cards** awards **`+1,000 💎` + `+300 ⚡` + Exclusive Golden Citadel Banner**.

### 3.5 Royal Pass (30-Day Seasonal Milestone Track)
- **Progression**: Earn **Royal Seals** from every Order (`10–35 Seals`), Chore Task (`40 Seals`), and Daily Decree (`50 Seals`) across **30 Pass Tiers**.
- **Free Track**: Grants `+1,150 ⚡`, `+85 💎`, `+650 🪙`, `3 × Brass Chests`, `4 × Card Packs`.
- **Premium Track (`Royal Steward Pass` $4.99 / `Royal Sovereign Pass` $9.99)**: Adds `+2,400 ⚡`, `+420 💎`, **+2 Temporary Seasonal Pantry Slots while active**, **8-Slot Royal Pass Safe Bonus Bank** (`up to +300 💎` post-Tier-30), **Guaranteed 5★ Wild Card at Tier 30**, and an **Exclusive Castle Courtyard Skin**.

---

## 4. Ethical Hybrid Monetization Architecture

### 4.1 Revenue Mix Targets
| Channel | Target Revenue Share | Strategic Role |
|---|---:|---|
| **Segmented Starter, Progress & Event Bundles** | **~60%** | High-value, time-boxed conversion offers (`$0.99 – $19.99`) tailored to player spend tier and current Wing bottleneck. |
| **Royal Pass (30-Day Seasonal)** | **~20%** | Core recurring monthly conversion anchor for Minnows & Dolphins with high perceived value (`> 6×` gem equivalent). |
| **Direct Sapphire Gem Store** | **~12%** | Always-on hard-currency top-ups for Pantry expansions, high-tier Timed Bubbles, and Escalating Energy Refills. |
| **Capped Opt-In Rewarded Video (RV)** | **~8%** | **Zero forced interstitials.** Strictly capped at **8 RVs/day** so ads supplement F2P retention without cannibalizing IAP payers. |

### 4.2 Complete Shop SKU Catalog & Segmented Offers

#### A. Segmented & Progress Bundles
| SKU ID | Offer Name (EN / UZ) | Trigger Condition | Price (USD) | Exact Contents | Value Multiple |
|---|---|---|---:|---|---|
| `sku_starter_prince` | **Prince's Welcome Kit** / *Shahzoda Boshlangʻich Toʻplami* | Day 1–3, First-time buyers (`0` prior IAP) | **$0.99** | `120 💎` + `150 ⚡` + `2 × gen_pantry` Lv2 parts | `6.0×` |
| `sku_wing_artisan` | **Wing Restoration Chest** / *Qasr Tiklash Sandigʻi* | Unlocks upon reaching Wing 2 / 3 / 4 / 5 | **$4.99** | `350 💎` + `300 ⚡` + `1 × chest_3` + `3★ Card Pack` | `4.5×` |
| `sku_pantry_relief` | **Royal Pantry Booster** / *Ombor Kengaytirish Toʻplami* | Triggers when Pantry full & board `>= 45/49` | **$2.99** | `220 💎` + `+100 ⚡` + `1 × energy_4` (`50 ⚡`) | `4.0×` |
| `sku_festival_caravan` | **Silk Road Envoy Bundle** / *Ipak Yoʻli Elchisi Toʻplami* | Weekend Silk Road Festival active | **$9.99** | `750 💎` + `600 ⚡` + `200 Caravan Tokens` + `4★ Card Pack` | `4.0×` |
| `sku_sovereign_vault` | **Grand Sovereign Vault** / *Buyuk Xazina Sandigʻi* | Tailored to `>= $20` cumulative spenders | **$19.99** | `1,600 💎` + `1,200 ⚡` + `2 × chest_3` + `5★ Card Pack` | `4.2×` |

#### B. Royal Pass & Direct Sapphire Gem Packs
| SKU ID | Product | Price (USD) | Exact Contents |
|---|---|---:|---|
| `sku_pass_steward` | **Royal Steward Pass** (30d) | **$4.99** | Unlocks Premium 30-tier track (`+420 💎`, `+2,400 ⚡`, **+2 Temporary Seasonal Pantry Slots while active**, `5★ Wild Card`, Exclusive Courtyard Skin). |
| `sku_pass_sovereign` | **Royal Sovereign Pass+** (30d) | **$9.99** | Unlocks Premium track (**+2 Temporary Seasonal Pantry Slots while active**) + **instant +5 Tiers jump** + **1.25× Energy Regen Boost (`1 ⚡ / 96s`)** for 30 days. |
| `sku_gem_handful` | Handful of Sapphires | **$1.99** | `100 💎` (First purchase bonus: `200 💎`) |
| `sku_gem_pouch` | Velvet Pouch of Sapphires | **$4.99** | `275 💎` (+10% bonus) |
| `sku_gem_chest` | Royal Chest of Sapphires | **$9.99** | `600 💎` (+20% bonus) |
| `sku_gem_crown` | Crown Jewel Treasury | **$19.99** | `1,300 💎` (+30% bonus) |
| `sku_gem_imperial` | Imperial Citadel Reserve | **$49.99** | `3,500 💎` (+40% bonus) |

### 4.3 Capped Opt-In Rewarded Video (RV) Spec (Max 8 RVs / Day)
**Zero forced interstitials, zero banner ads.** Every RV is strictly player-initiated across 4 explicit slots (`2 + 2 + 2 + 2 = 8 max/day`):
1. **Energy Boost RV** (`max 2/day`): `+25 ⚡` (blocked if `energy >= maxEnergy`).
2. **Bubble / Timer Skip RV** (`max 2/day`): Pop any Timed Bubble `<= 25 💎` OR instant-finish any Generator/Appliance timer `<= 20 min`.
3. **Order Payout Double / Reroll RV** (`max 2/day`): Double Coin reward on a completed Normal Order (`<= 80 🪙` cap) OR free extra Order Reroll.
4. **Daily Shop Freebie RV** (`max 2/day`): Claim `1 × Lv2 Ingredient` or `1 × energy_2` (`6 ⚡`) in the Daily Shop tab.

### 4.4 Dynamic Bubble Pricing Formula & A/B Test Guardrails
- **Dynamic Bubble Pricing Formula**:
  $$\text{BubbleCost}(\text{item}) = \text{round}\Big(\text{BaseBubbleGem}(\text{item}) \times \text{ChainDemandMultiplier} \times \text{RecencyFactor}\Big)$$
  - `BaseBubbleGem`: Scales monotonically with item tier (`Lv3: 4–5 💎`, `Lv4: 8–12 💎`, `Lv5: 16–24 💎`, `Lv6: 30–42 💎`, `Lv7: 55–78 💎`).
  - `ChainDemandMultiplier`: `0.85×` (15% *"Hot Deal!"* discount badge) if the bubble item **matches an active Order Card**, else `1.00×`.
  - `RecencyFactor`: Bounded strictly within **`[0.85, 1.00]`** (we **never** inflate gem prices above catalog list price based on player wallet size — ethical pricing pledge!).
- **A/B Test Guardrails & Anti-Predatory Rules**:
  1. **No Paywall Deadlocks**: F2P progression must stay 100% completable across all 15 Story Days / 5 Wings without spending money; A/B variants that reduce D7 F2P completion below `65%` of control are auto-rejected.
  2. **No Stealth Price Escalation**: Two players at the same Wing never see higher base SKU prices based on device model or gem stash.
  3. **Purchase Confirmation & Spending Caps**: One-tap protection (`"Confirm Purchase"` toggle) on any gem spend `>= 30 💎` to prevent accidental fat-finger taps on the 7×7 grid.
  4. **Minimum Retention Floor**: Monetization experiments must preserve `D1 >= 38%`, `D7 >= 14%`, and `1-star store-review crash/ad-complaint rate < 0.5%`.
