# Adding content

Where to look, and which functions to call, to add each kind of content. Rules behind it: `docs/claude/content.md`
(registries, sprites, text) and `docs/claude/combat.md` (abilities, items, perks, totems, pets). Paths below are under
`shared/src/main/java/io/github/asdru22/fridium/` (`looks/` in `client/`, `server/` in `server/`, same path) unless they start with `assets/` or `sprites/`.

## How content works (read first)

- Every piece of content is one `public static final` constant in a holder class under `content/`. Code names it by
  that constant, never by string, so a typo fails to compile.
- Defs with many parts are built with a builder: `XxxDef.builder(id)`, one named call per part, then `.register()`,
  which registers the constant in the holder's `content/Registry`. Small defs keep a factory (`BlockDef.of`,
  `SkillNode.ability`, ...) that registers the same way. The record constructor and a builder's `.build()` do **not**
  register (only for one-off test defs).
- `Registry` API: `register(def)`, `get(key)`, `all()`, `requiring(keys...)` (keys that must exist, e.g. every
  `HeroClass`). The first lookup of any registry initializes every top-level class under `content/` (list generated at build
  time), so constants may live in any top-level holder class (e.g. item groups) and a new one needs no list entry.
- Names are not passed to defs: each lives in `assets/i18n/strings.properties` as `<kind>.<id>.name` (`item`, `effect`,
  `skill`, `ability`, `pet`, `totem`, `enchantment`, `set`).
- String lookups (`Items.get`, `Enemies.byId`, `Abilities.get`, `Effects.get`, `Totems.get`, `Pets.get`,
  `Enchantments.get`, `Blocks.byId`) exist only to turn a network or save id back into the constant.
- Content may use components, never systems, screens, client, server or drawing classes (`ContentTest` checks).
- Behaviour is never a `switch` on kind: a new behaviour is a new class implementing an interface
  (`Ability`, `ArtefactAction`, `TotemAction`, `Perk`, `ProjectileLook`, `BlockBehaviour`) held by the def.
- After adding anything, run `./gradlew test --parallel`: `ContentTest` walks every constant and fills every description.

## Shared pieces

| Need | Where | Functions |
|---|---|---|
| Sprite | `sprites/<folder>/<name>.png` | Build generates `sprites/Sprites` constant (`items/storm_orb` = `Sprites.ITEMS_STORM_ORB`). Undrawn: `Sprites.MISSING_ITEM` / `Sprites.MISSING_ENTITY`. |
| Sound | `assets/sounds/<area>/<name>.ogg` | Build generates `sounds/Sounds` constant (`attack/orc_0` = `Sounds.ATTACK_ORC`). New ones are recipes in `tools/make_sounds.py`. Rules: `docs/claude/audio.md`. |
| Actor sounds (heroes, enemies, pets) | `content/ActorSounds` | `ActorSounds.creature(attack)`, `ActorSounds.hero(attack)` (null attack = heard from its projectile, or never attacks), `ActorSounds.OBJECT` (not alive), `.hurtBy(sound)`. |
| Character strip | `sprites/characters/<look>.png` | 8 frames 16x17 (front idle 0-1, front attack 2-3, rear idle 4-5, rear attack 6-7), or 4 frames hit-only. Sliced by `looks/CharacterSprites`. |
| Display text | `assets/i18n/strings.properties` | `item.<id>.name`, `item.<id>.description`, `effect.<id>.name/.description`, `skill.<id>.name/.description`, `enchantment.<id>.name/.description`, `set.<id>.name/.description`, `hero.<class>`. Read via `text/Text.item/effect/skill/enchantment`. UI strings get a `strings/Txt` constant (generated). |
| Description numbers | `content/DescriptionArgs` | `args(StatsComponent)` returns `{placeholder -> value}`. Helpers: `DescriptionArgs.of(key, value)`, `DescriptionArgs.of(StatNode)` (stat names lower case, e.g. `{max_health}`), `all(parts)`, `and(more)`. Rendered only by `ui/Descriptions.of`. |
| Stat bonuses | `content/items/ItemDef.Bonus` | `Bonus.flat(stat, v)`, `Bonus.percent(stat, pct)`, `Bonus.multiplier(stat, v)`. |
| Stat nodes (skills) | `stats/StatNode` | `StatNode.flat(stat, v, source)`, `StatNode.empty()`. |
| Stats | `stats/Stat` | Enum; new stat = new constant (group, min, optional max). Read with `StatsComponent.value` or `combat/Combat.stat`. |
| Melee strike (mobs, pets) | `combat/Strike` | `new Strike(reach, windup, cooldown, knockback, new MeleeBlow())`. |

