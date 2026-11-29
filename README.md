# Echoes Harbor — Merge & Story (Android)

An Android **Merge & Story** game inspired by *Gossip Harbor* (Microfun) and *Merge Cooking* (Happibits), built with **Kotlin** and **Jetpack Compose**.

## Gameplay & Features

- **7×6 Interactive Merge Board**: Drag-and-drop or tap-to-merge across **Coffee & Bakery**, **Seafood & Grill**, **Coastal Decor**, **Upgradable Generators (Lv1 → Lv2)**, and **Reward Chains** (Coins, Energy, Gems, Stars).
- **Sealed Crates & Cobwebs**: Adjacent merges crack open sealed cardboard crates; merging matching items clears cobwebbed slots.
- **Bonus Merge Bubbles (`🫧`)**: High-tier merges can spawn floating bubbles — unlock with Gems (`💎`) or pop into Coins (`🪙`).
- **6-Slot Storage Backpack (`🎒`)**: Stash and retrieve items anytime to manage board space.
- **Customer Orders**: Expressive illustrated characters (*Sam*, *Clara*, *Marco*, *Lina*) request dishes for Coins, Stars, and Gems.
- **4-Chapter Mystery & Style Choice Renovation**: Spend Stars across 12 renovation tasks, read multi-character mystery cutscenes, and pick **1 of 3 Bistro Styles** per renovation that updates the live custom Canvas harbor scene.
- **Custom Vector Art & Sound Chimes**: Procedurally drawn Canvas item icons, character portraits, animated merge burst rings, synthesized audio chimes (`🔊`/`🔇`), and instant **UZ / EN** switching.

## Build & Test

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug
```
