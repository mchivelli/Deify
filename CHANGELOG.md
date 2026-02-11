# Changelog

All notable changes to the **Deify Mod** will be documented in this file.

## [0.3.0] — 2026-02-11

### Added — Sin System & Combat Features (Phase 4)

- **Sin System** (`SinEventHandler.java`)
  - Gods now punish forbidden actions defined in JSON (`forbidden_actions`).
  - Supported sin types: `break_block`, `place_block`, `kill_entity`, `sleep`.
  - Supports block tags (e.g. `#minecraft:logs`) and entity IDs.
  - Deducts WP and sends an action-bar warning on sin.

- **Combat WP Earning** (`CombatWPHandler.java`)
  - Killing hostile mobs: +1 WP.
  - Killing players: +10 WP.
  - Killing rival-god followers: +30 WP (bonus).
  - Killing same-god followers: −50 WP (betrayal penalty).
  - Killing bosses (Wither / Ender Dragon): +50 WP.

- **Favor Decay** (`FavorDecayScheduler.java`)
  - WP decays once per Minecraft day (24 000 ticks).
  - Decay rate is per-god, defined in JSON (`favor_decay_rate`).
  - Minimum 1 WP lost per cycle if rate > 0.

- **Curse System**
  - Registered three custom `MobEffect` types via `ModEffects`:
    - `godworship:silence` — dark grey harmful effect.
    - `godworship:misfortune` — dark red harmful effect.
    - `godworship:weakened_soul` — indigo harmful effect.
  - All curses are **milk-immune** (empty curative items list).
  - Curses persist through death: saved to capability on death, re-applied on respawn (`CurseEventHandler`).
  - `PlayerGodCapability` extended with persistent-effect storage and NBT serialization.

## [0.2.0] — 2026-02-11

### Added — Divine Invocations & Structure Gating (Phase 3)

- **Invocation System**
  - `/godworship pray <invocation_id>` command (`PrayCommand.java`).
  - `InvocationHandler` functional interface + `InvocationRegistry` for handler lookup.
  - Five built-in handlers:
    - `weather` — set Clear / Rain / Thunder.
    - `smite` — server-side raytraced lightning strike.
    - `buff` — AoE potion effects (self / allies / enemies / all).
    - `summon` — spawn entities at target location.
    - `targeted_effect` — apply fire or potion to a looked-at entity.
  - `InvocationHelper` — server-side raytrace utility for block and entity targeting.

- **Structure Gating** (`StructureHelper.java`)
  - Tier 0 (NONE): cast anywhere.
  - Tier 1 (ALTAR): requires a nearby Altar block (8-block radius).
  - Tier 2 (SHRINE): requires Altar placed on a Gold Block.
  - Invocations declare their required tier in JSON; the pray command enforces it.

- **God Data Expansion**
  - `GodData.Invocation` and `GodData.ForbiddenAction` records.
  - Updated `GodData.fromJson()` to parse `invocations` and `forbidden_actions` arrays.
  - Updated god JSONs:
    - `fire_god.json` — Ignite, Ember Skin, Summon Blaze + water sins.
    - `nature_god.json` — Rain, Regrowth, Summon Wolves + log/villager sins.
    - `death_god.json` — Omen, Undying Will, Raise Dead, Plague.
    - `war_god.json` (**new**) — Arkon: Battle Cry, Reinforcements, Berserk + sleep sin.
    - `storm_god.json` (**new**) — Volthar: Smite, Tempest, Wind Walk.

## [0.1.0] — 2026-02-11

### Added — Core God Data System (Phases 1 & 2)

- **GodData & GodRegistry** — JSON-driven god definitions loaded via `SimpleJsonResourceReloadListener`.
- **Player Capability** — `PlayerGodCapability` with dedication, WP map, cooldowns, NBT persistence, clone/sync.
- **Networking** — `SimpleChannel` with `SyncCapabilityPacket`, `DedicateRequestPacket`, `WorshipRequestPacket`.
- **Commands** — `/godworship dedicate`, `/godworship worship`, `/godworship info`.
- **Altars** — Worshipping Altar (offering validation, WP earning) and Sacrificial Altar (cross-pattern sacrifice).
- **GUI** — Dark-themed altar screens with god list, rank bar, WP display, and dedication UI.
- **Rival System** — Switching to a rival god triggers divine punishment (debuffs, damage, lightning).
- **Starter Gods** — Ignar (Fire), Verdantia (Nature), Morthos (Death).
