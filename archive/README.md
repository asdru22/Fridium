# Archive

Code taken out of the game but worth keeping. It is a Gradle module like the others, so it still compiles and its tests
run with the rest, but nothing depends on it and none of it gets into a jar or a release. It may use `shared`, `server` and
`client`. Classes keep the package they had.

## Tripwire (December 2026)

The archer's old `RLR` ability and its change, Electric Field: the next two shots get an electric wire between them, or the
next three close a triangle that hurts every foe inside. Powder Keg and Minefield took their place
(`docs/archive/plan-2026-22.md` has the plan it was built from).

| What | Where |
|---|---|
| Abilities and their effects | `content/abilities/TripwireAbility`, `TripwireAbilities`, `content/effects/TripwireEffects` |
| Where the shots stop | `combat/effects/TieShots`, `combat/perks/MarkWireEnds`, `components/ability/TripwireComponent` |
| The wire on the server | `systems/ability/WireSystem`, `WirePath`, `WireShape`, `WireTouch`, `components/ability/WireComponent` |
| Skills | `content/abilities/WireUpgrade` and, in `combat/upgrades`, `ClosingNet`, `FeedingCurrent`, `Overload`, `Detonation`, `Accelerator`, `FirstShock` |
| The wire on the client | `net/sync/WireField`, `components/render/WireLineComponent`, `systems/net/WireVisuals`, `systems/render/world/WireDraw` |
| Assets | `assets/`: icon, sounds, texts in both languages; `tools/wire_sounds.py`: the recipes of the sounds |

### What differs from the game's version

Only what tied it to registries and enums of the game was changed:

- `TripwireBonusComponent` stands in for the stats `TRIPWIRE_LENGTH`, `TRIPWIRE_SECONDS` and `TRIPWIRE_POWER`.
- `TripwireAbilities` and `TripwireEffects` hold what `Abilities` and `Effects` registered.
- `WireField` has two static methods and passes the points itself: `Protocol.EntityState` has no field for them.
- `WireSystem` gives a wire no `NetKindComponent`, as there is no `NetKind.WIRE`.
- Colours, sounds and the blue `AreaLook` of Detonation are in the classes that use them.
- `HastenedComponent` is given, but nothing reads it.

### Bringing it back

Move the classes to `shared`, `server` or `client`, undo the changes above, and add again:

1. `Abilities`, `Effects`, three `Stat`s, the nodes in `ArcherSkills`, and the texts.
2. `NetKind.WIRE` with `WireVisuals` in `ReplicaFactory`, `EntityState.wire` (a `float[]`), `WireField` in `StateFields.ALL`.
3. `WireSystem` in `MatchSystems`, right after `KeptArrowSystem`, and wires in `Belongings`.
4. `Pace.of` times `HastenedComponent.pace`.
5. In `RenderSystem`, beside the grappling hook's rope and the lines between linked mobs:

   ```java
   world.each(WireLineComponent.class, wire -> {
       if (wire.closed()) flat.field(wire.corners);
   });
   world.each(WireLineComponent.class, this::addWire);

   private void addWire(WireLineComponent wire) {
       for (int i = 1; i < wire.corners.size(); i++)
           lines.add(over(wire.corners.get(i - 1), WireDraw.HEIGHT), over(wire.corners.get(i), WireDraw.HEIGHT),
               WireDraw.HEIGHT, WireDraw::new, actorDepth);
   }
   ```

6. In `ShadowQueue`, the ground inside a field, with `FIELD_ALPHA` 0.22:

   ```java
   void field(List<Vector3> corners) {
       Vector3 a = corners.get(0), b = corners.get(1), c = corners.get(2);
       float h = Math.max(a.z, Math.max(b.z, c.z)) + Collision.STEP_UP;
       float[] inside = {a.x, a.y, b.x, b.y, c.x, c.y};
       eachTile(Math.min(a.x, Math.min(b.x, c.x)), Math.min(a.y, Math.min(b.y, c.y)),
           Math.max(a.x, Math.max(b.x, c.x)), Math.max(a.y, Math.max(b.y, c.y)), h, (tf, tg, top) -> {
               if (level.solid(tf, tg) || top > h) return;
               var part = TileCut.cut(inside, tf, tg);
               if (part.length > 0) (top > Level.FLOOR_H ? raised : floor).add(
                   new PreviewDraw(part, top, Palette.WIRE_GLOW, FIELD_ALPHA, pieceDepth(tf, tg, top, PREVIEW_BIAS)));
           });
   }
   ```
