# Plan: todo.md (December 2026)

Implementation plan for the 15 items in `todo.md`. The previous plan (root `plan.md`, steps 1-13: controls, text
bundle, character window, active artefacts, saves) is done; step 1 below moves it to `docs/archive/`.

Each step names the model best suited to it:

- **Opus 5.5** (`claude-opus-5-5`): new seams, network protocol, changes many systems depend on.
- **Sonnet 5.5** (`claude-sonnet-5-5`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a
two-client run for anything networked). Each step updates the docs it makes stale (after step 1: the matching
`docs/claude/*.md` file, not one big `CLAUDE.md`).

## Decisions

- **Docs.** `CLAUDE.md` must stay at the repo root, or Claude Code does not load it. It shrinks to the project summary,
  commands, conventions and an index; each area moves to `docs/claude/<area>.md`, pulled in with `@docs/claude/...`
  imports only where always needed, and otherwise named in the index so an agent reads it on demand. `README.md`
  stays at the root (GitHub shows it there). Every other `.md` moves into `docs/`.
- **One cooldown module.** Abilities and artefacts share one deep module, `combat/Cooldowns`: a per-entity component
  keyed by a cooldown id (ability id, artefact slot), with `ready`, `start`, `tick`, `fraction`. It replaces
  `ArtefactCooldownComponent`, and one `CooldownsField` syncs it to the own hero. Callers never count time themselves.
- **Two artefact slots.** `EquipSlot.ARTEFACT` becomes `ARTEFACT_1` and `ARTEFACT_2`. Slot rules (same artefact never
  worn twice, slot 2 opens at level 5) live on `InventoryComponent`, tested there. The level at which a slot opens is
  data in one place, `progression/LevelRewards`, which the inventory rule and the Level tab both read, so the tab
  lists every level-up event without its own copy.
- **Skill exclusivity is derived, not declared.** Two ability skills of one tree with the same combo exclude each
  other: `SkillTree` works this out from the combos, so a new skill cannot forget to declare it. A skill names what it
  needs as a `Need` (all of / any of its parents), so two exclusive branches can rejoin: the joining skill needs *any*
  of them. Children are never stored: the tree derives them from parents, one source of truth.
- **HUD tooltips through one module.** A client `render/HudTooltips` collects hover areas from any HUD system during a
  frame (`offer(rect, lines)`) and draws the one under the pointer last, in `TooltipBox` style. Bars, effects and
  cooldown slots all use it; none draws its own tooltip.
- **Squish is client feedback.** Landing is seen on the client from each replica's height, like dust and flashes; the
  server never knows.
- **Doors become per player.** `GameServer` holds one `Match` per map in play instead of one current match; a player
  is in the match of the level they stand in. Only the lobby door still moves everyone, and only the host may open it.

## Answered questions

1. **Zoom vs. the artefact key (steps 7, 12).** Zoom is on plain scroll while no window is open; Ctrl stays the
   artefact 1 key and acts on press, as today. Windows keep the wheel for their own scrolling.
2. **One cooldown stat (steps 6, 12).** Yes: `Stat.ARTEFACT_COOLDOWN` becomes `Stat.COOLDOWN_REDUCTION` (same 80 cap)
   and applies to ability and artefact cooldowns alike.
3. **Lobby door destination (step 14b).** The lobby door sends everyone to the host's last level reached; later doors
   are per player.
4. **Coin sprite (step 5).** The frames get redrawn (art task, yours) and packed as one strip (code task, step 5).

## Order

