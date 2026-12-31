# Plan: one distance, one hitbox (December 2026)

Makes every range in the game plain 3D distance and gives every creature one hitbox, as agreed on 2026-12-31. It began
with a hero with 50 jump strength, about 41 tiles up, whom orcs on the ground still hit.

**Finding.** `StrikeSystem` measures an orc's reach with a `Vector2` offset, so height never counts. The same goes for
hero swings, dashes, `Targeting` and most areas. Where height does count, each class has its own number: 1.5 in nine
places, 3 (`Reach.OVER_JUMPS`) for rush and slam, 1 or 2 for using things. A creature has no size of its own either: it
is 0.25 tiles from its middle to its side when it walks, 0.3 when swung at, 0.35 (and 1.5 tall) when shot at, and a
point when an orc strikes it.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Every number is
a starting value to tune by playing.

After each step: `gradlew.bat test --parallel` passes, then a quick look in the game, with two copies for anything
networked. Each step updates the `docs/claude/*.md` files it makes stale. The game stays playable after every step.

| Step | What | Size |
|---|---|---|
| 1 | Hitbox and 3D distance | large |
| 2 | Walls stop blows | medium |
| 3 | Hitbox in tile collision and path finding | large |
| 4 | The cursor is a 3D point | medium |

Do them in this order. Step 2 needs the gap test of step 1. Steps 3 and 4 need only the `Hitbox` of step 1, but step 3
changes what counts as standing somewhere, which step 4's tests rely on.

## Agreed for all steps

**Distance**
- There is one unit, the tile, and it is the same on all three axes. No rule has a height of its own.
- An attack's range runs from the middle of the attacker's body to the nearest point of the target's hitbox.
- An area effect holds its own shape, a sphere or an oval (width and height apart). All of today's are spheres.
- Notice and give-up ranges, projectile flight and using things (chests, items, coins, doors, NPCs) are 3D too.

**Hitbox**
- One upright cylinder per creature: 0.35 tiles from its middle to its side, 1 tall, its feet at the entity's position.
- The same one is used for hits, tile collision and path finding.
- It grows with the size the creature is drawn at: the Warlord (1.7) is about 1.2 wide and 1.7 tall.
- A shot hits if its path touches the cylinder, no more and no less.
- A rush hits as high as the rusher's own body.

**Walls**
- What strikes outward from a point, or flies, is stopped: melee, dashes, rush, slam, explosions, projectiles, beams.
- What only lies there or only has an effect is not: thorns, burning ground, taunts, heals, shields, slows, marks, stuns,
  domes.
- An attack's definition may say otherwise.
- Whatever block stops an arrow stops a blow.

**Cursor**
- The aim is the 3D point of the surface drawn under the cursor. Over a creature it is the middle of its hitbox.
- A swing stays a flat fan around the hero. Only its distance is 3D.

**What this changes for players**, all on purpose:

| Attack | Standing hero | Normal jump (1.35 up) | Double jump (2.7 up) |
|---|---|---|---|
| Orc | hit up to 1.4 tiles away | up to 0.97 | never |
| Brute | 1.5 | 1.12 | never |
| Lancer | 2.0 | 1.76 | never |
| Warlord | 2.35 | 2.29 | up to 1.11 |
| Brute's rush | hit | cleared while over 1 tile up, about 0.3 s | cleared |
| Warlord's rush | hit | hit | cleared while over 1.7 tiles up |
| Warlord's slam | 4.75 | 4.72 | up to 4.34 |

Distances are between the middles of the two bodies, on the floor, with the hero at the top of its jump.

## Step 1: hitbox and 3D distance

Tile collision still uses `Collision.RADIUS` and `HEIGHT` after this step. Walls still stop only what they stop today.

### New classes

All in `shared`, package `physics`, which every rule may use (`Layers.ORDER`).

