# Plan: a code structure that stays easy to change (December 2026)

The code grew to 68,000 lines in 17 days. It is in good shape (small classes, 1,526 passing tests), but its packages are
tangled: 89 of 95 lie in one circle of dependencies, so a change in one can spread to any other. This plan takes the
tangle apart in small steps, between features. No rewrite, and the ECS stays.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Figures are from
2026-12-29.

After each step: `gradlew.bat core:test` passes, the shrunken files in `core/src/test/resources/architecture` are part of the
commit, and the docs it makes stale are updated. No step changes how the game plays.

## Done

1. `ArchitectureTest` fails on any new violation of two rules: a package uses only lower layers, and the server uses nothing
   of the client's. The rules are in `docs/claude/architecture.md`, "Rules the build checks". It tolerates what was wrong
   already: 127 links to a higher layer and 6 from the server to client code.
2. `.github/workflows/test.yml` runs all tests on every push.
3. The weak links are cut: 77 of the 127 are gone. Where the code went:
   - `PixelKit`, `PixelFont` to `render`; `Txt` and `Numbers` to `strings`, a new package low in the order.
   - `NetKind`, `PlayerIds` to `components.net`; `AreaReach` to `components.render`; `HoldRule` to `components.hold`, its
     rules to `entities`.
   - `HeroClass` to `progression`: `net` sends it, so it cannot be in `content`.
   - `RoomId` to `content.route`; `GameSave.SavedRoomId` turns it into its saved form and back.
   - Screens ask `screens/Navigator` for the next screen, launch modes `launch/GameShell`; neither knows `Main`. `GameEnd`
     is in `client`.
   - `Level` and its data (`Marker`, `MarkerKind`, `SpawnPool`, `Column`, `TileChange`, `LevelFormat`, `CellCodec`,
     `RoomPlacement`) to `content.level`. `physics` and `ai` see a level only as a `physics/Ground`.
   - What abilities, artefacts and totems spawn (`Creature`, pets, totems, projectiles, area flashes) to `combat.spawn`.
     No interface was needed: nothing there uses `entities` any more.

## The 50 links left

They are harder or matter less. Some may be a wrong order in `Layers` and not wrong code, but putting `net` above `content`
alone gains little: it clears 5 and adds 4. The largest groups are `ItemInstance` and `Loadout` knowing content definitions (13), `physics.Movement` reading
components (4), the terrain and castle definitions naming their generators (5), and `Protocol` used below `net` (4).

Of the 6 server links, five are only a `Color`, a camera or an `Animation` type held by a class both sides use. None is known
to draw on the server.

## Step 4: fix the folders

- **`entities/`** holds server spawners and client drawing side by side. Move the client's half to a package of its own
  (default name `looks`, above `render` and below `audio`), and add it to `ServerReach.CLIENT`: `ArrowLook`,
  `BlockColors`, `CharacterSprites`, `ClientSprites`, `DamagePopups`, `DecoOffsets`, `DecoSprites`, `Dust`, `EffectSparks`,
  `EffectSprites`, `FireballLook`, `InventorySprites`, `LightBeamLook`, `ProjectileLook`, `ProjectileSprites`, `PropSprites`,
  `Sparks`, `SpriteAtlas`, `StoneLook`, `TileSprites`, `UiSprites`, `WorldSound`, `XpDust`. `DoorLook` stays: both sides use it.
- **`systems/render/`** has 64 files, 37 of them no systems. Split it (default) into `world` (the floor, actors, shadows,
  indicators, particles), `hud` (bars, windows, tooltips, minimap, console, tabs) and `shader`. `window/` moves under `hud`.
- Two classes are called `StatLines`, in `screens` and in `systems.render`: rename one after what it holds.

Moves only, no other change in the same commit.

## Step 5: slim the hub classes

| Class | Uses | Commits that changed it | What to take out |
|---|---|---|---|
| `screens/GameScreen` | 76 classes | 78 | The list of client systems, to a class that only builds the chain; `tileShown`, to what must follow a changed level |
| `server/Match` | 69 classes | 64 | The list of server systems, likewise; what each client message does (sell, drop, move, unlock, interact), to handlers of their own |

`net/Protocol` is the longest file, but only a list of messages:
leave it.

The order of the systems matters, so each list stays in one place, in one order. Do this step before the next large feature
that touches either class.

## Step 6: split `core` into Gradle modules

Shared, server and client, so that the compiler refuses what `ServerReach` now tests. It needs the server links and the links
between the three parts gone. Decide then whether it is worth it: the tests may be enough.

## Later: circles inside a top package

`Layers` does not see circles between packages inside one top package, such as `systems.combat` and `systems.ability`. Add a
rule for them once step 4 has settled the folders.

## Habits

- One behaviour per commit; moves and renames in commits of their own. The median commit touches 15 Java files, which is hard
  to review.
- A cleanup pass after each step of a feature plan, before the next feature.
- A broken rule becomes a test where it can, not another paragraph in `CLAUDE.md`.
- A class its reader cannot follow is a bug: send it back.
