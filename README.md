# ⚡ Deify Mod

A **data-driven divine progression system** for Minecraft Forge 1.20.1.

Choose a god, earn worship points, invoke divine powers, and wage holy war — all driven by JSON definitions that can be extended without touching code.

---

## ✨ Features

| Feature | Description |
|---------|-------------|
| **5 Gods** | Ignar (Fire), Verdantia (Nature), Morthos (Death), Arkon (War), Volthar (Storm) |
| **Divine Invocations** | Cast active powers — Smite, Summon, Buff, Weather Control, Targeted Effects |
| **Structure Gating** | Powerful invocations require nearby Altars or Shrines |
| **Sin System** | Gods punish forbidden actions — break blocks, kill entities, sleep, place water |
| **Combat WP** | Earn worship points through combat — bonus for rival kills, penalty for betrayal |
| **Favor Decay** | Neglect your god and your favor slowly fades |
| **Persistent Curses** | Divine punishments that survive death |
| **Divine Ranks** | Devotee → Acolyte → Zealot → Prophet → Avatar |
| **Rival Gods** | Switching to a rival triggers divine punishment |
| **Altar System** | Worshipping Altar for offerings, Sacrificial Altar for powerful sacrifices |
| **Data-Driven** | Add gods by dropping a `.json` into `data/godworship/gods/` |
| **Multiplayer Safe** | Server-authoritative with client sync |

## 🚀 Getting Started

### Build & Run

```bash
# Build the mod JAR
./gradlew build

# Launch dev client
./gradlew runClient

# Launch dedicated server
./gradlew runServer
```

### Commands

| Command | Description |
|---------|-------------|
| `/godworship dedicate <god_id>` | Dedicate yourself to a deity |
| `/godworship worship` | Channel your god's power (costs WP, has cooldown) |
| `/godworship pray <invocation_id>` | Cast a divine invocation |
| `/godworship info` | View your divine status, rank, WP, and rivals |

### Gods

| God | Domain | Key Invocations | Sins |
|-----|--------|-----------------|------|
| **Ignar** (`fire_god`) | Fire | Ignite, Ember Skin, Summon Blaze | Placing water |
| **Verdantia** (`nature_god`) | Nature | Rain, Regrowth, Summon Wolves | Breaking logs, killing villagers |
| **Morthos** (`death_god`) | Death | Omen, Undying Will, Raise Dead, Plague | — |
| **Arkon** (`war_god`) | War | Battle Cry, Reinforcements, Berserk | Sleeping |
| **Volthar** (`storm_god`) | Storm | Smite, Tempest, Wind Walk | — |

## 📦 Adding Custom Gods

Create a JSON file in `data/godworship/gods/` (supports datapacks and `/reload`):

```json
{
  "id": "my_custom_god",
  "display_name": "My God",
  "description": "A custom deity.",
  "alignment": "neutral",
  "domain": "custom",
  "dedication_buffs": [
    { "effect": "minecraft:speed", "duration": -1, "amplifier": 0 }
  ],
  "required_items": ["minecraft:diamond"],
  "sacrifice_multiplier": 1.5,
  "worship_interval": 600,
  "worship_cost": 10,
  "rival_gods": ["fire_god"],
  "favor_decay_rate": 0.01,
  "rank_thresholds": [
    { "name": "Devotee", "wp_required": 0 },
    { "name": "Acolyte", "wp_required": 100 }
  ],
  "invocations": [
    {
      "id": "my_ability",
      "display_name": "My Ability",
      "type": "buff",
      "wp_cost": 20,
      "min_rank": "Devotee",
      "cooldown_ticks": 200,
      "handler": "buff",
      "required_tier": "NONE",
      "params": {
        "effect": "minecraft:strength",
        "duration": 600,
        "amplifier": 1,
        "target": "self"
      }
    }
  ],
  "forbidden_actions": [
    { "type": "break_block", "param": "#minecraft:logs", "wp_cost": 5 }
  ]
}
```

## 🏗️ Architecture

```
net.mchiavelli.godworship
├── GodWorship.java               # Entry point, registries, reload listener
├── capability/                   # Player capability (dedication, WP, curses)
├── data/                         # GodData + GodRegistry (JSON loader)
├── network/                      # Client ↔ Server packets
├── command/                      # /godworship commands (dedicate, worship, pray, info)
├── invocation/                   # Invocation handlers + registry
│   ├── InvocationHandler.java
│   ├── InvocationRegistry.java
│   └── handlers/                 # Weather, Smite, Buff, Summon, TargetedEffect
├── event/                        # Forge event handlers
│   ├── SinEventHandler.java      # Forbidden action detection
│   ├── CombatWPHandler.java      # Combat WP earning
│   ├── FavorDecayScheduler.java  # Daily WP decay
│   └── CurseEventHandler.java   # Curse persistence across death
├── effect/                       # Custom MobEffects (Silence, Misfortune, Weakened Soul)
├── util/                         # Helpers (EffectHelper, StructureHelper, InvocationHelper)
├── service/                      # RivalService
├── block/                        # Altar blocks + block entities
├── inventory/                    # Altar container menus
├── client/                       # GUI screens
└── init/                         # Deferred registries
```

### Design Principles

- **Server-authoritative** — all WP changes, dedication, and effects run server-side
- **Data-driven** — gods, invocations, and sins defined in JSON
- **Dynamic effects** — resolved via `ForgeRegistries.MOB_EFFECTS` at runtime
- **Multiplayer-safe** — capability synced on login, respawn, dimension change, and every mutation
- **No mixins or ATs** — pure Forge API

## 📋 Technical Details

- **Minecraft**: 1.20.1
- **Forge**: 47.3.10
- **Java**: 17
- **Mappings**: Parchment (2023.09.03-1.20.1)
- **Mod ID**: `godworship`
- **License**: MIT

## 🔮 Roadmap

- [ ] Ritual system with multi-step interactions
- [ ] Divine events (random blessings, world-wide effects)
- [ ] Holy relics and artifact items
- [ ] Advanced multiblock shrine structures
- [ ] Divine skill trees
- [ ] God anger meter
- [ ] Client-side particle effects for invocations
