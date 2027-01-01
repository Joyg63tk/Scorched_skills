# Scorched Skills

A NeoForge 1.21.1 addon for [Scorched Guns](https://github.com/sadeast69/ScorchedGunsNeoforge) that adds
four skill trees covering every gun type, linked together by a **keyword system**. Active talents run on the mana of
[Ars Nouveau](https://github.com/baileyholl/Ars-Nouveau), and the mod's machines on its Source.

It needs Scorched Guns, Ars Nouveau 5.14.0 or newer, Sauce (`sauce`, the library of Starbunclemania and Ars Elemental) and Curios.
Leave out [Create Ars Nouveau](https://modrinth.com/mod/create-ars-nouveau) (Create Ars Compact in the mod list): it turns off the recipes of Ars Nouveau's
Sourcelinks and changes many others. The world's owner and operators get a chat warning while it is installed.
The version with its own Arcana, without Ars Nouveau, is on the branch `arcana`.

Press **K** in game to open the skill screen.

## How it works

- **Specializations.** Four trees stand side by side on one screen, so you always see your whole build:

  | Tree | Weapons | Focus |
  |---|---|---|
  | Precision | pistol, magnum, rifle, sniper | crits, aiming, range, big single hits |
  | Assault | shotgun, smg, lmg | close range, hip fire, suppression, sustain |
  | Demolition | heavy, flamethrower | everything with the `fire` or `explosive` keyword, and armor |
  | Arcanotech | laser, plasma, shock, and any gun | gun tuning (spread, reload, projectile speed, enchantments) and `energy` weapons |

- **Hybrid builds.** There are no classes to pick. Points can go into any tree: go deep in one for its
  capstones, or spread out.
- **Unlocking talents.** A talent with arrows into it unlocks once **any one** of the talents the arrows come
  from is at max rank. Any other talent unlocks by points spent in its tree: the top row is free, then 5 more
  points for each row, up to 30 for row 7. The tooltip says what is still missing.
- **Skill points.** Killing mobs with a gun gives skill XP (by default 1 XP per point of the mob's max health).
  Every skill level gives a point, up to level 100. Filling one whole tree takes 83 to 92 points. Resetting refunds all points for a few vanilla XP levels (configurable).
- **Sharing kill XP.** Teammates within 64 blocks share the XP of a kill, both skill XP and Minecraft's own. See below.

### Sharing kill XP

The server config section `xp_share` has the `mode`:

| Mode | Who gets what |
|---|---|
| `OFF` | Only the killer gets XP. |
| `FULL` | Everyone gets all of it. |
| `SPLIT` | Everyone gets an equal part. Each teammate adds 10% to the total (`splitGroupBonus`). |
| `CONTRIBUTION` (default) | Everyone gets the part of the team's damage they dealt. A healer gets as much as the strongest of those they healed since the fight began. Healers together get at most half for healing (`contributionHealerCap`). Everyone there gets at least 10% (`contributionMinimum`), which is not taken from the others. |

- **Teams.** With FTB Teams, a team is a party; allies of the party don't count. Without it, the teams of `/team` count, or all players
  if PvP is off in `server.properties`.
- **Nearby** means within `range` blocks of the killer or the dead mob. Teammates who hurt the mob count from anywhere in the dimension. The
  dead and spectators get nothing.
- **Damage** of pets counts for their owner. Damage without an attacker, such as burning or bleeding, counts for the last player who hurt the mob.
- **Healing** counts from holy damage, potions, Regeneration, healing ammo and Ars Nouveau's Heal, if the healed player was hurt.
- **Skill XP** still needs the last hit to come from a gun. Then teammates get their part whatever they fought with.
- **Minecraft's XP** goes straight to the players when at least two share it, and repairs Mending gear as orbs do. A player alone gets
  orbs as always. `shareVanillaXp` turns this off.

## Mana and active talents

- Active talents spend **Ars Nouveau's mana**, the same mana its spells use. Players start with a maximum of 100 and regain 5 per second.
  Ars Nouveau's gear, perks and potions count for talents, and our talents and gun affixes count for spells. The four skill slots
  are on the left edge of the screen, with the mana you have above them, once an active talent is in a slot.
- **Active talents** have a marked corner on the skill screen. A newly learned one goes in the first free skill
  slot. The slots are below the trees: click one to pick any learned active talent from a menu, or to empty it. Pointing
  at a talent and pressing **1** to **4** works too. There are only four slots, however many you learn.
  **Alt+1** to **Alt+4** use the slots (rebindable under Options, Controls, Key Binds). A talent that would do nothing, such as filling a
  gun that is already full, costs nothing.
- Talents such as *Soul Siphon* drain mana from deaths nearby.

The server config section `mana` sets how much max health a drain counts at most, and how much less spawner
mobs give. The maximum and regeneration are Ars Nouveau's player attributes `ars_nouveau:ars_nouveau.perk.max_mana` and
`ars_nouveau:ars_nouveau.perk.mana_regen` (per second).

## Arcana Feed

An enchantment for any gun (levels I to III, not together with Phantom Rounds). Reloading takes the player's mana instead of ammo.

- **Cost.** Each missing round costs its damage x 0.5 x the strength of its ammo type, 25% less for each level after the first. Copper
  rounds have strength 1, advanced rounds 1.5, Krahg rounds 3 and rockets 5. The tooltip shows what a full reload costs.
- **Not enough mana** for all missing rounds: a message says so, and the gun reloads with ammo from the inventory, if there is any.
- **Ammo types.** Guns that can switch ammo can switch to any type the player has the mana for.
- **Unloading** turns these rounds back into mana, not into items, and they leave no casings to collect. In a mixed magazine real
  rounds are fired first.

The server config section `mana` has the cost per damage and the discount per level. The strength of each ammo type is the item data
map `scorched_skills:arcana_ammo`, which data packs can change. Ammo that is not listed has strength 1.5.

## Spells on guns

Ars Nouveau's **Reactive** enchantment works on guns. Its Enchanting Apparatus adds the enchantment together with the spell on a Spell
Parchment, and can write another spell onto the gun later.

- **When it casts.** On a hit that hurts a creature, every time and not by chance, but at most every 4 seconds at level I, 2 at II, 1.3 at III and
  1 at IV (`reactiveGunSeconds` in the server config section `mana`). It doesn't cast on a left click, as it does with other items.
- **Projectile, Touch and spells without a form** act on whatever was hit, unless the hit killed it.
- **Self and other forms** are cast from the shooter as usual, also when the hit kills. Self with Heal heals you when you land a shot.
- **Mana.** Each cast costs what Ars Nouveau asks for the spell. With too little mana nothing is cast and the gun still fires as usual.
- **Talents** (Arcanotech) cast it at other moments too, for the same mana and without the wait. *Loaded Phrase* casts it when you finish a
  reload, on the nearest enemy in view within 16 blocks. *Unfinished Business* casts it on a kill, 50% of the time per rank, on the nearest
  enemy within 8 blocks of the kill. Self and other forms are cast from you; with no enemy near, Projectile and Touch cast nothing and cost nothing.
- **Kills** by a spell give skill XP if it kills right away. Spell damage sets off no gun talents.

## Vision scopes

Two scopes for Scorched Guns that change what you see while you aim, and only for you. They take mana as long as you
aim, starting right away; out of mana they go dark until you aim anew. Creative players use them for free.

| Scope | While aiming | Mana per second | Made in Ars Nouveau's Enchanting Apparatus from |
|---|---|---|---|
| **Seeker Scope** | outlines creatures within 64 blocks, even behind walls: enemies red, players blue, others yellow | 10 | a Long Scope, with the Sense Magic and Conjure Magelight glyphs, 2 Focus Lenses, an Arcana Coil, 2 Soul Iron and 2000 Source |
| **Nightwatch Scope** | night vision with a green tint | 7 | a Medium Scope, with the Conjure Magelight glyph, 2 Focus Lenses, an Arcana Coil, 2 Soul Iron and 1000 Source |

They zoom and handle like the scope they are made from. Invisible creatures are not outlined. The `scopes` section of
the server config has the mana, the range and whether the Seeker Scope sees through walls (turn that off for PvP).
Their models and textures come from `python3 tools/scope_models.py`.

## Apotheosis (optional)

With [Apotheosis](https://github.com/Shadows-of-Fire/Apotheosis) 8.9.1 or newer (it needs NeoForge 21.1.235), guns drop with
affixes, can be reforged and salvaged, and take gems.

- **Categories.** One loot category per weapon type, such as `scorched_skills:rifle`, for use in affixes, gems and data packs.
- **Affixes.** Each type draws from its own list. Every type can roll damage, max mana, mana regeneration, ammo or mana from
  kills. What sets them apart:

  | Type | Attributes |
  |---|---|
  | Pistol, SMG | movement speed, dodge chance, critical chance, reload speed, fire rate |
  | Magnum | critical chance and damage, headshot damage, bullet speed |
  | Rifle | less spread, bullet speed, headshot damage, armor pierce |
  | Sniper | much less spread with bullet speed, headshot damage, critical chance and damage, armor pierce |
  | Shotgun | more spread with more damage, armor shred, knockback resistance |
  | LMG | more spread with a higher fire rate, armor and armor shred, knockback resistance |
  | Heavy | armor, knockback resistance, armor pierce, projectile speed |
  | Flamethrower | armor, armor shred, shorter burning |
  | Shock, plasma, laser, special | critical hits, fire rate or armor pierce |

- **Elements and more.** Fire, cold, holy, toxic, laceration, plasma, lightning, concussion or magic damage (only one of them), protection pierce and shred, damage by the target's current health
  (magnum, sniper, heavy), life steal (SMG, shotgun) and more experience (pistol,
  magnum, rifle). Apothic Attributes only uses elemental damage, current health damage and life steal for melee; this mod
  applies them to gun hits. Elemental damage counts with every shot (once for all pellets of a shell),
  current health damage at most twice a second per target.
- **Fast and slow guns.** Elemental damage is multiplied by gun type, so that slow guns gain about as much per second as fast ones: SMG and
  flamethrower x0.5, LMG x0.6, pistol, rifle, shock and plasma x1, magnum and laser x1.25, heavy and special x1.5, shotgun x1.75, sniper x2.5.
  Lasers with a continuous beam, such as the Shard Culler, only get x0.375 (`continuous_beams`).
  The multipliers are in `categories` of each affix of type `scorched_skills:gun_damage`.
- **Hits.** Apotheosis affixes and gems that act on hits also work with bullets and beams, once per target and shot.
- **Data.** Affixes are in `data/scorched_skills/affixes`, gem bonuses in `extra_gem_bonuses` and guns that drop in
  `affix_loot_entries`. A data pack can replace any of them.

The player attributes `scorched_skills:fire_rate` and `scorched_skills:headshot_damage` work without Apotheosis too. Fire rate counts
toward the same limit as talents (`maxFireRateBonus`).

### World tiers

Apotheosis' world tiers decide which guns mobs carry and which Scorched Guns raids come at night. Without Apotheosis, Scorched Guns' own rule stays: your best gun so far.

| World tier | Guns of mobs | Nightly raids, up to | Health of enemies | Health of bosses, Invaders, raid leaders |
|---|---|---|---|---|
| Haven | antique and frontier | Antique, Frontier | x1 | x1 |
| Frontier | copper | Copper | x1.5 | x1.25 |
| Ascent | iron, wrecker, ocean | Iron, Wrecker, Ocean | x2 | x1.5 |
| Summit | diamond steel, treated brass, sculk | Asgharian, Treated Brass, Piglin, Deep Dark | x3.5 | x2.25 |
| Pinnacle | end and scorched | the same as Summit | x6 | x3.5 |

- **Gun mobs.** A quarter of them carry guns of the tier below. In Haven none appear before your first gun, and none has a better gun than you have had.
  Piglins keep their own guns. Pillagers and vindicators keep theirs only in Haven.
- **Invaders** that can hold a gun carry one of their tier's elite guns, which can get affixes like the rest of their gear.
- **Unlocking a tier** also takes a raid win of the tier before it: Antique or Frontier for Frontier, Copper for Ascent, and so on. A stronger raid counts too, for everyone within 64 blocks.
- **New players.** Mobs and raids go by the player in the lowest world tier within 48 blocks.
- **Changing it.** The server config section `world_tiers` has the switches. Guns, their drop chance and elite armor are in
  `data/scorched_skills/scorched_skills/mob_arsenal/<tier>.json`, the health in `data/scorched_skills/tier_augments/`, and the raid wins in
  `data/apotheosis/advancement/progression/`. The criterion `scorched_skills:raid_won` takes a `min_level`.

### Mob traits

With Apotheosis, some enemies have traits that make them harder to kill. Six have a counter among the statuses that guns build up, and six are beaten by position, aim and timing. None makes a mob immune to guns.

| Trait | What it does | From | Counter |
|---|---|---|---|
| Plated | +10 armor | Frontier | Meltdown (plasma) halves the armor |
| Swift | 30% faster | Frontier | Slowness (cold) |
| Regenerating | heals 2% of its max health per second | Ascent | Lacerated (bleeding) stops it |
| Shrouded | nearly invisible; shows for 5 seconds after each attack | Ascent | Glowing (holy) reveals it |
| Shielded | a shield of 25% of its max health, back after 8 seconds without damage | Summit | a lightning strike breaks it |
| Blinking | teleports 3 to 6 blocks when hit, at most every 4 seconds | Summit | Concussed (explosions) stops it |

| Trait | What it does | From | How to beat it |
|---|---|---|---|
| Volatile | explodes 1.5 seconds after it dies: up to 16 damage within 4 blocks, to other mobs too; spares blocks | Frontier | step out of the ring |
| Enraged | below half health 40% faster and 50% more damage | Frontier | finish it quickly |
| Warded | 90% less damage from attackers more than 8 blocks away | Ascent | get close |
| Leeching | heals 10% of its max health when it hurts someone, at most once a second | Ascent | dodge its attacks |
| Thick-Skinned | 60% less damage from projectiles that miss its head | Summit | headshots, beams or melee |
| Commanding | other enemies within 8 blocks take 50% less damage | Summit | kill it first |

- **No stacking.** If several of these reduce the same hit, only the strongest counts. Burning, bleeding and other damage without an attacker ignores them.
- **How many.** 15% of enemies have one trait in Frontier and 25% in Ascent. In Summit 35% have up to two, and in Pinnacle 50% have up to three.
  Invaders and raid leaders always have the most their tier allows. Bosses such as the Wither have none.
- **Only fair ones.** A mob never gets a trait whose counter does not work on it: skeletons cannot bleed, so they do not regenerate.
- **Seeing them.** The traits stand next to the mob's name within 24 blocks. Neat shows them above its health bar, and Jade in its tooltip, with what they do while its details key is held.
- **Changing it.** The server config section `mob_traits` has the numbers. Who gets how many is in `data/scorched_skills/tier_augments/<tier>_mob_traits.json`,
  and the entity type tags `scorched_skills:without_traits` and `scorched_skills:without_trait/<trait>` leave mobs out.
- **Trying them.** `/scskills traits <mobs> <trait ...|none>` changes the traits of mobs.

### Crafting currency

Marks and cards change single affixes of any item that Apotheosis gives affixes to, in Apotheosis' own tables.

**Proof Marks** go in the sigil slot of the Augmenting Table. Stamp them on the affixes you choose, then put the item in a
Reforging Table with the material of its own rarity. All marks take effect at once, for the table's usual costs, and the results are locked:
cards and the Sigil of Enhancement no longer change them. This works once per item. An ordinary reforge, or one with the material of another
rarity, gives all new affixes and clears marks and locks.

| Mark | What it does to the affix |
|---|---|
| Proof Mark | replaces it with a random one of the same kind |
| Greater, Perfect Proof Mark | the same, with at least 50% or 80% strength |
| Armorer's Mark | keeps it, with 25% more strength |
| Blood Mark | replaces it with a Blooded affix, which nothing else gives; one per item |

**Cards** go in the material slot of either reforging table. Pick one of three results; the second costs twice and the third three times as many.
Cards take no levels. The simple table works up to rare.

| Card | What it does |
|---|---|
| Raise | raises the rarity by one and keeps the affixes; 1, 1, 2, 4 and 8 cards from common to mythic |
| Wild Card | swaps a random affix for another |
| Ace | adds a random affix if there is room |
| Fold | removes a random affix |
| Redeal | rolls the strength of all affixes again |

**Blooded affixes.** Guns: the last round in the magazine hits harder (magazines of 4 or more), kills pass the target's statuses on, or
shots sometimes use no ammo. Helmets and chestplates: survive a deadly hit once every few minutes. Leggings and boots: speed after a reload.

**Where it comes from.** The player's world tier decides. Raids pay everyone who took part with 2 to 4 pieces each, and Invaders always drop one.

| World tier | Monsters | New kinds | Blood Mark from an Invader, a raid |
|---|---|---|---|
| Haven | none | Raise, Armorer's Mark (raids) | 10%, none |
| Frontier | 1% | Wild Card, Fold, Proof Mark | 10%, none |
| Ascent | 1.5% | Ace, Redeal | 15%, 10% |
| Summit | 2% | Greater Proof Mark | 20%, 15% |
| Pinnacle | 3% | Perfect Proof Mark | 30%, 20% |

Raise, Wild Card, Fold, Proof Mark and Armorer's Mark can also be crafted from salvaged materials, and the Augmenting Table has a second,
cheaper recipe with Luminous Crystal Shards. Chances and weights are in `data/scorched_skills/loot_table/rewards`, the Blooded affixes in
`affixes/gun/blooded` and `affixes/armor/blooded`.

### Unique gems

Gems that change how something works instead of adding a number. Each is unique: one per item, and the same effect on several pieces never adds up.
They only come from Invaders and won raids, from Frontier on, and have the four upper purities. A gem cutting table can improve them.

| Gem | Tier | Goes into | Effect | Flawed to perfect |
|---|---|---|---|---|
| Bloodwell | 2 | chestplate | Life leech you have no room for becomes a shield, up to a share of max health | 20, 30, 40, 50% |
| Last Stand | 1 | helmet | No healing above half health, but more damage at or below it | 30, 40, 50, 60% |
| Conductor | 3 | boots | A share of the lightning buildup you cause counts as cold too | 50, 65, 80, 100% |
| Blood Price | 3 | guns | Reloading costs health instead of ammo | 6, 5, 4, 3 health |
| Glass Chamber | 1 | guns with 4 or more rounds | Half the magazine, but every round counts as the last one, and last rounds deal more damage | 10, 15, 20, 25% |

- **Life leech** is life steal, lifesteal from talents and the leech of the Plague Doctor's trinket. With Last Stand, half health counts as full.
- **Blood Price** is the health for a full basic magazine, times the strength of the ammo in the data map `arcana_ammo` (a rocket costs 5 times as much).
  Larger magazines cost more. It never takes the last half heart: without enough health, the gun uses ammo. Rounds paid with health
  give nothing back when unloaded. It wins over Arcana Feed, and works on mana guns.
- **Glass Chamber** works with the Blooded affix for the last round, and with anything else that looks for it.
- Guns that run on a battery take neither of the two.

Tier 1 is the strongest, counting what a gem does together with others, and by far the rarest. Chances from an Invader, then from a won raid:

| World tier | Tier 1 | Tier 2 | Tier 3 | Purity |
|---|---|---|---|---|
| Frontier | none | none | 1%, 2% | flawed |
| Ascent | none | 0.5%, 0.75% | 1.5%, 2.5% | flawed, normal |
| Summit | 0.25%, 0.4% | 1%, 1.5% | 2%, 3% | normal, flawless |
| Pinnacle | 0.5%, 0.75% | 1.5%, 2.25% | 3%, 5% | flawless, perfect |

The gems are in `data/scorched_skills/gems/unique`, their drops in `loot_table/rewards/gem`, and their icons come from `python3 tools/gem_icons.py`.

## Holy damage and statuses

Damage of an element leaves a status once it is a large enough share of the target's max health. This follows Path of Exile 2:

| Element | Status | Vanilla sources | Scorched Guns sources |
|---|---|---|---|
| Cold | Slowness II, 4 s | freezing | lasers with *Cold Chamber* |
| Fire | burning, 4 s | fire, lava, fireballs | flamethrowers, blaze fuel, blaze rods, fire grenades, anything with the `fire` keyword |
| Holy | Glowing, 8 s | healing potions thrown at the undead | syringes (Crusader) |
| Toxic | Poison, 6 s | bee stings | gas grenades, needles, frog darts, sulfur gas, Vicious Acid |
| Laceration | Lacerated (bleeding), 5 s | tridents | shotgun shells, grapeshot, buckshot, shatter rounds, needles, frog darts, rifles and snipers with *Barbed Rounds* |
| Plasma | Meltdown, 6 s | none | plasma guns and plasma cells (Raygun), lasers with *Cutting Torch* |
| Lightning | a lightning strike | lightning from mobs or players (natural bolts call no strike) | shock weapons, shock cells |
| Concussion | Concussed (stagger), 2 s | explosions, from creepers and TNT too | explosive ammo and grenades, explosions of talents |
| Magic | Wither, 6 s | potions, evoker fangs, guardians, dragon breath, wither skulls, sonic booms | sculk cells |

- **Buildup** (all but fire, like PoE 2's Freeze Buildup). Hits fill a bar, which is full at 25% of the target's max health. Then the
  status starts and the bar empties. For the next 14 seconds the same status needs more damage: twice as much at first, fading back to
  normal. A bar holds for 8 seconds after the last hit and then loses 5% per second (players: 2 seconds, then 50%).
- **Flammability** (fire). Each fire hit adds a chance to ignite, which is 100% at 25% of the target's max health. Chances add up, count for the
  hit that brings them, and each lasts 8 seconds (players: 4). The burn deals 20% of the hit's damage per second, at least 1; only the strongest counts.
- **Bleeding.** Each second it deals 5% of all the damage that filled the bar, at least 1, and twice that while the target moves. It ignores armor.
  A lower threshold does not weaken it. With *Bled Dry* (attribute `bleed_while_still`) targets always bleed as if they moved. The entity tag
  `scorched_skills:cannot_bleed` holds skeletons, golems, machines and others without blood.
- **Meltdown.** The target loses half its armor and armor toughness and takes 15% more damage from everything, both per level. With *Cascade Failure*
  (attribute `meltdown_radius`) your other enemies within 4 blocks of it melt too.
- **Concussion.** Mobs can neither move nor attack, and lose the shot or fuse they had started. Players and the entity tag
  `scorched_skills:resists_stagger` (bosses, wardens, elder guardians) are 40% slower instead. All of them deal 25% less damage. The bar does not fill
  during a concussion, and your own explosions never concuss you. Potency only makes it last longer. An explosion keeps its other elements, such as fire.
- **Lightning strike.** A full lightning bar calls down a bolt on the target. It deals half the damage of the hit that filled the bar, at least 5,
  to the target and to your enemies within 3 blocks, and sets them on fire as a fire hit of that damage would. It spares you, your allies and
  blocks, never fills a bar itself, and strikes under a roof too. A shot that fills several bars in one group calls one bolt. Lightning potency raises its damage, fire potency its burn.
  With the capstone *Leyden Heart* (attribute `strike_buildup_share`) it deals half of all the damage that filled the bar, so it keeps up with healthier mobs. A lower threshold does not weaken it: the damage is divided by the threshold first.
- **Holy damage** always crits against the undead (x1.5, or your critical damage with Apothic Attributes) and heals allies. With the attribute
  `scorched_skills:holy_damage`, gun and melee hits deal that much extra (once for all pellets of a shell). Hits on allies then do no
  harm and heal them by it at most twice a second, and bullets fly on. Allies are your team, your pets, villagers and golems, and all players while neither is on a
  team (`holyHealsPlayers`).
- **Added damage.** `scorched_skills:toxic_damage`, `laceration_damage`, `plasma_damage`, `lightning_damage`, `concussion_damage` and `magic_damage` add damage of
  their element to gun and melee hits in the same way, and fill its bar.
- **Attributes.** `status_threshold` and `status_potency` count for every status; `cold_`, `fire_`, `holy_`, `toxic_`, `laceration_`, `plasma_`, `lightning_`, `concussion_` and `magic_` ones for a single
  one. A threshold of 0.8 needs 20% less damage. Potency makes a status last longer, with one more level for each extra 100%; for fire it raises the burn's damage.
- **Data.** Damage types belong to an element through the tags `scorched_skills:element/<element>`. Types in `scorched_skills:no_buildup` never
  count, such as the damage of burning, poison and wither themselves. The entity tag `scorched_skills:holy_heals` holds the villagers and golems.

The server config section `status` has all these numbers.

**See it coming (optional).** With [Neat](https://modrinth.com/mod/neat) an icon and a percentage for each status that builds up appear above a
creature's health bar, and with [Jade](https://modrinth.com/mod/jade) a bar with its name in the tooltip of the creature you look at. One that
reaches 100% leaves its status and disappears. For fire it is the chance to ignite, which stays. Every player sees them, no gear or talent needed.
Neat's own settings decide which creatures have health bars. Jade can hide our bars in its plugin settings.
The icons come from `python3 tools/status_icons.py`.

### Immune frames

For half a second after a hit, Minecraft lets a creature take only what a new hit deals above the last one. Damage of players' guns (bullets,
beams, rockets, grenades) and of this mod (statuses, strikes, holy damage) ignores that and leaves it as it was for other damage, so fast guns and
several players on one target all count in full. Turn it off with the server config `gunsIgnoreImmuneFrames` in section `balance`. The damage type tag
`scorched_skills:ignores_immune_frames` adds more damage types. Gas, acid, kegs, melee attacks and everything
that mobs shoot keep the frames.

Each bullet, rocket or grenade still has frames of its own on each target: a blast adds nothing to the direct hit that set it off unless it is stronger,
and a grenade doesn't hurt with every tick that it touches something. Poison, Wither and current health damage from affixes keep their own time too.

## Soul Core

The Soul Core gives **Source** to machines and mounted weapons, like an Ars Nouveau Sourcelink that has to be fed. On a
[Create: Aeronautics](https://github.com/Creators-of-Aeronautics/Simulated-Project) vehicle it also shields the hull.

- **Fuel.** Ars Nouveau's source gems (by hand, hopper, chute or funnel) or liquid Source (by bucket or pipe). Liquid burns first. A gem
  gives 500 Source, which is what the Imbuement Chamber takes to make one, and a bucket gives 1,000. The tank holds 10 buckets, as much as a
  Source Jar. Sourcelinks nearby and Source Relays can fill it too.
- **Reach.** Machines need no pipes. They draw from the Soul Cores within 10 blocks (`sourceRange` in the config), nearest first, and then from
  Source Jars within that range. On a vehicle they reach every core and jar on board, but nothing outside of it.
- **Ars Nouveau's blocks** nearby, such as an Enchanting Apparatus, use a core like a Source Jar, and relays can take from it. They get what the fuel is
  worth without the Efficiency Upgrade.
- **Marks.** Better cores give more Source at a time and withstand more. A core is upgraded by crafting, and keeps its liquid and its damage.

  | Core | Output | Health |
  |---|---|---|
  | Soul Core (Mark I) | 100 Source per second | 100 |
  | Mark II | 200 Source per second | 250 |
  | Mark III | 400 Source per second | 500 |

  Its machines share that output, together with its shield and its repairs. When they need more, the ones that started last
  get nothing. Several cores in reach add up their output.
- **Slots.** One for an Efficiency or Superheat Upgrade and three for any mix of the others. Only the Link Upgrade is limited to one:

  | Upgrade | Effect |
  |---|---|
  | Efficiency | +25% Source from fuel |
  | Superheat | Arcana Combusters in reach of the core superheat, for 30 Source per second each (needs Create) |
  | Link | lets one player bind a **Soul Link**, worn as a charm or carried, which feeds that player's mana to the core within 64 blocks |
  | Capacity | +10 buckets of tank space |
  | Inventory | +2 slots for source gems. The core has 1 without it |
  | Repair | 1 health per second for 10 Source each, only while the core works |
  | Armor | +50 health, and 1 less damage from every hit |

- **Shield.** While a core on a vehicle has fuel, hits on the hull cost the core health and explosions break no hull blocks.
  Hard blocks let less through: a hit loses 0.7 damage and then 5% per point of the block's hardness (up to 10), and explosions
  do twice their damage on the softest blocks and half on obsidian. The shield costs 5 Source per second.
- **Target.** Monsters attack a vehicle while its core works. A core in a base is left alone and costs nothing while idle.
- **Repair.** At 0 health the core stops until it is repaired. Using a source gem on it restores 25 health, and it starts again
  at half.

The server config section `soul_core` has all these numbers and a friendly fire switch. The block data map
`scorched_skills:hull_hardness` gives a block another hardness as a hull.

## Magitek materials

- **Soul Iron.** Four iron ingots and a source gem by hand, or in a heated mixer with soul sand and liquid Source for half the gems.
- **Parts.** Focus Lens (two cut from a block of source gems), Arcana Coil and Regulator.
- **Leyline Shard.** An Arcana Extractor gives one for every 90,000 mB it draws from a leyline, about 30 minutes at 64 RPM. It goes into a
  container that touches the Extractor, or drops out of its back. A Mark III core needs two.
- **Hull blocks.** Warplate, also as stairs and slabs (hardness 8 as a hull), Arcana Glass (hardness 4) and the Conduit Plate, a hull block that
  glows while there is Source for machines in its place. Soul Iron Casing, Panels, Stairs, Slabs, Grates and Lamps are for building.

## Magitek gear

Three guns and an ExoSuit core that run on the player's own mana. They are made in Ars Nouveau's Enchanting Apparatus from Soul Iron, magitek parts and
an essence. The guns start from a treated brass gun frame, the core from a plain ExoSuit core.

| Gun | Type | Damage | Rounds | Mana per round | Source to make |
| --- | --- | --- | --- | --- | --- |
| Vesper | one-handed revolver (magnum) | 17 magic, builds up Wither | 6 | 8 | 2,000 |
| Covenant | lever-action rifle | 12 + 4 holy, heals allies by 4 | 8 | 7 | 2,000 |
| Reliquary | charge launcher (plasma), 1.25 s to charge | 38 plasma, builds up Meltdown | 4 | 20 | 5,000 and a Leyline Shard |

- **Reloading** takes mana and never ammo. With too little for the whole magazine it loads as many rounds as the mana pays for, and the ammo
  counter shows how many that is. Unloading gives the mana of the rounds back.
- **Arcana Feed** makes their rounds cheaper, 25% per level.
- **Talents, affixes and Reactive spells** work on them as on any gun of their type.
- **Soul ExoSuit Core.** Goes into the power core slot of Scorched Guns' ExoSuit. It never needs charging: while the suit is worn it makes 10 energy
  from each point of mana, up to 160 per second, and holds 400. The jetpack uses 8 mana per second, and modules that are off or idle cost nothing.

The mana per round is the item data map `scorched_skills:mana_guns`, which turns any gun of a data pack into a mana gun. The energy per mana is
`exoSuitEnergyPerMana` in the server config section `mana`. The models, textures and animations are written by `tools/gun_models.py`.

## Elemental armor

Armor sets made from Scorched Guns' ExoSuit, each for one element and one role. A set has four armor pieces, a ring and a trinket. Every piece does
something by itself, and two, four and six different pieces of a set add a bonus. The mod registers the Curios slot *Trinket*, two per player, and
Ars Nouveau gives two ring slots, so a full set leaves room for two pieces of another, or four pieces each of two sets fit together.

Each armor piece also gives 25 max mana, 1 mana regeneration and a slot for an Ars Nouveau thread. The chestplate's power is on Alt + 5 and costs mana.

**Paladin (holy)** protects others:

| Piece | Effect |
| --- | --- |
| Vigil Helm | outlines enemies that are attacking one of your allies within 24 blocks |
| Bulwark Plate | power **Aegis** (40 mana, 20 s cooldown): for 6 s a dome reaches 5 blocks around you; you and allies inside take 30% less damage and heal 1 health per second |
| Oath Greaves | 15% less damage and no knockback while you aim, sneak or stand still |
| Pilgrim Sabatons | sprint 30% faster toward an ally below half health; effects never slow you |
| Oath Ring | 3 extra holy damage per hit, which heals allies instead |
| Sworn Seal | 3 mana for each point of health you heal, up to 10 per second |
| 2 pieces | your healing is 25% stronger, and enemies glow from 20% less holy damage |
| 4 pieces | allies within 8 blocks take 20% less damage, for 2 of your mana per point |
| 6 pieces | you or an ally who would die inside Aegis survives with 30% health and the dome bursts with holy damage, once every 3 minutes each |

Allies are those that holy damage heals: other players (or your team), pets, villagers and golems.

**Dragoon (fire)** brawls within 8 blocks:

| Piece | Effect |
| --- | --- |
| Drake Helm | outlines burning monsters within 24 blocks; you see clearly in lava |
| Furnaceheart Cuirass | power **Overpressure** (30 mana, 12 s cooldown): steam sets enemies within 5 blocks on fire and throws them back |
| Drakescale Greaves | no fire damage, and half damage from lava |
| Talon Boots | 5% faster for each burning enemy within 8 blocks, up to 20% |
| Cinder Ring | 10% more damage to burning enemies |
| Pilot Light | 8 mana and 2 health when a burning enemy dies within 8 blocks |
| 2 pieces | your burns deal 25% more |
| 4 pieces | each shot that hits within 8 blocks adds 1 Pressure, up to 10, with 1.5% more damage and 1% less damage taken each; gone after 4 s without a hit |
| 6 pieces | at 10 Pressure, Overpressure is free and reaches 8 blocks, and for 5 s burning enemies that die set others within 4 blocks on fire |

**Stormrider (lightning)** never stops moving:

| Piece | Effect |
| --- | --- |
| Storm Kabuto | arrows point to monsters within 32 blocks that are after you from out of view |
| Dynamo Domaru | power **Arc Dash** (20 mana, 6 s cooldown): dash 8 blocks through enemies, for 8 lightning damage each |
| Live-Wire Haidate | 20% less damage while sprinting or in the air |
| Spring Geta | a second jump in the air, and no fall damage |
| Copper Band | shots that hit arc to one enemy within 5 blocks for 20% of their damage |
| Static Cell | 1 mana for every 4 blocks you move, up to 2.5 per second |
| 2 pieces | 10% faster, and lightning strikes deal 20% more |
| 4 pieces | every 10 blocks you sprint load a charge, up to 3; each shot that hits spends one for 25% extra lightning damage |
| 6 pieces | lightning strikes where Arc Dash ends (12 damage); if the dash or that strike kills, the dash is ready again |

**Frost Witch (cold)** hunts one big enemy at a time:

| Piece | Effect |
| --- | --- |
| Rime Skull | aim at an enemy for 1 s to mark it: you see its outline through walls and its health; one mark at a time |
| Frostfur Robe | power **Cold Snap** (35 mana, 15 s cooldown): your next shot that hits within 5 s slows the enemy at once; bosses take half of that cold |
| Frostbound Wraps | 15% less damage from projectiles; cold can't slow or freeze you |
| Snowstep Boots | water freezes under your feet unless you sneak, and you never slip on ice |
| Antler Band | headshots deal 15% more to slowed enemies |
| Bone Charm | 4 mana for each headshot on the enemy marked by the skull, 20 for its death |
| 2 pieces | enemies slow from 20% less cold damage |
| 4 pieces | each shot in a row on the same enemy adds 4% damage to it, up to 24%; another enemy or 6 s without a hit starts over |
| 6 pieces | Cold Snap also freezes the target solid for 2 s, and the next shot that hits it deals 50% more; bosses and players are slowed heavily instead |

**Plague Doctor (toxic)** wins long fights with many statuses:

| Piece | Effect |
| --- | --- |
| Beaked Mask | poison and toxic gas do nothing to you |
| Apothecary Coat | power **Miasma** (35 mana, 18 s cooldown): a cloud of 4 blocks where you aim, for 8 s, builds up poison in enemies, who deal 15% less damage inside |
| Waxed Breeches | 15% less damage from enemies with one of your statuses |
| Gravedigger Boots | cobwebs, bushes, soul sand and honey don't slow you, and sculk can't hear your steps |
| Vector Ring | 3% more damage for each different status on the enemy, up to 15% |
| Leech Jar | heals 10% of the damage of your poison, and gives 1 mana per 4 points of it, up to 3 per second |
| 2 pieces | your poison lasts 40% longer and deals 15% more |
| 4 pieces | when an enemy with your poison dies, its statuses jump to enemies within 5 blocks for half of their remaining time |
| 6 pieces | your poison can kill, and poison, wither, bleeding and fire work twice as fast inside Miasma |

Undead are immune to poison, as in Minecraft itself.

**Hexslinger (magic)** casts through guns:

| Piece | Effect |
| --- | --- |
| Seer's Brim | outlines invisible monsters within 24 blocks; blindness and darkness do nothing to you |
| Gunslinger's Mantle | power **Unbound Phrase** (30 mana, 15 s cooldown): your next 3 shots that hit within 15 s cast the gun's spell without its wait, for half its mana |
| Warded Chaps | 20% of the damage you take costs 3 mana per point instead of health |
| Lightfoot Boots | you hover while you aim in the air, for 4 mana per second |
| Cartridge Ring | gun spells wait 25% less and deal 15% more |
| Soul Vial | each kill gives back 8% of your max mana |
| 2 pieces | 60 more max mana and 2 more mana per second |
| 4 pieces | every 50 mana you spend give your next 5 shots that hit 20% extra magic damage |
| 6 pieces | the spells of Unbound Phrase also strike a second enemy within 8 blocks for free, and each kill meanwhile adds a shot, up to 6 |

Sets show on the wearer, also to others. Two pieces put something small on the back, four and six pieces make it grow, and a whole set adds a headpiece
that turns over the head: wings and a halo for the Paladin, mechanical dragon wings and burning horns for the Dragoon, a ring of
thunder drums and glowing demon horns for the Stormrider, four floating icicles in gilded rings and silver antlers for the Frost Witch, a coat of metal feathers with
crows on its shoulder, a steampunk top hat and fog at the feet for the Plague Doctor, and a turning spell circle with a smaller one over the head for the Hexslinger. Who mixes sets shows the back pieces of all of them, so each has a place of its own. They move faster while
you run or are in the air, and are only for looks.

The pieces are made in the Enchanting Apparatus from the same piece of an ExoSuit, with Soul Iron and an Ars Nouveau essence: abjuration for the
Paladin, fire for the Dragoon, air for the Stormrider, water for the Frost Witch, earth for the Plague Doctor, manipulation for the Hexslinger. A piece of one set
also turns into the same piece of another with three essences of the new set and 2000 Source. Enchantments stay, and the
ExoSuit's modules go back to whoever picks the new piece up. Rings and trinkets start from a Ring of Potential. The models, textures, animations and
icons are written by `tools/armor_models.py` and `tools/armor_sets.py`.

## Arcana machines

- **Arcana Dyno** (needs [Create](https://github.com/Creators-of-Create/Create)). Turns Source into rotation: 64 RPM and 2,048 SU for
  5 Source per second. A redstone signal stops it.
- **Dyno turbine.** Up to three Dynos in a line that face the same way join into one turbine with a single shaft. Each still adds its own 2,048 SU
  for its own 5 Source per second. Source for any of them feeds all of them, and a redstone signal at any of them stops all of them.
- **Arcana Combuster** (needs Create). Turns Source into heat for a boiler or basin on top of it, or for a fan that blasts through
  it, like a Blaze Burner. It uses 10 Source per second. A core in reach with a Superheat Upgrade makes it superheat for 30 per second, and it
  falls back to plain heat when there is too little. A redstone signal stops it. Combusters under the same boiler look like one bed of coals. Each still
  uses its own Source and adds its own heat.
- **Soul Collector.** Makes liquid Source from deaths within 8 blocks, worth 20% of the dead's max health. Spawner mobs give less.
- **Soul Pylons.** Four pylons around a Collector, at the corners of a 5x5 area, widen its reach to 16 blocks (`pylonRadius` in the config). Each is a
  Soul Iron Lamp on top of a Soul Iron Casing that stands level with the Collector. They join by themselves once all four are there. Hold a casing or
  lamp and look at the Collector to see where they go.
- **Arcane Leylines** run through geodes of Sourcestone and amethyst in the Overworld. Most are underground and closed on all
  sides, and a very few lie open on the surface. A whole leyline holds 7,776 buckets (7,776,000 mB) and
  never refills. That runs a full boiler on nine Combusters without superheat for 24 hours.
  Only a powered Arcana Extractor gets them out. Its blocks are as hard as bedrock until they run dry, and breaking one gives nothing.
- **Leyline Compass.** A block with a needle that points to the nearest full leyline, also on a moving vehicle. The sides
  toward it give a redstone signal, up to 15 for the one that faces it. It knows the land that was generated so far,
  and forgets a leyline as soon as anything is drawn from it. Its recipe needs Sourcestone.
- **Arcana Extractor.** Point its drill at a leyline, up to 5 blocks away, from the ground or from a vehicle. It takes 50 mB per second
  from the whole leyline for 10 Source per second. With Create, rotation on its back can drive it instead, and faster rotation
  extracts faster. It fills cores and tanks that touch it, and Ars Nouveau's Source Relays can take from it.
- **Extractor rig.** Build a 3x3x3 frame around an Extractor and it becomes a rig that does the work of four (`rigSize` in the config), for the
  power of four, with four times the tank and health. The frame takes 20 Soul Iron Casings, and 4 Soul Iron Grates on the sides that touch the
  Extractor. The places in front of it and behind it stay free, for the claw and for a shaft or pipe. Hold a casing or grate and look at
  the Extractor to see where blocks are missing. The frame joins by itself, gives liquid at any block, and
  comes apart into the same blocks when one of them is broken.
- **Leyline frenzy.** While an extractor works, monsters within 24 blocks, flying ones too, move faster and attack it. It breaks after 100 damage, and
  the liquid in it is lost. On a vehicle with a working core, the core takes the damage.
- **Arcana Refiner.** Two blocks tall. Turns 20 Source per second into 20 mB of **Arcanojet**, a fuel for the thrusters of
  [Create Propulsion: Simulated](https://modrinth.com/mod/create-propulsion-simulated). Fluid pipes go to its lower half.
- **Arcanojet Refinery.** Turns 40 mB of Arcanojet and 80 Source per second into 30 mB of **superheat Arcanojet**. That is more than a
  Mark I core and a pair of Refiners can share, so plan for a Mark II or a second core. The Refinery block goes in the middle of the bottom of a
  3x3 structure, 4 high, and joins the blocks around it by itself once they are all there. Look at it to see small copies of the missing ones.
  From the bottom up:

  | Layer | Corners | Sides | Middle |
  | --- | --- | --- | --- |
  | 1 | Soul Iron Casing | Soul Iron Casing | Arcanojet Refinery |
  | 2 and 3 | Arcana Glass | Soul Iron Grate | Conduit Plate |
  | 4 | Soul Iron Casing | Soul Iron Grate | Soul Iron Casing |

  Liquids go in and out anywhere. Both machines fill tanks, thrusters and each other when
  they touch, and stop on a redstone signal. Without Create Propulsion they still work, but nothing burns the fuel.
- **Fuels in a thruster.** Arcanojet gives 125% thrust and burns 16 mB per second in a single thruster at full throttle, superheat Arcanojet
  230% and 12 mB. A data pack can change that in `data/scorched_skills/thruster_fuels`.
- **Lift Keel** (needs [Sable](https://modrinth.com/mod/sable), which Create: Aeronautics brings along). Three or more in a row join by themselves
  and lift a vehicle, with no balloon to shoot at. They also level it and stop it from drifting. A redstone signal at any of the blocks sets the
  height, like the output of a Hot Air Burner: with a full signal the vehicle rises 10 blocks above sea level for every keel block it has, which is
  height 93 in the Overworld for three. Half the signal gives half of that. Every block carries 100 weight, where most blocks weigh 1. Several rows add up
  in height and weight, each with its own signal. Three blocks use 10 Source per second for every 50 weight of the vehicle, and each further block adds a third
  of that. Without a signal or power the vehicle sinks slowly for 5 seconds, then falls.
- **Hover Skid** (needs Sable). Floats a vehicle 2 blocks above land or water for 5 Source per second and carries up to 60 weight. Put
  several under a vehicle, spread out. A redstone signal sets the height, from 1 to 4 blocks. Skids lose their grip over deep drops, so they can't fly.
- **Barrier Projector.** Three side by side join by themselves and hold up a wall of 9 by 9 blocks, 2 blocks in front of them, the way you
  looked when you placed them. The wall has 100 health and stops arrows, bullets, beams, rockets and blasts from in front. Shots from behind pass out through
  it, and creatures walk through. It uses 10 Source per second, and 40 while it recovers 5 health per second, starting 3 seconds after the last hit.
  A broken wall stays down for 10 seconds and comes back with a quarter of its health. A redstone signal lowers it.
- **Interceptor.** Shoots rockets, grenades and fireballs out of the air within 16 blocks, one per second for 20 Source. It needs to see them,
  ignores bullets and beams, and leaves the shots of whoever placed it and their team alone. A redstone signal stops it. Data packs can change
  what it shoots at with the entity type tag `scorched_skills:interceptable`.
- **Veil Projector** (needs Sable). Mobs notice its vehicle and those on board only from a quarter of the usual distance, for 20 Source per second. It
  drops for 10 seconds when someone on board shoots or a thruster burns superheat Arcanojet. Mobs that already attack keep on.
- **Fire Control.** A gunner's seat. Use it with an empty hand to sit down. All weapons on the same vehicle, or in a base those within 16 blocks, aim where
  you look and fire while you hold the attack button. The gun in your hand stays silent meanwhile. It uses 5 Source per second while someone sits there.
  Hits count as the gunner's, also for skill XP and for talents about a damage type. Shots pass through the gunner, whoever placed the weapon, their
  allies and everyone seated on the same vehicle, and never hurt the vehicle's own core.
- **Without a gunner**, mounted weapons fire straight ahead while they get a redstone signal.
- **Soul Repeater.** Goes on any side of a block. Five soul bolts per second for 5 magic damage each, up to 48 blocks, for 30 Source per second while it fires.
- **Arcana Lance.** Five in a row join by themselves. It charges for 3 seconds at 80 Source per second while the trigger is held, then fires a beam for 60 plasma damage
  through every creature within 96 blocks. Armor does nothing against it, nor do hard hull blocks. Only a Soul Core's own armor does. A gunner
  can aim it 20 degrees to each side.
- **Gravity Mortar.** Four in a square join by themselves. It loads a shell in 3 seconds at 40 Source per second and lobs it up to about 60 blocks, over walls.
  The shell pulls enemies together for a second, then bursts with a power of 3. It breaks no blocks. Interceptors can shoot it down.
- **When a core is overloaded**, weapons go without Source first, then barriers and the other defenses, then machines and thruster fuel, and lifts last. Among
  equals, whatever started last stops first.
- **Beams and cores.** Beams now hurt the core when they hit the hull of its vehicle, as bullets do.
- **Reading machines.** With Create, its goggles show what the Soul Core, Extractor, Collector, Compass, Refiner and Refinery are doing, and right clicks stay
  free for wrenches and for placing shafts and blocks. Without Create, use all but the core with empty hands. A sneaking player can pick up
  any machine with Create's wrench.
- **Turning machines.** A click with a wrench turns machines that have a direction, a quarter around the side that was clicked. A joined Barrier Projector
  turns around its own line, a joined mortar turns as one, and a joined lance swaps its ends. On a Lift Keel it only turns the block that was clicked.
- **Ponder.** With Create, hold W over any of these blocks to watch how it is built and used. They are also listed under Arcana Machines in
  Create's ponder index.
- **Create recipes.** A heated mixer melts a source gem into 500 mB of liquid Source. A mixer turns an amethyst shard or lapis lazuli and 500 mB of
  liquid Source into a source gem, for the same price as in an Imbuement Chamber.

The numbers are in the server config: `soul_core` (with `fuelEfficiency`, the base efficiency of every core), `machines` and `leylines`.
How rare leylines are is set by the placed features `scorched_skills:buried_leyline` (one in 50 chunks by default) and `scorched_skills:arcane_leyline` (the
surface, one in 800) in a data pack.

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
| Situation | `aiming` / `hip_fire` (stance when the shot was fired), `headshot`, `close_range` (6 blocks or less), `long_range` (30+), `target_burning`, `target_blinded`, `target_slowed`, `target_glowing`, `target_undead`, `low_health` (you're under 35%) |
| Gun in hand | `full_auto` (fires while the trigger is held, by itself or from a talent), `one_handed`, `dual_wielding`, `high_heat` (Hot Barrel heat 60% or more), `from:<weapon type>` (`on_swap` only: the gun you switched away from) |
| Statuses | the name of every status a `grant_status` effect gave you, such as `side_arm` |
| `keyword_mappings` data | extras such as `fire` for blaze fuel and flamethrowers, `energy` for energy cells and lasers, `explosive` for rockets and grenades |
| Skills | `grant_keywords` effects |

**Grants are how trees cross over.** Assault's *Dragon's Breath* gives shotguns the `fire` keyword, so
Demolition's *Concentrated Blaze* (+fire damage), *Blazepitch* (fire ignites) and *Nether's Fury* now affect
your shotgun too. Arcanotech's *Soulfire Plasma* does the same for plasma guns, and Demolition's *Blaze Warhead* makes every
explosive count as fire.

## Writing trees (datapacks)

Trees are data, in `data/<namespace>/scorched_skills/trees/<tree>.json`. A datapack can change, add or
replace any specialization. Example node:

```json
{
  "id": "dragons_breath",
  "icon": "minecraft:blaze_powder",
  "x": 2, "y": 3,
  "max_rank": 1,
  "cost": 1,
  "effects": [
    { "type": "grant_keywords", "when": ["shotgun"], "grant": ["fire"] },
    { "type": "ignite", "when": ["shotgun"], "chance": 0.25, "seconds": 3 }
  ]
}
```

- `name`, `description` and `lore` (a line of flavor text) can be plain text or a translation key. Leave them
  out to use the default keys, see *Text and translations* below.
- `x` and `y` are grid cells within the tree's column, from the top left. The shipped trees use 7 columns and 7
  rows; the screen shrinks the grid to fit. `requires` lists the nodes with arrows into this one; any one of them at
  max rank unlocks it. A node without `requires` needs 5 points spent in this tree per row below the top
  (`tree_points` overrides that).
- Each effect can have `when` (all of these keywords), `when_any` (at least one) and `unless` (none of these).
  `when_any` can also be a list of lists, such as `[["pistol", "magnum"], ["from:rifle", "from:sniper"]]`: one
  keyword from each list.
- `"active": { "mana": 55, "cooldown": 20 }` on a node makes it an active talent: used from a skill slot, for that
  much mana, with that many seconds of cooldown. It needs at least one effect with the `on_use` trigger, and may
  have passive effects too. For a timed boost, give a status `on_use` and make the boost need that status.
- `per_stack` (a status name) multiplies a numeric effect by that status's stacks; with no stacks it does nothing.
- Numbers scale with rank: a 3-rank node with `"value": 0.04` gives 12% at rank 3.

| Effect `type` | Fields | What it does |
|---|---|---|
| `damage_percent` | `value` | +value damage multiplier (0.05 = +5%) |
| `damage_flat` | `value` | +value damage per hit |
| `crit` | `chance`, `multiplier` | chance to multiply the hit |
| `ignite` | `chance`, `seconds` | chance to set the target on fire (a trigger effect, see below) |
| `apply_effect` | `effect`, `chance`, `duration` (ticks), `amplifier` | chance to apply a mob effect (a trigger effect, see below) |
| `knockback` | `value` | knocks the target back |
| `lifesteal` | `value` | heals you for a fraction of damage dealt |
| `damage_reduction` | `value` | reduces **incoming** damage whose keywords match (`any`, `bullet`, `projectile`, `explosive`, `fire`, `cold`, `holy`, `toxic`, `magic`, `melee`, `fall`) |
| `attribute` | `attribute`, `value`, `operation` | attribute bonus while holding a gun that matches (always, if no condition). Works with `scguns:reload_speed`, `scguns:spread_multiplier`, `minecraft:generic.movement_speed`, etc. |
| `enchantment` | `enchantment`, `level` | adds enchantment levels to the held gun while its keywords match. Adds to the level the gun already has, up to the normal maximum + 2 (server config `maxEnchantOverLimit`). The gun itself is never changed. Only works on guns the enchantment supports; target keywords can't be used here |
| `dual_wield` | none | lets the player hold a matching gun in each hand. Left click fires the left gun and right click the right one, so a pair can't aim down sights. The reload key reloads the main-hand gun, or the off-hand one if the main gun is full or out of ammo; firing the main gun stops an off-hand reload. A second ammo counter shows the off-hand gun. Right click still opens doors, chests and trades unless sneaking. Guns that fire in bursts, beams or after a charge-up can't be paired |
| `grant_keywords` | `grant` | adds keywords to matching hits and held guns |
| `load_ammo` | `value` (rounds, default 1), `chance` | loads rounds into the held gun, up to its magazine size (a trigger effect, default `on_kill`). Energy guns get that many shots of charge instead; guns with infinite ammo get nothing. Only the gun that made the kill is loaded, and only while it is still in your hand |
| `fire_rate` | `value` | the held gun fires `value` faster per rank (0.08 = 8%) while its keywords match. Capped by the server config `maxFireRateBonus` (default 1.0, twice as fast); no gun fires faster than once per tick. Scorched Guns counts the wait between shots in whole ticks, so the client carries the leftover from shot to shot (a 4-tick pistol at +24% waits 3, 3, 3, 3, 4, ...) |
| `fire_mode` | `mode` (`automatic`) | semi-automatic guns whose keywords match fire for as long as the trigger is held. Burst, pulse and beam guns keep their own mode. Players switch between full auto and semi-auto with the Switch Fire Mode key (G by default); the gun itself is never changed |
| `grant_status` | `status`, `duration` (ticks, default 200), `until` (`reload` or `shot`), `max_stacks` | gives you a status (a trigger effect, default `on_hit`). A status is a keyword while it lasts, each trigger adds a stack, and it ends after `duration` or at your next finished reload or shot. Bullets keep the statuses you had when they were fired. |
| `explode` | `value`, `radius` (default 3) | damages every enemy within `radius` of the target for `value` times the hit's damage (on hit). |
| `ricochet` | `value`, `radius` (default 16) | the nearest other enemy within `radius` takes `value` times the hit's damage (on hit). |
| `fragment` | `value` (default 0.25), `radius` (default 6), `count` (default 4) | up to `count` enemies in a cone behind the target take `value` times the hit's damage (on hit). |
| `vulnerability` | `value`, `effects` (default blindness, slowness, glowing) | enemies take `value` more damage per rank from every source for each of `effects` that you put on them. |
| `extra_reload_rounds` | `value` | guns that reload a few rounds at a time load `value` more per rank each time, from your inventory. |
| `flip_hip_spread` | none | while aiming, `attribute` effects that raise `scguns:spread_multiplier` only when you `hip_fire` lower it instead. |
| `blast` | `value`, `radius` (default 6) | damages every enemy within `radius` of you by `value` per rank and throws them back (a trigger effect, default `on_use`). |
| `arcana_drain` | `value`, `radius` (default 12) | when a mob or player dies within `radius` of you, gain mana equal to `value` per rank times its max health. |
| `extend_status` | `status`, `duration` (ticks), `effects` | a status you have lasts that much longer, and so do these mob effects on you, up to the full duration of a fresh one (a trigger effect, default `on_kill`). |
| `mark` | `value`, `duration` (ticks), `arcana`, `range` (default 64) | the enemy you look at glows, takes `value` more damage per rank from every source, and pays you `arcana` when it dies (`on_use` only). |
| `launch` | `value`, `lift` (blocks per tick), `mode` | throws you up and forward (`"look"`, the default) or the way you walk (`"move"`), without fall damage (`on_use` only). |
| `charge` | `value`, `range` (default 8), `radius` (default 2) | you charge `range` blocks ahead; enemies within `radius` on the way take `value` damage per rank and are thrown aside (`on_use` only). |
| `blink` | `range` (default 10) | moves you up to `range` blocks to where you look, never into or through blocks (`on_use` only). |
| `arcana_shield` | `value`, `status` | while you have the status, damage costs `value` mana per point instead of health. |
| `free_ammo` | none | shots use up no round. Tests only the gun, its ammo and your statuses, not `grant_keywords`. Never covers arrows. |
| `fan` | `duration` (ticks), `range` (default 20) | fires every round in the held gun within `duration`, each at an enemy in view (`on_use` only, no beam guns). |
| `strike` | `value`, `duration` (ticks), `range` (default 40), `radius` (default 4) | after `duration`, an explosion where you aim deals `value` damage per rank to enemies within `radius`; breaks no blocks (`on_use` only). |
| `sentry` | `value`, `duration` (ticks), `range` (default 16) | sets down a turret that hits enemies within `range` for `value` per rank twice a second. |
| `wall` | `value`, `duration` (ticks) | drops a wall 3 blocks wide that stops enemy shots; yours pass through and deal `value` more damage per rank. |
| `satchel` | `value`, `duration` (ticks), `range` (default 20), `radius` (default 5) | sticks a charge where you look; using the talent again sets it off for `value` damage per rank. After `duration` it goes out. |
| `salvo` | `value`, `count`, `range` (default 32), `radius` (default 2) | `count` homing rockets at enemies in view, each for `value` damage per rank. |
| `tether` | `duration` (ticks), `amplifier`, `range` (default 24), `radius` (default 6) | pulls enemies around where you aim together and slows them. |
| `core_surge` | `value`, `duration` (ticks) | repairs your linked Soul Core by `value` (0.25 is a quarter) per rank and halves the damage it takes. |
| `decoy` | `value`, `duration` (ticks), `range` (default 16), `radius` (default 4) | leaves a copy that monsters within `range` attack, which then explodes for `value` damage per rank. |
| `cast_spell` | `chance`, `radius` (default 8), `range` (default 16) | casts the Ars Nouveau spell on the gun, for its mana but without the wait between hits (a trigger effect, default `on_kill`; also `on_reload` and `on_swap`). Projectile and Touch land on the nearest enemy within `radius` of the kill, or in view within `range` after a reload or a swap. |

The effects from `mark` to `decoy` are for active talents: except for `arcana_shield` and `free_ammo`, they only work `on_use`.

### Triggers

`apply_effect`, `ignite`, `load_ammo`, `grant_status`, `explode`, `ricochet`, `fragment`, `blast`,
`extend_status`, `cast_spell`, `mark`, `launch`, `charge`, `blink`, `fan`, `strike` and the other active effects happen when their trigger does, each with `chance` per rank. Damage from `explode`, `ricochet`, `fragment` and `blast` sets off no further
talents.

| `trigger` | When | Keywords tested |
|---|---|---|
| `on_hit` (default for `apply_effect`, `ignite`) | a gun hit lands | the hit's |
| `on_kill` (default for `load_ammo`, `extend_status`, `cast_spell`) | a gun hit kills | the killing hit's |
| `on_reload` | a reload of the held gun finishes and loaded at least one round | the held gun's |
| `on_swap` | you switch from one gun straight to another | the new gun's, plus `from:<type>` for the old one |
| `on_use` (default for `blast`, `mark`, `launch`, and the other active effects) | the player uses this active talent; only its own effects happen | the held gun's, or none without a gun |

`"target"` says who `apply_effect` and `ignite` land on: `"target"` (default on hit), `"self"` (default otherwise)
or `"nearby"` (every enemy within `radius` of you). `load_ammo` with `"target": "hotbar"` loads another gun in
your hotbar whose keywords match instead of the held one. Example: *Rattlesnake* slows enemies near you
after a reload:

```json
{ "type": "apply_effect", "trigger": "on_reload", "target": "nearby", "radius": 8, "effect": "minecraft:slowness", "duration": 60, "when": ["gun"] }
```

Each tree file also has `name`, `description`, `lore`, `icon`, `color` and `order` (its place on screen, lowest on the
left). Extra keyword sources go in
`data/<namespace>/scorched_skills/keyword_mappings/*.json` with `items`, `weapon_types` and `advantages`.

## Text and translations

All text players see is in `assets/scorched_skills/lang/`: `en_us.json` (the main one) and `es_es.json`. The
build copies `es_es.json` for the other Spanish variants (Mexico, Argentina and so on). When you add or change
text, change both files; `runGameTestServer` fails if one is missing a line.

| Text | Key |
|---|---|
| Tree name, description, lore | `skill.<namespace>.<tree>.name`, `.desc`, `.lore` |
| Skill name, description, lore | `skill.<namespace>.<tree>.<node>.name`, `.desc`, `.lore` |
| Keyword name, definition | `keyword.scorched_skills.<keyword>.name`, `.desc` |

Some ids differ from the names players see: the Arcanotech tree is `engineering`, for example. Ids stay the same when
a name changes, because saved points use them.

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
- `/scskills mana set <players> <amount>` (op)
- `/scskills reset <players>` (op, free)
- `/scskills traits <mobs> <trait ...|none>` (op): gives mobs these traits instead of their own

## Testing

`./gradlew runGameTestServer` runs the in-game tests in `src/gametest`. `./gradlew runArcanaDemo` plays a short check
of active talents in a real client and saves pictures to `run/demo/frames/arcana/`. `./gradlew runScopeDemo` does the same for the vision scopes. `./gradlew runBuildupDemo` shows status buildup with
Neat and Jade, whose jars go into `run/buildup/mods/`. `./gradlew runCurrencyDemo` needs Apotheosis, Placebo and Apothic Attributes in
`run/currency/mods/`; with `-Ponly=gems` it pictures the unique gems. `./gradlew runPonderDemo`
does the same for every ponder scene, or with `-Ponly=lift_keel,hover_skid` for some of them. `./gradlew runMachinesDemo`
pictures the machines, or with `-Ponly=lifts` one part of them (`lifts`, `defense`, `weapons`). The scenes start
from structures that `python3 tools/ponder_schematics.py` writes. Gradle brings Ars Nouveau, Sauce, Curios
and GeckoLib along; put any other mod to test with into `run/mods/`. The test for FTB Teams needs that mod, FTB Library and Architectury there.

## Building

Needs Java 21. Put a Scorched Guns 1.21.1 jar into `libs/` (or set `scguns_modrinth_version` in
`gradle.properties`). Framework, which holds Scorched Guns' aiming flag, comes from CurseMaven unless a
`framework*.jar` is also in `libs/`. and run `./gradlew build`. The jar ends up in `build/libs/`.
