# HytaleHQ Skills

A skill-progression plugin for Hytale: eight skills, sixteen abilities, real gameplay effects (extra drops, damage buffs, bonus XP), per-skill leveling up to 100, a prestige system, quests, milestones, a leaderboards page, and a HyUI-driven UI to tie it all together.

> **Heads-up:** This plugin was written against an early-access build of the Hytale server. The Hytale modding API has continued to evolve, so the source will most likely need adjustments to compile and run against current server builds. It is published here as a showcase of the work — not as a drop-in plugin.

> **Dependency:** Requires [HyUI](https://www.curseforge.com/hytale/mods/hyui) for every UI surface (skills overview, skill detail pages, leaderboards, prestige, milestones, quests).

## Skills & abilities

| Skill | Primary ability (unlock) | Secondary ability (unlock) |
|---|---|---|
| **Farmer** | Farmer's Fortune — extra crop drops | Golden Harvest — double crops |
| **Lumberjack** | Chain Chop — extra log drops | Nature's Gift — bonus XP |
| **Miner** | Auto Smelter — auto-smelt ores on break | Miner's Luck — extra ore drops |
| **Hunter** | Hunter's Gathering — bonus XP from kills | Hunter's Strength — damage buff |
| **Slayer** | Execution — applied damage-boost effect | Bloodlust — strength buff |
| **Blacksmith** | Reinforced Crafting — bonus XP | Master Forging — bonus XP |
| **Alchemist** | Double Distill — bonus XP | Potent Brew — bonus XP |
| **Crafter** | Resourceful — bonus XP | Efficient Production — bonus XP |

Each skill caps at level 100. The XP curve is `100 × level × 1.5` per level. The primary ability unlocks at level 5, the secondary at level 50 (configurable per skill).

## Commands

| Command | Description |
|---------|-------------|
| `/skills` | Open the skills GUI |
| `/skilllevel <skill>` | View level + XP for a specific skill |
| `/skillstop <skill>` | Per-skill leaderboard |
| `/skillslist` | List every skill and its current level |
| `/skillsabilities` | List your unlocked abilities |
| `/skillsaddxp <skill> <amount>` | Admin: grant XP to yourself |

## How it works

### ECS-driven XP gain

XP is awarded through small ECS systems that listen to specific gameplay events:

- `BlockBreakSkillSystem` — Farmer (crops), Lumberjack (logs), Miner (ores) — also fires ability hooks for extra drops and auto-smelting.
- `BlockPlaceSkillSystem` — Farmer planting XP, plus a `PlacedBlockTracker` that flags player-placed blocks so they don't grant XP when broken again later.
- `CraftingSkillSystem` — Blacksmith (weapons / armor recipes), Alchemist (potions), Crafter (everything else).
- `EntityKillSkillSystem` — Hunter (passive mobs), Slayer (hostile mobs), classified by `MobTier`. Also drives the damage-boost effect from Slayer's Execution ability.
- `SkillsDamageBoostSystem` — applies the runtime damage modifier when Slayer / Hunter's combat abilities are active.

### Ability registry

Abilities are defined as `AbilityDef` records and registered into an `AbilityRegistry` keyed by skill type. Each ability has its own trigger conditions and an `AbilityResult` shape that the XP systems consume — extra drops, bonus XP multipliers, applied entity effects, etc. This makes adding a new ability a matter of defining its data and wiring its handler, without rewriting the skill systems themselves.

### Player data & persistence

`SkillPlayer` is the in-memory representation of a player's progress (XP and level per skill plus prestige state). `SkillPlayerManager` caches active players, and `SkillJsonStorage` writes their data out as JSON. Data loads on connect (via `SkillConnectionListener`) and saves on disconnect.

### Leaderboards, prestige, quests, milestones

The HyUI side ships separate pages for:

- **Skills main page** — vertical list of all eight skills with XP bars.
- **Skill detail page** — per-skill breakdown of XP, abilities, and progression.
- **Leaderboards page** — sortable per-skill rankings.
- **Prestige page + confirm dialog** — reset a maxed skill in exchange for prestige levels.
- **Milestones page** — fixed achievement-style goals per skill.
- **Quests page** — short-term goals driven by `QuestService` / `QuestDef`.

### Economy bridge

`integration/EconomyBridge` is an optional hook for awarding economy currency (Coins / Gems) on level-ups and milestones, designed to plug into the companion HytaleHQ Economy plugin without creating a hard dependency.

## Configuration

The plugin ships with a `config.yml` covering XP rates, ability unlock levels, prestige requirements, and per-skill multipliers. The `EntityEffect/` directory under `resources/` contains the server-side definitions for the runtime status effects applied by Slayer / Hunter abilities.

## Building

```bash
./gradlew build
```

The compiled JAR lands in `build/libs/`.

## Status

Published as a personal portfolio snapshot. Not under active maintenance.