```java
/** The body of a creature: an upright cylinder, its feet at the entity's position. */
public record Hitbox(float radius, float height) {
    /** Heroes, pets and mobs of normal size. */
    public static final Hitbox ACTOR = new Hitbox(0.35f, 1);

    public Hitbox scaled(float times) { return new Hitbox(radius * times, height * times); }

    /** Where its own attacks are measured from. */
    public Vector3 middle(Vector3 feet) { return new Vector3(feet.x, feet.y, feet.z + height / 2); }

    /** What is between {@code point} and the nearest point of this body standing at {@code feet}. */
    public Gap gap(Vector3 point, Vector3 feet) {
        float floor = Math.max(0, Vector2.dst(point.x, point.y, feet.x, feet.y) - radius);
        float up = Math.max(0, Math.max(feet.z - point.z, point.z - feet.z - height));
        return new Gap(floor, up);
    }

    /** How far along the line, 0 to 1, it enters this body standing at {@code feet}; NaN if it misses. */
    public float entered(Vector3 from, Vector3 to, Vector3 feet) { ... }
}

/** Tiles between a point and a body: along the floor, and up or down. */
public record Gap(float floor, float up) {
    public float length() { return (float) Math.hypot(floor, up); }
}

/** The space an effect reaches around its middle. */
public sealed interface ReachShape permits ReachShape.Sphere, ReachShape.Oval {
    boolean reaches(Gap gap);
    /** Tiles it reaches along the floor: what a circle on the ground shows. */
    float width();
    ReachShape scaled(float times);

    record Sphere(float radius) ...        // gap.length() <= radius
    record Oval(float width, float height) // (floor / width)² + (up / height)² <= 1
}
```

- The two parts of `Gap` can be measured apart, as a cylinder is a disc times a height. So the sphere and the oval tests
  are both exact, with no search for the nearest point.
- `components/physics/HitboxComponent(Hitbox hitbox)` holds it. `HitboxComponent.of(e)` gives that of an entity, `ACTOR` for one
  that says nothing. It is there and not in `Hitbox`, as `physics` may not use `components` (`ArchitectureTest`).
- `entered` clips the line twice, against the cylinder's height and against its circle, and keeps what is in both. A line
  that starts inside enters at 0. A line straight down has no movement on the floor, so it only asks whether it is inside
  the circle.
- The name is `ReachShape` because `audio/Volume` is taken. `AttackShape` stays what it is: the fan of a swing.

`StruckArea` is asked with the body of what is struck, `reaches(Vector3 feet, Hitbox body)`. `StruckArea.around(at, shape)`
replaces `around(at, radius)`, and `StruckArea.HEIGHT` goes. Default: a block counts as a cylinder as wide as its
`BlockShape` and as tall as its top.

### Who gets a hitbox

| Where | Hitbox |
|---|---|
| `entities/Hero.spawn` | `ACTOR` |
| `combat/spawn/Creature.spawn` | `ACTOR`, so pets have it |
| `entities/EnemySpawner` | `ACTOR.scaled(def.scale())`, over that of `Creature` |
| `combat/spawn/TotemSpawner` | `ACTOR` (default) |
| `KegSystem`, where it spawns a keg | `ACTOR` (default) |
| client `ActorVisuals.add` | `ACTOR.scaled(s.scale)` |

The size is already in `EntityState.scale`, so nothing new is sent. The Javadoc of `EnemyDef.scale` says that a mob's size
changes nothing about how it moves and is hit: rewrite it.

### Melee

- `StrikeSystem`: `inReach` becomes `body.gap(middle of the striker, foe's feet).length() <= attack.reach`. `offset` stays
  for the direction only.
- Mob reach numbers drop by the 0.35 of a hero's hitbox, so that fights on flat ground stay as they are:

| Constant | Now | New |
|---|---|---|
| `Enemies.ORC` strike | 1.4 | 1.05 |
| `Enemies.ORC_LANCER` | 2.0 | 1.65 |
| `Enemies.ORC_BRUTE` | 1.5 | 1.15 |
| `Enemies.ORC_SCOUT` (shot) | 5 | 4.65 |
| `Enemies.ORC_WARLORD` | 2.35 | 2.0 |
| `Pets.WOLF` | 1.2 | 0.85 |

