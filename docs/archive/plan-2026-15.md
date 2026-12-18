# Plan: rooms from any source, and cleanup of the route work (December 2026)

A review of the commits from "various changes" (`08410a8`) to "room tuning" (`28e4601`), with `docs/todo.md`. The goal
behind it: a run should mix hand-made rooms with rooms generated from the seed, in any slot, and most of today's rooms
are stand-ins. The previous plan is in `docs/archive/plan-2026-14.md`.

Each step names the model best suited to it:

- **Opus 5.5** (`claude-opus-5-5`): new seams, network protocol, save format, changes many systems depend on.
- **Sonnet 5.5** (`claude-sonnet-5-5`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a
two-client run for anything networked). Each step updates the `docs/claude/*.md` file it makes stale.

## Findings

### Bugs

- **Arriving in a spine room puts heroes on its doors, the main exit among them.** `Place.arrivals(from)` looks for a
  door leading back to `from`; a spine room has none back to the depth before (`MAIN` is one-way) nor to the lobby, so
  it falls back to `Level.arrivals()`, which is every door in marker order. Heroes appear on the main gate and the
  branch doors. This is what todo "the main branch where u came from should show gate" asks for: a spine room needs an
  entrance.
- **A hand-made spine room can strand the party.** `HandMadeRooms` takes any map naming the depth. `DoorPlan` drops
  exits a map has no door for, silently; a map with fewer doors than the depth's exits (up to 1 + `MAX_BRANCHES`)
  loses branches, and one with no `main` door (or too few doors) ends the run there. Nothing checks it, at load or in
  the editor.
- **Saved room state can land on the wrong tiles.** `LevelState` keys kills and opened chests by marker tile, and the
  save does not say how a room was built. Adding a map for a depth changes which map `HandMadeRooms` picks
  (`nextInt(maps.size())`); editing a picked map, or retuning `GeneratedRooms`, changes the layout. Either way a
  restored room applies its kills and chests to other markers, and a chest may be opened a second time.
- **Mobs come back unhurt when the party leaves a room and returns** (todo). Each crossing builds a fresh `Match`;
  `LevelState` keeps only kills, so living mobs respawn at full health on their markers.
- **An away player who died stays dead past the depth.** The spine respawn (`Matches.cross`, `arriveRevived`) only
  reaches players in the match. An away dead player's grave is in a depth that `Party.reached` has forgotten: on
  rejoining it has no grave to be revived at, and waits for the next main exit.

### Duplication

- `DoorSystem` and `ReviveSystem` are one mechanism twice: "hold the button on a thing in reach for N seconds, restart
  on letting go, leaving reach or switching target". `DoorHoldComponent` and `ReviveComponent` have the same fields and
  methods; `HoldField` sends the larger of the two. Each new hold-to-use thing (lever, shrine, shop) would copy it a
  third time.
- `Match.reviveHeld` and `Match.arriveRevived` both clear the grave and vitals, spawn the hero, set a health share, mark
  `lifeChanged` and log.
- The lobby is found by comparing map ids in two places: `Matches.start` (`MapFiles.LOBBY.equals(firstMap)`) and
  `Party.levelState(String)`.

### Smells and debt

- **`ItemLabelComponent` does two jobs**: it makes a thing hoverable (what `ItemHoverSystem` picks, and so what clicks
  and holds act on) and it carries the text drawn. So todo "remove door, chest, grave text popup" cannot be done by
  dropping the label: doors and graves would no longer be hoverable. The name also no longer fits: doors, chests,
  graves and coins carry it, and `ItemHoverSystem` hovers all of them.
- **Removing the door label also removes information** the game relies on: the lobby door's list of awaited players
  (`Txt.DOOR_WAITING`) and the branch door's contents (`Txt.DOOR_BRANCH`, the "informed choice" of the last plan). Each
  needs another way to show it.
- **`Match` holds too many jobs** (~700 lines): the system chain, spawning from markers, the roster, graves and revives,
  sheet messages and handlers.
- **Content is fixed in code where a room builder should choose it**: an `ITEM` marker is always a dull sword and a
  `CHEST` marker always `LootTables.CHEST` (`Match` ctor); `DepthMobs` gives orcs at every depth (its Javadoc says step
  10 moved it to content data, but it did not); `Fight` counts are constants; `RoomOdds` has one field per combination
  (none, fight, loot, both), so a third content (a shop) means editing the record, `ContentOdds` and every tuning.
- **Room placement lives in `Level`**: `Level.depth` makes a geometry class carry where a map goes in a run. Any more
  placement rules (branch rooms, depth ranges, weights, what it holds) would pile in there too.
- **Contents are only true for generated rooms.** `HandMadeRooms` ignores `Route.contents`, while `Place.holds` reads it
  for the branch door's label. Fine while only spine rooms are hand-made; wrong as soon as a branch room can be.
- `RoomLevels.build(room, route, seed)`: `seed` follows from `room` and the game's seed, so a caller can pass a wrong
  one.