| Step | Work | Todo | Model |
|---|---|---|---|
| 1 | Docs: move `.md` files, split `CLAUDE.md` | 1 | Sonnet 5.5 |
| 2 | Creative Ctrl+Z crash | 15 | Haiku 5.5 |
| 3 | Stats in inventory not updating on unequip | 13 | Sonnet 5.5 |
| 4 | Door: no shadow, no clipping | 2 | Sonnet 5.5 |
| 5 | Coins: label, strip sprite | 3, 5 | Haiku 5.5 |
| 6 | Coin pickup range stat, grouped stat sheet | 4 | Sonnet 5.5 |
| 7 | Scroll zoom | 7 | Sonnet 5.5 |
| 8 | No combo prompts without abilities | 6 | Haiku 5.5 |
| 9 | HUD tooltips, bar text on hover only | 8 | Sonnet 5.5 |
| 10 | Squish on landing | 12 | Sonnet 5.5 |
| 11 | Mob roaming and aggro | 9 | Opus 5.5 |
| 12 | Cooldowns module + two artefacts | 10 | Opus 5.5 |
| 13 | Skill exclusivity and rejoining branches | 11 | Opus 5.5 |
| 14a | Hold to open doors, door cursor | 14 | Sonnet 5.5 |
| 14b | Independent levels per player | 14 | Opus 5.5 |

Dependencies: step 1 first (later steps document into its files). Steps 2-8 are independent of each other and touch
different files: any can run in parallel. Step 9 before 12 (artefact
tooltips and cooldown slots use `HudTooltips`). Step 6 before 12 (both edit `Stat`: 6 adds
`COIN_PICKUP_RANGE`, 12 renames `ARTEFACT_COOLDOWN`). Step 12 before 13 (both edit `SkillsTab`/ability casting; 13 shows cooldowns in skill tooltips). 14a before
14b. 11 is independent.

Sprites to draw (code uses `Sprites.MISSING_*` until they exist): `ui/cursor_door`, `props/coin` (strip),
`inventory/slot_artefact` reused for both slots.

---

## 1. Docs — Sonnet 5.5

- Move `todo.md`, `ideas.md` and this plan's predecessor into `docs/` (`docs/todo.md`, `docs/ideas.md`,
  `docs/archive/plan-2026-11.md`). `docs/code-health.md` stays. `README.md` and `CLAUDE.md` stay at the root.
- Split `CLAUDE.md` by area, one file each, moving text as it is (no rewrites):
  - `docs/claude/architecture.md`: client/server, threading, protocol, snapshots, prediction, ECS, system chains.
  - `docs/claude/combat.md`: hits, teams, stats, items, enchantments, sets, artefacts, abilities, skills, totems, pets.
  - `docs/claude/multiplayer.md`: room, party, saves, doors, death and spectating, game record, loot and XP per player.
  - `docs/claude/content.md`: `content/` rules, registries, sprites folders and packing, text bundle.
  - `docs/claude/creative.md`: editor, maps, `Level`, launch modes for creative.
  - `docs/claude/client-ui.md`: controls, settings, `Ui`, HUD, character window, render drawables, coordinates.
- Root `CLAUDE.md` keeps: project, modules, commands, conventions, and an index ("working on X: read
  `docs/claude/x.md`"). Conventions are needed on every task, so they stay inline.
- Check: every sentence of the old `CLAUDE.md` is in exactly one new file (diff the word sets); `generateAssetList` and
  other build tasks don't read `.md` files at the old paths.

## 2. Creative Ctrl+Z crash — Haiku 5.5

Cause: `EditorSession.undo` calls `map.pools().contains(pool())`. `EditorMap.pools()` returns `List.copyOf(...)`,
whose `contains(null)` throws `NullPointerException`, and `pool()` is null whenever no pool is chosen (any map
without pools).

- Fix in `EditorSession.undo`: `var pool = pool(); if (pool == null || !map.pools().contains(pool)) firstPool();`.
- Grep other `pools().contains(` / `List.copyOf(...).contains` callers that may get null.
- Test (`EditorSessionTest`, new if missing): undo on a map with no pools does not throw; undo after deleting the
  chosen pool picks the first one.

## 3. Stats in inventory not updating on unequip — Sonnet 5.5

The client recomputes stats every frame from its `InventoryComponent` (`Hero.stats`), and `StatNode.clearChildren`
invalidates its cache, so the bug is elsewhere. Diagnose first (`mattpocock-skills:diagnosing-bugs`):

- Reproduce: wear an item with a visible bonus, drag it to the bag, watch the DPS / True HP figures in `InventoryTab`
  and the `StatsTab` rows.
- Hypotheses, in order: (a) `InventoryTab` holds the dragged item outside the cells until the server's
  `InventoryState` agrees, and computes stats from a copy that still counts it; (b) `InventoryComponent.sync` on the
  client does not touch something `loadout()` reads; (c) `StatsPanel.set` keeps rows of stats that went to 0 (it lists
  only non-zero ones) or skips re-layout when the row count is unchanged.
- Fix at the narrowest layer, with a test through that module's interface (e.g. `InventoryComponent.sync` then
  `loadout()` no longer counts the item).