- `AttackShape.hits` takes the height too: `hits(Vector2 offset, float up, Vector2 aim, float range, float radius)`.
  - `Arc`: the distance test is `hypot(max(0, dist - radius), up) <= range`. The angle is measured on the floor as now.
  - `Line`: `hypot(max(0, along - radius), up) <= range`, and `across` as now.
  - `outline` does not change.
- `AttackInputSystem`: `TARGET_RADIUS` goes, the radius and `up` come from the target's hitbox. A hero's swing so reaches
  0.05 tiles farther than now (default: leave `Stat.RANGE` alone).
- `FollowUpSystem`: later strikes of a combo check the range again. They ignore it now, on purpose, as the first strike
  pushes its target away. Default: allow for that push, `range + knockback * strikes landed`, or a dagger would lose
  its second strike at the edge of its reach. `FollowUpComponent` keeps the range of the attack; its Javadoc changes.

### Areas

Each holder of a `float radius` that reaches somebody holds a `ReachShape` instead. A circle or dome on the floor is drawn
from `width()`. Descriptions keep showing one number, `width()`, until an oval is used.

Measured from the middle of the body when an actor does it, from the point itself when it happens at a place.

| Class | Today | New |
|---|---|---|
| `Targeting.eachAlly`, `eachHostile` | floor only | take a `ReachShape` |
| `Taunting`, `Taunt`, `TauntFoes`, `Challenge` | floor only | through `Targeting` |
| `HealBurst`, `HealOnCast`, `HealAllies`, `ShieldAllies`, `WeakenFoes`, `GrantEffect`, `EffectTargets`, `SharedVigil`, `Outnumbered` | floor only | through `Targeting` |
| `BastionSystem` (cover, burst), `SanctuarySystem`, `SlowFieldSystem`, `DomeRush` | floor only | `ReachShape` |
| `Landing`, `Passing` | floor only | `ReachShape` |
| `HurtingGroundSystem`, `ThornyGround` | floor only | `ReachShape` |
| `KegSystem` (blast, chain, `STEP_REACH`), `HeavyArrowSystem`, `TrapSystem`, `Ambush`, `Shrapnel` | radius and 1.5 or 1 | `ReachShape` |
| `ProjectileSystem.splash` | radius and own height rule | `ReachShape` |
| `AftermathSystem` (`Spill`, `Pull`) | radius up and down | `ReachShape` |
| `SlamSystem` | 3 up and down | sphere |
| `SpearWallSystem`, `DeepImpact`, `PartingShots`, `ShootNearest` | floor only | gap length |

- `TotemDef.radius`, `TotemBoost.radius` and `TotemAction.reach` become shapes: a stronger totem uses `scaled`.
- Numbers of hero abilities stay as they are, so they reach 0.35 farther than now: whoever touches the circle is in it
  (default).
- `Enemies.ORC_WARLORD`'s `Slam`: trigger 3.25 to 2.9, radius 4.75 to 4.4, for the same reason as his strike.
- `Reach.OVER_JUMPS` and every `HEIGHT` of a reach go. `Launch.HEIGHT`, `HookComponent.HEIGHT`, `ArrowRainSystem.HEIGHT` and
  `HeavyArrowAbility.HEIGHT` stay: they say where something starts, not how far it reaches.

### Rush

`RushSystem.strike` hits whom the rusher's body meets on this tick's step:
- up and down: the two bodies overlap, `target feet < rusher feet + height` and the other way round. `HIT_HEIGHT` and the
  `Reach.clear` that told a jumper from someone on a bridge go: a body one tile tall does not reach a bridge two up.
- along and aside: as now, but measured to the edge of the target's hitbox, not its middle.
- `Rush.HALF_WIDTH` 0.6 to 0.25, the Warlord's `reaching(0.8f)` to 0.45, so the same people are hit.

