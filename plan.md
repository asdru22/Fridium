# Plan: todo.md

Implementation plan for every item in `todo.md`. Three foundations come first (F0-F3); features hang on them. Each step
names the Claude model best suited to it:

- **Opus 5.5** (`claude-opus-5-5`): cross-cutting changes, new seams, network protocol, refactors many systems depend on.
- **Sonnet 5.5** (`claude-sonnet-5-5`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a two-client
run for anything networked).

## Decisions

- Enchantment definitions are fixed constants; they are applied to an item during play (by an NPC later). No item is
  created with one: loot, chests and starter kits give plain items.
- An item holds at most **3** different enchantments. Applying one it already has replaces its level.
- Enchantments boost stats and can also do things (heal on hit, ...).
- Dodge applies to every hit, ability hits included.
- Pets and enemies fight each other.
- PvP is always off: allies never hurt each other, with no toggle.
- Rarity is new, per `ItemDef`: common white, rare blue, epic red, legendary orange, mythic cyan. Every rarity gets a
  light beam, common included. Enchanting does not change rarity.

## Order

| Step | Work | Model |
|---|---|---|
| 1 | F0 Item instances | Opus 5.5 |
| 2 | F1 Hit pipeline + F2 Teams + item 9 (no friendly fire) | Opus 5.5 |
| 3 | Item 7 Dodge | Sonnet 5.5 |
| 4 | Item 1 Melee area indicator | Sonnet 5.5 |
| 5 | Item 8 Rarity + light beams | Sonnet 5.5 (rarity enum and colours alone: Haiku 5.5) |
| 6 | F3 Loadout + perks + item 2 enchantments | Opus 5.5 |
| 7 | Item 3 Set bonuses | Sonnet 5.5 |
| 8 | Item 4 Ctrl detailed tooltip | Sonnet 5.5 |
| 9 | Item 5 Turrets/totems | Sonnet 5.5 |
| 10 | Item 6 Summons/pets | Opus 5.5 |

Steps 3, 4 and 5 depend only on steps 1-2 and touch different files, so they can run in parallel.

---

## F0. Item instances — Opus 5.5

Today an inventory cell, the network and a dropped item carry only an item id. Enchantments live on one item, so each
of those must carry an instance.

- `items/Enchant(EnchantmentDef def, int level)`: record.
- `items/ItemInstance(ItemDef def, List<Enchant> enchants)`: immutable record, implements `Equippable`.
  - `withEnchant(Enchant e)` returns a new instance. An enchantment it already has gets the new level; level is capped
    at `EnchantmentDef.maxLevel`. A 4th different enchantment is refused (`MAX_ENCHANTS = 3`): return
    `Optional<ItemInstance>` or throw, caller checks `canEnchant` first.
  - `canEnchant(EnchantmentDef def)`: already has it, or fewer than 3.
  - `ItemInstance.plain(ItemDef)` for loot, chests and kits.
- `InventoryComponent` cells hold `ItemInstance`. `starter`/`basic` wrap defs with `plain`.
- `ItemComponent` (item lying in the world) holds the instance, so drop and pickup keep enchantments.
- Network: `Protocol.ItemData { String id; String[] enchants; int[] levels; }`, registered in `Network.register`.
  `InventoryState.cells` becomes `ItemData[]`. Only `ItemInstance.toData()` / `ItemInstance.of(ItemData)` convert.
- Floor items keep `EntityState.look` = def id: beam and hover label need only the def.
- Tests: update `InventoryComponentTest`, `PickupSystemTest`, `LootVisibilityTest`. New: `ItemData` round trip,
  `withEnchant` cap at 3, level replace, level cap.

Done: game behaves exactly as before; all tests pass.

## F1. Hit pipeline — Opus 5.5

Today `Hits.hittable` decides who can be hit and `Combat.land`/`applyHit` lands it, without knowing the attacker.
Dodge, enchantment perks, set bonuses, pets, totems and friendly fire all act on every hit, so one deep module owns it.

