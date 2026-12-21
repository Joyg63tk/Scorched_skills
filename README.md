# Scorched Skills

A NeoForge 1.21.1 addon for [Scorched Guns](https://github.com/sadeast69/ScorchedGunsNeoforge) that adds
four skill trees covering every gun type, linked together by a **keyword system**.

Press **K** in game to open the skill screen.

## How it works

- **Specializations.** Four trees stand side by side on one screen, so you always see your whole build:

  | Tree | Weapons | Focus |
  |---|---|---|
  | Precision | pistol, magnum, rifle, sniper | crits, aiming, range, big single hits |
  | Assault | shotgun, smg, lmg | close range, hip fire, suppression, sustain |
  | Demolition | heavy, flamethrower | everything with the `fire` or `explosive` keyword, and armor |
  | Engineering | laser, plasma, shock, and any gun | gun tuning (spread, reload, projectile speed, enchantments) and `energy` weapons |

- **Hybrid builds.** There are no classes to pick. Points can go into any tree: go deep in one for its
  capstones, or spread out.
- **Starter talents.** Each tree has several starters on its top row that need nothing first. The rest branches
  down from them.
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

**Grants are how trees cross over.** Assault's *Dragon's Breath* gives shotguns the `fire` keyword, so
Demolition's *Accelerant* (+fire damage), *Napalm* (fire ignites) and *Inferno* now affect your shotgun too.
Engineering's *Plasma Burn* does the same for plasma guns, and Demolition's *Incendiary Payload* makes every
explosive count as fire.

## Writing trees (datapacks)

Trees are data, in `data/<namespace>/scorched_skills/trees/<tree>.json`. A datapack can change, add or
replace any specialization. Example node:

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
- `x` and `y` are grid cells within the tree's column, from the top left. The shipped trees use 4 columns and 5
  rows; bigger trees work too, but make every column wider. Nodes at `y` 0 with no `requires` are starters. `requires` lists nodes in the same tree that need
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
| `dual_wield` | none | lets the player hold a matching gun in each hand. Left click fires the left gun and right click the right one, so a pair can't aim down sights. The reload key reloads the main-hand gun, or the off-hand one if the main gun is full or out of ammo; firing the main gun stops an off-hand reload. A second ammo counter shows the off-hand gun. Right click still opens doors, chests and trades unless sneaking. Guns that fire in bursts, beams or after a charge-up can't be paired |
| `grant_keywords` | `grant` | adds keywords to matching hits and held guns |

Each tree file also has `name`, `description`, `icon`, `color` and `order` (its place on screen, lowest on the
left). Extra keyword sources go in
`data/<namespace>/scorched_skills/keyword_mappings/*.json` with `items`, `weapon_types` and `advantages`.

## Text and translations

All text players see is in `assets/scorched_skills/lang/`: `en_us.json` (the main one) and `es_es.json`. The
build copies `es_es.json` for the other Spanish variants (Mexico, Argentina and so on). When you add or change
text, change both files; `runGameTestServer` fails if one is missing a line.

| Text | Key |
|---|---|
| Tree name, description | `skill.<namespace>.<tree>.name`, `.desc` |
| Skill name, description | `skill.<namespace>.<tree>.<node>.name`, `.desc` |
| Keyword name, definition | `keyword.scorched_skills.<keyword>.name`, `.desc` |

Mark keywords in descriptions so players can look them up:

- `{fire}` shows the keyword's own name ("Fire").
- `{fire|burning}` shows your text ("burning") and still links to Fire.
- `{enchantment:scguns:quick_hands}` links to an enchantment.

On the skill screen, holding Shift (rebindable under Controls) keeps a tooltip in place, for skills and for the
tree names at the top. Point at a
highlighted keyword to see its definition, or click it to keep the definition open.

## Commands

- `/scskills info [player]`
- `/scskills points add <players> <amount>` (op)
- `/scskills xp add <players> <amount>` (op)
- `/scskills reset <players>` (op, free)

## Testing

`./gradlew runGameTestServer` runs the in-game tests in `src/gametest`. Scorched Guns also needs Curios and
GeckoLib at runtime, so put their 1.21.1 NeoForge jars into `run/mods/` first (the same goes for `runClient`).

## Building

Needs Java 21. Put a Scorched Guns 1.21.1 jar into `libs/` (or set `scguns_modrinth_version` in
`gradle.properties`). Framework, which holds Scorched Guns' aiming flag, comes from CurseMaven unless a
`framework*.jar` is also in `libs/`. and run `./gradlew build`. The jar ends up in `build/libs/`.