`begin` measures `distance` in 3D for `nearest` and `length`, so neither a rush nor a slam starts at someone high above.

**Drawing.** The lane (`ShadowQueue.lane`) and the slam (`ShadowQueue.slam`) must go on meaning "feet outside, not hit".
They draw the number plus `Hitbox.ACTOR.radius()`, so they look as they do today (default).

### Projectiles

- `ProjectileSystem.firstPassed` uses `Hitbox.entered(way.from, way.to, feet)`. `HIT_RADIUS` and `HIT_HEIGHT` go. This also
  mends a fault: a shot had no lower limit, so an arrow along the ground hit someone any height above it.
- The same for the block strike in `ProjectileSystem` and for `BeamPath.touches`, whose `RADIUS` and `HEIGHT` go. The beam
  stays as wide as it is, as its 0.35 was the target's width.
- `ProjectileComponent.flown` counts all three axes: `v.v.len()` in place of `Vector2.len`.
- `ProjectileSystem.jump` looks for the nearest target by gap length within `JUMP_REACH`.
- `Launch.AIM_HEIGHT` goes: `straightAt` aims at the middle of the target's hitbox.
- An arrow shot along the ground leaves at 0.6, so a normal jump now clears it. That is meant.

### Mobs choosing whom to go for

- `Targeting.Target` also holds the hitbox. `nearestHostile` compares gap lengths, so an orc below a flying hero prefers one
  it can reach.
- `ChaseSystem.updateChasing` compares the gap length with `aggroRange` and `loseRange`. Default: those numbers stay, so
  mobs notice a hero 0.35 tiles sooner.
- `seek` steers and slows down by the floor distance as now: a mob waits below someone in the air.
- `LeashSystem` in 3D: a pet whose owner is far above is pulled up to them.
- Left on the floor, as they are about walking there: `RoamSystem`, `StuckKeeperSystem.atHome`, `ReinforcementSystem`,
  waypoints and separation in `ChaseSystem`.

### Using things

`Reach.Range(radius, height)` goes, with `Reach.within(a, b, range)`. What is left is `Reach.within(Vector3 a, Vector3 b, float
tiles)`, from feet to feet (default), as a thing has no body. The floor numbers stay: `Props` 1.5, `Item.REACH` 3,
`Door.GATHER` 3, `Npc.KEEP` 2.5, `KeptArrowSystem.WALK` 0.6, `Stat.COIN_PICKUP_RANGE`. `PropBuilder.reach`, `PropDef.reach`,
`HoldableComponent.reach` and the client's `HoverTargetComponent.reach` take one number.

### Tests

- New `HitboxTest`: gaps beside, above, below and at a corner; `entered` across, straight down, starting inside, passing over
  and passing under.
- New `ReachShapeTest`: a sphere; an oval that reaches wide but not high, and the other way round.
- New `HighUpTest` (server), the fault that began this: a hero 40 tiles over an orc is not struck, over a brute not rushed at,
  and not hit by an arrow along the ground. A hero 40 tiles up does not hit the orc either.
- New: each row of the table above, for the orc, the brute and the lancer.
- `ReachTest`: rewritten for one distance.
- `RushSystemTest.nobodyJumpsOverItNotEvenWithASecondJump` and its namesake in `SlamSystemTest` say the opposite of what is
  now agreed. Replace them: a double jump clears a brute's rush; a normal jump clears it at its top; the Warlord's needs the
  double jump; a slam is escaped by a double jump near its edge only.
- `RushSystemTest.someoneOnABridgeItRunsUnderIsNotHit` stays and must pass without the special rule.
- `RushSystemTest.itHopsALedgeInItsWayAndHitsWhoStandsThere`: the step is measured from where the mob stood before it
  hopped, so measure from the higher of the two ends of the step.
- `VaseTest`, `ProjectileHitTest`, `BeamPathTest`, `KegArena`: new signatures, same results.
- `WarlordBalanceTest`: his numbers are tuned to a tenth of a tile. Run it, compare with the table in its Javadoc, and tune
  his strike before anything else. `BossFight` uses `strike.reach` and `slam.radius()` as middle to middle: add 0.35 there.