## 4. Door: no shadow, no clipping — Sonnet 5.5

- Shadow: drop the `ShadowComponent` in `DoorVisuals.build`.
- Clipping: a hero can stand in the gap between the door (centred on its tile) and the wall tile behind it, and is
  then drawn wrongly against the door. Fix by geometry, not draw order: the door stands flush with its wall
  (`Door.spawn` moves it half a tile toward the wall along `facing`'s back), and the door's tile edge against the wall
  blocks movement. Since `Collision` reads only the `Level`, add the blocking as level data: `Level` keeps
  `MarkerKind.DOOR` tiles as solid on their wall side, through one `Collision` rule (`Collision.blockedEdge`), so
  server and prediction agree (`MovementTest` covers it).
- Check depth: with the door flush, `GroundDepthComponent` sorting should put a hero in front of it from every side;
  turn the view with Q/E to confirm.

## 5. Coins: label and strip sprite — Haiku 5.5

- Label: client needs each pile's amount. New `net/sync/CoinAmountField` (`EntityState.amount`, written from
  `CoinComponent.amount`, read into a client `CoinAmountComponent`); `CoinVisuals` adds an `ItemLabelComponent` with
  `Text.get(Txt.COIN_LABEL, amount)`; bundle `coin.label=Coin x{0}`.
- Sprite: replace `props/coin_0..7.png` with one strip `props/coin.png` (8 frames of 11x11, keeping the 1 px empty
  border per frame). Add `SpriteAtlas.strip(ref, frameWidth)` (sliced like `CharacterSprites` does), use it in
  `PropSprites.coin`; frame 0 stays the HUD icon. The redrawn art is yours (answered question 4); until it
  lands, the strip is the current 8 frames joined.

## 6. Coin pickup range stat, grouped stat sheet — Sonnet 5.5

- `Stat.COIN_PICKUP_RANGE` (tiles, min 0). Base value in `HeroDef` stats = today's `CoinPickupSystem.TOUCH` reach;
  `CoinPickupSystem` reads `Combat.stat(hero, COIN_PICKUP_RANGE)` instead of the constant. Items and enchantments may
  raise it (e.g. a "magnet" enchantment: `content/enchantments`).
- Groups: `stats/StatGroup` enum (`BASIC`: health, damage, defense, speed...; `SKILL`: ability damage, arrow rain,
  light beam, artefact cooldown; `OTHER`: coin pickup range...), held on each `Stat` constant (no switch).
  `StatLines.of` returns rows per group with a heading row (`stat_group.<id>` in the bundle, `Text.statGroup`);
  `StatsPanel` draws headings in `Palette.GOLD`. Empty groups are skipped.
- Tests: `CoinPickupSystem` takes a pile within the stat's reach and not beyond; every `Stat` has a group.

## 7. Scroll zoom — Sonnet 5.5

- `RawInput.scrolled()`: wheel notches this frame (`GdxRawInput` accumulates from an `InputProcessor` and clears each
  frame; the scripted test adapter sets it). Windows that scroll (`InventoryTab` tooltip) read it through the same
  seam instead of their own processor.
