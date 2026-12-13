# Core module review

Review of `core/src/main/java/io/github/asdru22/fridium` (about 6.2k lines), done 2026-12-13. Sections 1, 2 and 3 and modules A to E done on 2026-12-13.
All paths below are relative to that package folder. Line numbers are from the review date and may drift.

Tick items off as they are fixed.

## 1. Likely bugs

- [x] **A dead archer can still fire.** `systems/combat/DeathSystem.java:29` removes `MeleeAttackComponent` but not `RangedAttackComponent`. If the archer clicks during the cooldown and then dies, `ranged.queued` stays true and `systems/input/ShootInputSystem.java:63` fires the arrow from the dying body.
  Fix: also remove `RangedAttackComponent` on death, or skip `DyingComponent` entities in `ShootInputSystem`.
- [x] **A dash keeps hitting after death.** `DashComponent` is not removed on death, and `systems/ability/DashSystem.java:42` never checks `DyingComponent`. A warrior killed mid-dash keeps sliding and dealing damage until the dash ends.
  Fix: remove `DashComponent` in `DeathSystem`, or skip dying entities in `DashSystem`.
- [x] **Orc health ignores its stats.** `entities/Orc.java:32` sets `MAX_HEALTH 5` in its stats, but the next line creates `HealthComponent(100)`. Heroes read health from their stats; orcs do not.
  Fix: build the orc's `HealthComponent` from its stats, like `Hero.spawn`, and choose the intended value.
  Done: stats say 100 (the health it actually had), and `HealthComponent` reads it.

## 2. Repeated logic

- [x] **Starting an attack.** Cooldown check, clearing `queued`, setting `timer`, playing ATTACK and turning toward the aim are copied in `systems/input/AttackInputSystem.java:50-63` and `systems/input/ShootInputSystem.java:63-76`. The "turn toward a world direction" part is also in `systems/combat/EnemyAttackSystem.java:76` and `abilities/DashAbility.java:48`.
  Fix: add `FacingComponent.faceWorld(Vector2)` and one shared attack-start helper (see section 5, module C).
- [x] **Reading one stat with a 0 default.** `stats.map(s -> s.value(Stat.X)).orElse(0.0).floatValue()` appears 6 times: `AttackInputSystem`, `ShootInputSystem` (×2), `ArrowRainAbility`, `DashAbility`.
  Fix: add `Combat.stat(Entity, Stat)`.
- [x] **Finding hits, landing them after the loop, then logging.** `AttackInputSystem`, `EnemyAttackSystem`, `ProjectileSystem` and `DashSystem` each have their own `Landing` record and deferred loop, with 3 different log formats. The comment "landing spawns popup entities" is outdated: on the server `Combat.land` only changes components, so hits could land inside the loop.
  Fix: see section 5, module B.
- [x] **Living players, then the nearest one.** `systems/ai/ChaseSystem.java:60` and `systems/combat/EnemyAttackSystem.java:51` each collect living players the same way. `ChaseSystem.nearest` is borrowed by `EnemyAttackSystem`.
  Fix: one targeting helper, e.g. `Targeting.nearestLivingPlayer(world, pos)`.
- [x] **Facing from velocity.** `systems/physics/FacingSystem.java:21` and `systems/net/PredictionSystem.java:117` are identical (`clean`, `EPSILON`, the f−g / f+g projection).
  Fix: one method, e.g. `FacingComponent.Direction.fromWorldVelocity(...)`.
- [x] **Pointing the aim at its target.** `systems/input/AimSystem.java:49` and `systems/input/PlayerInputSystem.java:74` both compute `aim.dir` from the target with the same 0.01 threshold.
  Fix: `AimComponent.pointAt(Vector3 from)`.
- [x] **The isometric projection written out by hand** in `entities/ArrowSprites.java` (`pointingAlong`), `FacingSystem` and `PredictionSystem`.
  Fix: call `Iso` instead.
- [x] **1×1 white pixel texture**, built separately in `HealthBarSystem`, `ParticleSystem`, `PlayerHudSystem` and `RenderSystem`.
  Fix: one shared texture, owned by `Main` next to the batch and atlas.
- [x] **Health-trail animation.** `components/render/HealthBarComponent.java:35` and `PlayerHudSystem.Bar.tick` run the same algorithm, with different `TRAIL_SPEED` (0.8 vs 0.6).
  Fix: one trail class used by both; decide whether the speeds should differ.
  Done: `components/render/Trail`. Speeds kept as they were (0.8 and 0.6); still open whether they should match.
- [x] **Text with a drop shadow, and the screen-space batch setup**, copied in `DamagePopupSystem` and `PlayerHudSystem`.
  Fix: shared helpers.
- [x] **Same colours** (OUTLINE, TRAIL, FILL, SHADOW) defined in `HealthBarSystem`, `PlayerHudSystem` and `DamagePopupSystem`.
  Fix: one palette class.
- [x] **`HealthComponent` and `ManaComponent`** have the same max/current/fraction/set code.
  Fix: one shared "gauge" class they both use.
- [x] **Ring and ellipse texture builders** in `systems/render/RenderSystem.java:319` and `:366` repeat the same pixel loop.
  Fix: `maskTexture(width, PixelMask)`, then `ring` and `ellipse` pass `ringAlpha` / `ellipseAlpha`.
