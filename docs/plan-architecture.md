# Plan: a code structure that stays easy to change (December 2026)

The code grew to 68,000 lines in 17 days. It is in good shape (small classes, 1,526 passing tests), but its packages are
tangled: 89 of 95 lie in one circle of dependencies, so a change in one can spread to any other. This plan takes the
tangle apart in small steps, between features. No rewrite, and the ECS stays.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Figures are from
2026-12-29.

After each step: `gradlew.bat test --parallel` passes, the shrunken files in `client/src/test/resources/architecture` are
part of the commit, and the docs it makes stale are updated. No step changes how the game plays.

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
4. The folders are sorted:
   - The client's half of `entities` is in `looks`, above `render` and below `audio`. `DoorLook` stayed: both sides use it.
   - `systems/render` is split into `world`, `hud` (with `window` under it) and `shader`. Bars, numbers, icons and names
     over heads are in `hud`. `world` and `hud` use `shader`, and nothing else of each other.
   - `StatLines` of `screens` is `BaseStatLines`; the character window's keeps the name.
5. The hub classes are slim. `net/Protocol` is the longest file, but only a list of messages: it stays.
   - `screens/GameScreen`: its systems are listed in `ClientSystems`, its windows and who has the keys and the mouse are in
     `GameWindows`, what the server said of the own hero is in `OwnHero`. What must follow a changed tile asks for it with
     `LevelSync.follow`.
   - `server/Match`: its systems are listed in `MatchSystems`, what client messages do is in `HeroRequests`,
     `SheetRequests` and `CommandRequests`, and its players are found and updated through `Roster`.
6. `core` is split into the Gradle modules `shared`, `server` and `client`: the compiler refuses what `ServerReach` tested,
   which now only looks for libGDX graphics, sound and input. What goes where is in `docs/claude/architecture.md`,
   "Modules".
   - No link had to be cut for it: neither `shared` nor `server` used a class of the client's.
   - `Presets` moved from `launch` to `server`, beside `HeroPreset`, so that the server's tests can use it.
   - `shared` is the largest (512 classes, against 153 and 310), as content names much of the rules.

## The 49 links left

They are harder or matter less. Some may be a wrong order in `Layers` and not wrong code, but putting `net` above `content`
alone gains little: it clears 5 and adds 4. The largest groups are `ItemInstance` and `Loadout` knowing content definitions (13), `physics.Movement` reading
components (4), the terrain and castle definitions naming their generators (5), and `Protocol` used below `net` (4).

The 6 server links are to libGDX and not to the client's classes, so the split did not need them gone. Five are only a
`Color`, a camera or an `Animation` type held by a class both sides use. None is known to draw on the server.

## Decided against

- A Gradle module for `content`. 161 other classes of `shared` both use content and are used by it, directly or through
  others, and part of that is by design (`Layers.TWO_WAY`): perks and effects describe themselves as content does, and
  components hold definitions. Cutting it would make new content harder to add, and guard against no bug.
- Moving `content.level` back up to `level`. It is map data and not definitions, but `components`, `combat`,
  `content.abilities` and `content.terrain` use it: 17 new links to a higher layer.

## Later: circles inside a top package

`Layers` does not see circles between packages inside one top package. There are five:

- `combat`, `combat.spawn` and `combat.strikes`
- `server` and `server.save`
- `server.lock` and `server.route`
- `systems.render.hud` and `systems.render.hud.window`
- `content` and all 18 packages under it

Cut the first four, then add a rule against new ones. `content` needs an exception in it: its definitions name each other.

## Later: classes in too wide a module

The compiler refuses a class that is in too narrow a module, but nothing notices one in too wide a module, such as a class
in `shared` that only the client uses. A test beside `ArchitectureTest` could list them. Exceptions, as they are kept whole
on purpose: `content` and what it names, `net`, `strings` and `combat.perks`.

## Habits

- One behaviour per commit; moves and renames in commits of their own. The median commit touches 15 Java files, which is hard
  to review.
- A cleanup pass after each step of a feature plan, before the next feature.
- A broken rule becomes a test where it can, not another paragraph in `CLAUDE.md`.
- A class its reader cannot follow is a bug: send it back.
