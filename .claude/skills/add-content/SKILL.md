---
name: add-content
description: Add or change an item, enemy, pet, effect or ability in Fridium's content/ package. Use for any request to add or tweak a weapon, armor piece, artefact, enemy, pet, timed effect, ability or ability skill, without exploring the codebase first.
---

# Add content

## Rules

- Follow this file instead of exploring. Open only the files listed for the kind, plus one similar constant to copy.
- Do not read `docs/claude/multiplayer.md`, `creative.md` or `client-ui.md`.
- If the request needs behaviour that no existing part gives, and did not ask for a new mechanic, stop and say so. If it did ask, read `docs/claude/combat.md` first.
- Do not invent missing numbers silently. Copy them from the closest constant and list what you copied.
- Put new behaviour on the kind (a new class), never an `if`/`switch` on id or type.

Paths below are relative to `shared/src/main/java/io/github/asdru22/fridium/content/`, except `sprites/`, `assets/` and `tools/`.

## Every kind

- UI text goes in both `assets/i18n/strings.properties` and `strings_it.properties`. Only Latin-1 characters have a glyph in the font (`TextTest` checks).
- Sprite constants are generated from PNG paths: `sprites/items/war_axe.png` is `Sprites.ITEMS_WAR_AXE`. No PNG: use `Sprites.MISSING_ITEM` or `MISSING_ENTITY`. Keep a 1 px empty border inside each frame.
- Sound constants are generated from OGG paths: `assets/sounds/attack/orc_0.ogg` is `Sounds.ATTACK_ORC`. Reuse one that fits. A new one is a recipe in `tools/make_sounds.py`: read `docs/claude/audio.md` first.
- Constants must be in top-level classes. Registration is automatic.

## Item

1. Constant in `items/`: `PaladinWeapons`, `ArcherWeapons`, `MageWeapons`, `RougeWeapons`, `Armor` or `Artefacts`. Chain: `ItemDef.builder(id)` ... `.register()`.
   - Required: `sprite`, `type`, `rarity`. Optional: `set` (`sets/ArmorSets`), `bonuses`, `value`, perks of its own: `perk(...)`, or `perks(level -> ...)` when they grow with the item's level.
   - Items have no level of their own: a copy has that of the depth it is found at. Flat `DAMAGE` and `MAX_HEALTH` grow with it by themselves.
   - A weapon's special effect: `.perk(new WeaponHits(...))`, or `.perks(level -> ...)`, with `.described()`. A passive artefact's: a perk without `WeaponHits`. Perks are in `combat/perks/`. List a new weapon in `WeaponStrengthTest`.
   - Melee: `melee(AttackShape[, Combo])`. Ranged: `ranged(Projectiles.X)`. Active artefact: `activation(...)`, actions are in `combat/artefacts/`.
   - Types: `SWORD DAGGERS SPEAR STAFF BOW HELMET CHESTPLATE BOOTS ARTEFACT`.
2. Text: `item.<id>.name`. Active artefacts, and items with `.described()`, also need `item.<id>.description`; it does not repeat the `bonuses`, which the tooltip lists above it.
3. Drop: nothing to do. Every registered item is found and sold, as often as its rarity says (`loot/LootPool.java`). A new loot table goes in `loot/LootTables.java`, also in `BY_ID`.

## Armor set

1. Constant in `sets/ArmorSets.java`: `of(id, hero, perk)`, or `growing(id, hero, level -> perk)` when it gives a fixed amount (`progression/ItemGrowth`). Perk in `combat/perks/`, through `WeaponHits` if only weapon hits count.
2. Three items `<set>_helmet`, `<set>_chestplate`, `<set>_boots` in `items/Armor.java`, each with flat `MAX_HEALTH` and a share of the set's stats.
3. Text: `set.<id>.name`, `set.<id>.description`, and the three item names. A line in `ArmorSetsTest`.

## Enemy

1. Constant in `enemies/Enemies.java`, copy `ORC`. `look` and `sounds` are required. Builder options are in `enemies/EnemyBuilder.java`.
2. Sounds: `.sounds(ActorSounds.creature(Sounds.ATTACK_X))`; `creature(null)` when it only shoots, as its projectile is heard; `ActorSounds.OBJECT` for something not alive that never attacks. Enemies and pets sharing a look must have equal sounds.
3. Sprite: `sprites/characters/<id>.png`, a strip of 16x17 frames: 8 (front idle 2, front attack 2, rear idle 2, rear attack 2), or 4 if hit-only (front hit 2, rear hit 2).
4. Spawn: add a group with it in `route/MobGroups.java` (first depth, weight, members), otherwise it never appears.
5. No name key in the bundle, except for a boss (`EnemyBuilder.boss()`): `enemy.<id>.name`, shown over its health bar.

## Pet

1. Constant in `pets/Pets.java`, copy the one there. `look`, `sounds` (as for an enemy) and `strike` are required.
2. Text: `pet.<id>.name`. Granted by a `SummonAbility`, then a skill (below).

## Effect

1. Constant in `effects/Effects.java`: `EffectDef.builder(id, sprite)` ... `.register()`, sprite in `sprites/effects/`.
2. Optional `.sound(Sounds.ABILITY_X)`: heard when it starts. Leave it out for an effect renewed all the time, such as one from standing in a dome, and add `.renewed()`: no seconds are shown for it.
3. Text: `effect.<id>.name`, `effect.<id>.description`.

## Ability

1. Reuse a record if it fits (`TotemAbility`, `SummonAbility`, `EffectAbility`). Otherwise add a class implementing `abilities/Ability` (`id`, `manaCost`, `cast`; optional `cooldown`, `args`).
2. Constant in `abilities/Abilities.java`: `add(new ...)`.
3. Skill node in `skills/<Hero>Skills.java`: `SkillNode.ability(nodeId, cost, combo, Abilities.X, requires...)`, and list it in that class's `TREE`. Check the combo is free in that tree.
4. Text: `ability.<id>.name`, `skill.<nodeId>.name`, `skill.<nodeId>.description`. Node ids use hyphens, ability ids underscores.
5. Sound: an ability has none of its own. It is heard through the effect it gives (`.sound`), the projectile it shoots or the totem it places.
6. Each `{placeholder}` in the description needs an entry in `args`. `skill.cost` and `skill.cooldown` are added automatically.

## Verify

Run only:

```powershell
./gradlew -q --parallel client:test --tests "*ContentTest" --tests "*TextTest" shared:test --tests "*TextTest" --tests "*SoundsTest"
```
