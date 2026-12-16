# Code health report

Step 1 of `plan.md`. Read-only review of `core/` (345 Java files, about 21,400 lines) on `master` at `8ac4ce2`.
`gradlew.bat core:test` passes on that commit.

Paths are relative to `core/src/main/java/io/github/asdru22/fridium/` unless they start with `core/`, `assets/` or
`sprites/`. Each finding gives what is wrong, why it matters and a fix sized as a plan step (S = Haiku-sized edit,
M = Sonnet-sized feature, L = Opus-sized seam), with the later plan step it touches.

---

## A. `CLAUDE.md` rules broken

Status: A1-A8 fixed after `8ac4ce2` (uncommitted). A4 and A7 landed as `server/HeroStart` (`BASIC`, `MAXED`) and
`-Dfridium.preset`; playtests now default to `maxed`. `HeroStart.MAXED` buys every skill the usual way, so
`SkillsComponent.unlockAll` is gone. A6 moved `Palette`, `TeamLooks` and `RarityLooks` to `render/`.

### A1. Three `switch`es on `StatNode.Type`

- `content/items/ItemDef.java:123` (`Bonus.build`), `stats/StatNode.java:146` (`Totals.of`),
  `systems/render/ItemTooltip.java:141` (`describe`).
- Each switches over `FLAT` / `PERCENT` / `MULTIPLIER`. A fourth modifier kind means editing three files in three
  layers (content, stats, rendering).
- Why: breaks "no `switch` on kind; put behaviour on the kind".
- Fix (S): give `StatNode.Type` its behaviour as enum methods or fields: `node(stat, value, source)`, `totals(value)`.
  The tooltip's wording moves to the text bundle by type (`stat.modifier.flat=+{0} {1}`), so it stops switching too.
  Touches step 5 / 12 (tooltip text).

### A2. Server code builds display text

- `systems/input/PlayerInputSystem.java:68` sends `ability.name() + " Cast"` in `Protocol.CastResult.text`
  (`net/Protocol.java:348`), and "Not enough mana" the same way. `Match` logs `item.def().name()` and
  `enchant.def().name()` (`server/Match.java:271`, `:332`, `:353`).
- Why: the plan's rule is "the server sends ids, the client names them". With text built on the server, step 5's bundle
  cannot reach these strings, and step 12 cannot delete `ItemDef.name` while the server still reads it.
- Fix (S): `CastResult` carries the ability id and an outcome enum (`CAST`, `NO_MANA`). The client names them through
  `Text`. Server logs use ids. Touches steps 5 and 12. Do it in step 5, so step 12 can delete display fields.

### A3. Client-only state on a shared component

- `components/ability/AbilitiesComponent.java:17`: on the server it binds combos to abilities. On the client it also
  holds the combo being typed (`combo`, `idle`) and the HUD message (`message`, `messageFailed`, `messageShown`,
  `denials`), written by `ClientInputSystem` and `NetSyncSystem` and read by `PlayerHudSystem`.
- Why: two jobs on one component. Step 6 moves the combo text and step 4 reworks the input that fills it, so both
  steps edit a component the server also uses.
- Fix (S): split out a client `ComboComponent` (combo in progress, idle time, last message). `AbilitiesComponent`
  keeps only the bindings. Touches steps 4 and 6.

### A4. Rule-holding components

- `components/inventory/InventoryComponent.java` (211 lines): slot rules, level checks, starting kits (`starter`
  `:40`, `basic` `:54`), loadout building and network conversion.
- `components/ability/SkillsComponent.java`: points, unlock rules, `unlockAll`, applying skills to stats.
- Why: `CLAUDE.md` says components are data and behaviour lives in systems. These two are domain models that
  `HeroSheet` owns. The starting kits duplicate the job step 2 gives `HeroStart`. Both classes are tested, so moving
  them is safe.
- Fix (M): in step 2, move `starter` / `basic` out of `InventoryComponent` (they become `HeroStart.basic` and the
  `maxed` preset), and delete `SkillsComponent.unlockAll`'s special case in favour of `SkillPick.ALL`. Renaming them
  to `Inventory` / `SkillBook` outside `components/` can wait, but `CLAUDE.md` should then name them as the exception.
  Touches steps 2 and 13.

