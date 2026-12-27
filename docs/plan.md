# Plan: balance after the first full playthrough (December 2026)

Step 9, "Balance", of the previous plan (`docs/archive/plan-2026-18.md`), whose steps 1 to 8 are built. Agreed on
2026-12-27, after playing the loop. Every number is a starting value to tune by playing.

After each step: `gradlew.bat core:test` passes and the docs it makes stale are updated. The game stays playable after
every step. A step that changes the save raises `GameSave.VERSION`; one that lays out the same room differently raises
`BigAreas.VERSION` or `GeneratedRooms.VERSION`.

## What playing showed

- Mobs and the boss are no threat: heroes only came close to dying without a healing artefact.
- Items drop far too often: about 11 per player in a big area at depth 1.
- Big areas take too long to explore, and open land gives no sense of direction.
- Castle rooms are ringed by solid walls, on the camera's side too.
- The merchant and the enchanter come too seldom.
- Enchantments hardly differ between kinds of item, and artefacts should not hold any.

## The design

### Loot and prices

- 3 to 4 items per player in a big area at depth 1: every big area, castles included, has 2 chests of one item each, and
  a mob drops something 8% of the time. Chests of side rooms come on top. A boss's chest keeps its two items, or three
  past the last tier.
- Drops still ignore the hero's class. More variety comes later, with the real items.
- An item costs 40% less at the merchant, 2.4 times what it sells for. Enchantments cost half. Coins from mobs and what
  items sell for stay as they are.
- The merchant is in every big area, the enchanter in every 2nd.

### Enchantments

- Artefacts hold none. Armor pieces share none with each other, and each kind of weapon has one of its own beside those
  every weapon shares. New ones are in bold.

  | Item | Enchantments |
  |---|---|
  | Every weapon | leech, ambush, finisher |
  | Sword | **riposte** |
  | Spear | **skewer** |
  | Daggers | **backstab** |
  | Bow | **gravity** |
  | Staff | **overkill** |
  | Helmet | siphon, **clarity**, **focus** |
  | Chestplate | protection or thorns, growth, last stand |
  | Boots | getaway, **swiftness**, **evasion** |

- | New | Per level | Levels |
  |---|---|---|
  | Riposte | the next hit within 3 s of being hurt does 20% more | 4 |
  | Skewer | 15% more damage to foes over 2 tiles away | 4 |
  | Backstab | 20% more damage from behind | 4 |
  | Gravity | pulls foes within 1.5, 2 or 2.5 tiles of the impact half a tile toward it, at most once a second | 3 |
  | Overkill | 40, 70 or 100% of a killing hit's excess damage goes to foes within 2 tiles | 3 |
  | Clarity | 1 more mana per second | 3 |
  | Focus | 8 more ability damage | 3 |
  | Swiftness | 0.15 tiles per second faster | 3 |
  | Evasion | 4% more dodge chance | 3 |

- Gravity does not move bosses. Overkill does not set off itself.
- Weapon enchantments act on hits of the weapon only, never on abilities or artefacts. Today they act on all.

### Maps

- No room is ringed by walls any more: its edge is an invisible barrier, as on open land. That goes for big castles, the
  boss's arena, the campfire room and side rooms. Only doors have a piece of wall behind them. The boss's pillars stay.
- Open land is a long, winding strip with the entrance at one end and the exit at the other: about 20 tiles wide, 70 long
  at depth 1 and 100 from depth 10 on, with pockets off it for chests and side doors. As many mobs as today. About two
  thirds of the camps are on the way, the others in pockets.
- A full-size castle has 4 to 5 halls and 4 side rooms, in place of 6 to 8 of each.

### Threat

- Healing artefacts stay as they are, so every fight starts at full health and danger has to come within one fight.
  Target: a hero without healing often dies to an exit's guards; one with it survives, but gets low.
- Mob health stays. Speeds: orc 2.5 to 3.1 tiles per second, lancer 2.4 to 3.0, brute 1.7 to 2.2, all still slower than
  any hero. Damage about 40% up (orc 8 to 11, brute 16 to 22), and 9% more per depth in place of 6%.
- Hitting one mob of a camp wakes the whole camp.
- Brutes rush a lone player too. The lancers' spear wall still takes two or more players.
- The Warlord charges at 18 tiles per second in place of 11, after a warning of 0.7 s in place of 1, or 0.5 s when
  enraged. Then measure with `WarlordBalanceTest` and change his strike and slam until every class wins 5 to 7 of 10
  careful fights alone. Today the paladin wins 10 and the mage 3 to 5, so harder up close, not harder for the mage.

## Steps

1. **Loot, prices and when NPCs come.** Built.
2. **Enchantments.** The table above, and weapon enchantments on weapon hits only.
3. **Maps.** Edges without walls, open land as a strip, smaller castles.
4. **Threat.** Mobs, then the Warlord. Last, as loot, enchantments and maps all change how hard a fight is.

## Later

- Prices by level of the enchantment, tuned one by one.
- Real items, with more variety.
- What "Later" in the previous plan lists.