- `CameraSystem` zooms on plain wheel movement while no window is open (an open window, or `Ui.takesMouse`, keeps
  the wheel): whole window pixels per game pixel, like `Editor.zoom`, between the viewport's default and 3x closer.
  No modifier key, no new `Action`. The zoom level is a `Settings` value, saved.
- Test (scripted `RawInput`): wheel with no window open changes the zoom within its limits; with a window open it
  does not.

## 8. No combo prompts without abilities — Haiku 5.5

- `ClientInputSystem.combo`: a right click starts a combo only if the own hero's client `SkillsComponent` has any
  unlocked skill with a combo (`SkillNode.combo() != null`). Otherwise the click does nothing: no "R-..." prompt, no
  combo sent, so no "not enough mana" either.
- Test in `ClientInputSystem`'s test (or a new one with scripted `RawInput`): right click with no ability skill leaves
  `ComboComponent.combo` empty and `Input.combo` null.

## 9. HUD tooltips, bar text on hover only — Sonnet 5.5

- New client `render/HudTooltips` (one in `GameScreen`, cleared each frame by `PointerSystem`): `offer(Rect area,
  List<String> lines)` from any HUD system; drawn last, after `CharacterWindowSystem`, by a `HudTooltipSystem`, in
  `TooltipBox` style, only for the area under `Pointer.hud`. One tooltip per frame.
- `PlayerHudSystem`: health and mana bars drop their `current/max` text; each offers it as a tooltip instead. XP bar
  offers `XP current/needed`.
- `EffectHudSystem`: each slot offers `"<name> (<seconds>s)"` then `effect.<id>.description`
  (`Text.effect`, `EffectIconsComponent.secondsLeft`, `Text.effectDescription`); bundle key
  `hud.effect_tooltip={0} ({1})`.
- `ArtefactHudSystem` offers the artefact's name and description (step 12 extends it per slot).
- Test (`HudTooltipsTest`): the last area offered under the pointer wins; nothing outside any area.

## 10. Squish on landing — Sonnet 5.5

- Client `components/animation/SquishComponent` (height of the highest point since leaving the ground, squish time
  left) on every actor replica and the own predicted hero. `SquishSystem` (client, after prediction and
  `NetSyncSystem`, before render): while airborne tracks peak z; on landing, if peak minus ground is at least one
  tile height (`Level.FLOOR_H`), starts a squish whose strength grows with the fall (capped).
- Drawing: `VisualComponent` gains `scaleX`/`scaleY` (default 1) that `SpriteDraw` applies around the feet; the squish
  sets them for ~0.2 s (wide and short, then a small overshoot back). Outline shader is unaffected (scaling is in the
  vertex positions).
- Test: `SquishSystem` starts a squish after a fall of one tile and not after a jump on flat ground.

## 11. Mob roaming and aggro — Opus 5.5

- **Roam.** `components/ai/RoamComponent` (home point = spawn marker position, radius in tiles, wait timer). Added by
  `EnemySpawner` for enemies with `chase`, radius from `EnemyDef.roam` (optional; none = stands still as today).
  `RoamSystem` (server, before `ChaseSystem`, `SplittableRandom` from its constructor): a mob that is not chasing and
  has no aggro walks to a random walkable point (`NavGrid`) inside the radius, waits 1-4 s, picks another.
- **Aggro.** `components/ai/AggroComponent` (target entity, seconds left). Set when a mob takes a hit:
  `HitReactionSystem` reads `HitsTakenComponent` (which already records hits) and sets the attacker's owner as target
  (`Credit` maps pets and projectiles to their source entity), refreshing the timer (`EnemyDef.aggroSeconds`, default
  8 s). `ChaseSystem`: an aggro target overrides `Targeting.nearestHostile` and the `loseRange` check, while it lives
  and the timer runs. Expiry, death or a target in another level drops it.