- `Place.map` is never read, and `Place` has a constructor only for it.
- `Exit.names` builds a fake `RoomId(1, n, 1)` to get a branch door's name.
- The door hold lives in the `inventory` packages (`DoorSystem`, `DoorHoldComponent`, `HoldStateComponent`); doors are
  no inventory.
- `Belongings` lists every kind of owned thing (pets, totems, projectiles, arrow rains): a new one means editing it.
- The client looks content up in the server's registry (`DoorField` calls `Content.named(id).label()`).
- `door_tunnel.png` and `door_tunnel_right.png` are packed but no `DoorLook` uses them (todo "use tunnel").

## Decisions

- **One seam builds every room: `server/route/RoomCatalog`.** `Matches` asks it for the `Place` of a `RoomId` and knows
  nothing else of how rooms are made. Behind it, an ordered list of `RoomSource`s (hand-made, then generated), each
  answering a `RoomRequest` (room, its exits, its contents, its seed) with a level or nothing. The catalog checks every
  answer (every exit has a door, contents as asked) and falls through to the next source when one does not fit, so a
  bad map costs a hand-made room, never the run.
- **The route stays the one authority on a room's exits and contents.** A hand-made map is picked only where it fits
  them, never the other way round; so what the route says a room holds is true for every room.
- **A built room is pinned.** The catalog says which source built a room (`map:<id>#<hash>` or `generated:<version>`).
  `Party` keeps it beside the room's `LevelState`, and the save keeps it. Rebuilding a room asks that source first;
  if it is gone or changed, the room's state is dropped (and logged) rather than applied to other tiles.
- **Where a hand-made map may go is room data, not level data.** A map file's `room` block (slot: spine, branch or
  any; depth range; weight; what it holds) is read beside the `Level`, which stays geometry and markers.
- **Spine rooms have an entrance.** A new `Exit.Way.ENTRANCE`: a door that never opens, where the party arrives from
  the depth before or the lobby.
- **Doors show only their texture.** No hover text on doors, chests or graves (coins keep theirs). The look says the
  way, and both sides of a passage match:
  - `gate` (`gate.png`): the entrance, the way the party came from.
  - `wooden` (`wooden_door.png`): the main exit, on to the next spine room, and the lobby's door into the run.
  - `tunnel` (`door_tunnel.png`): every door of a side branch, both the spine room's door into it (`BRANCH`) and the
    branch rooms' doors (`BACK`, `ON`, `SHORTCUT`).
  
  So a branch door no longer tells what its first room holds, and the lobby door no longer lists who it waits for in a
  label (the host's leave-behind window still does).
- **Chests stay per player**, as today: one roll per player, seen only by that player, opened once each.
- **A room stays as the party left it.** Every room of the current depth keeps its `Match` while the party is
  elsewhere: mobs where they stood with the health they had, loot on the floor, everything. Only the party's room is
  ticked; the others wait, untouched. Crossing the main exit drops them with the depth. The save keeps each room of
  the depth whole too (living mobs with their places and health, loot on the floor and whose it is, opened chests), so
  a reload finds every room as it was: quitting never resets a fight or brings back anything.
- **Hold-to-use is one server mechanism** with a rule per kind of thing held.

## Steps

1. **Entrance** (Sonnet). Every spine room's exits start with `ENTRANCE`, a door that does not open (`Exit.Way` says
   whether a way opens; `DoorSystem` never opens one that does not). `Place.arrivals`: the doors leading back to
   `from`, else the entrance, else `Level.arrivals`. `GeneratedRooms` places it like any exit; `Exit.names` offers
   `entrance` to the editor. Tests: arriving from a main exit and from the lobby lands on the entrance, never on the
   main exit.