## Items

Holder: `content/items/` group classes (`PaladinWeapons`, `ArcherWeapons`, `MageWeapons`, `RougeWeapons`, `Armor`,
`Artefacts`). A new group class in that package is found on its own.

```java
ItemDef.builder(id)
    .sprite(Sprites.X).type(ItemType.X).rarity(Rarity.X) // required
    .set(ArmorSets.X)               // armor piece
    .melee(AttackShape[, Combo])    // melee weapon
    .ranged(ProjectileDef)          // ranged weapon
    .activation(Activation)         // active artefact (type ARTEFACT)
    .bonuses(Bonus...)              // flat DAMAGE and MAX_HEALTH grow with the item's level
    .perk(Perk...)                  // of its own, the same at every item level
    .perks(level -> List.of(...))   // of its own, by item level (ItemGrowth.damage/health(level))
    .described()                    // the bundle says what it does; always so for an active artefact
    .value(coins)                   // default Rarity.value
    .register();
```

- Melee: `Combo.of(interval, percent...)` for several strikes per attack (default one), `.lastCritting()` if the last always crits.
  Shapes: `new AttackShape.Arc(degrees)`, `new AttackShape.Line(width)` (sealed interface; new shape = new record).
  Reach, push and speed come from `Stat.RANGE`, `Stat.KNOCKBACK`, `Stat.ATTACK_SPEED` bonuses.
- Active artefact: `new ItemDef.Activation(ArtefactAction, cooldown, aimed[, manaCost])`.
- A weapon's perks are held through `combat/perks/WeaponHits`, so only its own hits set them off. At one level all weapons of
  a class are about as strong: list a new one in `WeaponStrengthTest`.
- Enums: `items/ItemType` (`SWORD`, `DAGGERS`, `SPEAR`, `STAFF`, `BOW`, `HELMET`, `CHESTPLATE`, `BOOTS`, `ARTEFACT`; lists its slots),
  `items/Rarity` (`COMMON`..`MYTHIC`, sets sell value), `items/EquipSlot` (slot sprite, unlock reward).
- Which hero may hold a weapon type: `HeroDef.weapons` / `HeroDef.canUse`.
- Text: `item.<id>.name`; `item.<id>.description` for active artefacts and `described()` items, with the args of the perks and the
  projectile as placeholders. It does not repeat the `bonuses`, which the tooltip lists above it.
- It drops, and merchants sell it, by being registered: how often follows from its rarity (`content/loot/LootPool`), for
  whom from `HeroDef.canUse` or its armor set's hero.

### New artefact behaviour

A passive one gets its behaviour from a `Perk` (`.perk(...)`, or `.perks(level -> ...)` when it grows; examples `Devour`,
`Outnumbered`). For an active one implement `combat/ArtefactAction` in `combat/artefacts/` (examples `ShootBolt`, `HealBurst`,
`SummonPet`, `SlowField`):

- `void use(ArtefactAction.Use use)`: `use.world()`, `use.hits()` (`HitResolver`), `use.targets()`, `use.user()`,
  `use.aim()` (the 3D point aimed at), `use.strength()` (what the levels of the weapon and the artefact make of its damage and heals). Runs outside
  world iteration, may spawn.
- `args(StatsComponent, Strength)` for its description numbers.