### Docs

- `game.md`: the rush and slam lines in "Bull rush" and the Warlord ("neither ... can be jumped over"), and the ranges.
- `combat.md`: rush, slam, attacks and blocks, targeting. A new short section, "Distance and hitboxes".
- `CLAUDE.md`, conventions: a range is a `ReachShape` or a gap length, never a floor distance with a height beside it.

## Step 2: walls stop blows

### How a wall is found

`physics/Sight.clear(Ground level, Vector3 from, Vector3 feet, Hitbox body)`: whether a straight line from `from` to the target's
feet, middle or top meets no block. One free line of the three is enough.

- Why three: the middle alone is not enough at a ledge. Between a hero beside a one-block ledge and an orc on it, the line
  from middle to middle touches the very corner of the block. The line to the orc's top is free.
- A full block between two people on the same floor stops all three lines, so neither hits the other. A half block does not.
- It asks `blockTopAt`, as `ProjectileSystem` does, so exactly what stops an arrow stops a blow. `Ground` does not have that
  method: move its signature there from `Level`.
- Points every 0.1 tiles, as `Reach.clear` does now. Lift the feet and lower the top by a hair (`Collision.EPSILON`), or the
  floor itself is in the way.
- Always ask it last, after the gap: it is the dear part.

`Reach.clear` goes. Its users (`SlamSystem`, `PartingShots`) take `Sight`. `Reach.clearFor`, which draws the edge of the slam and
places kegs, moves to `Sight` too and must agree with it: the drawn area may not show floor that is not hit.

### Who asks it

`HitResolver` gets the level: a constructor with a `Ground`, and those without one see no walls, so the 50 or so tests that
make a resolver on open ground stay as they are. `Match` passes its level.

```java
/** Whether an attack from {@code from} gets to {@code target}, standing at {@code feet}. */
public boolean open(Vector3 from, Entity target, Vector3 feet)
```

`combat/HitArea(ReachShape shape, boolean throughWalls)` is what an attack over an area holds. `HitArea.blow(shape)` is stopped by
walls, `HitArea.lying(shape)` is not. The word `throughWalls` is already that of `ProjectileDef`.

| Stopped (`blow`, or asks `open`) | Not stopped (`lying`, or never asks) |
|---|---|
| `StrikeSystem` for blows that land at once | `HurtingGroundSystem`: thorns, burning ground |
| `AttackInputSystem`, `FollowUpSystem` | `Taunting` and all that taunts |
| `Landing`, `Passing` | all heals, shields and effects |
| `RushSystem`, `SlamSystem` | `SanctuarySystem`, `SlowFieldSystem`, Bastion's cover |
| `KegSystem` blast, `Shrapnel`, `HeavyArrowSystem`, `splash`, `Spill` | `Pull`, `Ambush`, `TrapSystem`: no damage |
| `BastionSystem` burst | `KegSystem.light`: one keg sets off the next (default) |

- Projectiles and beams are stopped by the blocks they meet, as now, and never ask.
- `ItemDef`, which a swing takes its shape from, gets `throughWalls` for melee weapons, false for all (default).
- An explosion is asked from its own middle. One against a wall sits a little outside it, or it would be inside the block:
  use the point before the impact, which `ProjectileSystem` has as the end of its `Way`.
- A blow at a block (`strikeBlocks`): the line ends where it enters the tile of that block, or the block would be in its own
  way. So a vase behind a wall stays whole.

### Mobs behind a wall

Without this a mob would stand on the other side of a block and never strike.

- `StrikeSystem` winds up only when `Sight` is clear, for every blow, not only those that `needsSight`. It checks again when
  the blow lands.
- A shot is asked for from where it starts (`Launch.HEIGHT`), so a scout no longer shoots at a wall, and may shoot over a hole
  or up to a ledge it cannot walk to. `StrikeBlow.needsSight` goes, and `StrikeSystem` no longer needs the `NavGrid`.