- **Leash home.** A mob farther than `radius + loseRange` from home with no aggro walks home (reuses the roam path);
  no health reset.
- Pets keep `FollowOwnerComponent` and never get `RoamComponent`. Unkillable dummies (no `chase`) are unaffected.
- Editor: optional per-marker radius later; for now per `EnemyDef`.
- Tests (`RoamSystemTest`, `ChaseSystemTest`): roam targets stay inside the radius and on walkable tiles; a hit from
  outside `aggroRange` makes the mob chase; the timer ending stops it; a mob past its leash walks home.

## 12. Cooldowns module + two artefacts — Opus 5.5

**Cooldowns.**

- `components/ability/CooldownsComponent` holding a `combat/Cooldowns` (`ready(id)`, `start(id, seconds)`,
  `tick(delta)`, `left(id)`, `fraction(id)`; ids are strings: an ability id, `artefact.1`, `artefact.2`). One
  `CooldownSystem` ticks them (replaces the counting in `ArtefactSystem`). Deletes `ArtefactCooldownComponent`.
- `Ability.cooldown()` (seconds, default 0). `PlayerInputSystem` refuses a cast on cooldown with a new
  `CastResult.Outcome.ON_COOLDOWN` (worded by `CastResultText`), starts it after a cast. Reduction:
  `Combat.cooldown(entity, seconds)` applies `Stat.COOLDOWN_REDUCTION` (renamed from `ARTEFACT_COOLDOWN`, same 80
  cap; bundle key, enchantments and items that grant it renamed with it) to abilities and artefacts alike.
- Sync: `net/sync/CooldownsField` (own hero only: ids with left and total) replaces `ArtefactCooldownField`.
- Tests (`CooldownsTest`): ready, start, tick to 0, fraction; cast on cooldown refused.

**Two artefact slots.**

- `EquipSlot.ARTEFACT_1`, `ARTEFACT_2`; `ItemType.ARTEFACT` fits either (an item type names slots it fits: a set,
  not one slot). `InventoryComponent`: an artefact def already worn in the other slot is refused (`move` returns false);
  `ARTEFACT_2` needs `LevelRewards.levelOf(Reward.ARTEFACT_SLOT_2)` (5). Saves: an old save's `ARTEFACT` cell loads
  into `ARTEFACT_1` (`HeroSheetData.toStart`, version bump).
