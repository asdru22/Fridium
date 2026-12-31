# Plan: blocks, props and how they are sent (December 2026)

Rebuilds what levels are made of, as agreed on 2026-12-30: blocks get states, shapes and behaviours of their own,
decorations become blocks, and the things standing in a level share one definition and are sent only when they change.
Spikes, a breakable vase and new trees prove that it works.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Every number is
a starting value to tune by playing.

After each step: `gradlew.bat test --parallel` passes, then a quick look in the game, with two copies for anything
networked. Each step updates the `docs/claude/*.md` files it makes stale and adds its texts to both bundles
(`strings.properties`, `strings_it.properties`). The game stays playable after every step.

| Step | What | Size |
|---|---|---|
| 1 (done) | Collision shapes, paths of mobs, rocks and trees | large |
| 2 (done) | Block states for paths and bridges | medium |
| 3 (done) | Decorations become blocks, new map format | medium |
| 4 (done) | Block behaviours: pillars, spikes, vases | large |
| 5 (done) | One definition for all props | large |
| 6 (done) | Props sent only when they change | medium |

Steps 1 to 4 build on each other. Step 5 needs step 3 (the map format), step 6 needs step 5.

## Agreed for all steps

- Written by us, no library.
- Definitions stay Java constants, so a misspelt one does not compile.
- Existing maps still load and are converted as they are read. Saved games may break.
- A definition says what its block or prop does. Callers never ask which one it is.
- `LevelChanger` and `LevelSync` stay the one way a level changes during play.

What must go up when a step changes it: `GameSave.VERSION`, `BigAreas.VERSION`, `GeneratedRooms.VERSION`,
`MapFill.VERSION`. `WireVersion` follows by itself.

## Step 1: shapes, paths, rocks and trees

**Finding.** `BlockDef.solid` on any block makes its whole tile a wall at every height. So a trunk 6 pixels wide closes a
tile, and nobody can jump over a rock. Only `Level` uses `Column`, which works this out.

**Agreed**
- `Column` goes. `TileStack` takes its place: the blocks of a tile, each with a collision shape of its own.
- The shapes: full, half, none, trunk (a quarter of a tile wide, centred) and barrier.
- A barrier blocks from where it sits upward, without end, for actors and projectiles.
- Rocks are normal blocks: heroes jump onto and over them.
- Leaves are normal blocks. Heroes walk under them and may stand on them.
- Two trees side by side leave a gap of 0.75 tiles, and an actor is 0.5 wide, so it fits between.
- Pillars and castle walls are normal blocks with a barrier on top. `castle_wall` goes: it is `wall` under a barrier.
- Mobs follow the same shapes as heroes and go wherever they fit. There is no rule for trees.
- A tree has 1 or 2 trunk blocks and 1 or 2 leaf blocks, picked at random, with random leaf textures.
- Leaves turn see-through while a hero or mob is behind them.
- Changes that add blocks or raise a floor are no longer refused. Who stands there is lifted onto the new block. Only a
  barrier on a tile somebody occupies is still refused, as it would trap them.

**How: shapes**
- `content/blocks/BlockShape`: a box (sides, bottom, top) within the tile, or none. The traits `SOLID` and `SEALED` go.
- `Ground` is asked with a footprint: `floor` and `ceiling` take the point and half width of who asks, 0 for a projectile.
  `solid` and `Level.sealedAt` go, replaced by whether a barrier is there at a height.
- `Collision` stays the one place for actors, so server and prediction still agree.
- A stack of full blocks answers without going over its boxes, as nearly every tile is one.
- To go over, as they ask for `solid`, `sealedAt` or a tile's top: `HookPath`, `BeamPath`, `ProjectileSystem`, `RushPath`,
  `Reach`, `GroundPick`, `ShadowQueue`, `MinimapTexture`, `Level.firstFloor`, `EditorMap.walled`.
- `HookPath` catches a trunk only where the hook meets it. High Ground lifts nobody onto a block under a barrier: the hero
  stays at its side.
