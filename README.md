# Echoes Manor — Merge & Story (Android)

An Android **Merge & Story** game built with **Kotlin** and **Jetpack Compose**, featuring a 7×6 interactive drag-and-drop merge board, cobwebbed puzzle tiles, character orders, a 4-chapter manor restoration storyline with interactive dialogues, and instant **UZ / EN** language switching.

## Features

- **7×6 Interactive Merge Board**: Drag-and-drop (or tap-to-merge) across 3 crafting chains (**Botany**, **Workshop**, **Kitchen**) plus mergeable **Reward** chains (Coins, Energy, Stars).
- **Cobwebbed Tiles**: Unlock spiderwebbed board slots by merging matching items onto them.
- **Generators & Energy System**: Spawn items from crates (`🪴`, `🧰`, `🫖`) using Energy (`⚡`), with automatic time-based regeneration and coin refills.
- **Character Orders**: Deliver requested items to Grandma Clara, Lukas, and Mira to earn Coins (`🪙`) and Story Stars (`⭐`).
- **4-Chapter Manor Restoration & Dynamic Scene**: Spend Stars (`⭐`) across 12 restoration tasks that visually illuminate and transform Echoes Manor and play character story dialogues.
- **Item Encyclopedia & Persistent Save**: Track discovered items (`???` for undiscovered tiers) and auto-save progress locally via `SharedPreferences`.
- **Bilingual Support (UZ / EN)**: Switch between Uzbek and English directly from the top HUD.

## Tech Stack

- Kotlin + Jetpack Compose (Material 3)
- StateFlow + ViewModel architecture
- Pure-Kotlin immutable `GameEngine` & `GameStateCodec`
- JUnit4 unit tests & Compose UI tests

## Build & Test

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug
```