## Armor sets

Holder `content/sets/ArmorSets`. `ArmorSetDef.of(id, heroClass, perk)`, or `growing(id, heroClass, level -> perk)` for a perk
with a fixed amount; the level is that of the lowest piece. Pieces are in `content/items/Armor` and point at the set through
`ItemBuilder.set`; the set lists no items. The bonus applies only with all 3 pieces (`ArmorSetDef.PIECES`) worn. Text
`set.<id>.name/.description`; a line in `ArmorSetsTest`.

## Enchantments

Holder `content/enchantments/Enchantments`.

- `EnchantmentDef.ofBonuses(id, maxLevel, kinds, basePrice, level -> List.of(Bonus...))`
- `EnchantmentDef.ofPerks(id, maxLevel, kinds, basePrice, level -> List.of(new SomePerk(...)))`
- `EnchantmentDef.ofWeapon(id, maxLevel, kinds, basePrice, level -> new SomePerk(...))`: for weapons, always; the perk acts on
  the weapon's own hits only.
- `growingBonuses`, `growingPerks`, `growingOfWeapon`: the same, for fixed amounts that grow: `(level, itemLevel) -> ...`.
- Armor pieces share none, artefacts hold none (`ContentTest`).
- Mutually exclusive: `exclusive(a, b, ...)` in the static block; queried by `Enchantments.compatible(a, b)`.
- Applied in play only through `server/EnchantService`.
- Text `enchantment.<id>.name/.description`.

### New perk

Implement `combat/Perk` in `combat/perks/` (examples `Thorns`, `HealOnHit`). All hooks are optional. Those about a hit are
called by `HitResolver`.

Before the damage is dealt:

- `outgoing(self, target, Hit)`: returns the hit to go on with (`hit.withAmount(...)`, `hit.scaled(...)`)
- `incoming(self, attacker, Hit, Vector2 away)`: the same for the target, or `hit.block()`
- `dealing(self, target, Hit)`, then `soaking(self, attacker, Hit)`: the last say of attacker and target, after defense and
  shields
- `survives(self, attacker, Hit)`: true keeps `self` at 1 health when the hit would kill it

After it:

- `onBlock(HitResolver, self, attacker, Hit)` (the hit as it was before the block; no other hook below runs)
- `onDodge(HitResolver, self, attacker, Hit)` (nor here)
- `onHit(HitResolver, self, target, Hit)`
- `onHurt(HitResolver, self, attacker, Hit)` (attacker may be null)
- `onKill(HitResolver, self, victim, Hit, double excess)`

About an attack of the weapon as a whole, hit or miss: `attackMana(self, cost)`, `attacking(self, AttackBoost)` (stronger, or
made again), `onAttack(HitResolver, self, mana)` (returns the share of its damage it deals), and for a melee one
`onSwing(HitResolver, self, landed)`.

Others: `onCast(HitResolver, World, self, paid)` after an ability, `tick(self)`, `takenOff(self)` (give up what was saved up;
see `SavedUp`).

Deal follow-up hits with `hits.canHit(a, b)` then `hits.land(attacker, target, new Hit(amount, crit, Hit.Kind), Vector2 away, float knockback)`.

## Effects (timed buffs)

Holder `content/effects/Effects`. `EffectDef.builder(id, sprite).bonus(...).register()`. Sprite under `sprites/effects/`. Apply with
`EffectsComponent.apply(stats, effect, seconds)` (see `content/abilities/EffectAbility`), with a fourth argument `power` to
scale its bonuses (1.2 = 20% more); enemies can spawn with effects via `EnemyDef.effects`. Behaviour beyond stats:
`.rule(EffectRule)` (`start`, `renew`, `tick`, `end`; its `args` can be named by the text of an `EffectAbility` giving the effect);
`.endedByAttack()` ends it when its hero attacks; `.sound(Sounds.X)` is heard when it starts;
`.renewed()` for one given again and again while its cause holds: no seconds are shown. Text `effect.<id>.name/.description`.