- Default: a rock's box is 0.75 blocks high. Its picture is hardly taller than a half block, so a hero on a full block would
  float over it. Over 0.5, so it still takes a jump.
- `Pillars.fall` already takes away all above the brittle block, so the barrier goes too.

**How: mobs**
- `NavGrid` has one point per tile now, which cannot say "beside the trunk". It gets one every half tile.
- A point is open if an actor fits there, asked of `Collision`, and its height is where that actor would stand. The gap
  between two trunks is then a point like any other.
- `lineOfSight` and `roomAt` ask the same shapes in place of whole tiles.
- The goal is the open point nearest to the target, so a hero right beside a trunk is reached.
- `LevelChanger` reads again all points whose footprint touches the changed tile.
- Users to adapt: `ChaseSystem`, `RoamSystem`, `StrikeSystem`, `ReinforcementSystem`, `StuckKeeperSystem`.
- Four times the points make a search dearer. Measure it before and after on a full-size forest with all mobs chasing. If a
  tick gets too long, search coarsely first and finely only near obstacles.

**How: trees**
- `ObstacleDef` gives a stack for a random number generator in place of a fixed one, from the terrain's seed.
- New blocks: `trunk_top` (no roots, above the first trunk block) and `leaves_light` (default name and look).
- `ScatterStep.open` still counts trees as in the way. A tree right beside a rock or a wall leaves no gap.
- See-through is a flag of the block's look. `RenderSystem` gives such a block a lower opacity while an actor drawn behind
  it overlaps it on screen. Default: 40%, fading over 0.15 s.

**How: old maps**
- Reading turns `castle_wall` into `wall`, and puts a barrier on top of each stack that had `castle_wall` or `pillar`.
- `CastlePlan`, `DoorSpot.WALL` and `GeneratedRooms` build the same.

**Tests**
- Collision: between two trunks, not between a trunk and a full block, onto a rock, under leaves, against a barrier over a
  pillar at every height. Server and prediction agree (`MovementTest`).
- Projectiles pass beside a trunk and stop at it, also fast ones.
- `NavGridTest`: a path through the gap between two trunks, none where an actor does not fit, a target beside a trunk.
- `LevelChangerTest`: a block that appears lifts who is there, a barrier on somebody is refused.
- `LevelChangePredictionTest`: the same on the client.
- `TerrainGeneratorTest`: tree heights within 2 to 4, same seed same trees, all land reached.
- `SpecialMapsTest`, `CastleGeneratorTest`, `PillarsTest`, `RushSystemTest`: with barriers on top.

## Step 2: block states

**Finding.** 17 of the 30 blocks are the same two, drawn for each direction, and `Blocks.TURNED` lists by hand which becomes
which as the view turns.

**Agreed**
- A block may have states. 15 paths become `grass_path` with its open edges, 2 bridges become `bridge` with its direction.
- Turning the view turns the state. `TURNED` goes.
- Written as `grass_path[ne]`, `bridge[ns]`.
- In the editor paths connect to their neighbours by themselves, when put down and when taken away.

**How**
- `BlockState`: a block and one of its variants. Each exists once, so states are compared by identity. `TileStack` holds
  states, a block without variants has a single one.
- `Variants`: the names a block has, what each becomes after a quarter turn, and which fits given neighbours. One class per
  kind: `Edges` for paths, `Axis` for bridges. A new directional block picks one.
- The sprite of a state is found by name, as `blocks/grass_path_ne`, so no picture has to be renamed.
- `PathBlocks` goes: `PathsStep` hands its edges to `Edges`.
- Default: a path also connects to a bridge that points at it. A path with no neighbour lies straight, turned as the editor's
  turn key says.
- Only the editor connects. Reading a map never changes what was saved.
- Reading old maps turns `grass_path_ne` into `grass_path[ne]`, `grass_path_cross` into `grass_path[nesw]`, `bridge_we`
  into `bridge[we]`.

