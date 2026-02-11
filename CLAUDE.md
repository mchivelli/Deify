# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Minecraft Forge mod ("God Worship Mod") for **Minecraft 1.20.1** with **Forge 47.3.10**. A data-driven divine progression system where players dedicate to gods, earn worship points, offer items at altars, perform sacrifices, and ascend through divine ranks.

- **Mod ID:** `godworship`
- **Package:** `net.mchiavelli.godworship`
- **Java:** 17 (required by MC 1.20.1)
- **Mappings:** Parchment (2023.09.03-1.20.1)

## Build Commands

```bash
./gradlew build          # Build mod JAR (outputs to build/libs/)
./gradlew runClient      # Run Minecraft client for testing
./gradlew runClient2     # Run second client (username=Player2, separate run2/ dir)
./gradlew runServer      # Run dedicated server (no GUI)
./gradlew runData        # Run data generators
./gradlew runGameTestServer  # Run game test server
./gradlew clean          # Clean build artifacts
```

## Architecture

```
net.mchiavelli.godworship
├── GodWorship.java              # Entry point, registries, reload listener
├── capability/                  # Player capability (dedication, WP, cooldowns, ranks)
├── data/                        # GodData POJO + GodRegistry (JSON reload listener)
├── network/                     # SimpleChannel packets (sync, dedicate, worship)
├── command/                     # /godworship dedicate|worship|info commands
├── service/                     # RivalService (penalty logic)
├── util/                        # EffectHelper (dynamic effect resolution)
├── block/                       # SacrificialAltarBlock, WorshippingAltarBlock
├── block/entity/                # Block entities with item handlers
├── inventory/                   # Container menus (server-authoritative logic)
├── client/                      # GUI screens (dark divine theme)
└── init/                        # DeferredRegister classes
```

### Key Patterns

- **Data-driven gods:** `data/godworship/gods/*.json` loaded via `SimpleJsonResourceReloadListener`, supports `/reload`
- **Server-authoritative:** All WP changes, dedication, and buff application run server-side only
- **Dynamic effects:** Effect strings resolved via `ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation)` — no hardcoded `MobEffects.*`
- **Capability sync:** Sent on login, respawn, dimension change, and every authoritative mutation
- **Packets:** `SyncCapabilityPacket` (S→C), `DedicateRequestPacket` (C→S), `WorshipRequestPacket` (C→S)

### God JSON Schema

Gods are loaded from `data/godworship/gods/<id>.json`. Key fields: `id`, `display_name`, `dedication_buffs`, `active_buffs`, `required_items`, `sacrifice_multiplier`, `worship_interval`, `worship_cost`, `rival_gods`, `rank_thresholds`.

## Key Dependencies

Compiled against (available as API at dev time):
- **MineColonies** — colony management mod
- **SDM Shop** — shop/economy system
- **FTB Teams** — team management

All mod deps sourced from **CurseMaven** with `fg.deobf()`.

## File Conventions

- Model/texture assets: `sacrificial_altar_modeltextures/`, `worshipping_altar_modeltextures/` (Blockbench format)
- In-game assets: `src/main/resources/assets/godworship/`
- God data: `src/main/resources/data/godworship/gods/`
- Language files: `src/main/resources/assets/godworship/lang/`
- Mod metadata: `src/main/resources/META-INF/mods.toml` (templated)
