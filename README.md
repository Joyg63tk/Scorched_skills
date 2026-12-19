# Scorched Skills

A NeoForge 1.21.1 addon for [Scorched Guns](https://github.com/sadeast69/ScorchedGunsNeoforge) that adds
class skill trees for every gun type, linked together by a **keyword system**.

Press **K** in game to open the skill trees.

## How it works

- **Classes.** Each class has its own tree and an innate bonus. You pick one class (the "Become a ..." button),
  which turns on its innate bonus. Six classes ship by default:

  | Class | Weapons | Focus |
  |---|---|---|
  | Gunslinger | pistol, magnum | crits, reload, mobility |
  | Breacher | shotgun | close range, knockback, Dragon's Breath |
  | Marksman | rifle, sniper | long range, spread, big single hits |
  | Commando | smg, lmg | sustained fire, suppression, sustain |
  | Demolitionist | heavy, flamethrower | everything with the `fire` or `explosive` keyword |
  | Technician | laser, plasma, shock | everything with the `energy` keyword |

- **Hybrid builds.** Points can go into **any** tree, not just your class's. Go deep in one tree for its
  capstone, or spread out. (Server config `offClassExtraCost` can make off-class nodes cost more.)
- **Skill points.** Killing mobs with a gun gives skill XP (by default 1 XP per point of the mob's max health).
  Every skill level gives a point. Resetting refunds all points for a few vanilla XP levels (configurable).

## Keywords

Every gun hit gets a set of keywords, and every skill effect says which keywords it needs. A skill applies
whenever its keywords are present, no matter which tree it came from.

Keywords come from:

| Source | Keywords |
|---|---|
| Gun's `weaponType` | `pistol`, `magnum`, `smg`, `rifle`, `lmg`, `shotgun`, `sniper`, `heavy`, `flamethrower`, `shock`, `plasma`, `laser`, `special` |
| Any gun | `gun`, `gun:<item>` (e.g. `gun:combat_shotgun`) |
| Ammo | `ammo:<item>` (e.g. `ammo:shotgun_shell`) |
| Projectile advantage | `advantage:<name>` (e.g. `advantage:undead`) |
| Damage | `bullet`, `projectile`, `explosive`, `fire`, `melee` |
| Situation | `aiming` / `hip_fire` (stance when the shot was fired), `close_range` (6 blocks or less), `long_range` (30+), `target_burning`, `target_undead`, `low_health` (you're under 35%) |
| `keyword_mappings` data | extras such as `fire` for blaze fuel and flamethrowers, `energy` for energy cells and lasers, `explosive` for rockets and grenades |
| Skills | `grant_keywords` effects |

**Grants are how classes cross over.** The Breacher's *Dragon's Breath* gives shotguns the `fire` keyword,
so the Demolitionist's *Accelerant* (+fire damage), *Napalm* (fire ignites) and *Inferno* now affect
your shotgun too. The Technician's *Plasma Burn* does the same for plasma guns, and the Demolitionist's
*Incendiary Payload* makes every explosive count as fire.

## Writing trees (datapacks)

Trees are data, in `data/<namespace>/scorched_skills/trees/<class>.json`. A datapack can change, add or
replace any class. Example node:

```json
{
  "id": "dragons_breath",
  "icon": "minecraft:blaze_powder",
  "x": 1, "y": 3,
  "max_rank": 1,
  "cost": 2,
  "requires": ["kick"],
  "tree_points": 6,
  "effects": [
    { "type": "grant_keywords", "when": ["shotgun"], "grant": ["fire"] },
    { "type": "ignite", "when": ["shotgun"], "chance": 0.25, "seconds": 3 }
  ]
}
```

- `name` and `description` can be plain text or a translation key. Leave them out to use the default keys, see
  *Text and translations* below.
- `x` (0 to 5) and `y` (0 to 5) are grid cells on screen. `requires` lists nodes in the same tree that need
  a rank first; `tree_points` is how many points must already be spent in this tree.
- Each effect can have `when` (all of these keywords), `when_any` (at least one) and `unless` (none of these).
- Numbers scale with rank: a 3-rank node with `"value": 0.04` gives 12% at rank 3.

| Effect `type` | Fields | What it does |
|---|---|---|
| `damage_percent` | `value` | +value damage multiplier (0.05 = +5%) |
| `damage_flat` | `value` | +value damage per hit |
| `crit` | `chance`, `multiplier` | chance to multiply the hit |
| `ignite` | `chance`, `seconds` | chance to set the target on fire |
| `apply_effect` | `effect`, `chance`, `duration` (ticks), `amplifier` | chance to apply a mob effect |
| `knockback` | `value` | knocks the target back |
| `lifesteal` | `value` | heals you for a fraction of damage dealt |
| `damage_reduction` | `value` | reduces **incoming** damage whose keywords match (`any`, `bullet`, `projectile`, `explosive`, `fire`, `melee`, `fall`) |
| `attribute` | `attribute`, `value`, `operation` | attribute bonus while holding a gun that matches (always, if no condition). Works with `scguns:reload_speed`, `scguns:spread_multiplier`, `minecraft:generic.movement_speed`, etc. |
| `enchantment` | `enchantment`, `level` | adds enchantment levels to the held gun while its keywords match. Adds to the level the gun already has, up to the normal maximum + 2 (server config `maxEnchantOverLimit`). The gun itself is never changed. Only works on guns the enchantment supports; target keywords can't be used here |
| `grant_keywords` | `grant` | adds keywords to matching hits and held guns |

Each tree file also has `name`, `description`, `icon`, `color`, `order`, `innate` (effects for players of
this class) and `innate_description` (text, like `name`). Extra keyword sources go in
`data/<namespace>/scorched_skills/keyword_mappings/*.json` with `items`, `weapon_types` and `advantages`.

## Text and translations

All text players see is in `assets/scorched_skills/lang/`: `en_us.json` (the main one) and `es_es.json`. The
build copies `es_es.json` for the other Spanish variants (Mexico, Argentina and so on). When you add or change
text, change both files; `runGameTestServer` fails if one is missing a line.

| Text | Key |
|---|---|
| Class name, description, class bonus | `skill.<namespace>.<tree>.name`, `.desc`, `.innate` |
| Skill name, description | `skill.<namespace>.<tree>.<node>.name`, `.desc` |
| Keyword name, definition | `keyword.scorched_skills.<keyword>.name`, `.desc` |

Mark keywords in descriptions so players can look them up:

- `{fire}` shows the keyword's own name ("Fire").
- `{fire|burning}` shows your text ("burning") and still links to Fire.
- `{enchantment:scguns:quick_hands}` links to an enchantment.

In the skill tree, holding Shift (rebindable under Controls) keeps a skill's tooltip in place. Point at a
highlighted keyword to see its definition, or click it to keep the definition open.

## Commands

- `/scskills info [player]`
- `/scskills points add <players> <amount>` (op)
- `/scskills xp add <players> <amount>` (op)
- `/scskills reset <players>` (op, free, also clears class)
- `/scskills class set <players> <class>` (op)

## Testing

`./gradlew runGameTestServer` runs the in-game tests in `src/gametest`. Scorched Guns also needs Curios and
GeckoLib at runtime, so put their 1.21.1 NeoForge jars into `run/mods/` first (the same goes for `runClient`).

## Building

Needs Java 21. Put a Scorched Guns 1.21.1 jar into `libs/` (or set `scguns_modrinth_version` in
`gradle.properties`). Framework, which holds Scorched Guns' aiming flag, comes from CurseMaven unless a
`framework*.jar` is also in `libs/`. and run `./gradlew build`. The jar ends up in `build/libs/`.
