# Plan: routes with side branches (December 2026)

An endless run built from depths: each depth has a main room on the **spine**, whose main exit only goes on, and a few
short **side branches** the party may walk into and back out of. The party always travels together. The previous plan
is in `docs/archive/plan-2026-13.md`.

Each step names the model best suited to it:

- **Opus 5.5** (`claude-opus-5-5`): new seams, network protocol, save format, changes many systems depend on.
- **Sonnet 5.5** (`claude-sonnet-5-5`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a
two-client run for anything networked). Each step updates the `docs/claude/*.md` file it makes stale.

## Why this shape

- **Fully linear** is the cheapest, but a run with no choice of route gets dull.
- **Open branching with backtracking** costs the most: in co-op, walking back through cleared rooms is dead time for
  everyone, and every room ever visited must be remembered.
- **A one-way spine with short side branches** gives a real choice (spend time for a reward, or push on), keeps
  backtracking short, and bounds what the game remembers to one depth at a time.

## Decisions

- **The party travels together.** A door opens only when every living hero of the match is near it
  (`Door.GATHER`), and it moves every player of the match, the dead watchers too. No player is ever on a level apart
  from the others. Done first, as step 1.
- **Rooms.** A room is named by its depth, its branch (0 = spine) and its place in the branch (0 = the spine room
  itself). Its seed is `Seeds.of(seed, depth, branch, index)`: the same room is rebuilt the same way on every visit,
  and `LevelState` applies what was done there on top.
- **Spine room.** One per depth. Its main exit is one-way, to the spine room of depth + 1. It also has one door per
  side branch of that depth.
- **Side branch.** 1 to 3 rooms in a row. Every room has a door back toward the spine, and the last room a shortcut
  door straight back to the spine room. Branch rooms are not reward rooms: they are rooms like the spine's, built the
  same way, only off the main way.
- **Room contents.** Every room, spine or branch, rolls what it holds from its seed: a **fight** (mobs from the
  depth's pools), **loot** (a chest, later a shop), **both**, or **none** (an empty room, a breather). The odds may
  differ between spine and branch rooms and by depth (content data, step 10). A door into a branch shows what its
  first room holds, so walking in is an informed choice.
- **Door looks.** The main exit, and the lobby's door into the run, are gates (`sprites/props/gate.png`,
  `gate_right.png`). Every other door (into a branch, back, on, shortcut) is a wooden door
  (`sprites/props/wooden_door.png`, `wooden_door_right.png`). The look follows the exit's way, never a check on it in
  the client: each `Exit.Way` names its look.
- **Forgetting.** Going through the main exit forgets every room of the depth left behind: their `LevelState`s are
  dropped from `Party` and from the save. The save holds the seed, the current depth and the rooms of that depth only,
  however deep the run goes.
- **Rejoining.** A player who comes back joins the party's current room. The lobby's doors still wait for away
  players while the party gathers there; the host may leave one behind.
- **Death and revives.** A dead hero leaves a grave where it fell, and its player watches the others, travelling
  with the party. Two ways back, so dying costs the side branches and extra rooms of a depth, not the run:
  - **Grave revive:** a living teammate holds the button on the grave for 5 seconds without taking damage; any
    damage to the reviver starts the 5 seconds over. The dead hero comes back at its grave with 10% of its max health.
    A grave lasts as long as its room: once the party leaves the depth, it is gone.
  - **Spine respawn:** every dead hero comes back with 30% of its max health when the party arrives in a new spine
    room through a main exit. Walking back into the current spine room from a side branch does not count, or a
    death in a branch would cost nothing.
  - The game is still over once every hero is dead at the same time.
- **Hand-made maps stay.** The lobby, and any map a designer wants at a given depth, are still `maps/*.json`. A depth
  without one is generated.

## Steps

1. **Doors for the whole party** (Opus). Done. `DoorSystem` opens a door only once every living hero is within
   `Door.GATHER` of it, and tells a hero holding it while someone is missing (`Txt.DOOR_GATHER`). The host no longer
   opens the lobby door alone. `Matches.cross` moves everyone in the match; a player who rejoins enters the host's
   match.
2. **One match** (Opus). Done. `Matches` keeps the party's single `Match` (`Matches.match`), replaced at each
   crossing and kept while nobody is connected. `moveWatchers`, `Player.map` and `Player.level` are gone: the
   party's last level is `Party.level` alone (`Party.reached(map)`), and the save no longer keeps one per hero (old
   saves still load, the field is ignored).
