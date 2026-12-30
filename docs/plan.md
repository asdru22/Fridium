# Plan: enemy levels, blacksmith, hook, Druid, powder keg (December 2026)

Builds the five items of `docs/todo.md` as agreed on 2026-12-30. Where the two differ, this file wins: the blacksmith
costs 7 times as much, not 9.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Every number is
a starting value to tune by playing.

After each step: `gradlew.bat test --parallel` passes, then a quick look in the game, with two copies for anything
networked. Each step updates the `docs/claude/*.md` files it makes stale, adds its texts to both bundles
(`strings.properties`, `strings_it.properties`) and takes its line out of `docs/todo.md`. The game stays playable after
every step.

| Step | What | Size |
|---|---|---|
| 1 | Enemies show their depth as level | small |
| 2 | Blacksmith rarer and dearer | small |
| 3 | Grappling hook goes anywhere | medium |
| 4 | Druid resets the skill tree | medium |
| 5 | Powder keg replaces Tripwire | large |

The steps do not need each other. The order goes from small to large.

## Before step 1

The last commit (`1e68986`) has test numbers for the plain orc: 950 health and 1 damage. The uncommitted change to
`Enemies.java` puts back 50 and 11. Commit it first, or tests that fight orcs run on the wrong numbers.

## Step 1: enemies show their depth

**Finding.** Stats do grow: each depth multiplies health by 1.1, damage by 1.09 and XP by 1.15 (`MobGrowth`). Only the
number beside the health bar is fixed: `EnemySpawner` takes it from `EnemyDef.level`, which nothing else reads.

**Agreed**
- The number is the depth, the same meaning as an item's level. Every enemy of a room shows the same one, brutes and
  bosses too.
- The growth rates stay as they are.

**How**
- `MobGrowth` gets a `level`: the depth in `atDepth`, 1 in `NONE`, kept by `tougher`. Every way of spawning already passes
  a `MobGrowth`, so reinforcements and `/summon` are right without more work.