**Tests**
- Four quarter turns give back every state. Each state has a sprite.
- The editor: a path put between two others joins them, taking it away parts them, undo brings back all three.
- Every old id reads as its new state.

## Step 3: decorations become blocks

**Finding.** Decorations have a registry, a grid, a sprite class, an editor tool and rows in the map file of their own, for
what is a block nobody bumps into.

**Agreed**
- Decorations are blocks with no shape and no height, on top of their stack.
- Maps keep one character per tile, pointing into the map's own list of tiles. The second grid goes.
- No ids fixed for all maps. They would be longer, and their numbering could never change.

**How**
- `DecoDef`, `Decos`, `DecoSprites`, `DecoTool`, `Level.deco` and `TileChange.deco` go. `TileChanged.deco` too.
- The decoration `grass` has the same id as the block `grass`. It becomes `tall_grass`. `shrub` and `bush` keep theirs.
- `DecoOffsets` stays, asked for by a flag of the block's look.
- A block without height caps its stack and needs a block under it.
- `highestDrawn` must skip them, as the minimap's colours and `LandMask` ask it for the ground.
- A tile is written as `grass tall_grass`. `LevelFormat` reads `decos` and `decoRows` of old maps and puts them on top.
- The maps in `assets/maps` are saved again in the new format. Old files of players' own maps are only converted in memory
  until they save them.
- More different tiles in one map may take it past 62, and then `CellCodec` writes two characters. That is no longer than
  the two grids of now.

**Tests**
- `LevelFormatTest`: old maps with decorations and with number arrays read as before; written and read again they are the same.
- Every map in `assets/maps` is no larger than before.
- Actors, projectiles and paths ignore them.

## Step 4: behaviours, spikes and vases

**Agreed**
- A block is composed of small behaviours. There are no subclasses per block. They run on the server only.
- They may hear: stood on, hit by an attack, charged into, used.
- `BRITTLE` becomes "breaks when charged into".
- **Spikes** are down 2 s and up 1 s, all in step, and hurt heroes and mobs alike. Mobs do not avoid them. Both sides work
  out from the server's tick whether they are up, so nothing is sent.
- **The vase** is a normal block, as big as a hero. Any attack of a hero breaks it, each player gets a small pile of coins, and it stays broken
  for the rest of the run.
- Generated castles get both: vases along the walls of rooms, spikes in side rooms and never across the main way. Open land
  gets neither. The editor offers both everywhere.

**How**
- `content/blocks/behaviour/`: one small interface per thing heard (`StoodOn`, `Struck`, `Charged`, `Used`), each handed a
  `BlockContext` with the world, the tile, the `LevelChanger` and what the server does for it, such as dropping coins. The
  server implements it, so `shared` learns nothing of loot.
- `Used` waits until something needs it: no block does yet. The interface comes with the first that does.
- `systems/level/StandingSystem` (server) tells the block under each living actor's feet. It goes after `PhysicsSystem`.
- `Crash` asks the block for `Charged`, and stuns if it broke. `Pillars` finds pillars by that behaviour.
- Attacks reach blocks at the two places that strike kegs: `StruckThings` for those that hit an area, `ProjectileSystem` for
  projectiles. Beams and heavy arrows need a look of their own. Only a hero's own attacks count, those of pets and totems do
  not (default, as for kegs).
- `BlockLook` may depend on the tick. The client passes the tick it draws.
- Remote players see spikes a little late. So they hurt only from `Network.DRAWN_LATE` after they rise, and nobody is hurt
  by spikes still drawn as down.
- Default: spikes hurt for 10% of the victim's maximum health, once each time they are up. They have no shape. The hit
  belongs to nobody, so `HitResolver` must take one without an owner. A mob they kill gives loot and XP as always.