### A5. Raw `MathUtils.random` on the client

- `systems/camera/CameraSystem.java:64` shakes the camera with libGDX's global `MathUtils.random`.
- Why: breaks "randomness through `SplittableRandom` passed in". Client-only and cosmetic, so low risk.
- Fix (S): pass `GameScreen`'s `SplittableRandom` into `CameraSystem`. No later step needs it.

### A6. Component imports a system package

- `components/render/PopupStyle.java:5` imports `systems.render.Palette`.
- Why: components should not depend on systems. Small, but it shows that `Palette` sits in the wrong package.
- Fix (S): move `Palette` (and `TeamLooks`, `RarityLooks`) to a `render/` package that is not a system package. Step 6
  adds `render/HudLayout` and `render/RadialSlot` there anyway.

### A7. `if` on map name for the test kit

- `Main.java:107`: `playtest(level, hero, map.equals(MapFiles.TESTROOM))`. Only the built-in test room gets the full
  kit. Every other `-Dfridium.room` map and creative mode's P get the basic one.
- Why: it is a hidden rule. `plan.md` step 2 says "every playtest gets the maxed one", which is wrong. Only `testroom`
  does.
- Fix: step 2 removes it (`-Dfridium.preset`). Correct the sentence in step 2 of the plan.

### A8. Death strips a hardcoded component list

- `systems/combat/DeathSystem.java:32` removes `WasdMovement`, `Jump`, `MeleeAttack`, `RangedAttack`, `Dash` and
  `MouseAim` by name.
- Why: each new control component (step 10's artefact cooldown, step 11's dead-hero state) must remember to add itself
  here. It is a list of kinds inside a system.
- Fix (S): one marker, such as `ControlsComponent` or an `AliveOnly` tag interface, that `DeathSystem` removes by
  query. Alternatively, systems that act on input skip entities with `DyingComponent`. Touches steps 10 and 11.

---

## B. Shallow modules and deep-module opportunities

Status: B1-B5 done after `2fec583` (uncommitted). B1: `ui/GamePixels` (fill, framed, text, center, draw, over) replaces
the private copies in `InventorySystem`, `SkillTreeSystem` and `StatsPanel`; `Iso.uiScale` is the one whole-pixel
scale; `PixelKit.centered` replaces the menu screens' copies. Left: `editor/` keeps its own scale (clamped, zoomable)
and upper-casing `text` wrappers (step 12 removes upper-casing). B2: `systems/input/PointerSystem` fills `ui/Pointer`
(not a component, so it outlives the own hero), read by aim, hover, overhead bars, cursor and windows; `ItemHover` and
`OverheadBar` now see the point from before the camera moves, like aim. B3: `net/sync/StateField` + `StateFields.ALL`
for health, mana, level, lifetime, reach, effects (`StateFieldsTest`). B4: `random/Weighted` (`WeightedTest`). B5:
`entities/Creature.spawn`.

### B1. Every window rebuilds the same pixel-UI toolkit

- `systems/render/InventorySystem.java:409-434` and `systems/render/SkillTreeSystem.java:295-340` each define
  `over`, `fill`, `framed`, `text` and `center`. `text(...)` with a size argument is redefined again in
  `editor/EditorHud.java:233`, `editor/ToolGrid.java:151`, `screens/MenuScreen.java:120`,
  `screens/CreativeMenuScreen.java:88` and `systems/render/StatsPanel.java:82`.
- The whole-pixel UI scale `Math.max(1, Math.round(Iso.scale(viewport)))` is computed in six systems
  (`CoinHudSystem:66`, `CursorSystem:51`, `InventorySystem:191`, `PlayerHudSystem:96`, `SkillTreeSystem:129`, and
  clamped differently in `editor/Editor.java:222`). The mouse y flip `Gdx.graphics.getHeight() - Gdx.input.getY()` is
  repeated in four.
- Why: this cluster is what step 7's `ui/Ui` is for. Unless it absorbs these helpers, step 8's character window adds
  a third copy.
- Fix: step 7 should own drawing in game pixels too: `Ui.begin()` computes the scale and the mouse in game pixels,
  and `Ui.frame/text/center/over` replace the private copies. `HudLayout` (step 6) reads the same scale. Count this as
  part of steps 6 and 7, not a new step.

