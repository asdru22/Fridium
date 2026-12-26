# Plan: a real gameplay loop (December 2026)

Turns the chain of rooms into a loop: explore a big area, earn coins and loot, choose what to spend them on, get
stronger, beat the boss, enter a harder zone. Agreed on 2026-12-26. The previous plan is in
`docs/archive/plan-2026-17.md`.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Every number
is a starting value to tune by playing.

Each step names the model best suited to it:

- **Opus 5.6** (`claude-opus-5-6`): new seams, network protocol, save format, changes many systems depend on.
- **Sonnet 5.6** (`claude-sonnet-5-6`): a feature that follows an existing pattern, touching a handful of files.

After each step: `gradlew.bat core:test` passes, then a game alone and one with two clients. Each step updates the docs
it makes stale, raises `GameSave.VERSION` if it changes the save (older saves are refused, as today) and
`GeneratedRooms.VERSION` if it lays out the same request differently. The game stays playable after every step, so the
work can stop after any of them.

## Findings

- **Coins buy nothing.** They are earned, and items sell for them, but nothing takes them.
- **Enchanting works on the server but nothing offers it.** `Match.enchant` has no caller in play.
- **Depth hardly matters.** It adds kinds of orc up to depth 5 and mobs up to 8 per fight. Mob stats and the chest table
  never change.
- **The big generators are on master but not in the run.** Only `-Dfridium.terrain` uses them. Measured over 40 seeds:

  | | Open land (meadow, forest, hills, rocky) | Castle |
  |---|---|---|
  | Size | 100x100 | up to 107x121 |
  | Mobs | 24 to 34 | 26 to 51, 38 on average |
  | Chests | 5 | 3 to 7 |
  | Heroes start | in the middle | in the first room |
  | Door out | none | in the last room, about 136 tiles' walk |

- **Neither can be a room of the run as it is.** Open land has no doors. The castle has no entrance, so `Place.arrivals`
  would fall back to its only door and put the party at the exit. Neither has doors for side rooms. Both place only plain
  orcs, whatever the depth.
- **Heroes hardly heal.** There is no health regeneration: only the Mending Charm, a Warden's totem, and leech, which
  nobody can get yet.
- **Doors open in the middle of a fight.** `DoorRule` only asks whether the party has gathered.
- **A `Level` cannot change while it is played.** Collapsing pillars need that.
- **Every client is sent every mob** (`SnapshotSystem`), however far. Fine for 8 mobs, unmeasured for 50.
- **The content pool is small**: 14 items and 4 enchantments.

## The design

### The run

- The dungeon is endless and nothing carries over between runs.
- It is made of **zones** of 4 to 6 depths, the length rolled from the game's seed. The last depth of a zone is the
  **campfire room** and then the boss. Each other depth (3 to 5) is one **big area**.
- Big areas are mostly open land early in a zone, and the last one before the campfire room is a castle.
  Default: the others are picked from the seed, never the same terrain twice in a row.
- The first areas are about 60x60 with 15 to 20 mobs, growing to today's sizes. Default: full size from depth 10 on. The
  castle shrinks the same way, by having fewer halls and side rooms.
- The first version has one zone, grass and castles with orcs, which comes again harder. A zone is data (terrains, mob
  groups, boss, maps), so another one is new content, not new code.

### Rooms

- A big area takes the place of the depth's spine room. Off it are 1 to 3 **side rooms**, each a branch of a single room.
- Side rooms are generated as branch rooms are today, 7 to 11 tiles each way. They hold a fight, a chest, both, nothing,
  or now and then an extra NPC. Never a campfire.
- Doors do not say what is behind them.
- Hand-made maps are only for special rooms: the lobby, the campfire room and the boss arena.
- **Locks.** Every door of a side room is shut while a mob of the room lives. In a big area only the main exit is shut,
  until its **guards** are dead, the group of mobs in front of it; the rest of the area is optional. The boss's exit is
  shut until the boss dies.

### NPCs and campfires

- NPCs cannot be hurt, mobs ignore them, and they trade at any time, mid-fight too. Clicking one opens a window; the game
  goes on meanwhile, and walking away closes it.
- A **merchant** is in every 2nd big area and in every campfire room. An **enchanter** is in every 3rd big area. Big
  areas are counted over the whole run, and only they count. Both stand near the main path, never only in a side room.