- `EnemySpawner` makes the `LevelComponent` from it. `EnemyDef.level` and its builder method go.
- Where there is no depth (playtests, creative mode, the lobby's dummy) the number is 1.

**Tests**
- `MobGrowthTest`: the level at depths 1 and 10, and after `tougher`.
- `MobGrowthInMatchTest`: a mob, a boss and an orc the boss called all have the room's depth as level.
- `CommandsTest`: a summoned enemy shows the depth of the room it is summoned in.

## Step 2: blacksmith

**Agreed**
- He stands only in the campfire room, once per zone. Today he is also in every 2nd big area, about 3 times per zone in all.
- The enchanter stays in every 2nd big area: the 1st, 3rd, 5th and so on.
- Each level costs 7 times today's price: 42 to 70 coins instead of 6 to 10.

**How**
- `AreaNpcs`: take out the blacksmith's row. `RouteTunings.CAMPFIRE_ROOM` and `campfire.json` stay as they are.
- `RaisePrice`: multiply the rounded price of a level by 7, so it is exactly 7 times. Its class comment explains the old 60%
  rule and has to be rewritten.

**What it means for balance**
- Raising all six worn items by one depth takes about 420% of the coins found there, not 60%. Players pick one or two items
  per zone and replace the rest with what they find.
- `FoundGear`, which the boss balance test uses, assumes a weapon and three armor pieces raised right before the boss. That
  now costs about 294 to 455 of the 415 to 766 coins a lone hero has by then: possible only for one who saved up.

**Tests**
- `AreaNpcsTest`: no blacksmith in any big area.
- `RaisePriceTest`: the new prices, and a share of 4.2 in place of 0.6.
- `RouteTest`, `BigAreasTest`, `TraderTest`, `WholeRunTest` and `SmithTest` name the blacksmith: fix those that expect him in
  a big area.
- Measure `WarlordBalanceTest` again with only the weapon raised, armor staying about 1.5 levels behind. Note the result in
  its comment. **Do not change the boss**: show the user the numbers and let them decide.

## Step 3: grappling hook

**Agreed**

| | Now | New |
|---|---|---|
| Lands | only at a wall or raised block | at the cursor, or as far as it reaches |
| Range | 6 tiles | 10 tiles |
| Cooldown | 6 s | 3 s |
| Mana | 20 | 20 |

- A block in the way still catches the hook earlier and pulls the hero up against its side.
- Holes, invisible walls and the map's edge still stop it. The hero now lands just before them.
- Only High Ground (Deadeye) lifts the hero on top of a block, as today.
- Ambush (Trapper) stuns for 1 s instead of 1.5 s, as the hook now pulls on nearly every cast and twice as often.
- Flying Start (Skirmisher) becomes **Parting Shots**: as the hook pulls the hero away, 4 arrows fly at the nearest enemies.

**How**
- `HookComponent` keeps how far to throw, the distance to the cursor and at most the range. `HookPath` gets that instead of
  `HookAbility.RANGE`.
- `HookSystem.pull` also runs for a hook that holds no tile: it pulls to the end of the path, or as near before it as the hero
  has room (`Collision.fits`). It stays a `DashComponent`, so the client predicts it as before.
- A hook that catches the block the hero already stands against still comes back and does nothing.
- Default: with the cursor less than 1 tile away the cast is refused and costs nothing.
- Default: the hero drops if the ground is lower where it lands. Something too high to step on along the way stops the pull
  there, as it does a dash.
- `PartingShots implements HookUpgrade` replaces `FlyingStart` and shoots in `tookOff`. `Effects.FLYING_START`, its icon and
  texts go.
- Default: each of the 4 arrows deals 6 ability damage and reaches enemies within 7 tiles that no block hides. They go to
  different enemies first and then start over. With no enemy near none is shot.
- The skill keeps its place, kind and cost. Its id becomes `parting-shots`, in `PlannedArcher` too.

**Tests** (`HookSystemTest`, `MovementTest`, upgrade tests)
- Lands at a near cursor, at full range for a far one, before a hole and before the map's edge.
- A block in the way catches it, and High Ground still lifts onto it.
- Server and prediction move the hero alike over open ground.
- Parting Shots: 4 arrows, spread over enemies, none without an enemy.

## Step 4: the Druid

**Agreed**
- An NPC in the boss's room, there once the boss is dead, as the chest is.
- Resets the whole skill tree and gives back every point spent. Free, and as often as the player likes.
- Asks for confirmation first.
- Ability cooldowns keep running, so a reset never makes an ability ready sooner.
- Pets, totems and effects from the lost skills disappear.
- Looks like the blacksmith for now.

**How: the NPC**
- `sprites/characters/druid.png`, a copy of `blacksmith.png`. `Npcs.DRUID` with a new `NpcWindow.RESET`,
  `ContentKind.DRUID`, `Content.DRUID` (a `Trader`), and the kind added to `RouteTunings.BOSS_ROOM`.
- An NPC marker in `assets/maps/boss.json`, in the same change: a map counts as a boss room only if it holds all the room
  must. The room built when no map fits needs him too.
- He gets the keepers a boss's chest has (`BossMarkers`). `DoorLockSystem` opens him up when they are dead, a
  `VisibilityComponent` hides him until then, and `VisitSystem` refuses a click on him while hidden. After a reload the boss
  stays dead, so the Druid is there at once.

**How: the reset**
- `Protocol.ResetSkills` (a `FromClient`, registered in `Network`), heard by a new `DruidService`. It does nothing unless
  `Npc.visited` holds, as with the blacksmith.
- `SkillsComponent.reset` empties the unlocked skills and adds their cost to the points. `HeroSheet.resetSkills` calls it and
  brings the body in line:
    - the skills' stats, abilities and `AbilityUpgrade`s go. `StatsComponent` and `AbilitiesComponent` cannot forget any
      today, so each needs a way to
    - their perks go (`Hero.skillsChanged`)
    - health and mana drop to the new maxima, and raising them again gives nothing back (`Hero.maximaChanged`)
    - a hook, charge, beam or guard under way ends, and so do effects an ability gave
- Default: the hero's pets, totems and everything in flight go through `Belongings.despawn`, those of artefacts too. Telling
  them apart needs more code, and a door takes them anyway.
- The client's window has one line of text, the points that come back, and a button that asks once more. With no skill
  unlocked it is off. The skill tab follows from the usual state message.
- The save needs nothing new: it already holds the unlocked skills and the points. Save at once after a reset, as after a
  raised item.

**Tests**
- All points come back, for a tree with a change and a final form too, and another build can be unlocked after it.
- Stats, perks, combos and upgrades are those of a new hero of that level. Cooldowns run on.
- Resetting and buying health skills again never heals.
- Hidden and refused while the boss lives; there after his death and after a reload.
- A message from out of reach, or from a dead hero, does nothing.
- `SpecialMapsTest`: both kinds of boss room hold him.

## Step 5: powder keg

Replaces Tripwire, Electric Field and every skill that builds on them. It is one step, as those skills cannot work without
Tripwire. It can still be built in this order: 5a the plain keg with its tests, next to Tripwire; 5b the skills; 5c take
Tripwire out.

### The ability

**Powder Keg** (`RLR`): puts a keg at the cursor. Hit it to blow it up.

| | Powder Keg | Minefield (the Trapper's change) |
|---|---|---|
| Kegs | 1 | 3, in a triangle around the cursor |
| Placed | up to 3 tiles away | up to 3 tiles away |
| Damage | 35 | 21 each (60%) |
| Reach of the blast | 3 tiles | 2 tiles |
| Goes off | when the Archer hits it | also when an enemy steps on it |
| Vanishes unused after | 10 s | 20 s |
| Standing at once | 1, a new one replaces it | 1 set, 2 with Chain Reaction |
| Mana, cooldown | 25, 8 s | 25, 8 s |

Minefield's kegs wait longer because with 10 s and a cooldown of 8 s two sets would hardly ever stand together.

- The blast hurts enemies only and pushes them away.
- A keg that vanishes or is replaced does not explode.
- Enemies ignore kegs, cannot hurt them and are not blocked by them.
- The damage goes through `Combat.abilityHit`, so it grows with the weapon's level.

**What sets a keg off**

| Yes | No |
|---|---|
| Arrows of the bow | Pets and totems |
| Light Beam, Charged Shot, Eternal Light | Burning and thorny ground |
| Arrow Rain, Rain Shots, Heavy Arrow | Arrows of Nail Bomb |
| Artefacts the Archer fires, such as Storm Orb | Other kegs, without Chain Reaction |
| Parting Shots (default) | Bursts of Pincushion and Shrapnel (default) |
| | Other heroes |

An enemy in front of the keg stops an arrow that does not pierce. Default: the keg uses up an arrow's pierce as an enemy
does, and never shows a damage number.

### The skills

Each keeps the place, kind and cost of the one it replaces, so the rules `ArchetypeRulesTest` checks should still hold.
Preparation, Thorny Ground, Ambush, Blinding Light and Storm Craft stay.

| Old | New | Kind | Effect |
|---|---|---|---|
| `tripwire` | `powder-keg` | ABILITY | See above |
| `long-wire` | `big-barrel` | UPGRADE | Blasts reach 0.75 tiles further |
| `lasting-charge` | `long-throw` | UPGRADE | Kegs can be placed 3 tiles further away, so 6 in all |
| `high-voltage` | `black-powder` | POWER | +20% keg damage |
| `electric-field` | `minefield` | CHANGE | See above |
| `closing-net` | `chain-reaction` | MILESTONE | 2 sets can stand at once. A blast sets off your other kegs in its reach, each hurting 25% more than the one before |
| `feeding-current` | `salvage` | VERSION | Each enemy a keg kills takes 0.5 s off the cooldown, 3 s at most per cast |
| `overload` | `scorched-earth` | VERSION | Each blast leaves burning ground for 3 s |
| `detonation` | `big-bang` | FINAL_FORM | The last keg of a chain of 3 or more reaches twice as far and deals 20% more per keg before it, up to 5 |
| `accelerator` (Skirmisher) | `nail-bomb` | UPGRADE | Each blast throws 8 arrows in all directions, 6 damage each |
| `first-shock` (Deadeye) | `long-shot` | UPGRADE | A keg set off from at least 5 tiles away deals 40% more |

**Rules of a chain**
- Kegs go off one after another, the nearest first, 0.15 s apart (default). So there is always one last keg.
- The 25% adds up: +25%, +50%, +75% and so on. All 6 kegs of two sets deal about 205 to an enemy that every blast reaches,
  before Big Bang and other bonuses.
- A blast sets off kegs within its own reach, Big Barrel included. Big Bang's wider last blast sets off no more.
- Each blast hits by itself: one never shields an enemy from the next.

**Other defaults**
- A keg of a Minefield stands 1.5 tiles from the cursor, goes off when an enemy is within 0.6 tiles, and only from 0.5 s after
  it was placed. A keg without room goes to the nearest free spot toward the middle.
- Scorched Earth deals 4 damage every 0.5 s over the reach of the blast, as Thorny Ground does, and overlapping ground of one
  hero does not add up.
- Long Shot measures from where the Archer stands as the keg is hit. A keg set off by an enemy's step or a chain gets nothing.
- Salvage counts what its own cast's kegs kill, and only for the keg's combo.

### How

- `KegAbility` (Powder Keg and Minefield, as `TripwireAbility` was both), `KegComponent` (owner, hit, reach, time left, cast it
  belongs to, upgrades it was placed with) and `KegUpgrade`, one class per skill in `combat/upgrades/`. `KegSystem` runs time,
  steps, chains and blasts. It goes after `ProjectileSystem`, where `WireSystem` is.
- Kegs have no health and no team, so AI, totems and other heroes' hits pass them by without a rule of their own.
- A general component, such as `StruckComponent`, says that an entity can be struck by its owner's attacks and hears of it.
  `ProjectileSystem` takes such entities in turn with enemies on a projectile's way. `BeamSystem` and `HeavyArrowSystem` tell
  those in their area. None of them knows of kegs.
- A projectile whose `shooter` is a pet or totem never counts, as the shooter must be the owner itself. Nail Bomb's arrows
  carry a mark that they set nothing off.
- `Stat.TRIPWIRE_LENGTH`, `TRIPWIRE_SECONDS` and `TRIPWIRE_POWER` become `KEG_REACH`, `KEG_RANGE` and `KEG_POWER`.
- Salvage has to shorten a cooldown that already runs: check where cooldowns are kept and add that there.
- Network: `NetKind.KEG` replaces `NetKind.WIRE`. `WireField` and `WireVisuals` go. The keg is drawn with
  `missing_entity.png` until its sprite exists. The blast shows as an `AreaFlash`, with a look of its own in `AreaLook`.
- `Belongings` despawns kegs with their owner.
- Default: the blast plays a sound that already exists, as that of an exploding fireball.

**Gone afterwards:** `TripwireAbility`, `WireUpgrade`, `WireComponent`, `TripwireComponent`, `WireSystem`, `WireShape`,
`WireTouch`, `TieShots`, `MarkWireEnds`, `Effects.TRIPWIRE`, `Effects.ELECTRIC_FIELD`, and the upgrades `ClosingNet`,
`FeedingCurrent`, `Overload`, `Detonation`, `Accelerator` and `FirstShock`, with their tests. `HastenedComponent` goes too, and
what `Pace` does with it, as only Accelerator gave it. `Effects.HINDERED` stays: Blinding Light uses it.

**Old saves.** A saved Archer loses the skills that no longer exist and gets back all points not spent on the kept ones
(`HeroSheetData.toStart` does this already). The hero can spend them again.

### Tests

- Placing: at the cursor, no further than the range, and not inside a block. A second keg replaces the first without a blast.
- Every row of "What sets a keg off", both columns.
- The blast hurts each enemy in reach once, no ally, and grows with the weapon's level.
- An enemy in front stops a plain arrow; a piercing one goes through to the keg.
- Minefield: steps set it off, not before 0.5 s. Only that keg goes off without Chain Reaction.
- Chain: order, bonus, both sets, and kegs out of reach stay. Big Bang from 3 kegs on, only for the last.
- Salvage stops at 3 s per cast. Nail Bomb's arrows set no keg off. Long Shot on both sides of 5 tiles.
- `BelongingsTest`: kegs go with their owner.
- `ArchetypeRulesTest` and `HeroStartTest` pass with the new skills. The `trapper` preset builds up to Big Bang.
- `StateFieldsTest` and `WireVersion` follow by themselves.

### Docs

`docs/claude/game.md` (Archer, Trapper, both side skills), `combat.md`, `docs/design/archer.md`,
`docs/design/archer-skill-tree.drawio`, the Archer example in `docs/skill-tree-design.md`, the fixture `PlannedArcher`, and the
comment of `ArcherSkills`, which still points to `docs/plan-archer.md`.

## To watch while playing

- **Placing a keg 3 tiles away with a blast of 3 tiles** means standing at the edge of the blast. It hurts no ally, so this is
  safe, but the enemies are close.
- **Long Shot** needs 5 tiles between hero and keg, more than a plain keg can be placed. The Archer has to step back, use the
  hook or own Long Throw.
- **Arrow Rain on a Minefield** sets off every keg at once without aiming. If that makes the bow pointless here, leave Arrow
  Rain out of the left column.
- **Two sets with Chain Reaction, Big Bang and all bonuses** deal over 300 to one enemy every 8 s at most. Compare that with the
  Skirmisher and the Deadeye at depth 5 and 10.
- **The hook every 3 s** may make the Archer too safe. Raise the cooldown before the mana.

## Sprites still to draw

The keg (now `missing_entity.png`) and the Druid (now the blacksmith's).