## Enemies

Holder `content/enemies/Enemies`.

```java
EnemyDef.builder(id)
    .look(Sprites.CHARACTERS_X)     // required
    .sounds(ActorSounds.creature(Sounds.ATTACK_X)) // required; same for all that share a look
    .stat(Stat.MAX_HEALTH, 50)      // one call per stat; unnamed = 0
    .attackKind(Hit.Kind.MELEE)     // default MELEE
    .chase(chase)                   // unset = stands still (gets ImmovableComponent)
    .strike(strike)                 // unset = never strikes
    .hop(hop)                       // unset = cannot climb blocks
    .loot(LootTables.MOB).xp(xpDrop).coins(coinDrop) // default nothing
    .effect(EffectDef, seconds)     // per timed effect it spawns with
    .facing(direction)              // default DOWN_LEFT
    .refill(seconds)                // unkillable, refills after that many seconds
    .register();
```

- `new EnemyDef.Chase(speed, aggroRange, loseRange, stopDistance)`, then `.aggroFor(seconds)` (default
  `EnemyDef.Chase.AGGRO_SECONDS`) and `.roaming(radius)` (default 0).
- `new EnemyDef.Hop(speed, maxStep)`.
- `new XpDrop(min, max)` / `XpDrop.NONE`, `new CoinDrop(min, max)` / `CoinDrop.NONE`.
- Spawned by `entities/EnemySpawner.spawn(world, def, f, g)`; body from `combat/spawn/Creature.spawn`.
- Look: `sprites/characters/<look>.png`.
- Place in a map with creative mode (`-Dfridium.creative`); maps live in `assets/maps/*.json`.

## Loot tables

Holder `content/loot/LootTables` (small tables first, bigger ones reuse them).

```java
LootTable.builder()
    .rolls(n)
    .item(weight, [quality,] ItemDef)
    .pool(weight, LootPool, RarityOdds)
    .table(weight, [quality,] LootTable)
    .nothing(weight[, quality])
    .build();
```

Used by `EnemyDef.loot` and `entities/Chest.spawn(world, table, f, g)`. Rolled with `LootTable.roll(rng, finder)`:
a `Finder` is the hero, its luck and the `LootPlace` (item level, rarest allowed).

## Abilities

Interface `content/abilities/Ability` (`id()`, `manaCost(StatsComponent)`, `cooldown()` default 0,
`cast(World, Entity caster, Vector3 target)`, `args(StatsComponent)`). Optional: `price(Entity caster)` when a cast may cost
less than `manaCost` says (0 = free), `refuse(World, Entity caster, Vector3 target)` to turn a cast down before it is paid,
such as `Outcome.NO_TARGET` (a new `Outcome` also needs its text in `systems/net/CastResultText`). Examples: `ArrowRainAbility`,
`LightBeamAbility`, `DashAbility`, `LeapAbility`, `EffectAbility`, all in `content/abilities/`.

- Register one instance in `content/abilities/Abilities`: `public static final Ability X = add(new XAbility(...));`
- Reusable kinds that take a def: `new TotemAbility(id, mana, TotemDef)`, `new SummonAbility(id, mana, PetDef)`,
  `EffectAbility.builder(id, EffectDef).manaCost(m).duration(s).cooldown(c).build()` (self buff; `.allies(radius)`
  gives it to every ally within `radius` tiles instead, caster included; `.secondsFrom(Stat)` and `.powerFrom(Stat)` let a
  stat of the caster lengthen it (seconds) or strengthen it (percent); description gets `{seconds}`, `{radius}`).
- Name: `ability.<id>.name` in the bundle.
- Scale damage with `StatsComponent.abilityDamage`; cooldown reduction via `Combat.cooldown(entity, seconds)` is
  applied by the caller.