3. **Room ids and seeds** (Opus). Done. `server/RoomId(depth, branch, index)` with its saved form
   (`GameSave.SavedRoomId`), and `Seeds.of(seed, depth, branch, index)` (`RoomId.seed`). `Party` keeps `LevelState`s
   by `RoomId`. `GameSave` version 5: the current depth (`depth`) and every room reached (`rooms`, touched or not, as
   a room's seed now depends on its id). Until step 4, `Party.room(map)` makes each hand-made map the spine room it
   was first reached as, else the next depth down; step 4 replaces it.
4. **Route generation** (Opus). Done. `server/route/Route` (with `RoomId`, moved there): from the seed and a depth,
   the branches (count, length, `Reward`) and each room's `Exit`s. Doors carry a `RoomId`; a match's `Place` says where
   each door marker leads (`route/DoorPlan`: a marker naming an `Exit.name`, else exits in marker order). The lobby's
   door leads to `Party.entry`. Rooms are built through `route/RoomLevels`, today the stand-in `PlainRooms`, which
   step 5 replaces. `GameSave` version 6: the party's room instead of a map, graves by room, no map per room.
5. **Room generation** (Sonnet). Done. `Route.contents` rolls each room's `Contents` (`Content.FIGHT`, `Content.LOOT`:
   `Piece`s; odds in `ContentOdds`); `GeneratedRooms` builds every room from its seed; `HandMadeRooms` makes a map
   naming a depth (`Level.depth`, set in the editor) that depth's spine room; the editor offers exit names for doors.
   `route/Reward` and `PlainRooms` are gone.
6. **Forget the depth behind** (Sonnet). Done (`Party.reached`). Crossing the main exit drops the old depth's `LevelState`s and saves.
7. **Grave revive** (Opus). Done. `entities/Tombstone` (`NetKind.GRAVE`, `props/grave`) stands at `Player.grave`
   while the party is in its room (`Match.placeGraves`). `systems/level/ReviveSystem` (tested): holding the button on
   it (`Input.held`, which doors use too) for `Tombstone.REVIVE` (5 s), restarted by damage, letting go or leaving
   reach. `Match.reviveHeld` clears `Player.grave`, despawns the grave and spawns the hero there at 10% of max
   health. Progress is `EntityState.hold` (doors and graves); cursor and bar as for doors.
8. **Spine respawn** (Sonnet). Done. Crossing a main exit brings back every dead player of the party at 30% of max
   health, in the new spine room (`Matches.cross` calls `Match.arriveRevived`; `Tombstone.RESPAWN_HEALTH`).
9. **Door looks and labels** (Sonnet). Done. Doors get more than one appearance:
   - `entities/DoorLook` (a name, and a sprite for each wall side), registered by name like `ProjectileStyle`;
     `gate` (gate.png, gate_right.png) and `wooden` (wooden_door.png, wooden_door_right.png) to start.
     `PropSprites.door(right)` becomes `door(look, right)`, and refuses to load without both sides of every look.
   - `Exit.Way` names its look (`MAIN`: `gate`; the others: `wooden`). The server puts it on the door
     (`DoorComponent.look`, the lobby door's from its exit) and sends it once with the door (`EntityState`, a
     `StateField`); `DoorVisuals` builds the door from it.
   - The editor's `MarkerLooks` draws a door marker with the look of the exit it names (`main`: gate), else wooden.
   - A branch door's hover label says what the branch's first room holds (`Txt` lines per content).
10. **Tuning** (Haiku). Done. `content/route/RouteTunings` holds a `RouteTuning` per depth range (`EARLY` from 1, `MIDDLE` from 3, `DEEP` from 6): branch counts and lengths, and `RoomOdds` for spine and branch rooms. `Route.of` and `ContentOdds.roll` read the depth's tuning; `Route.MAX_BRANCHES` stays the cap.

## Open questions

- Should a branch's contents scale with its length, so a long branch is worth the walk? Not relevant for now.

- Can the party still go back to the spine from a branch's middle room once its reward is taken, or does the
  shortcut close the branch? YES
- Is there a depth where the run ends, or is it endless until everyone dies? Endless until everyone dies
- Does a grave revive need anything besides time, such as a cost in coins, or a limit per depth? No