- **Campfire**: a hero holds the button on it, as on a door, to heal 50% of its own maximum health, once per hero and
  campfire. It does not revive. The only campfires are those of the campfire rooms, one each, right before a boss.

### Trading

- **Stock is shared by the party** and never comes back: 2 items per player plus 1, of the depth's tier. At least one
  suits each hero class in the party.
- An item costs 4 times what it sells for:

  | Common | Rare | Epic | Legendary | Mythic |
  |---|---|---|---|---|
  | 20 | 60 | 160 | 400 | 1000 |

- Selling stays possible anywhere, from the bag.
- For scale: a full-size big area gives about 450 coins per player who sells everything, so about 900 between merchants.

### Enchanting

- Each item shows 3 enchantments it can take, at random levels, high ones rarer. Buying one rolls 3 new ones.
- An item holds up to 3 different enchantments. A higher level of one it already has may be offered and replaces it, also
  once all 3 places are taken. Default: at full price.
- The offers belong to the item: leaving, reloading or asking another enchanter never rolls them again.
- The price is the enchantment's base, 30 to 60 by how strong it is, times 1, 3, 6 or 10 for levels 1 to 4. So 30 to 600.
- 9 enchantments, 5 of them new, some for weapons. An enchantment says which kinds of item can hold it.

### Growth

- Per depth, multiplied each time:

  | | Per depth | Depth 10 | Depth 20 |
  |---|---|---|---|
  | Mob health | +10% | x2.4 | x6.1 |
  | Mob damage | +6% | x1.7 | x3.0 |
  | XP of a mob | +15% | x3.5 | x14 |

- Heroes stop growing at level 30 and mobs never do, so the maximum level decides how far a run can go. Raising it later
  makes runs longer.
- **XP stays split** evenly among everyone who hit the mob. Counting 34 mobs per area and no side rooms, a player alone
  reaches level 30 at about the 24th big area, each of four players at about the 33rd.
- **35 items**, 21 of them new and with placeholder sprites, in three tiers from depths 1, 4 and 8. Items have no level:
  deeper means other, stronger items.

  | | Today | New | Total |
  |---|---|---|---|
  | Weapons, 4 per class | 6 | 10 | 16 |
  | Armor, 3 sets and the leather boots | 4 | 6 | 10 |
  | Artefacts, 3 per tier | 4 | 5 | 9 |

  Default: this split, and a class's fourth weapon being a rare one of the last tier.

### The boss: the Orc Warlord

- A hand-made arena with four stone pillars. He is a large orc; an enlarged brute stands in until he has a sprite.
- **Armor**: hits from the front do little.
- **Charge**, announced: he rushes at a hero. Into a pillar, he is stunned and takes more damage, and the pillar
  collapses. Into a wall, nothing.
- **Wide slam**, announced: pillars are cover from it, so each one spent leaves less.
- **Reinforcements**: he calls orcs.
- With all four pillars gone his armor breaks and he gets faster and angrier, so the fight can always be won.
- He uses everything against a single player too. His health goes by party size, as any mob's.
- Each player gets a chest of the next tier up. Default: the last tier with better odds once there is no next one.

## Rules this changes

`docs/claude/game.md` and `docs/design/principles.md` get these as the steps land:

- Merchant stock is shared: the one exception to "no shared loot to race for". Coins and drops stay per player.
- A door can be shut by a fight, so a side room cannot be fled.
- Branches are one room long, and no spine room is small or hand-made any more, except the campfire room and the boss's.
- Principle 22, "terrain does not move for now": pillars collapse.

## Steps

1. **Big areas in the run** (Opus).
   - `content/route/Zones`: which zone a depth is in, where in it, and which number of big area it is; from the seed and
     depth alone, tested. The campfire room and boss come in steps 7 and 8: until then a zone's last depth is a castle too.
   - A `RoomSource` that answers spine rooms with a big area. `RoomCatalog`, pins and `RoomFit` stay. `GeneratedRooms`
     keeps the side rooms, and stays the fallback for everything. `RouteTunings`: branches of length 1.
   - Doors in big areas: entrance, main exit and one per side room, by `Exit.name`. A door leans on a wall behind it
     toward +f or +g, so on open land each needs a small outcrop of its own. Start and exit go to opposite edges, with
     the paths joining them. The castle gets an entrance in its first room and side doors in its dead ends.
   - Groups of mobs are filled from `MobGroups` by depth in place of the plain orc pool, and sizes come from the depth.
   - Tests over many seeds: every exit has a door, heroes reach every door, mob, chest and NPC place, and the same
     request gives the same level.
   - **Measure with two clients over WebRTC**: snapshot size and tick time with 50 mobs. If it is too much, send each
     client only what is near its hero (`VisibilityComponent` already filters per client).