- Behaviour a skill adds to an ability: an interface of the ability's own extending `content/abilities/AbilityUpgrade`, with
  hooks that do nothing by default, one class per upgrade. A skill node gives it with
  `.upgrades(new X(...))` (below; kinds today: `TotemUpgrade`, `BraceUpgrade`, `JudgementUpgrade`, `DashUpgrade`, classes in
  `combat/upgrades/`); the ability runs every one in `AbilitiesComponent.upgrades(ItsUpgrade.class)`.
- An ability does nothing until a skill grants it (below).

## Skills and skill trees

Holders: `content/skills/PaladinSkills`, `ArcherSkills`, `MageSkills`, `RougeSkills`, shared `CommonSkills`. Each hero class has one `TREE`.

- Stat skill: `SkillNode.of(id, cost, source -> StatNode.flat(Stat.X, v, source), requires...)`
- Ability skill: `SkillNode.ability(id, cost, combo, Abilities.X, requires...)`; combo is clicks like `"RRL"`.
- Requirements: `SkillNode...` varargs = all of them, or `Need.all(...)`, `Need.any(...)`, `Need.none()`.
- Add the node to `SkillTree.of(HeroClass.X, nodes...)` in the hero's `TREE`. Ability skills sharing a combo become
  rivals (`SkillTree.rivals`) unless one needs the other; `SkillTree.of` rejects a node whose only path forces two rivals.
- Node of a tree with archetypes: `SkillNode.builder(id, SkillKind.X).in(archetype).at(col, row).below(parent).touches(ability)`,
  then `.stats(source -> ...)`, `.casts(combo, Abilities.X)` (kind `ABILITY`) or `.changes(abilityNode, Abilities.X)` (kind
  `CHANGE`), `.upgrades(AbilityUpgrade...)` on a node that touches an ability (its text may name their `args`), then
  `.build()`. Cost and gate come from the kind. Either every node of a tree has a cell or none has. List a
  node after its parents and the ability it touches. Text `archetype.<id>.name` for each `Archetype`.
  `ArchetypeRulesTest` (`gradlew.bat shared:test`) says which rule of `docs/skill-tree-design.md` such a tree breaks.
- New skill-only stat (e.g. `LIGHT_BEAM_RANGE`): add to `stats/Stat` in group `SKILL`, with its text
  `stat.<name>`, read it in the ability. A percent one is read with `StatsComponent.power(stat)` (20 = 1.2).
- Text `skill.<id>.name/.description` (cost and cooldown lines are appended automatically).
- Skill points per level: `progression/LevelRewards`.

### A tree with archetypes

Design it first by `docs/skill-tree-design.md`; `content/skills/PaladinSkills` is the worked example.

1. Declare three `Archetype`s, one per `Archetype.Role`, each with its `archetype.<id>.name` text.
2. Build the spine: `SkillNode.builder` nodes without `in`, the four abilities and the shared stats.
3. Build each region below the spine, parents first. A number is a `SKILL` stat the ability reads; a behaviour is an
   `AbilityUpgrade` in `combat/upgrades/`, implementing the hook interface of its ability (`DashUpgrade`,
   `TotemUpgrade`, `BraceUpgrade`, `JudgementUpgrade`). A new ability gets its own such interface.
4. List every node in the hero's `TREE`, without `CommonSkills` (they have no cell).
5. Add `skill.<id>.name/.description` to both bundles, and an icon `sprites/skills/<id>.png` when there is one (its cost
   is shown until then).
6. Run `gradlew.bat shared:test`: `ArchetypeRulesTest` names each broken rule.
7. To try a build, add its preset in `server/start/Presets` (`pure(name, archetype)`), then launch with
   `-Dfridium.preset=<name>`.

## Totems

Holder `content/totems/Totems`. `TotemDef.builder(id).sprite(..).lifetime(s).period(s).radius(tiles)
.area(AreaLook.X).action(TotemAction).register()`, with `.healthShare(share)` of its owner's max health if not the
default 0.5. `lifetime` is how long its health takes to wear down untouched. Text `totem.<id>.name`.
Granted through `new TotemAbility(...)` in `Abilities`, then a skill. Spawned by `combat/spawn/TotemSpawner`, run by
`systems/ability/TotemSystem`.