### B2. The mouse is unprojected to the world three times a frame

- `systems/input/AimSystem.java:47`, `systems/render/ItemHoverSystem.java:102`,
  `systems/render/OverheadBarSystem.java:75` each call `viewport.unproject(Gdx.input.getX(), getY())`.
- Why: step 4's `RawInput` seam has to be threaded into all three, and they can disagree (for example if one moves
  to a different system order).
- Fix (S, inside step 4): `AimSystem` writes the pointer once (screen pixels, game pixels and world point) into a
  client `PointerComponent`. The others read it.

### B3. Snapshot state is written and read field by field in two places

- `systems/net/SnapshotSystem.java:58-101` (`state`) fills `Protocol.EntityState` from up to 15 components, and
  `systems/net/NetSyncSystem.java:203-268` (`follow`, 66 lines) reads them back.
- Why: steps 8 (`effectDuration`) and 10 (artefact cooldown) each add fields to both halves. Each new synced value
  means edits in `Protocol`, `SnapshotSystem` and `NetSyncSystem`.
- Fix (M): one `StateField` class per synced component pair (`write(Entity, EntityState)` on the server,
  `read(Entity, a, b, alpha)` on the client), listed once. Not urgent. Worth doing before step 10 if step 8 adds a
  third array next to `effects` and `effectProgress`.

### B4. Weighted roll written twice

- `level/SpawnPool.java:38` and `content/loot/LootTable.java:67` hold the same total-weight pick loop.
  `LootTable` checks that each weight is at least 1. `SpawnPool` relies on `Entry` for that.
- Fix (S): one `Weighted<T>` helper (entries, total, `pick(rng)`). Step 3 adds a `dummy` pool, which is a natural
  moment.

### B5. Two spawners build the same creature

- `entities/EnemySpawner.java:36-63` and `entities/PetSpawner.java:50-69` add the same twelve components
  (transform, velocity, gravity, hop, chase, facing, stats, effects, attacker, strike, health, animator, net kind).
- Why: step 3 makes chase, strike and hop optional on enemies. Without a shared builder, the pet path keeps the old
  shape and the two drift apart.
- Fix (S, inside step 3): `entities/Creature.spawn(world, look, stats, at)` for the shared body. Enemies and pets add
  what is their own.

---

## C. Classes with more than one job, long classes and methods

Status: C1-C5 done after `0a19973` (uncommitted). C1: `net/Outbox` (`KryoOutbox`, test `RecordingOutbox`) in front of
KryoNet for `GameServer`, `Match` and `SnapshotSystem`; `server/SheetMessages` builds the state messages; `Log` replaces
`Gdx.app.log` on the server and in `HitResolver` (also F4's seam). New `MatchTest` (enter, respawn, sell routing,
strangers, debug enchant only in playtests) and `SnapshotSystemTest` (visibility per player, tick stamps). C2:
`GameScreen` takes a `launch/GameEnd`; `BackToEditor` owns P; `Main.playingFromCreative` is gone. C3: world drawables
are `WorldDrawable` records with `draw(WorldPainter)`; `ShadowQueue` holds shadow and ring placement; `RenderSystem` is
about 190 lines. C4: `SnapshotSystem.update` and `ProjectileSystem.update` split; the rest are left to steps 6-8 as
planned. C5: `weapons` and `weaponSlot` live on `HeroDef` (`canUse`, `emptySlot`); `HeroClass` is a bare id.

### C1. `server/Match` (384 lines) has four jobs

- The system chain (`:93-117`), populating markers (`:119-122`), routing play messages, and turning
  `HeroSheet.Part`s into state messages (`:206-283`). It also talks to a concrete KryoNet `Server` (ten `sendToTCP`
  calls).
- Why: step 11 adds lobby-only respawn, game-over detection and `GameRecord` feeding here. Step 13 adds save
  messages. None of it can be tested today, because `Match` needs a live `Server` (no test references `Match`,
  `GameServer` or `SnapshotSystem`).