2. **Locked doors** (Sonnet).
   - `DoorRule` refuses with a text of its own while the door is shut, and clients see that it is.
   - The group nearest the main exit is its guards, told by their markers, so a reload finds the same ones.
   - A mob nobody can reach must never lock the party in. Default: a mob that keeps a door shut and has neither hit nor
     been hit for 20 s goes back to its marker.
   - `/summon`ed mobs lock nothing.

3. **Growth by depth** (Sonnet).
   - One class holds the three rates. `EnemySpawner` takes health, damage and XP factors, health still times
     `PartySize.mobHealth`. Mobs met before a reload come back with the same ones.

4. **Items and tiers** (Sonnet).
   - 21 items, two armor sets, loot tables per tier, for mobs and chests, picked by depth. Placeholder: `MISSING_ITEM`.
   - Rarities of today's items looked at again, as the price now follows from them.

5. **Merchant** (Opus).
   - NPCs: a definition per kind (look, window), a marker, a `NetKind`, a `ContentKind`. The enchanter reuses all of it.
   - Stock is rolled from the room's seed on first arrival and then kept in `LevelState`: the party's size may change on
     a resume, what was bought may not. Buying is decided on the server, first come first served; the window updates for
     everyone, and a full bag or too few coins refuses.
   - The window is an actor on the game's stage, as `DoorWindow` is.

6. **Enchanter** (Opus).
   - `EnchantmentDef` gets the kinds of item it goes on and its base price. 5 new enchantments. Every item must have 3 to
     be offered while it holds none (tested); fewer are shown once fewer are left.
   - Offers are kept with the item, in the bag, on the floor and in the save. They are rolled when an enchanter first
     sees it. Buying saves at once, like opening a chest.

7. **Campfire room and campfires** (Opus).
   - A zone's last depth: the campfire room, whose main exit leads one-way to the boss's room in the same depth (`RoomId`,
     `Route`). Until step 8 that room is a big fight.
   - `RoomPlacement.Slot` becomes campfire and boss in place of spine, branch and any, in the editor too. One map for each. If
     none fits, the generator builds a plain room holding the same.
   - Campfire: a `HoldRule` and a `HoldableComponent`. Who used it is kept per player id in `LevelState`, as opened chests
     are.

8. **Boss** (Opus).
   - A level that changes during play: a message for a changed tile, applied by the server's `Level` and each client's,
     with collision, ground drawing and minimap following. Kept in `LevelState`, and sent to whoever rejoins.
   - The charge and its announcement are the brute's bull rush of `docs/design/multiplayer.md`, not built yet. Build it so
     that the brute can use it. The front armor is what `WalledFront` does, without the link.
   - `MobAbility` is only given with two or more players today; a boss's always is.
   - The Warlord, his arena, his health bar, his chest.

9. **Balance** (with playtests).
   - Length of a zone, the three rates, prices, how often heroes heal, mob counts of the first areas.

## Risks

- **Big parties fall behind.** Four players split the XP of the same number of mobs, so they are several levels below a
  player alone at the same depth, while mob health only goes up by half. The first thing to change is
  `PartySize`: less health, or more mobs for more players, as principle 20 wants.
- **A zone takes too long.** Every run starts with the first one. Its areas can shrink further without touching the rest.
- **Item power ends at depth 8** until there are more tiers. From there only levels and enchantments grow.
- **Little healing.** One campfire per zone, 50%, after all its big areas. If parties without a healer die before the boss, add healing
  before lowering damage.
- **Bags fill up.** A full-size area drops about 20 items per player and the bag holds 40.

## Later

- More zones with their own mobs, loot, terrain and boss, and the order they come in.
- A second boss for the orc zone, and a boss attack that takes more than one hero to answer (principle 20).
- A higher maximum level, and tiers past the third.
- The scout's aimed shot, still open in `docs/design/multiplayer.md`.