- Default: a vase holds 1 to 3 coins per player, less than a plain orc (1 to 4), rolled through `LootDrops.coinsFor`.
- Default: 1 to 3 vases per side room, up to 2 per hall. Spikes in a third of the side rooms, in patches of 3 to 6 tiles.
- `CastleHoldings` places both after doors, chests, NPCs and camps, and off the ways in. A room must stay passable without
  stepping on spikes.
- A broken vase is a tile change, which `LevelState` already keeps and saves.

**As built**
- `BlockContext` offers what a behaviour may do (break, drop coins, hurt) rather than the world and the `LevelChanger`, as
  `content` may not use `level`. `level/BlockEvents` does it.
- `CastleFittings`, a class of its own, places vases and spikes, after `CastleHoldings`.
- The vase is as big as a hero, not a whole block (`BlockShape.JAR`): one walks past it on its tile. Pointing at it aims at
  the middle of its tile (`GroundPick`), as shots would go by it otherwise.

**Tests**
- Each behaviour alone, on a level of a few tiles. A block with two of them does both.
- Spikes: hurt a hero and a mob, once per rise, not while down, not in the first moments. Server and client agree on when.
- Vase: broken by a sword, an arrow, an ability and a beam, not by a mob. Each player gets coins. Still broken after leaving
  the room and after loading the save, and gives nothing twice.
- `CastleGeneratorTest`: no spikes on the main way, every tile reached without them.
- The Warlord's fight plays as before (`WarlordTest`, `RushSystemTest`).

## Step 5: props

**Finding.** A new thing to place on a map needs a line or a class in about seven places: `MarkerKind`, `MarkerSpawner`,
`NetKind`, its visuals, `ReplicaFactory`, `PropSprites` and `MarkerLooks`.

**Agreed**
- Props stay entities and share a registry of `PropDef`s: chest, door, campfire, NPC, grave, keg and totem.
- Items and coins stay loot. Heroes and mobs stay markers.
- A map places props by id. `MarkerKind` keeps hero, mob and item.

**How**
- `content/props/PropDef`: id, sprites and frame time, shadow, how near one must be, seconds to hold, mark on the minimap,
  sounds as it comes and goes, whether it turns, and what a placed one names (loot table, exit, NPC), taken over from
  `MarkerKind.Ref`.
- `NetKind` gets one constant, `PROP`, for the seven. `look` names the `PropDef`.
- `PropVisuals` (client) builds any of them from the definition. What only one has is an extra part, looked up by
  definition: the door's two sides and lock, the grave's beam, the campfire's ashes, the totem's bar and area.
- What a prop does stays in its systems (`ChestSystem`, `HoldSystem`, `VisitSystem`, `KegSystem`, `TotemSystem`). Only how
  it is defined, placed, drawn and sent is shared.
- `MarkerSpawner` asks a spawner registered per placeable prop, in place of one loop per kind.
- Maps get a `props` list beside `markers`: `{ "prop": "chest", "f": 3, "g": 21, "table": "chest" }`. Chest, door, campfire
  and NPC markers of old maps read as props.
- `Marker` and a placed prop share what `LevelState` keys on: the tile and what it names. What was opened or used is still
  found.
- The editor has one `PropTool`. Its pictures come from the definition, and `MarkerLooks` keeps hero, mob and item.
- To go over, as they ask for a `MarkerKind` that goes: `Place`, `RoomFit`, `Trader`, `Rest`, `Loot`, `Piece`, `MapFill`,
  `AreaPlaces`, `DoorSpot`, `CastleGenerator`, `Level.parse`.

**As built**
- `MarkerKind.Ref` is `content/level/Ref`, as props name things too. What a map places is a `Placed`: a `Marker` or a
  `PlacedProp`, one per tile. Only props turn.
- `EntityState` got `names`, what a prop names (an NPC's id, a door's look, a player for a grave), as `look` names the
  `PropDef`.
- What a prop is drawn as is a `PropLook`, asked with what it names, so an NPC, a totem, a door and a campfire need no
  sprite code of their own. What is left are five small `PropPart`s, the NPC's name among them.