- Fix (L, before step 11): put an `Outbox` seam in front of KryoNet (`toOne(conn, msg)`, `toAll(msg)`,
  `connections()`): a KryoNet adapter, and a recording adapter for tests. `Match`, `SnapshotSystem` and `GameServer`
  send through it. Then move the `Part` → message mapping into a `SheetMessages` class. Step 11's game-over test
  ("fires only when the last living hero dies, not in the lobby") needs this seam.

### C2. `Main` mixes screen switching with launching

- `Main.java`: screen switching, hosting, joining, playtests, creative mode, map loading, and remembering the creative
  screen to go back to (`editing`, `:45`). `GameScreen:202` asks `main.playingFromCreative()` to handle P.
- Why: steps 2 and 9 add more (presets, options screen). `GameScreen` knows about creative mode only through `Main`.
- Fix (M): let `LaunchMode` own "where does a game end" (it already picks the first screen). `GameScreen` gets one
  `Runnable leave` and stops checking for P itself. Touches steps 2 and 9.

### C3. `RenderSystem` (570 lines), `update` is 83 lines

- `systems/render/RenderSystem.java:191-273` gathers scenery, float shadows, indicators, previews and sprites, sorts
  them, then draws through a `switch` over five sealed draw records (`:247`).
- Why: it works, but every new world-drawn thing edits this method and the switch. The `switch` on draw kind is the
  pattern `CLAUDE.md` asks to avoid. Each record could carry its own `draw`.