- `ChaseSystem.seek`: a mob stops at its `stopDistance` only if its blow would get through. `ChaseAIComponent.keepsSight` then
  holds for every mob with a strike. Walking straight still asks `NavGrid.lineOfSight`: that is about its feet.
- If there is no way around, it stands as near as it can, as now.

### Tests

- New `SightTest`: a full block, a half block, a trunk, a vase, a ledge up and down, a bridge between two floors, both bodies
  touching the same wall.
- New `ThroughWallsTest` (server): each row of the table, both columns.
- New: an orc and a hero on both sides of a wall 5 blocks long; the orc walks around it and strikes.
- New: a mob on a ledge one block up and a hero below it can hit each other.
- `SlamSystemTest` and `SlamWarningTest`: the drawn area ends where it stops hitting.
- `ScoutShotTest`: sight of a shot, not of a walker.
- `WarlordBalanceTest` again: his pillars now stop his strike too.

### Docs

`game.md` (walls protect, what goes through), `combat.md` (`Sight`, `HitArea`, strikes and sight).

## Step 3: hitbox in tile collision and path finding

### Collision

`Collision.RADIUS` and `HEIGHT` go. Every method takes a `Hitbox`: `ground`, `highestGround`, `stand`, `lift`, `onGround`, `fits`,
`step`, `headroom`, `slide`, `move`.

The footprint is a circle now, not a square:

- `Ground.floor` and `ceiling` keep their signature. `half` becomes the radius of a circle.
- `TileStack.under` asks whether the circle reaches the square of a shape: the distance from the circle's middle to the
  nearest point of the square is less than the radius. All shapes are around the middle of their tile, so whoever reaches a
  narrow one still reaches the wider ones. The loop over `halves` stays.
- `TileStack` takes for granted that whoever asks is on the tile, so that a shape as wide as the tile is always under them. With
  a circle that is not so for the tile at a corner: the loops in `Collision` go over the square around the circle. So
  `Collision` leaves out each tile the circle does not touch, in one private method that all its loops use. Forgetting it
  in one of them makes invisible corners.
- One that slides along a wall past an outer corner now gets round it a little earlier. That is wanted.

It costs one comparison more for each of the 1 to 4 tiles under a body, and `wide` still answers alone on nearly all of them.

### Who passes its hitbox

- `Movement.Params` gets the hitbox, so the server and the prediction agree without anything new being sent.
  `Movement.integrate`, `PhysicsSystem` and `RushPath` pass it on.
- `Movement.Params.of(e)` may not read `HitboxComponent`: `physics` using `components` is a violation, and the four that
  `Movement` has are only tolerated (`architecture/layers.txt`). Move `Params.of` and `Movement.climb` to a new
  `components/physics/Movers`. The four lines then go from that file on the next test run: commit it.
- `KnockbackComponent.step`, `HopSystem`, `HookSystem`, `HookArc`, `DashSystem`, `AttackChance`, `LevelChanger` (its `occupants` must
  keep the hitbox beside the position), `KegSystem`, `Standing`, `Commands` (`/summon` a Warlord needs room for one).
- Client: `SquishSystem`, `ActorDepth`, `ShadowQueue`, `SwingPreviewSystem`, `LinePieces`.
- Items and coins move with `Collision` as well and have no hitbox. Give them `Hitbox.THING`, 0.25 and 1, which is what they
  have now, or they no longer land where they did.
- `Level.spawns` and what the terrain generator asks use `ACTOR`.
- `HeroDef.COIN_PICKUP_RANGE` is worked out from `Collision.RADIUS`. Keep its value, 0.9 (default). A wider range is a wish of
  its own in `todo.md`.

### Path finding

`NavGrid` works out beforehand where a body of one size fits. It gets a `Hitbox` (`NavGrid.of(level, hitbox)`), and `LINE_RADIUS` and
the `HEIGHT` in `canStep` come from it.