New behaviour: implement `combat/TotemAction` in `combat/totems/` (examples `ShootNearest`, `ShieldAllies`,
`HealAllies`, `TauntFoes`): `void act(TotemAction.Pulse p)` with `p.world()`, `p.hits()`, `p.targets()`, `p.totem()`, `p.owner()`,
`p.at()`, `p.radius()`, `p.power()` (1 as defined; what `Stat.TOTEM_POWER` raises), `p.strength()` (what item levels made of its
damage and heals), `p.upgrades()` (the skills' `TotemUpgrade`s); plus `args(stats, TotemBoost)` for its description, or `reach(radius, power)` if power widens its reach.

## Pets

Holder `content/pets/Pets`. `PetDef.builder(id).look(..).sounds(ActorSounds).stat(Stat.X, v)....speed(v).strike(Strike)
.aggroRange(tiles).leash(tiles).register()` (`leash` > `aggroRange`). Text `pet.<id>.name`. Granted through `new SummonAbility(...)` in `Abilities`, then a skill, or by an artefact with `SummonPet`. Spawned by
`combat/spawn/PetSpawner`. Look = `sprites/characters/<look>.png`.

## Projectiles

Holder `content/projectiles/Projectiles` (plain constants, no registry):
`ProjectileDef.of(style)` (normal size, flies straight, no pierce/splash/bounce, vanishes on landing), then copies
with `.scaled(s)`, `.falling(gravity)`, `.sticking()`, `.piercing(n)` (`ProjectileDef.EVERY` = all), `.bouncing(n)`, `.jumping(n)` (to another foe near), `.reaching(tiles)`, `.splash(r)`. Spawn with `combat/spawn/ProjectileSpawner.spawn(...)`.

New look: add a constant to `content/projectiles/ProjectileStyle`, implement `looks/ProjectileLook` (examples
`ArrowLook`, `LightBeamLook`; `launched` and `impact` also play its sounds), and map it in the `Map` in `looks/ProjectileSprites` (it refuses to load if one
style is missing).

## Heroes

1. Add the class to `progression/HeroClass`.
2. Add `HeroDef.builder(heroClass).look(..).sounds(ActorSounds.hero(..)).cursor(..).weapons(ItemType...).weaponSlot(..).starterWeapon(..)
   .stat(Stat.X, v)....attackKind(Hit.Kind.X).attack((hero, inventory) -> /* add attack component */).register()` to
   `content/heroes/Heroes` (registry requires every `HeroClass`; coin reach, move speed and jump come preset).
3. Add a `XxxSkills` class with a `TREE` in `content/skills/` (found on its own; a tree is required for every
   `HeroClass`).
4. Sprites: `characters/<look>`, `ui/cursor_<hero>`, `inventory/weapon_<hero>`. Text `hero.<class>`.
5. Starting kit: `server/start/HeroStart.basic`; presets in `server/start/Presets`.

## Props

What stands in a level without being a character, loot or a block: chest, door, campfire, NPC, grave, keg, totem. Holder
`content/props/Props`.

```java
PropDef.builder(id)
    .sprite(Sprites.PROPS_X)        // or .look(PropLook); one of the two is required
    .shadow(pixels)                 // default none
    .upright()                      // sorted among actors, not as a flat thing on the floor
    .reach(tiles, height)           // a hero uses it from there; default: the cursor does nothing with it
    .hold(seconds, Sprites.UI_CURSOR_X) // used by holding the button, needs a reach; default by a click, if at all
    .mark(0xRRGGBBAA)               // dot on the minimap, default none
    .arrival(Sounds.X).departure(Sounds.X) // heard as it appears during play and as it goes, default nothing
    .placed([Ref[, fallback]])      // maps place it, naming a Ref; .placedTurned(Ref) also turns it
    .live()                         // something about it changes all the time, as a totem's health
    .register();
```

1. Look: one that depends on what the prop names is `PropLook.ofNamed(all, named, picture)`, as an NPC's, or a class of its own, as
   `CampfireLook`. A `PropPicture` is `still`, a `strip` of frames or a `character`.
2. Spawn (server): a class in `entities/` (examples `Chest`, `Campfire`), whose entity has a `TransformComponent` and
   `NetKindComponent.of(Props.X, names)`. A `VisibilityComponent` says who may see it, as a chest is gone only for who opened it.
3. One that maps place: a line in `server/PropSpawners`, which refuses to load without it. The creative mode offers it by
   itself. A new kind of thing to name is a constant in `content/level/Ref`.
4. Used by holding: `new HoldableComponent(Props.X, rule)` with a `components/hold/HoldRule` (examples `CampfireRule`,
   `DoorRule`, both in `entities/`). What a finished hold does is started in `Match`, by the component of the held thing.
   Used by a click: a system of its own, as `systems/inventory/ChestSystem`, told of the click by
   `server/HeroRequests.interact`.
5. Drawn with something no other prop has, as the door's lock: a `PropPart` in `systems/net/` (`client/`), mapped in
   `PropVisuals`.

Sending it takes nothing more: `PropSender` compares each prop with what every client was told, and sends it once and then
only as it changes. A value that is not sent yet needs a field in `Protocol.PropState`, one in `PropSender.Told` and a line in
`PropSync.update`. Only a `live` one is in every snapshot instead, so leave `.live()` out unless something changes all the time.

A prop has no name in the bundle; what it names may have one (`npc.<id>.name`). Checked by `PropsTest`, `PropSpawnersTest` and
`PropToolTest`.

## Level pieces

- Blocks: `content/blocks/Blocks`, `BlockDef.of(id, sprite, height, Trait...)` (`HIDDEN`, `AIR`, `SEE_THROUGH`, `SCATTERED`), with a
  `BlockShape` before the traits when it does not fill its place (`TRUNK`, `JAR`, `BOULDER`, `BARRIER`, `NONE`).
  Sprite under `sprites/blocks/`. Order = creative palette order.
- Blocks that do something: `BlockDef.of(id, sprite, List.of(behaviour, ...))`, each a class in `content/blocks/behaviour/`
  that implements `StoodOn`, `Struck` or `Charged`: `BreaksWhenStruck(coins)` (vase), `BreaksWhenCharged` (pillar), `Spikes`.
  A block may have several. What a new one needs from the server goes in `BlockContext`, done in `level/BlockEvents`.
- Blocks that change their picture with time: a `content/blocks/BlockLook` in place of the sprite, as `Spikes` is.
- Blocks that come in variants, such as directional ones: `BlockDef.of(id, Variants)`, with `Edges.ALL` (leads off any set
  of edges and joins its neighbours in creative mode, as paths), `Axis.BOTH` (one way or across, as bridges) or a new
  `content/blocks/Variants`. One sprite per variant, `sprites/blocks/<id>_<variant>`, found by name
  (`BlockStateTest` checks they exist).
- Decorations, such as a bush: a block of height 0 with `BlockShape.NONE` (`Blocks.plant`). It lies on top of a stack and
  nobody bumps into it. Terrain grows it with `.deco(...)`.
- Things that stand on the floor and are used, such as a chest, are no blocks: see "Props".
- Maps: build in creative mode; saved under `assets/maps/`. See `docs/claude/creative.md`.

## Checklist

1. Sprite PNG under `sprites/...` (or `Sprites.MISSING_*`).
2. Sounds for a hero, enemy or pet (`.sounds(...)`, required).
3. Constant via the def's builder (`.register()`) or factory in the holder class.
4. Behaviour class if new (ability, artefact action, totem action, perk, projectile look, block behaviour).
5. Hook it up: loot table, skill node, hero tree, map, ability, prop spawner.
6. Strings in `assets/i18n/strings.properties`, placeholders matching `args`.
7. `./gradlew test --parallel`.
