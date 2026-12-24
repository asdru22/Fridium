# Architecture

Client/server split, networking, prediction, ECS, system chains and package layout. Read on every task (imported by `CLAUDE.md`).

## Client/server

Server decides all game logic; clients send input and draw. `Main` (libGDX `Game`) switches screens; its `launch/LaunchMode` picks first screen and where game or editor ends (`MenuScreen`, `CreativeMenuScreen`, or quit for playtest). `GameScreen` leaves only through the `launch/GameEnd` it is given ("leave game" in options, lost server, plus the end's own key: `BackToEditor` adds P for games played from creative mode); it never asks `Main` where it came from. Flow: `MenuScreen` (name) -> `HostScreen` (host only: new or saved game) -> `RoomScreen` (hero pick) -> `GameScreen` per level (a `LevelData` during play hands the session to a new `GameScreen`) -> `SummaryScreen` at game over. `client/Session` (client + host's server) passes between them; screen holding it last disposes it.

- `server/GameServer`: hosted in host's process: KryoNet `Server` bound to `127.0.0.1` only, fixed 60 Hz tick on own thread, room messages, the level in play (`server/Matches`: the party's `Match`, the only one ticked; each room of the depth keeps its own while the party is elsewhere). No GL code may run here: server systems must not touch sprites, textures, `Gdx.input` or `Gdx.graphics`. Server code sends only through `net/Outbox` (`toOne`, `toAll`, `connections`; `KryoOutbox` live, test `RecordingOutbox` records), never a KryoNet `Server`, so `Match` and `SnapshotSystem` run in tests (`MatchTest`, `SnapshotSystemTest`). Logs go through `Log` (silent without a libGDX app, as in tests).
- `client/GameClient`: KryoNet `Client`. Host's own game joins through it too.
- Threading: KryoNet threads never touch `World`. Messages queued (`ConcurrentLinkedQueue`), drained on tick/render thread.
- `net/Protocol`: messages (plain classes, public fields, no-arg ctor). Register new ones in `net/Network.register`. TCP only.
- Server entities sent to clients carry `NetKindComponent`; `SnapshotSystem` (last server system) assigns `NetIdComponent`, sends `Snapshot` every tick, `HitEvent`s from `HitsTakenComponent`, `CastResult` to caster. Values that only mirror a component (health, mana, level, lifetime, reach, effects) are `net/sync/StateField`s listed in `StateFields.ALL`: `write` on server, `read` on client in one class; new synced value = `EntityState` field + one class + list entry. Position, facing and per-tick events (attack, death, dash dust) stay in `SnapshotSystem`/`NetSyncSystem`.
- Client `NetSyncSystem` (first client system) keeps replica entity per id (`ReplicaComponent`), built by `ReplicaFactory` with visuals by `NetKind`, interpolates (`SnapshotTimeline`) `Network.INTERPOLATION_DELAY` ticks behind newest snapshot, plays hits/deaths/attacks/dash dust at that drawn tick. Only own hero gets `PlayerComponent`, camera, mouse aim, HUD.
- Own hero predicted: `PredictionSystem` runs walk/jump/gravity on sent inputs (`Input.seq`), rewinds to newest snapshot (`EntityState.inputSeq` = last applied seq), replays unacked inputs (at the dash's velocity for the `EntityState.dashLeft` seconds a dash has left); correction fades as offset. Walk and jump speeds are stats (`Stat.MOVE_SPEED`, `Stat.JUMP_STRENGTH`, base in `HeroDef`): server `MovementStatsSystem` (first in chain) copies them into `WasdMovementComponent`/`JumpComponent` each tick, `MovementField` sends them to the own hero's prediction; `Movement` reads only those components. Walk, jump, gravity, collision live in `physics/Movement`: server calls `steer` (in `PlayerInputSystem`) and `integrate` (in `PhysicsSystem`), prediction calls `step` (same order, dash override between). Change movement only there.

## ECS

Small hand-written ECS in `ecs/`:

- `World` holds entities + systems. `World.update` runs every system in add order. Systems query with `world.each(...)` / `world.eachEntity(...)` over 1-3 component classes; `first`, `find`, `contains` for single lookups.
- `Entity` stores components in `ComponentMap` keyed by class. Use `addComponent(Type.class, instance)`, `getComponent` (returns `Optional`), `getOrAdd`, `hasComponent`, `removeComponent`.
- `World.despawn` deferred until current system finishes: safe while iterating. `World.spawn` adds immediately; abilities spawn entities outside iteration.
- `Component` = marker interface. `GameSystem` has one method, `update(World, float delta)`.

Two system chains, order matters. Server chain in `Match` ctor: player input + AI first, then physics, projectiles, hit reactions, abilities, animation, death, `SnapshotSystem` last. Client chain in `GameScreen` ctor: `NetSyncSystem`, `PointerSystem` (reads mouse once into `ui/Pointer`: window pixels, HUD game pixels, viewport world point; aim, hover, overhead bars, cursor and windows read it, never `Gdx.input.getX/getY`), aim, client input, prediction, animation, hit flash, camera, render systems last. New system: pick right side, place at right spot in chain.

Package layout under `core/src/main/java/io/github/asdru22/fridium/`:

- `components/<area>/` + `systems/<area>/`, matching areas: `ability`, `ai`, `animation` (runs both sides), `camera`, `combat`, `control`/`input`, `hold` (hold the button on a thing to use it: doors, graves), `level` (what came from a map marker), `net`, `physics`, `render`. Top-level `render/` (not a system package) holds client looks shared by components and systems: `Palette`, `TeamLooks`, `RarityLooks`. Systems never call each other's statics; put shared helpers in `combat/`, `entities/`, etc.
- `entities/`: spawn helpers turning content into entities. Server side, no sprites: `Hero.spawn(def)` adds components every player character shares, `Creature.spawn` the body enemies and pets share (`EnemySpawner`, `PetSpawner` add chase, hop, strike, team, loot), `ProjectileSpawner`. Client only: `Dust`, `Sparks`, `DamagePopups`; `CharacterSprites` loads sprites; `ProjectileSprites` draws frames for each `ProjectileLook` (`ArrowLook`, `LightBeamLook`) registered by `ProjectileStyle` (`ProjectileSprites` refuses to load without one per style).
- `physics/Collision`: how actors move through `Level` (footprint, step-up, walls, ground height). `physics/Movement` builds hero movement on it, shared by server and client prediction.