New `ai/NavGrids`: one grid per size, made when first asked for, all told of a changed tile.

```java
public final class NavGrids {
    public NavGrid of(Hitbox hitbox)       // makes it the first time
    public void update(int f, int g)       // tells every grid there is
}
```

- `ChaseSystem`, `RoamSystem` and `StuckKeeperSystem` ask for the grid of the mob they move. `ReinforcementSystem` asks for that of
  whom it calls, not of the caller.
- `LevelChanger` updates `NavGrids`. `Match` makes it.
- In play there are two: that of everyone, and that of the Warlord.

### What fits where

| Gap | Everyone (0.7 wide) | Warlord (1.19 wide, 1.7 tall) |
|---|---|---|
| One tile | fits | does not |
| Between two trunks side by side (0.75) | just fits | does not |
| Two tiles | fits | fits |
| Under a bridge one block up | fits | does not |

- Between two trunks 0.05 is left, less than the margin of `NavGrid.LINE_RADIUS`. A mob then walks from point to point along
  its path, not in a straight line. It works, but test it.
- The Warlord's room (`assets/maps/boss.json`) is open, with four pillars far apart. He starts in the middle.
- A big mob in a generated room would need two-tile ways, which the generators do not promise. None is placed there today.

### Tests

- `CollisionTest`, `FloatingCollisionTest`, `MovementTest`, `AirJumpTest`, `NavGridTest`, `RushPathTest`, `HookSystemTest`: new signatures. Numbers that
  hold 0.25 change to 0.35.
- New in `CollisionTest`: a body slides round an outer corner; it does not touch a tile only the square around it touches; it does
  not pass between two blocks that touch at a corner.
- New: a big body does not enter a one-tile gap or walk under a bridge one block up, and does both of what is two wide.
- New `NavGridsTest`: a path for a normal mob through a one-tile gap and none for a big one; both follow a changed tile.
- `ChaseThroughGapTest`, `ChaseAroundCornersTest`: still pass with the wider body.
- `MovementTest` is what shows that the server and the prediction agree. Add a hero running along trunks and corners.
- `TerrainGeneratorTest` and the castle tests: every room can still be walked from end to end.
- `WarlordBalanceTest` and `WarlordTest`: he turns around pillars more widely, and his rush meets them more often. Measure again.

`GameSave.VERSION`, `BigAreas.VERSION`, `GeneratedRooms.VERSION` and `MapFill.VERSION` stay, unless a generator has to change.

### Docs

`architecture.md` (`physics/Collision`, "Changing level": `NavGrids`), `creative.md` (`TileStack`: a circle, not a square), `combat.md`
(mob AI), `game.md` (big mobs need room).

## Step 4: the cursor is a 3D point

**Finding.** The client sends a point on the floor (`Input.aimF`, `aimG`). The server guesses its height from the highest ground
there (`Collision.highestGround`), so nobody can aim under a bridge, and a creature in the air is aimed at on the ground.

### Client

- `GroundPick.at` fills a `Vector3`: the point where the line of sight first enters a block. It already walks down that line; it
  must give back the last point before the block, so that a point on a side is on the tile in front of it.
- `keepClear` goes, and with it the rule that a side means the floor at its foot. The height is known now, so a spot against a
  wall is no longer taken to be on top of it.
- Trees and barriers are still looked past (`aimedTopAt`), and a vase still gives its middle, now with a height.
- `AimSystem`: over a creature the aim is `middle` of its hitbox. Which creature is under the cursor is still told by its drawn
  body (`FrontmostHover`), taken as large as it is drawn: `Iso.onBody` knows nothing of `scale` today.
- `AimComponent`: `target` becomes a `Vector3`, `ground` goes. `pointAt` still gives a direction along the floor.
- `ClientInputSystem` sends `Input.aimH` too.

### Server

- `Protocol.Input.aimH`, a new `float`. It is no array, so `MessageCodecTest` is content, and `WireVersion` changes by itself.
- `PlayerInputComponent.add` checks it as it does the other two: finite, and within `FARTHEST_AIM`.
- `Ability.cast` and `refuse` take a `Vector3 target`, and so does `ArtefactAction.Use.aim`. Most abilities only read its x and y.

