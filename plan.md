# Plan: todo.md

Implementation plan for every item in `todo.md`. Two foundations come first, P (hero progress) and C (damage credit);
levels, XP, inventory and currency hang on them. Each step names the Claude model best suited to it:

- **Opus 5.5** (`claude-opus-5-5`): new seams, network protocol, changes many systems depend on.
- **Sonnet 5.5** (`claude-sonnet-5-5`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a two-client
run for anything networked).

## Decisions

- Level, XP and coins belong to the hero: kept on death (the respawned body takes them over) and across levels. They
  live in `server/HeroSheet` with the hero class, skills and inventory: everything a hero keeps beyond one body. The
  hero entity is only a body, rebuilt by `HeroSheet.spawn` at every level and respawn. `Player` = name + sheet + body.
- Rules joining parts of the sheet live in `HeroSheet` (level-up gives skill points, level lock, selling) and return
  the `HeroSheet.Part`s that changed; `Match` only checks who may act and sends the matching state messages. Tests of
  these rules go through `HeroSheet`, not `Match`.
- Saving: sheets are saved to disk later (step 11), so a session can be resumed.
- Skill points come from levels: 1 per level-up. The test kit keeps `START_POINTS`.
- XP curve `xpToNext(level) = 20 * (level + 1)^1.5`, rounded; level cap 30. Both in one content class for tuning.
- Heroes start at level 0.
- Pet and totem damage count towards their owner's XP share.
- Coins are not items: an `int` on the hero's progress. They drop as world pickups and are taken by walking over them.
- Selling: Shift + right click on a bag item sells it at once. A shop NPC replaces this later.
- The inventory shows every stat whose value is not 0, like `HeroCards`.
- Attack readiness: a custom cursor per hero with a cooldown bar under it (not a bar under the hero).

## Order

| Step | Work | Model |
|---|---|---|
| 1 | Item 7 Test room with maxed skill tree | Haiku 5.5 |
| 2 | Item 6 Heal popups | Sonnet 5.5 |
| 3 | Item 3 Skill point icon | Haiku 5.5 |
| 4 | P Hero progress (level, XP, coins) + item 1 heroes level 0 | Opus 5.5 |
| 5 | C Damage credit + item 2 XP on kill + XP orbs | Opus 5.5 |
| 6 | Item 1 Item level lock | Sonnet 5.5 |
| 7 | S Stats sent to client + derived stats | Sonnet 5.5 |
| 8 | Item 5 Inventory revamp | Sonnet 5.5 |
| 9 | Item 4 Attack-ready cursor | Sonnet 5.5 |
| 10 | Item 8 Currency | Opus 5.5 |
| 11 | Hero saves | Opus 5.5 |

Steps 1, 2 and 3 touch different files and depend on nothing: they can run in parallel. Steps 6 and 7 both need only
step 4 and can run in parallel. Step 6 extends step 1: once items have levels, the test kit must be max level too.

Sprites to draw (code uses `Sprites.MISSING` until they exist): `ui/skill_point`, `fx/xp_orb_N`, `ui/cursor_<hero>`,
`fx/coin_N` (world pickup), `ui/coin` (HUD icon).

---

## 1. Test room with maxed skill tree — Haiku 5.5

- `SkillsComponent.unlockAll()`: unlocks every node of its tree, requirements before what needs them (topological order
  over `requires`), spending no points.
- `Player` constructor: with `fullKit`, call `unlockAll()`; `apply` then gives every new hero all skills.
- Test: after `unlockAll`, every node `has`; no node unlocked before one it requires.

## 2. Heal popups — Sonnet 5.5

Today healing is raw `health.set(...)` in `HealOnHit` and `HealAllies`; clients never hear of it.

- `combat/Healing.heal(Entity target, double amount)`: the one place healing happens server side. Skips the dead, clamps
  to max, records the amount actually healed (0 at full health records nothing) in a new
  `components/combat/HealsTakenComponent`. Both callers move to it.
- `Protocol.HealEvent { int id; double amount; }`, registered in `Network.register`. `SnapshotSystem` sends and clears
  heals like `HitsTakenComponent`.
