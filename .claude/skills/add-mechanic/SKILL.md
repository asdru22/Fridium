---
name: add-mechanic
description: Where to hook new gameplay behaviour in Fridium that spans several systems, such as a status effect, invisibility, stun, an exploding or homing projectile, a new AI rule, a new synced value or visual. Use before exploring the codebase for any such feature.
---

# Add a mechanic

## Rules

- Start from the hook map. Open only the files in the rows that apply. Do not sweep the codebase or read all of `docs/claude/`.
- Before reading code, list the gameplay decisions the request leaves open (who is affected, what ends it, what allies see, interaction with splash, totems, pets, death, level change) and ask them in one message. Skip if the request settles them.
- Server decides, client draws. Server systems touch no sprites, textures or `Gdx.input`.
- Behaviour goes on the kind (new class plus registry entry), never an `if`/`switch` on id.
- Do not launch the game unless asked. Verify with a test.
- If a row here is wrong or a hook is missing, fix this file.

Paths are relative to `src/main/java/io/github/asdru22/fridium/` of `shared`, `server` or `client`: what decides is in `server`, what draws, sounds or reads input in `client`, what both use in `shared`. New content or a perk that needs a class of `server`: move that class to `shared`, package unchanged.

## Hook map

| Need | Where |
| --- | --- |
| Timed status | Constant in `content/effects/Effects`. `components/combat/EffectsComponent`: `apply` (with an optional power), `extend`, `prolong`, `end`, `resume`. `EffectBuilder.renewed()` when its cause gives it again and again. `systems/combat/EffectSystem` counts down. Synced by `net/sync/EffectsField`, icon included. Text `effect.<id>.name` and `.description`. |
| Status that changes a rule, not a stat | An `EffectDef` holds only stat bonuses. Put the rule on the effect: an `EffectRule` class (`start`/`renew`/`tick`/`end`, fired by `systems/combat/EffectRuleSystem`) added with `EffectDef.builder(id, sprite).rule(...)`, e.g. `combat/effects/Hide`. Never a flag on the def. |
| Who AI and totems can see | `ai/Targeting.refresh` builds the candidate list for chase, strike, totems and ally effects. Hidden foes (`components/ai/HiddenComponent`, given by the `Hide` rule) are skipped in hostile queries only, so allies' effects still reach them. |
| Already locked on | `components/ai/AggroComponent`, `systems/ai/AggroSystem` (keeps and drops targets), `systems/ai/ChaseSystem` (target priority). |
| Hits: immunity, change, block, survive, on dodge, last say on damage (`dealing`, `soaking`), on block, on hit, on kill, on hurt | `combat/HitResolver` (`canHit`, `land`), perks in `combat/Perk` and `combat/perks/`; for a while through `PerksComponent.add`/`remove`. |
| A whole attack: its price, stronger or weaker, made again, what its swing hit | `Perk.attackMana`, `attacking` and `onAttack` (into a `combat/AttackBoost`), `onSwing`. Next attack sooner: `AttackClock.changeWait`. |
| Something on casting an ability | `Perk.onCast`. |
| What a skill leaves on its hero, gone when a Druid resets the tree | `Ability.forgotten`, `AbilityUpgrade.forgotten`, `Perk.takenOff`; what it spawned: `combat/Belongings`. |
| A perk that saves something up | `Perk.tick`, `takenOff`; an effect through `combat/perks/SavedUp`. |
| A perk that counts foes nearby | `components/combat/FoesComponent`, see `combat/perks/Outnumbered`. |
| Damage over time | `HitResolver.wear`, as `systems/combat/BurnSystem` does. |
| Slower time for a mob or projectile | `combat/Pace`, `components/combat/SlowedComponent`, effect rule `combat/effects/SlowTime`. |
| A hit that also does something to foes around the target | A perk adds a `combat/Aftermath` (`combat/aftermaths/`: `Pull`, `Spill`) to the target's `AftermathComponent`; `systems/combat/AftermathSystem` does it. |
| Only hits of the weapon, not abilities or artefacts | `combat/Hit.weapon`, set by `Combat.attack` and `WeaponAttack.roll`; wrap a perk in `combat/perks/WeaponHits`. |
| Shield that takes damage before health | `components/combat/AbsorbComponent`. |
| Player acts (to block or to end a status) | `systems/combat/AttackInputSystem`, `ShootInputSystem`, `systems/input/PlayerInputSystem` (casts), `systems/ability/ArtefactSystem`. |
| Movement: slow, root, dash, knockback | Speed and jump are stats (`systems/physics/MovementStatsSystem`). Anything else in `physics/Movement`, shared with `systems/net/PredictionSystem`. |
| Projectile behaviour | Data in `content/projectiles/ProjectileDef` (`gravity`, `pierce`, `splash`, `sticks`, `bounces`, `jumps`), flight and landing in `systems/combat/ProjectileSystem`, spawn in `combat/spawn/ProjectileSpawner`. |
| Explosion | A `combat/HitArea.blow`, so walls stop it (`docs/claude/combat.md`, "Walls stop blows"). `splash` already exists, but only when a target is hit: ground and wall hits (`reachBlock`) do not splash. |
| Something where a projectile stops | A `combat/ProjectileEnd` in `ProjectileComponent.ends`; a perk adds it to the player's own shot in `Perk.onShot` (not called for repeats). |
| A thing of a hero that its own attacks can strike, but nobody else sees | `components/combat/StruckComponent`, as kegs have (`systems/ability/KegSystem`). |
| Projectile look | `content/projectiles/ProjectileStyle`, an `looks/ProjectileLook` class (`draw`, `launched`, `impact`; the last two also play its sounds), entry in `looks/ProjectileSprites`. |
| Area on the floor, one-off flash | `components/ability/AreaComponent` with `content/AreaLook`, `combat/spawn/AreaFlash`. |
| Enemy or pet attack that is not a plain melee hit | A `combat/StrikeBlow` class in `combat/strikes/` (e.g. `ShotBlow`), passed to `combat/Strike`; run by `systems/combat/StrikeSystem`. |
| Mob ability, only against 2 or more players (a boss's always, and one whose `alone()` is true) | A `content/enemies/MobAbility` class (e.g. `SpearWall`) set with `EnemyBuilder.ability`; its `give` adds the components and perks. Several: `Arsenal.of(...)`. |
| Boss | `EnemyBuilder.boss()`, named by its zones in `content/route/Zones`; made of the parts in `docs/claude/combat.md`, "Bosses". |
| Attack a mob announces on the floor | Lane: `combat/Rush` (`BullRush`), what it does as it ends: a `combat/RushEnd` class. Area with cover: `combat/Slam` (`GroundSlam`). A new kind: a system beside `SlamSystem` that asks `ai/AttackChance`, adds `CommittedComponent` and warns `Network.DRAWN_LATE` longer. |
| Mob calls others | `combat/Reinforcements` (`CallToArms`), `systems/ai/ReinforcementSystem`. |
| Stun of a mob | `Effects.STUNNED`, rule `combat/effects/Stun`. |
| Level changes in play | `level/LevelChanger`; a pillar that may fall: a block with `BreaksWhenCharged`, `level/Pillars`. |
| A block does something when stood on, struck or charged into | a `content/blocks/behaviour/BlockBehaviour`, done by `level/BlockEvents` (`docs/claude/architecture.md`). |
| An area attack of a hero | `HitResolver.strikeBlocks` next to its hits, or vases stand through it. |
| Mob winds up something and must not walk or strike meanwhile | `components/ai/CommittedComponent`, as `systems/combat/RushSystem` does. |
| Announced charge along a line | `combat/Rush` given by `content/enemies/BullRush`; `Rush.endingWith` hears what it ran into. |
| Lane on the floor, as wide as an attack | `systems/render/world/ShadowQueue.lane`. |
| Line on the floor between two points | `systems/render/world/ShadowQueue.link`, `LinkDraw`. |
| Line hanging in the air between two points | A drawable cut by `systems/render/world/LinePieces`: `HookDraw`, `HeldBeamDraw`. Damage along it: `systems/ability/BeamSystem`. |
| New AI behaviour | New system in `systems/ai/`, component in `components/ai/`, ordered in `server/MatchSystems`. |
| New synced value of a prop that is not `live` | Field in `net/Protocol.PropState`, in `PropSender.Told`, a line in `PropSync.update`. |
| New synced value of anything else | Field in `net/Protocol.EntityState`, a `net/sync/StateField` class, entry in `StateFields.ALL`. New classes go in `net/Network.register`. |
| NPC, or a window an NPC opens | `content/npcs/Npcs` and `NpcWindow`, a `server/NpcService` in the map `Match.services` makes (`TradeService`, `EnchantService`, `SmithService`, `DruidService`; players through `server/Customers`), an actor for `systems/render/hud/NpcWindowSystem` in `screens/GameWindows`. Who is in reach: `entities/Npc.visited`. In the run: a `ContentKind`, a `Trader` in `server/route/Content`, a line in `content/route/AreaNpcs` (in every how many areas, and the first), and raise `BigAreas.VERSION`. |
| Enchantments, what an enchanter offers | `content/enchantments/Enchantments`, `items/OfferRoll`, `server/EnchantService`. |
| What raising an item costs | `content/progression/RaisePrice` (`RaisePriceTest` checks it against the coins found per depth). |
| Something that stands in the level (as a chest, a door, a keg) | A constant in `content/props/Props`; `NetKindComponent.of(def, names)` on its server entity. If maps place it, a line in `server/PropSpawners` (the creative mode has it by itself). Drawn with something no other prop has: a `systems/net/PropPart`. Clients are sent it only when it changes (server `systems/net/PropSender`, client `systems/net/PropSync`), unless it is `PropBuilder.live`. |
| New kind of entity that is no prop | `components/net/NetKind`, a `systems/net/ReplicaVisuals` class, entry in `systems/net/ReplicaFactory`. |
| Sprite transparency or tint | `systems/render/world/RenderSystem.queueEntity` builds `SpriteDraw`; alpha comes from `DyingComponent` and `HiddenComponent` (synced by `HiddenField`). Shadow uses the same alpha. Bars and icons are separate: `OverheadBarSystem`, `EffectIconSystem`. |
| Sound | `docs/claude/audio.md`, table "Who plays what": worked out by the client on the kind it belongs to, never sent by the server. |
| Outline, flash | `assets/shaders/sprite.frag`, `systems/render/shader/SpriteShader`. |
| Survives level change or save | `server/save/VitalsData` (effects), `server/save/HeroSheetData`. |
| Dies with the hero | Implement `components/control/ControlComponent`; `DeathSystem` strips it. |

## Order

1. Server rule and its test (`server/src/test/java/io/github/asdru22/fridium/systems/`, `combat/`, `server/MatchTest`).
2. Sync, only if the client cannot already see the state.
3. Client look, plainest version first.
4. The thing that triggers it (ability, item, enemy): use the `add-content` skill.

Server system order is set in `server/MatchSystems`, client order in `screens/ClientSystems`.

## Verify

```powershell
./gradlew -q test --parallel
```
