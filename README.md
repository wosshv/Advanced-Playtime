# Advanced Playtime

Modern, lightweight, Bedrock/Geyser-friendly playtime tracking and rewards plugin for **Paper** and **Folia** (`1.21.x` - `26.3`).

## Features

- **Cross-Version Support:** Single universal Java 21 bytecode JAR supporting **Minecraft 1.21.0 – 26.3** on **Paper, Purpur, Pufferfish, Leaf, Gale, Folia, and Luminol**.
- **Snake-Pattern Rewards GUI:** Direct 2-page interactive menu (42 balanced vanilla item milestones) with a bottom navigation bar containing live **Profile**, **Claim All**, and **Top Playtime** (AuctionHouse style).
- **3-Tier In-Game Reward Editor (`/playtime editor`):**
  - **Bedrock / Geyser (Floodgate):** Native Cumulus **Modal Form UI**
  - **Java 1.21.6+ – 26.3:** Native **Paper Dialog UI**
  - **Java < 1.21.6:** Automatic **Anvil UI** text editor fallback
  - Includes Drag & Drop Item Editor, Actions/Commands Editor, and Lore Editor.
- **Rich Action Tags:** Supports `[CONSOLE_COMMAND]`, `[PLAYER_COMMAND]`, `[OP_COMMAND]`, `[MESSAGE]`, `[BROADCAST]`, `[TITLE]`, `[ACTIONBAR]`, `[SOUND]`, `[GIVE_XP]`, `[GIVE_LEVEL]`, `[EFFECT]`, and `[CLOSE]`.
- **Bedrock / Geyser Clean Styling:** No gradients and no Bedrock-breaking symbols.
- **8 Built-in Languages:** `en_US`, `id_ID`, `es_ES`, `de_DE`, `fr_FR`, `pt_BR`, `zh_CN`, and `ru_RU`.
- **Flexible Storage & Migration:** SQLite (default), YAML, and MySQL/MariaDB (HikariCP) with `/playtime migrate`.
- **Smart Anti-AFK & PlaceholderAPI:** Head-rotation AFK detection and `%apt_*%` placeholders.
- **Async Modrinth Update Checker:** Non-blocking update checks with OP join notifications.

## Commands

| Command | Permission | Description |
| :--- | :--- | :--- |
| `/playtime` / `/playtime gui` | `advancedplaytime.gui` | Open the playtime rewards menu |
| `/playtime reward [claim\|claimall]` | `advancedplaytime.reward` | Open rewards menu or claim via command |
| `/playtime check [player]` | `advancedplaytime.check` | View playtime statistics |
| `/playtime top [page]` | `advancedplaytime.top` | Open or view the playtime leaderboard |
| `/playtime editor` | `advancedplaytime.admin.editor` | Open the interactive in-game reward editor |
| `/playtime set\|add\|remove <player> <time>` | `advancedplaytime.admin.modify` | Modify player playtime |
| `/playtime reset <player\|all>` | `advancedplaytime.admin.reset` | Reset player data |
| `/playtime afk [player]` | `advancedplaytime.admin.afk` | Check player AFK status |
| `/playtime migrate <yaml\|sqlite\|mysql>` | `advancedplaytime.admin.migrate` | Migrate storage backend |
| `/playtime reload` | `advancedplaytime.admin.reload` | Reload plugin configuration |

## Building

```bash
./gradlew build
```

The compiled JAR is generated in `build/libs/AdvancedPlaytime-1.0.0.jar`.