### Shots

`Launch.tilt` has two cases (default), told apart by the server: a point lies on a floor when `level.floorAt(f, g, h)` is its own
height.

- **On a floor:** as now. The arrow passes over that point as high as it would on flat ground, and flies on. Aimed exactly at
  the point it would stick in the grass at the hero's feet and hit nobody behind it.
- **On a side, or a creature:** exactly at the point, with the drop of its gravity made up for:
  `(target.z - start.z) / t + gravity * t / 2`. A bow can so hit someone in the air.

### Abilities

- `ArrowRainAbility.inRange` limits the distance in 3D. What falls from the sky lands on the floor below the point,
  `level.floorAt(f, g, h)`: at the foot of a side, and on the floor under a bridge if that is what one points at.
- `ArrowRainSystem` starts its arrows at `Level.FLOOR_H + HEIGHT`, and rain and heavy arrow put their circle at `FLOOR_H`. All
  three use the height of the landing point instead.
- `HeavyArrowSystem` lands at `Standing.ground`, the highest ground there: take the point's own floor.
- `JudgementAbility.nearestFoe` and `LeapAbility.nearest`: the one with the shortest gap to the 3D point, within `AIM_RADIUS`, whose
  gap to the caster is within `RANGE`. A creature under the cursor has no gap to its own middle, so it always comes first, and
  its id need not be sent.
- `LeapAbility` still leaps along the floor in the same arc. A foe 3 tiles up is not reached: its range says it may be, but
  `Landing` then misses it. Default: leave out whom the leap cannot get up to, more than half a tile higher.
- `HookAbility`, `DashAbility`, `ShootBolt`, `ArtefactSystem`: the direction as now. `HookAbility.NEAREST` in 3D.
- `Commands`: `/summon` puts the mob on the floor below the point.

### Tests

- `GroundPickTest`: `sideOfATowerStaysAtItsFoot` becomes a point on that side, at its height. New: the floor under a bridge, seen
  from the side; the top of the bridge.
- `LaunchTest`: both cases, with and without gravity.
- `PlayerInputComponentTest`: an `aimH` that is no number, and one far off.
- New: an arrow aimed at someone 5 tiles up hits; rain aimed at the side of a tower falls at its foot; rain aimed under a bridge
  has its circle there; Judgement takes the one under the cursor and not one nearer on the floor.

### Docs

`client-ui.md` (aim, `GroundPick`), `combat.md` (shots, abilities), `multiplayer.md` if it names the fields of `Input`, and
`docs/adding-content.md`, which shows `cast(World, Entity caster, Vector2 target)`.

## Risks

- **The Warlord.** All of steps 1 to 3 touch his fight, and a tenth of a tile matters. Measure after each step, not once at the
  end, or it is not clear which one did it.
- **Prediction.** If the client's hitbox differs from the server's, the hero is pulled back at every wall. Both come from
  `Hitbox.ACTOR` through `Movers.of`: never write the number a second time.
- **Cost.** `Sight` for every target of every blow. It is asked last and only for those in reach, so few times a tick. If it shows,
  look at it first with many mobs around one hero.
- **`archive`** compiles with the rest: `ClosingNet`, `Detonation`, `WirePath` and `WireShape` use what changes here.

## Done when

- No `Vector2.dst` is left in `combat`, `ai`, `systems/combat` or `systems/ability` that decides whether somebody is reached, nor a
  constant that is a height for a reach.
- `Collision.RADIUS`, `Collision.HEIGHT`, `Reach.OVER_JUMPS`, `Reach.Range`, `TARGET_RADIUS`, `HIT_RADIUS` and `HIT_HEIGHT` are gone.
- A hero with 50 jump strength is safe in the air from orcs, and orcs from the hero.
- Then this file moves to `docs/archive/plan-ranges.md`.