- [x] **`FacingComponent.Direction.values()[b.facing]`** in `systems/net/NetSyncSystem.java:174`, `:186`, `:252`. Each call makes a new array.
  Fix: cache the array in a static field, e.g. `Direction.of(byte)`.
- [x] **"Is the cursor over this sprite" rectangle** is defined twice with different values: `AimSystem` uses 2..14, `HealthBarSystem` uses 3..13. The aim lock and the health-bar hover disagree.
  Fix: one constant.
  Done: `Iso.BODY_*` and `Iso.onBody`, using the aim's 2..14.

## 3. Code smells

- [x] **Systems reach into each other through statics:**
  - `ShootInputSystem.GRAVITY` is used by `ArrowRainSystem`.
  - `ProjectileSystem.spawnArrow` is a spawn helper inside a system; it belongs in `entities/Arrow`, like `Orc`.
  - `ParticleSystem.deathBurst` / `dashTrail` and `DamagePopupSystem.show` are spawn helpers inside render systems.
  - `ClientInputSystem.MESSAGE_SHOWN` is read by `NetSyncSystem`.
- [x] **Misleading packages:**
  - `AttackInputSystem` and `ShootInputSystem` are combat code but live in `systems/input`.
  - `AnimationSystem` lives in `systems/render`, but the server runs it.
- [x] **Workarounds for a missing query:** `Entity[] found = {null}` in `systems/render/PlayerHudSystem.java:74` and the one-element arrays in `AimSystem.java:72` exist because `World` has no `first(...)` method.
  Fix: add `World.first(Class)` (or a small stream query).
- [x] **`World` costs more than it needs to:**
  - Every `each` nests `Optional` lambdas for every entity in every query, every frame.
  - The client's level blocks are entities too, so every query also walks hundreds of blocks.
  - `World.update` uses `removeAll` on an `ArrayList`, which is slow.
  - `systems/combat/ProjectileSystem.java:95` runs `landings.stream().anyMatch` for every target, so arrows cost O(n²).
- [x] **Two classes do too much:**
  - `NetSyncSystem` (277 lines): receiving messages, the clock, interpolation, feeding prediction, building visuals for each entity kind, hit feedback and cast results.
  - `RenderSystem` (473 lines): sorting, shadows, area indicators, building textures and the shader.
- [x] **Stats code:**
  - `StatsComponent.get` returns empty unless a base value is set, while `value` defaults to 0. `Hero.spawn` reads health with `get` and mana with `value`.
  - `printStats` writes to `System.out`.
  - `root()`, `equipment()` and `effects()` look unused.
  - `Equippable.setStats` is a builder with a misleading name.
  - `StatNode.percent` quietly divides by 100.
- [x] **Dead or risky setting:** `Combat.HITSTOP_ENABLED = false` is dead code. If it is ever turned on, `world.freeze` would freeze the whole server for every player.
- [x] **`GameServer.heroes`** keeps an entity after `DeathSystem` despawns it, and there is no respawn path.
- [x] **Stale comments:**
  - `items/Sword.java`: says "a swing every 0.3 s", but `ATTACK_SPEED` 1.2 means one swing every 0.83 s.
  - `items/Spear.java`: says "slower than the Sword", but 2.5 per second is faster.
  - `entities/Orc.java`: says "0.35 s wind-up, within 1 tile", but the code uses 0.3 and 1.4.
- [x] **Broken Javadoc links:**
  - `{@link Health}` and `systems.ManaSystem` in `components/ability/ManaComponent.java`.
  - `systems.FacingSystem` in `components/physics/FacingComponent.java`.
  - `components.Mana` in `stats/Stat.java`.
  - `{@link Projectile}` in `systems/input/ShootInputSystem.java`.
  - `DamagePopup.MERGE_WINDOW` in `items/Sword.java`.

## 4. Fix order

1. Bugs in section 1, stale comments and broken links in section 3. Small, safe.
2. Module A (Movement): removes a sync rule that today lives only in CLAUDE.md.
3. Module B and C (hits, attack start): remove most of the combat duplication.
4. The small helpers in section 2 (stat lookup, facing, aim, pixel texture, palette).
5. Modules D and E, and the `World` query performance.

## 5. Deep modules to build

- [x] **A. `Movement`, shared by the server and client prediction.**
  - Today walk, jump and gravity are split across `PlayerInputSystem`, `PhysicsSystem` and `PredictionSystem.step`.
  - Keeping them in sync depends on a CLAUDE.md note ("change server, change `PredictionSystem.step` too").
  - One `Movement.step(level, pos, vel, input, dt, params)` used by both sides makes them agree by construction, and it can be tested.
- [x] **B. Finding and applying hits.**
  - Melee, dash, projectiles and enemies all walk Health+Transform, skip self, dead and invulnerable targets, test the shape, call `Combat.land` and log.
  - Put that behind something like `Hits.strike(world, attacker, predicate, hit, away, knockback)`.
- [x] **C. Attack start** (cooldown, animation, facing), used by melee, ranged, enemies and dash.
- [x] **D. Replica factory**, pulled out of `NetSyncSystem`: one place that adds the visuals for each `NetKind`.
- [x] **E. Pixel-drawing toolkit:** the shared pixel texture, text with shadow, the screen batch, the palette and the trail bar.

## 6. Tests

`core/src/test` now has `MovementTest` (server and prediction agree; dash override). Still untested: `Collision`, `StatNode`, `AttackShape`, `NavGrid` and `Level.parse` are pure code with no rendering, so they are easy to test.