- `combat/HitResolver`, built with the rng, handed to systems through their constructors:
  - `boolean canHit(Entity attacker, Entity target)`: alive, not invulnerable, not allied (F2).
  - `void land(Entity attacker, Entity target, Hit hit, Vector2 away, float knockback)`, in order: dodge roll (item 7),
    defense, attacker perks `onHit`, target perks `onHurt`, i-frames, knockback, record in `HitsTakenComponent`.
- Callers move to it: `AttackInputSystem`, `ProjectileSystem` (direct and splash), `EnemyAttackSystem`, `DashSystem`,
  `ArrowRainSystem`. `Hits.eachTarget`/`first` take the resolver for their filter.
- `HitResolverTest` tests through this interface only.

## F2. Teams + item 9 (friendly fire off) — Opus 5.5 (with F1)

- `components/combat/TeamComponent(Team)`, `Team { HEROES, MONSTERS }`. `Hero.spawn` and `EnemySpawner` add it; pets
  and totems copy their owner's.
- `HitResolver.canHit` rejects allies. Projectiles already skip non-targets in `Hits.first`, so arrows fly through
  allies; splash and arcs skip them too.
- `ai/Targeting` generalised: `refresh(world)` collects every living entity with a team; `nearestHostile(Team, pos)`
  replaces "nearest player". Enemies then target pets as well.
- Tests: an arrow passes through an allied hero, a sword arc skips one, splash skips one, an enemy still gets hit.

## Item 7. Dodge with DODGE! popup — Sonnet 5.5

- `HitResolver.land` rolls the target's `Stat.DODGE_CHANCE` (exists, unread today). A dodge deals no damage and no
  knockback, but grants i-frames. Applies to every hit kind.
- `Protocol.HitEvent.dodged`; `SnapshotSystem` sends it; `DamagePopups` shows `DODGE!` instead of a number.
- Test: dodge chance 1 → health unchanged, recorded hit is dodged.

## Item 1. Melee attack area indicator — Sonnet 5.5

- `AttackShape.outline(Vector2 aim, float range) -> float[]`: world-space polygon, pure math (server safe). Each shape
  outlines itself, so a new shape needs no drawing code.
- `Protocol.Swing { int tick; int attackerId; String itemId; float aimF, aimG, range; }`, sent by `AttackInputSystem`
  on each swing; `NetSyncSystem` plays it at the drawn tick.
- Client `SwingIndicatorComponent` (polygon, age) fades out; drawn on the floor by `RenderSystem` through `IsoView`,
  like `AreaIndicatorComponent`.
- Test: points inside `outline` satisfy `hits()`.

## Item 8. Rarity + vertical light beams — Sonnet 5.5

- `items/Rarity { COMMON, RARE, EPIC, LEGENDARY, MYTHIC }`, field on `ItemDef`; every item constant gets one.
- Client only: `RarityLooks` maps rarity to colour (white, blue, red, orange, cyan) and beam height, rising with rarity.
  Content never holds colours.
- `ItemVisuals` adds `LightBeamComponent(rarity)`; new `LootBeamSystem` draws an additive vertical gradient over each
  floor item, after `RenderSystem`. Disposed in `GameScreen.dispose()` if it owns a texture.
- Tooltip name and hover label use the rarity colour.
- `ContentTest`: every item has a rarity.

## F3 + Item 2. Loadout, perks, enchantments — Opus 5.5

- `stats/Loadout.of(List<ItemInstance> equipped)`: pure function returning one `StatNode` (item bonuses + enchantment
  bonuses + active set tiers, item 3) and a `List<Perk>`.
- `StatsComponent.setEquipment(Loadout)` rebuilds the equipment group whole; `PerksComponent` holds the perks.
  `InventoryComponent.move`/`apply` call it, replacing `unequipAt`/`equipAt`.