- `progression/LevelRewards`: per level, what it brings (skill points, slot unlocks); `HeroSheet` level-up and
  `InventoryComponent` read it. `LevelTab` lists upcoming and reached rewards from it ("Level 5: second artefact
  slot"; bundle `level.reward.<id>`).
- Inventory layout: `InventoryTab` worn area is a 3x2 grid, left to right, top to bottom: weapon, helmet,
  chestplate, boots, artefact 1, artefact 2. A locked slot 2 draws dimmed with its level on hover.
- Input: `Action.ARTEFACT_1` (Ctrl) and `Action.ARTEFACT_2` (Shift), both rebindable, only with no window open
  (Shift's window-only uses stay legal by the existing `rebind` rule). `Input.artefact` becomes a slot mask;
  `ArtefactSystem` uses the artefact in each pressed slot with cooldown id `artefact.<n>`.
- Mana: `ItemDef.Activation` gains `manaCost` (default 0); `ArtefactSystem` refuses when mana is short (same
  `ManaComponent` spend as abilities) and reports it like a cast (`CastResult` with the artefact id).
- Description: `item.<id>.description` in the bundle for every artefact, shown in its item tooltip and the HUD
  tooltip (`ContentTest` checks each artefact has one).
- HUD: `ArtefactHudSystem` draws one `RadialSlot` per worn artefact, slot 2 right of slot 1 (`HudLayout`), each with
  its key label (`Controls.label`) in the bottom-right corner, tooltip through `HudTooltips`.
- Tests (`InventoryComponentTest`): same artefact twice refused; slot 2 refused below level 5; old save loads.
  `ArtefactSystemTest`: each slot fires on its own key and cooldown; mana cost spent.

## 13. Skill exclusivity and rejoining branches — Opus 5.5

- `content/skills/Need`: `Need.all(nodes...)`, `Need.any(nodes...)`, `Need.none()`; `boolean met(Set<SkillNode>)`;
  `parents()` for layout. `SkillNode.requires` becomes a `Need`; factories keep `SkillNode... requires` meaning
  `all`, plus overloads taking a `Need`.
- `SkillTree` derives from its nodes: `children(node)`, and `rivals(node)` = other ability nodes with the same combo.
  `SkillsComponent.canUnlock` also needs no rival unlocked. `SkillTree.of` refuses a node whose `Need.any` lists only
  nodes that exclude each other *and* also uses `all` over them (could never be met).
- `SkillsTab`: lines drawn for every parent (`Need.parents()`), dashed for `any`. A skill locked by a rival is drawn
  greyed with tooltip `skills.locked_by={0}` naming it. Layout depth = 1 + max parent depth (unchanged rule).
- Add one example rejoin per tree (e.g. archer: two combo-`RRL` abilities, each with an upgrade, both leading into
  one shared mastery skill via `Need.any`), so the feature is exercised in game.
- Tests (`SkillsComponentTest`, `SkillTreeTest`): unlocking one rival locks the other; `any` child unlocks after either
  parent; children derived; a tree with an unmeetable need is refused.

## 14a. Hold to open doors, door cursor — Sonnet 5.5

- Cursor: `CursorSystem` shows `ui/cursor_door` while the pointer hovers a door in reach (same hover test as its label).
- Hold: while left button is down on a door, the client sends `Input.door` (door net id) each frame. Server
  `DoorSystem` keeps a `DoorHoldComponent` (door, seconds held) per hero; holding 1 s on the same door in reach opens
  it; letting go, moving out of reach or another target resets it. Holding never attacks (`Ui`/`ClientInputSystem`
  treat a door under the pointer like a UI click).
- Progress: `EntityState.doorHold` (`DoorHoldField`) to the own hero; `AttackBarLook.draw` already takes a fraction,
  so `CursorSystem` feeds it the hold fraction instead of attack readiness while a hold runs.
- Test (`DoorSystemTest`): opens after 1 s held, not after 0.9 s; release resets.

## 14b. Independent levels per player — Opus 5.5

- `GameServer`: `Map<String, Match> matches` keyed by map id instead of one `match`. Each tick runs every match.
  A match is made on the first player's entry and dropped when it has no players left. `Player` knows its current map
  id. Messages from a connection go to that player's match.
- `Match.crossing` hands one player (not the party) to `GameServer`, which moves them: leave the old match (body
  removed, pets and totems with it), enter the new one (`LevelData`, spawn, `Welcome`).
- Lobby door: only the host may open it (others get a `CastResult`-like refusal shown as "Only the host can open
  this"); opening moves every player in the lobby to the host's destination (answered question 3). `Match.await` / leave-behind
  stay lobby-only.
- Death and game over: a dead hero spectates a living teammate *in the same match*, else any living teammate's level
  (the spectating client then needs that level's `LevelData`; send it on switch). Game over = no player has a body in
  any match.
- `Party` / `GameSave`: per-player last level reached (save version bump; old saves give every player the party's
  level). `GameRecord` stays one per game, shared by every match; game length ticks while any non-lobby match runs.
- `SnapshotSystem` per match already sends only to its own `Outbox.connections`; give each match an `Outbox` view of
  its players only.
- Tests (`GameServerTest` / `MatchTest`): two players enter different levels and each gets only their level's
  snapshots; a match with no players is dropped; game over waits for heroes in every match; the lobby door refuses a
  non-host.
