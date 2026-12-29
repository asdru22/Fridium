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

## Step 3: cut the weak links

One group per commit, the easiest first. The full list is `core/src/test/resources/architecture/layers.txt`; the destinations
here are defaults. Together these groups are 72 of the 127 links.

| Group | Links | What to do |
|---|---|---|
| `PixelKit`, `PixelFont` | 12 | Move from `systems.render` to `render`: `ui` and `render` use them, and they use only `render.Palette` and `Log`. |
| `Txt` | 9 | Generate it in a package of its own low in the order: it uses nothing. `Text` stays. |
| `NetKind`, `PlayerIds`, `HeroClass` | 4 | Move out of `net`, the first two to `components.net`, `HeroClass` to `content.heroes`: they use nothing. |
| `AreaReach` | 4 | Move from `render` to `content`, beside `AreaLook`: it is arithmetic, not drawing. |
| Hold rules | 4 | Move `HoldRule` to `components.hold`, and the door, grave and campfire rules to `entities`. Do `Txt` first. |
| `RoomId` | 2 | Move from `server.route` to `content.route`. It uses `server.save.GameSave`: turn that around first. |
| `Numbers` | 1 | Move from `ui` to `text`: it uses nothing. |
| `Main` | 15 | Give screens and launch modes an interface for switching screens in place of `Main`. `GameEnd` goes below `screens`. |
| Level data | 10 | Settle where `Level`, `level.Marker`, `MarkerKind`, `SpawnPool`, `Column` and `TileChange` belong: below `content`, which they use, or above it. |
| Spawners | 11 | Abilities, artefacts and totems spawn pets, totems, shots and area flashes through `entities`. Let them ask for a spawn through an interface that `entities` implements. |

The other 55 are harder or matter less, such as `ItemInstance` and `Loadout` knowing content definitions and
`physics.Movement` reading components. Look at them again once these groups are gone; some may turn out to be a wrong
order in `Layers` and not wrong code.

Of the 6 server links, five are only a `Color`, a camera or an `Animation` type held by a class both sides use. None is known
to draw on the server.

## Step 4: fix the folders

- **`entities/`** holds server spawners and client drawing side by side. Move the client's half to a package of its own
  (default name `looks`, above `render` and below `audio`), and add it to `ServerReach.CLIENT`: `ArrowLook`,
  `BlockColors`, `CharacterSprites`, `ClientSprites`, `DamagePopups`, `DecoOffsets`, `DecoSprites`, `Dust`, `EffectSparks`,
  `EffectSprites`, `FireballLook`, `InventorySprites`, `LightBeamLook`, `ProjectileLook`, `ProjectileSprites`, `PropSprites`,
  `Sparks`, `SpriteAtlas`, `StoneLook`, `TileSprites`, `UiSprites`, `WorldSound`, `XpDust`. `DoorLook` stays: both sides use it.
- **`systems/render/`** has 66 files, 39 of them no systems. Split it (default) into `world` (the floor, actors, shadows,
  indicators, particles), `hud` (bars, windows, tooltips, minimap, console, tabs) and `shader`. `window/` moves under `hud`.
- Two classes are called `StatLines`, in `screens` and in `systems.render`: rename one after what it holds.

Moves only, no other change in the same commit.

## Step 5: slim the hub classes

| Class | Uses | Commits that changed it | What to take out |
|---|---|---|---|
| `screens/GameScreen` | 76 classes | 78 | The list of client systems, to a class that only builds the chain; `tileShown`, to what must follow a changed level |
| `server/Match` | 69 classes | 64 | The list of server systems, likewise; what each client message does (sell, drop, move, unlock, interact), to handlers of their own |

`Main` (50 classes) gets smaller with its group in step 3. `net/Protocol` is the longest file, but only a list of messages:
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