- Fix (M): `Drawable.draw(RenderSystem.Painter)` per record. Move shadow splitting (`split`, `surface`,
  `tileSurface`, `queueShadow`) into a `ShadowQueue`. No plan step depends on it, so leave it unless step 6 or 9 needs
  to change world drawing (step 9's `UnderHero` bar does not: it draws like `OverheadBarSystem`).

### C4. Other long methods (45 lines or more)

| Method | Lines | Note |
|---|---|---|
| `systems/net/NetSyncSystem.java:203` `follow` | 66 | see B3 |
| `systems/combat/ProjectileSystem.java:65` `update` | 64 | flight, sticking, hits and splash in one loop |
| `systems/net/SnapshotSystem.java:123` `update` | 63 | five message kinds, see C1 |
| `screens/GameScreen.java:82` constructor | 59 | system chain; step 8 shrinks it (one window system) |
| `editor/EditorRenderer.java:91` `draw` | 59 | |
| `Level.java:74` `parse` | 53 | ASCII test format |
| `screens/RoomScreen.java:63` `render` | 52 | step 7 rewrites it |
| `systems/render/SkillTreeSystem.java:221` `drawPopup` | 49 | step 8 moves it into `SkillsTab` |

None needs its own step. The steps that rewrite them (6, 7, 8) should not grow them.

### C5. Hero data split across `net/HeroClass` and `content/heroes/HeroDef`

- `net/HeroClass.java:18` holds which weapon types a class uses and its empty weapon-slot sprite. `HeroDef` holds its
  look, cursor, stats and attack.
- Why: a new hero means edits in a network enum and a content class. Step 2's "a new hero class needs no preset
  edits" depends on `canUse`, which lives on the network enum.
- Fix (S): move `weapons` and `weaponSlot` onto `HeroDef`. `HeroClass` stays a plain id for the wire. Not blocking.

---

## D. Duplicated logic between server and client

Movement is shared correctly (`physics/Movement`, checked by `MovementTest`). Stat building is shared through
`Hero.stats`, and the client's inventory checks reuse `InventoryComponent.canMove` / `levelAllows`, so the rules are
not duplicated. Remaining:

### D1. Two ways to read a stat

- `Combat.stat(entity, stat)` (13 uses) and `StatsComponent.value(stat)` (14 uses) both read stats. `CLAUDE.md`
  names both.
- Fix: none needed. This is one entity-level helper over the component method. Listed so nobody adds a third.

### D2. Skill points per level is an implicit literal

- `server/HeroSheet.java:98` grants `levels` points, so one per level. No constant names it.
- Why: step 8 must show "+1 skill point per level" "from the one constant level-up uses, not a second literal", and
  that constant does not exist yet.
- Fix (S, start of step 8): `LevelCurve.SKILL_POINTS_PER_LEVEL = 1`, used by `HeroSheet.gainXp` and the window.

---

## E. Test coverage gaps

Status: covered after `bec547e` (uncommitted), except `NetSyncSystem`: it needs a live `GameClient` and loaded sprites,
so testing it takes a seam first. The table below is the state before those tests.

Well covered: `HeroSheet` (11 tests), `HitResolver` (`HitResolverTest` and four others), `Room`, `Movement`,
`LevelFormat`, `Registry`, `ContentTest`, loot, pickups, coins, XP rewards, totems, pets.

| Untested rule | Where | Matters for |
|---|---|---|
| Respawn, `enter`, sell / enchant routing | `server/Match` | step 11 (needs C1's seam first) |
| Snapshot visibility per player, event ticks | `systems/net/SnapshotSystem` | steps 8 and 10 add synced fields |
| Interpolation and the own hero's snapshot | `systems/net/SnapshotTimeline`, `NetSyncSystem` | step 11 (camera on a teammate when the own hero is gone) |
| Prediction rewind and replay | `systems/net/PredictionSystem` | only covered indirectly by `MovementTest` |
| Death strips controls, despawns after fade | `systems/combat/DeathSystem` | step 11 |
| `Reach.clear` (no pickup through walls) | `physics/Reach` | |
| `Collision` itself | `physics/Collision` | only `FloatingCollisionTest` and `MovementTest` touch it; walls, step-up and holes have no direct test |
| Dash, arrow rain, mana regen, effects ticking | `DashSystem`, `ArrowRainSystem`, `ManaSystem`, `EffectSystem` | step 10 (artefact actions will look like abilities) |
| Message routing | `net/MessageHandlers`, `net/PlayerNames` | |

---

## F. Dead code, unused assets, stale docs

### F1. Dead code

- `components/inventory/InventoryComponent.java:19` Javadoc links `{@link #apply}`, but `InventoryComponent` has no
  `apply` (`SkillsComponent` does). This is a broken Javadoc link.
- `systems/render/InventorySystem.java:432` `center(...)`: never called.
- `Level.java:241` `blocks(f, g)`: never called.
- `content/loot/LootTable.java:47` `totalWeight()`: never called outside the class.
- `components/ability/SkillsComponent.java:40` `unlocked()`: never called (`unlockedIds` and `has` are).
- `entities/Hero.java:59` `spawn(world, def, f, g, skills)` (starter-kit overload): only tests call it. Step 2 should
  delete it with `InventoryComponent.starter`.
- `systems/render/InventorySystem.java:207` `drawHint` and the K hint in `SkillTreeSystem`: step 6 deletes them.
- Fix (S): delete in one Haiku pass, or fold into step 2 (which touches `InventoryComponent` and `Hero`).

### F2. Unused assets (tracked in git)

- `assets/hd/` (`fridium-hd.atlas`, `fridium-hd.png`, `grass.png`, `orc.png`, `player.png`): nothing loads them.
- `assets/DINish-Expanded.fnt` and its license: no `BitmapFont` loads it.
- `assets/Komiku - Road 4 Fight.ogg`: no `Music` plays it. `CLAUDE.md` lists "music, fonts" as if used.
- `assets/Skin-License.txt`: no Scene2D skin exists.
- `assets/maps/poop1.json`, `assets/maps/test.json`: look like scratch maps. Keep them if they are wanted.
- `sprites/effects/brace.png` (`Sprites.EFFECTS_BRACE`): no effect uses it.
- `sprites/inventory/weapon_assassin.png`: unused on purpose (documented in `entities/InventorySprites.java:16`).
- `sprites/tile_template.png`: a drawing template packed into the atlas. Move it out of `sprites/` so it is not
  packed.
- Fix (S): delete or move what is not wanted. The user decides which.

### F3. Stale or missing `CLAUDE.md` statements

- "Players control heroes (Archer or Warrior), fight orcs together on 16x16 grass floor": the game now has a lobby,
  saved maps and an editor.
- `-Dfridium.room=testroom` gives the full kit (A7), which is not documented. Step 2 replaces it.
- "Client code converts to screen pixels only through its `IsoView` ..., never `Iso` directly": `editor/BlockPicker`,
  `editor/EditorRenderer` and `systems/render/ActorDepth` call `Iso.screenX/screenY/depth` on coordinates already
  turned by `IsoView.toView`. That is correct, but the rule as written forbids it. Reword: "turn through `IsoView`
  first".
- `assets/` lists "music, fonts" (F2).
- `Strings (Enemies.byId, Items.get, SkillTree.get) only turn network-arrived id back into constant`: true, but the
  server still sends display text (A2).

### F4. Minor oddities

- `combat/HitResolver.java:119` checks `Gdx.app == null` so tests can run. The server's logging reaches for the libGDX
  application from the tick thread in `Match`, `GameServer` and `HitResolver`. That is allowed (not GL), but a small
  `Log` seam would remove the test special case. Low priority.
- `server/Match.java:121`: every `ITEM` marker spawns a `DULL_SWORD`. Markers already name a pool for mobs. An item
  marker could name a loot table the same way. Not needed by the plan.
- `systems/input/DebugEnchantSystem` is added to every game (`GameScreen.java:116`), not only playtests. The server
  ignores it outside playtests, but F1-F4 send messages in real games. Step 4's `Controls` should leave these debug
  keys unbound outside playtests.
- `systems/render/SkillTreeSystem.java:217`, `:223`, `:225`, `:248` call `toUpperCase()` without a `Locale` (wrong on
  a Turkish locale: `i` becomes `İ`, which the font lacks and `PixelFont` throws on). Step 12 removes upper-casing.
  Step 5's `PixelFont` fallback (`?`) stops the crash in the meantime.
- `assets/font.png` has every printable ASCII glyph, lowercase included, so step 12's "values written as shown" works
  with the current font.
- `systems/ai/LeashSystem.java:27` kills a stray pet with `h.set(0)`, bypassing `HitResolver`. That is right for pets,
  but step 3's `UnkillableComponent` check in `HitResolver.land` will not cover it. Leave it, but note it in step 3.

---

## G. Notes on `plan.md` itself

- Step 2: "every playtest gets the maxed one" → only `-Dfridium.room=testroom` does (A7).
- Step 4: the list of systems reading `Gdx.input` misses mouse reads in `AimSystem`, `CursorSystem`,
  `ItemHoverSystem`, `OverheadBarSystem` and `SwingPreviewSystem` (hold-to-preview uses `isButtonPressed`). `RawInput`
  must cover pointer position and held buttons, not only keys. See B2.
- Step 8: the skill-points-per-level constant does not exist yet (D2).
- Step 11: `Healing.heal` is static (`combat/Healing.java:18`, called from `HealOnHit` and `HealAllies`). Passing the
  record in means turning `Healing` into a per-match instance like `HitResolver`, handed to perks and totem actions.
  `Perk.onHit` already receives the `HitResolver`, so `Healing` can travel the same way (or hang off it).
- Step 11: `Match` has no test seam (C1). Plan the `Outbox` first, or the game-over tests cannot be written.

---

## Ranked: fix these five first

| Rank | Finding | Size | Plan step it touches | Why first |
|---|---|---|---|---|
| 1 | C1 `Outbox` seam for `Match` / `SnapshotSystem` / `GameServer` | L (Opus) | before 11; also 8, 10, 13 | Steps 11 and 13 add the most server rules, and today none of `Match` can be tested |
| 2 | A2 server-built text (`CastResult`, logs by name) | S (Haiku/Sonnet) | 5, 12 | Without it, step 12 cannot delete `ItemDef.name`, and the bundle misses the combo messages |
| 3 | B1 shared pixel-UI helpers and scale folded into `ui/Ui` | inside step 7 (Sonnet) | 6, 7, 8, 9 | Otherwise the character window and options screen each copy `framed`/`text`/`over` again |
| 4 | A3 + B2 split `ComboComponent` from `AbilitiesComponent`; one `PointerComponent` | S (Sonnet) | 4, 6 | Step 4 rewires exactly these reads; doing it then avoids touching them twice |
| 5 | A4 + F1 move the starting kits out of `InventoryComponent`, delete dead code | inside step 2 (Sonnet) | 2, 13 | Step 2 replaces these kits anyway; deleting the old paths keeps `HeroStart` the only way in |

Next in line: A8 (death strips a hardcoded component list, before steps 10 and 11), B5 (shared creature builder,
inside step 3) and B3 (`StateField`, before step 10).