- Client: `NetSyncSystem` plays heals at the drawn tick, like hits. `DamagePopups.showHeal` shows a green `+N`
  (`Palette.HEAL`); heal popups only merge with heal popups.
- Test: `Healing` clamps, leaves the dead alone, records only the real amount.

## 3. Skill point icon — Haiku 5.5

- New sprite `sprites/ui/skill_point.png` (new `ui/` folder; 1 px empty border).
- `SkillTreeSystem`: icon before the point count in the closed hint, before "POINTS:" in the panel, beside each node's
  cost.
- Add the `ui/` folder to the sprite folder list in `CLAUDE.md`.

## P. Hero progress + heroes level 0 — Opus 5.5 (done)

Done, with `server/HeroSheet` (see Decisions) holding `Progress`; `Match.gainXp(connection, amount)` is the entry for
step C.

- `progression/Progress`: level, XP, coins. Interface: `gainXp(int) -> int levelsGained`, `level()`, `xp()`,
  `xpToNext()`, `coins()`, `addCoins(int)`, `spend(int) -> boolean`. Pure, tested alone: XP carried over through several
  level-ups, cap, no overspend.
- `content/progression/LevelCurve`: XP per level and the cap.
- `Player.progress`, starting at level 0; a level-up adds skill points through `SkillsComponent.grantPoints(n)` and sends
  `SkillState`.
- Hero gets `LevelComponent(progress.level())` when spawned and updated on level-up; `SnapshotSystem` already sends it,
  so the badge shows from level 1.
- `Protocol.ProgressState { int level, xp, xpToNext, coins; }`, sent on change and on `Welcome`. HUD: thin XP bar under
  the mana bar in `PlayerHudSystem`, with the level number.

## C. Damage credit + XP on kill — Opus 5.5

Not too much data: a mob keeps one number per player who hurt it, at most `Room.MAX_PLAYERS` entries.

- `combat/Credit.ownerOf(Entity attacker) -> OptionalInt connection`: hero = its `ClientConnectionComponent`; pet =
  `FollowOwnerComponent.owner`; totem = `TotemComponent.owner`; repeat on the owner. Projectiles already land with
  `shooter` as attacker. Credit by connection, not hero entity, so damage before a respawn still counts.
- `components/combat/DamageLedgerComponent`: connection to damage. `HitResolver.land` records
  `min(landed.amount, health before the hit)`, so overkill does not inflate a share. Thorns counts.