2. **Door looks** (Haiku). `DoorLook.TUNNEL` (`door_tunnel.png`, `door_tunnel_right.png`). Each way names its look as
   decided: `ENTRANCE` gate; `MAIN` wooden (so the lobby's door too); `BRANCH`, `BACK`, `ON`, `SHORTCUT` tunnel.
   `MarkerLooks` in the editor follows the same ways.
3. **Hover targets apart from labels** (Sonnet). Split `ItemLabelComponent` into a hover target (reach, and the hold
   cursor now on `HoldToUseComponent`) that `ItemHoverSystem` picks from, and an optional label (text, rarity) that
   only items and coins carry. Rename `ItemHoverSystem` to what it now does (it hovers props). Doors, chests and graves
   get no label (todo). With it go the branch door's contents: `Place.holds`, `DoorComponent.holds`,
   `EntityState.holds`, `DoorStateComponent.holds` and `label`, `Content.label`, and the `Txt` keys only they used
   (`DOOR_NAME`, `DOOR_WAITING`, `DOOR_BRANCH`, `DOOR_HOLDS_*`, `GRAVE_NAME`; check each for other users). `DoorField`
   keeps sending `waiting`, which the host's leave-behind window reads.
4. **One hold mechanism** (Opus). `HoldSystem` with one `HoldComponent` per hero (target, seconds) and a
   `HoldableComponent` on doors and graves (seconds, reach, a `HoldRule`): `DoorRule` (whole party near, refusal once
   per hold), `GraveRule` (damage restarts). Done holds go to one listener. `HoldField` reads the one component.
   `DoorSystemTest` and `ReviveSystemTest` become tests of `HoldSystem` through the same seam. Move it all out of the
   `inventory` packages.
5. **Rooms stay as left** (Opus). `Matches` keeps a `Match` per `RoomId` of the current depth; `match()` stays the
   party's room, the only one ticked. `cross` moves the party into the kept match of the room, building one only for a
   room not yet entered this session, and drops every kept match when the depth changes (as `Party.reached` drops
   their `LevelState`s). What changes in `Match`: entering a kept match must not respawn anything from markers;
   `leave` already takes each hero's belongings, so nothing of the party stays behind fighting. Items seen only by a
   player who leaves the game and rejoins (new connection) stay hidden from it: the same as today on its own level,
   worth a test. `MatchesTest`: hurt a mob, walk out and back, the same mob is where it was with the health it had; a
   main exit drops the kept matches. `docs/claude/multiplayer.md` ("one match", `Matches`) changes with it.
6. **Rooms saved whole** (Opus). `LevelState` becomes the room's whole state, not only what is gone for good: each
   living mob from a marker (by marker tile, as kills are) with its place and health share; each item and coin pile on
   the floor with its place, its item (in the form `HeroSheetData` already saves items) or amount, and its owner's
   player id, or none for a public one; opened chests as now. Not kept: projectiles, effects, aggro (mobs wake up
   calm); pets and totems leave with their heroes already.
   - Taking it: a kept match writes its world into its `LevelState` when the party leaves it, and every kept match does
     before each save (`Party.toSave` asks `Matches`), on the tick thread as saves are now.
   - Using it: a match built from a `LevelState` that holds such a capture spawns what it says instead of what the
     markers say (killed mobs stay gone, living ones come back where they were).
   - Private loot names its owner by player id, not connection, as a connection cannot be saved:
     `VisibilityComponent.only(connection)` gives way to an owner id that the match turns into the owner's current
     connection. This also shows a rejoining player its own loot again (the gap step 5 notes).
   - Save: `SavedRoom` gets the mobs and floor loot; `GameSave` version 7. `GameSave`'s "not kept: hurt mobs and
     loot lying in a level" and the same lines in `docs/claude/multiplayer.md` go.
   - Tests (`PersistenceTest`, `MatchesTest`): hurt a mob and leave loot on the floor, save, restore: the same mob
     where it was with that health, the loot there and seen only by its owner's id; a killed mob and an opened chest
     stay gone after a reload.
7. **Room catalog** (Opus). `RoomRequest`, `RoomSource`, `RoomCatalog` as decided; `HandMadeRooms` and
   `GeneratedRooms` become sources; `RoomLevels` goes. The fit check uses `DoorPlan` (every exit gets a door; a map
   naming exits must name `main` in a spine room). Pins on `Party` and in the save (`SavedRoom.source`, in the same
   `GameSave` version as step 6 if they ship together, else version 8: an older save is refused). `MatchesTest`: a
   hand-made room with too few doors falls through to a generated one; a save whose pinned map changed drops that
   room's state. A room's whole state (step 6) is tiles and places on its level, so the pin matters more than before.
8. **Room placement data** (Sonnet). `MapFiles` reads each map's `room` block into a `RoomTemplate` (level +
   placement); `Level.depth` goes (an old `"depth": N` reads as a spine slot at depth N). `HandMadeRooms` filters by
   slot, depth range and contents, then picks by weight from the room's seed. The editor panel edits the block in place
   of the depth field.
9. **Content from data** (Sonnet). A `CHEST` marker names its loot table and an `ITEM` marker its item, as `MOB` names
   its pool (defaults: `LootTables.CHEST`, the dull sword, so old maps keep working); `Loot` picks the table by depth.
   `RouteTuning` holds the depth's mob pools (`DepthMobs` goes), fight sizes, and the odds as a weighted list of
   `Contents` instead of `RoomOdds`' four fields.
10. **Split `Match`** (Sonnet). Spawning from markers goes to its own class over `LevelRecorder`; graves and revives to
   another, with one `revive(player, at, healthShare)` for both grave and spine respawns. `Place` carries the level's
   rules (respawn on death, time stopped, statistics thrown away, spent once the run began) in place of the
   `MapFiles.LOBBY` checks in `Matches` and `Party`. Drop `Place.map`. Spine respawn reaches away players too: when
   `Party.reached` forgets a depth, every grave in it goes, and its hero comes back at `Tombstone.RESPAWN_HEALTH` when
   its player next enters.
11. **Small cleanups** (Haiku). `Exit.Way` names a branch door without a fake `RoomId`; `RoomRequest` replaces the
    separate `seed` argument (step 7 may do it); `DepthMobs` comment goes with step 9.

## Open questions

- Should hand-made pieces ever be stamped into generated rooms (a set piece in a generated layout)? Not needed now;
  `GeneratedRooms`' plan of tiles is where it would go.
