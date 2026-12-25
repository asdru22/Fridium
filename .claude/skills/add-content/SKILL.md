---
name: add-content
description: Add or change an item, enemy or ability in Fridium's content/ package. Use for any request to add or tweak a weapon, armor piece, artefact, enemy, ability or ability skill, without exploring the codebase first.
---

# Add content

## Rules

- Follow this file instead of exploring. Open only the files listed for the kind, plus one similar constant to copy.
- Do not read `docs/claude/multiplayer.md`, `creative.md` or `client-ui.md`.
- If the request needs behaviour that no existing part gives, and did not ask for a new mechanic, stop and say so. If it did ask, read `docs/claude/combat.md` first.
- Do not invent missing numbers silently. Copy them from the closest constant and list what you copied.
- Put new behaviour on the kind (a new class), never an `if`/`switch` on id or type.

Paths below are relative to `core/src/main/java/io/github/asdru22/fridium/content/`, except `sprites/` and `assets/`.

## Every kind

- UI text goes in both `assets/i18n/strings.properties` and `strings_it.properties`. Only Latin-1 characters have a glyph in the font (`TextTest` checks).
- Sprite constants are generated from PNG paths: `sprites/items/war_axe.png` is `Sprites.ITEMS_WAR_AXE`. No PNG: use `Sprites.MISSING_ITEM` or `MISSING_ENTITY`. Keep a 1 px empty border inside each frame.
- Constants must be in top-level classes. Registration is automatic.

## Item

1. Constant in `items/`: `PaladinWeapons`, `ArcherWeapons`, `MageWeapons`, `RougeWeapons`, `Helmets`, `Chestplates`, `Boots` or `Artefacts`. Chain: `ItemDef.builder(id)` ... `.register()`.
   - Required: `sprite`, `type`, `rarity`. Optional: `level`, `set` (`sets/ArmorSets`), `bonuses`, `value`.
   - Melee: `melee(AttackShape[, Combo])`. Ranged: `ranged(Projectiles.X)`. Active artefact: `activation(...)`, actions are in `combat/artefacts/`.
   - Types: `SWORD DAGGERS SPEAR STAFF BOW HELMET CHESTPLATE BOOTS ARTEFACT`.
2. Text: `item.<id>.name`. Artefacts also need `item.<id>.description`.
3. Drop: `.item(weight, Group.CONSTANT)` in a table in `loot/LootTables.java`. A new table also goes in `BY_ID`.

## Enemy

1. Constant in `enemies/Enemies.java`, copy `ORC`. `look` is required. Builder options are in `enemies/EnemyBuilder.java`.
2. Sprite: `sprites/characters/<id>.png`, a strip of 16x17 frames: 8 (front idle 2, front attack 2, rear idle 2, rear attack 2), or 4 if hit-only (front hit 2, rear hit 2).
3. Spawn: add to a `SpawnPool` in `route/RouteTunings.java`, otherwise it never appears.
4. No name key in the bundle.

## Ability

1. Reuse a record if it fits (`TotemAbility`, `SummonAbility`, `EffectAbility`). Otherwise add a class implementing `abilities/Ability` (`id`, `manaCost`, `cast`; optional `cooldown`, `args`).
2. Constant in `abilities/Abilities.java`: `add(new ...)`.
3. Skill node in `skills/<Hero>Skills.java`: `SkillNode.ability(nodeId, cost, combo, Abilities.X, requires...)`, and list it in that class's `TREE`. Check the combo is free in that tree.
4. Text: `ability.<id>.name`, `skill.<nodeId>.name`, `skill.<nodeId>.description`. Node ids use hyphens, ability ids underscores.
5. Each `{placeholder}` in the description needs an entry in `args`. `skill.cost` and `skill.cooldown` are added automatically.

## Verify

Run only:

```powershell
./gradlew -q core:test --tests "*ContentTest" --tests "*TextTest"
```