- The minimap's dots are no enum any more: a prop's colour is in its definition.
- `Door`, `Chest`, `Campfire`, `Npc` and `Tombstone` and the hold rules moved to `server`, as clients no longer read their
  reach from them.
- No version was raised: rooms are laid out as before.

**Tests**
- Every `PropDef` has its sprites, and every placeable one a spawner and a tool.
- Old maps give the same chests, doors, NPCs and campfires, turned the same way.
- `ContentTest`, `LockedDoorsTest`, `CampfireTest`, `DruidTest`, `MerchantTest`, `PersistenceTest` pass with props.

## Step 6: sending props

**Finding.** Each chest is sent whole, with the 60 or so fields of a hero, every 2 ticks for as long as it stands.

**Agreed**
- Chests, doors, campfires, NPCs, graves and kegs are sent once, and again only when something about them changes.
- Totems stay in snapshots: their health drains all the time.
- Heroes, mobs, projectiles and loot stay as they are.

**How**
- `Protocol.PropState` (network id, definition, what it names, position, facing, and what changes: who a door waits for,
  whether it is shut, its area) and `Protocol.PropGone`. Both reliable and in order, stamped with their tick, registered in
  `Network`.
- `PropSync` (server) runs beside `SnapshotSystem` and shares its ids, as holding and visiting name a thing by its id. It
  remembers what each client was told last and sends the difference. A chest one player opened is gone for that player only,
  as `VisibilityComponent` says now.
- `LevelData` is followed by all props the client may see, also for a player who comes back.
- `PropSync` (client) shows a change when the tick it happened on is drawn, as `LevelSync` does. `NetSyncSystem` must not
  take away a replica only because no snapshot holds it.
- The door's fields leave `EntityState`: `waiting`, `shut` and their `StateField`s, once nothing else uses them.
- A prop put down on a lower floor (`LevelChanger`) is a change like any other.

**As built**
- The server's half is `PropSender`, as the modules share one package tree and may not both have a `PropSync`.
  `SnapshotSystem` runs it, so ids and ticks are the same.
- What goes in snapshots is said by the definition: `PropDef.live`, which only the totem is.
- `PropState.standing` marks what stood there before the client came: shown at once and in silence, whichever of it and
  the first snapshot arrives first.
- `DoorComponent` moved to `server` and `DoorStateComponent` to `client`, as nothing of `shared` reads them any more.

**Tests**
- Nothing is sent for a chest that nothing happens to. A door that locks is sent once.
- A chest opened by one player goes for that player and stays for the others.
- A player who comes back sees every prop. Each sound is heard once, and none as the level starts.
- `MessageCodecTest`, `WireVersionTest`, `SnapshotSystemTest`, `BossCrossingTest` with the new messages.
- Two copies: doors, chests, graves and kegs.

## Known risks

- **Four times the path points** is the likeliest thing to cost frame time. Measure it in step 1, not at the end.
- **Trees are weaker cover** than before: arrows pass beside trunks, and heroes slip through groves. Mobs do too, so it is no
  escape.
- **Mobs get over rocks**: every enemy hops a full block. Rocky land gets more open for both sides.
- **Hidden fights**: if see-through leaves are not enough under 4 block trees, lower the trees first.
- **Closing tiles** are allowed but unused. The first real one, such as a gate, needs a look at what is not there to be
  seen: a grave whose player is away, or a door the party comes in by.

## Sprites to draw

First versions are drawn along with their step, 16x17 pixels like the other blocks, to be replaced at will.

- Step 1: `blocks/trunk_top`, `blocks/leaves_light`
- Step 4: `blocks/spikes_up`, `blocks/spikes_down`, `blocks/vase`

## When all is done

- Take the tile line out of `docs/todo.md`, and move this file to `docs/archive/`.
- `docs/claude/architecture.md` ("Changing level"), `content.md`, `creative.md`, `client-ui.md` and `docs/adding-content.md`
  tell how to add a block, a behaviour and a prop. The `add-content` skill too.