- `Perk` interface, default no-op hooks `onHit`, `onHurt`, `onKill`, called by `HitResolver`. Server only.
- `content/enchantments/Enchantments` + `EnchantmentDef(id, name, maxLevel, description)` with
  `List<Bonus> bonuses(int level)` and `List<Perk> perks(int level)`. Seed: `PROTECTION` (+DEFENSE per level),
  `GROWTH` (+MAX_HEALTH per level), one heal-on-hit (`HealOnHit` perk).
- Enchanting during play: `InventoryComponent.enchant(int cell, Enchant e, StatsComponent stats)` swaps in
  `withEnchant`; on an equip slot it rebuilds the `Loadout`. `Match` wraps it and resends `InventoryState`: the single
  entry point the future NPC calls.
- Until the NPC exists: playtest-only `Protocol.DebugEnchant`; keys F1-F4 enchant the weapon / helmet / chestplate /
  boots slot with a test enchantment. Server ignores it outside `-Dfridium.room=`.
- Tooltip lists enchantments as "Protection II".
- Tests: `LoadoutTest`; enchanting an equipped chestplate raises DEFENSE at once, a bag item changes nothing until worn;
  4th enchantment refused. `ContentTest`: unique ids, `maxLevel >= 1`.

## Item 3. Set bonuses — Sonnet 5.5

- `content/sets/ArmorSets` + `ArmorSetDef(id, name, tiers)`: each tier = pieces needed → bonuses + perks.
  `ItemDef.set` (nullable).
- `Loadout` counts equipped pieces per set and adds every reached tier.
- Tests in `LoadoutTest`: tier on at 2 pieces, off on unequip. `ContentTest`: each set has at least as many items as its
  top tier needs.

## Item 4. Ctrl detailed tooltip — Sonnet 5.5

- `ItemTooltip.of(ItemInstance, HeroClass, InventoryComponent, boolean detailed)`. Detailed (Ctrl held) adds each
  enchantment's description, the set bonus description (grayed out if not active, displays the pieces of that set worn)
- `InventorySystem` keeps the tooltip on screen; if taller than the screen, the mouse wheel scrolls it. The wheel needs
  an `InputProcessor` in an `InputMultiplexer` (`Gdx.input` cannot poll it).

## Item 5. Turrets/totems — Sonnet 5.5

- `content/totems/Totems` + `TotemDef(id, sprite, lifetime, period, radius, TotemAction action)`. No health.
- `TotemAction` interface, one class per behaviour: `PulseDamage`, `ShootNearest`, `HealAllies`; they hit through
  `HitResolver` and find targets through `Targeting`.
- Server `TotemSystem`: counts lifetime, despawns at the end, runs the action every period. `entities/TotemSpawner`
  copies the owner's team. Spawned by a new `Ability` in `Abilities`.
- Client: `NetKind.TOTEM` + `TotemVisuals` (sprite + radius ring).
- Test: fires every period, despawns at lifetime, never hits allies.

## Item 6. Summons/pets — Opus 5.5

- `content/pets/Pets` + `PetDef(id, look, stats, strike, aggroRange, leash)`. Has health.
- `entities/PetSpawner`: owner's team, `FollowOwnerComponent(owner, leash)`, no `LootComponent`.
- Generalise `EnemyAttackSystem` into `StrikeSystem` using `nearestHostile`, so enemies hit pets and pets hit enemies.
- Server `PetAISystem`: chase the nearest hostile within aggro range (reuse `NavGrid`), otherwise follow the owner;
  teleport back past the leash.
- Drawn as `NetKind.ACTOR`, health bar coloured by team.
- Despawn when the owner leaves or the match ends; decide whether pets survive the owner's death.
- Spawned by an ability (an enchantment perk can spawn one later).
- Tests: pet follows the owner, attacks an enemy in range, enemy targets a pet nearer than the hero.