- `EnemyDef.xp` (new field), set per enemy in `Enemies`.
- `systems/progression/XpRewardSystem`, after `DeathSystem` beside `MobLootSystem`: when a mob starts dying, each connected
  player gets `round(xp * share)`; no damage = no XP; a player who left gets nothing. It hands each grant to a callback
  (like `PickupSystem`'s), which `Match` points at `Match.gainXp`: XP reaches the sheet even while the hero is dead.
- `Protocol.XpGained { float x, y, z; int amount; }` to that player only. The server grants XP at once; orbs are only a
  look.
- Client orbs: generalise `PickupFlightComponent` into a flight towards a `FlightTarget` (an entity: own hero; or a HUD
  point: step 10). `Orbs.spawn` spawns a few small orbs at the mob that fly to the own hero whatever the distance.
- Tests: `Credit` follows pet and totem owners; `XpRewardSystem` splits 55/45 and gives 0 to non-damagers; overkill
  capped.

## 6. Item level lock — Sonnet 5.5

- `ItemDef.level` (default 0 through the factory), set per item in the group classes.
- `HeroSheet.moveItem`: a move that would equip an item is refused when `progress.level() < def.level`; it may still
  sit in the bag.
- `ItemTooltip` shows "LEVEL N", red when above the hero's level; `InventorySystem` dims equip slots the held item cannot
  go in.
- Test kit (`fullKit`) starts at the level cap so its gear is usable.
- Test (`HeroSheetTest`): refuses equipping above level, accepts at level.

## S. Stats on the client + derived stats — Sonnet 5.5

Clients have no stats today; the inventory and the cursor need them.

- `Protocol.StatState { String[] stats; double[] values; }`, sent by `Match` after `Hero.equipmentChanged`, after a skill
  unlock and on `Welcome`.
- Client `components/combat/StatsViewComponent` on the own hero: read only, replaced whole.
- `stats/DerivedStats`, pure: `dps` = damage * (1 + crit chance * (crit multiplier - 1)) * attacks per second;
  `effectiveHealth` = max health * (K + defense) / K / (1 - dodge). Move `K` out of `HitResolver` into one shared formula
  (e.g. `Combat.damageTaken(amount, defense)`) so both read it.
- Test: `DerivedStats` on hand-picked values; defense 100 doubles effective health.

## 8. Inventory revamp — Sonnet 5.5

`InventorySystem` is already 351 lines: new parts get their own classes.

- `systems/render/HeroPortrait`: idle animation from a `HeroDef`, taken out of `HeroCards`, which then uses it.
- `systems/render/StatsPanel`: every stat not 0 from `StatsViewComponent`, then DPS and effective HP from
  `DerivedStats`.
- `InventorySystem` lays out portrait (above the equipment column) and panel, and only delegates to them.

## 9. Attack-ready cursor — Sonnet 5.5

- In game the system cursor is hidden (restored in `GameScreen.dispose` and menus); the last screen-space render system
  draws a sprite cursor at the mouse.
- Look: `HeroDef.cursor` (`SpriteRef`, `ui/cursor_<hero>`); later an optional `ItemDef.cursor` on weapons overrides it.
- Readiness: a client `AttackClock` mirror. When `ClientInputSystem` sends an attack click while the mirror is ready, it
  starts the cooldown from `ATTACK_SPEED` in `StatsViewComponent`, using the same `Combat` cooldown formula as the server.
  A bar under the cursor fills until ready. Small drift from the server is fine: it is a cue only.
- Test: the shared cooldown formula gives the same timer both sides.

## 10. Currency — Opus 5.5

Coins are not items: an `int` in `Progress` (step P), kept on death, per session.

- Drops: `EnemyDef.coins` (min, max), rolled per player like loot in `MobLootSystem` and spawned as coin pickups with
  `VisibilityComponent.only(connection)`. Coin pickups are their own entities (`components/inventory/CoinComponent
  { int amount }`), never `ItemComponent`, never in a `LootTable` or the inventory.
- `NetKind.COIN` + `CoinVisuals` (`fx/coin_N`, bobbing).
- Pickup: `CoinPickupSystem` gives the coins when the owning hero's footprint touches one (no click), despawns it, and
  sends `Protocol.CoinsGained { int id; int amount; }` plus `ProgressState`.
- Client: the coin flies (`FlightTarget` from step C) to a coin HUD icon (`ui/coin`) with the count. The icon fades in on
  the first coin and out a few seconds after the last; the count ticks up as each coin arrives.
- Selling: `ItemDef.value` (default from `Rarity`, overridable). `Protocol.SellItem { int cell; }`; `HeroSheet.sell`
  checks the cell, empties it, adds `value` to coins, returns `INVENTORY` + `PROGRESS`; `Match` sends them. UI: Shift + right click on a bag
  item; tooltip shows the sell value. A shop NPC replaces this later.
- Tests: `HeroSheet.sell` empties the cell and pays; selling an empty cell changes nothing; only the owning player's hero
  takes a coin.

## 11. Hero saves — Opus 5.5

- `HeroSheet.toData()` / `HeroSheet.of(data)`: `HeroSheetData` of ids only (version, hero class, skill points, unlocked
  skill ids, items through `ItemInstance.toData`, level, XP, coins), like network messages. Renamed content breaks old
  saves; the version allows migrating them.
- `server/HeroStore` seam: `load(key)`, `save(key, data)`. Adapters: JSON files in a `saves/` folder, and in memory for
  tests.
- Save at the end of each match, when a player leaves, and every so often; never during a tick.
- `Room`: a player may bring a saved hero, whose class it takes; one hero per class still holds.
- Open: whose disk holds a guest's save. Host's disk: the server stays the authority, but a guest resumes only with the
  same host. Guest's disk: the client sends its sheet on join, so heroes travel between hosts, but a client can edit
  its save. Only the `HeroStore` adapter depends on it.
- Tests: `of(toData())` round trip keeps every part; unknown ids in a save are refused.
