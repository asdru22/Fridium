# Plan: the final items (December 2026)

Replaces the tiers of ever stronger items with a fixed set of distinct ones whose strength follows the depth they drop
at. Agreed on 2026-12-27. The previous plan, all of it built, is in `docs/archive/plan-2026-19.md`.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Every number
is a starting value to tune by playing.

After each step: `gradlew.bat core:test` passes and the docs it makes stale are updated. The game stays playable after
every step.

## The design

### Item level

- Each copy of an item has a **level**, the depth it dropped at. Only damage and health grow with it. Everything else an
  item gives is the same at every level: defense, range, attack speed, projectile speed, crits, move speed, mana,
  ability damage, cooldown reduction, pierce and bounces.
- Items grow more slowly than mobs, as the skill tree makes heroes stronger too: damage by 8% per level, against 10% more
  mob health per depth. A strong party should get to about depth 20.
- Health on armor grows faster than damage does, since a hero's own health does not grow and mobs do 9% more damage per
  depth. Its number comes out of the balance step.
- The level of the **worn weapon** also raises the damage of abilities, artefacts and totems.
- Heals stay fixed amounts, never a share of max health, and grow with the level of the item they come from; those of
  abilities with the worn weapon's. Default: this is how the answer about healing was read.
- Enchantments that give fixed amounts (leech, thorns, growth, focus) grow with the level of their item.
- No item needs a hero level any more.

### Rarity

Rarity says how unusual an item is, never how strong: at one level all are about equal. Each item has one rarity, and its
attributes are made by hand and the same on every copy; only level and enchantments differ.

| Rarity | Means |
|---|---|
| Common | plain stats |
| Rare | an unusual mix of stats or attack shape, or a simple action |
| Epic | one special effect |
| Legendary | changes how you play, maybe at a price |
| Mythic | unused for now |

### Loot

- One pool of items for all depths, in place of the three tiers. Legendaries start with the first boss's chest. Zones may
  favour some sets later, once they have themes of their own.
- Of the weapons and armor a player finds, 60% suit their class and 40% any other. Artefacts are the same for everyone.
- Everyone can wear any armor; only weapons belong to a class.
- Prices follow rarity alone, not level.

### Weapons

| Class | Common | Rare | Epic | Legendary |
|---|---|---|---|---|
| Paladin | **Dull Sword**: plain swing | **Spear**: fast, narrow, long reach | **War Axe**: slow, very wide; a kill lets you swing again at once | **Blood Oath** (sword): high damage, each swing costs health, kills give it back |
| Archer | **Bow**: plain arrow | **Longbow**: slow, far, passes through 2 foes | **Ricochet Bow**: arrows jump to up to 2 more foes near | **Sunpiercer**: straight light through every foe, each shot costs mana |
| Mage | **Crooked Staff**: plain fireball | **Spark Wand**: weak, fast, short range, no mana | **Ember Staff**: the fireball explodes and foes burn for 3 s | **Storm Staff**: each shot spends 25% of the mana left, and hits harder the more it spent |
| Rouge | **Daggers**: two quick cuts | **Stiletto**: one long thrust, high crit | **Fangs**: three bites, the third always crits | **Whirl Blades**: full circle; each attack that hits makes the next faster, a miss ends it |

The halberd goes. The Cool Bow becomes Sunpiercer.

### Armor sets

All pieces give health. The bonus needs all three; there is none for two.

| Set | Suits | Rarity | Pieces also give | Bonus |
|---|---|---|---|---|
| **Ironclad** | Paladin | Rare | defense | 30% of the damage you take is stored and added to your next weapon hit |
| **Templar** | Paladin | Epic | mana regeneration, cooldown reduction | casting an ability heals you and allies within 3 tiles |
| **Hunter** | Archer | Rare | crit chance, range | after 1.5 s without attacking, your next attack does 80% more |
| **Gale** | Archer | Epic | attack speed, move speed | every 4th attack strikes or shoots twice |
| **Spellblade** | Mage | Rare | ability damage, mana regeneration | after casting an ability, your next weapon hit does 60% more |
| **Void** | Mage | Epic | much max mana, less health | 30% of the damage you take comes off your mana instead |
| **Shadow** | Rouge | Rare | dodge chance, move speed | dodging a hit makes you invisible for 1.5 s |
| **Cutthroat** | Rouge | Epic | crit chance, crit damage | a crit kills a foe below 20% health; a boss takes 50% more from it instead |

Iron becomes Ironclad. Chain, obsidian and the leather boots go.

### Artefacts

Not every artefact has something to use: some only give stats.

| Rarity | Artefacts |
|---|---|
| Common, stats only | **Ruby Ring** (health), **Sapphire Ring** (max mana), **Whetstone** (crit chance). Default: these three |
| Rare | **Storm Orb** (a bolt), **Mending Charm** (heals allies near), **Shield Amulet** (shield totem), **Life Seed** (healing totem), **Sentry Idol** (shooting totem), **War Horn** (strengthens allies near), **Swift Feather** (a short burst of speed) |
| Epic | **Shadow Cloak** (invisible for 4 s), **Meteor Shard** (a big exploding fireball), **Wolf Whistle** (summons the spirit wolf), **Vampire Fang** (passive: kills heal), **Cloud Charm** (passive: jump again in the air) |
| Legendary | **Champion's Amulet** (taunts; 8% more damage per foe within 3 tiles, up to 40%), **Hourglass** (slows foes and their projectiles within 4 tiles for 4 s) |

Default: the names and rarities of Swift Feather and Cloud Charm.

### Blacksmith

- A new NPC that raises an item to the depth being played, for coins. The item keeps its enchantments.
- The blacksmith and the enchanter take turns: each stands in every 2nd big area. The blacksmith is in every campfire room
  too.
- Raising everything a hero wears by one depth costs about 60% of the coins a player finds in that depth. Rarity does not
  change the price.

## Steps

1. **Sprites that need no design**: the five totems, the campfire (burning and burnt out) and the spirit wolf. Built.
2. **Item level, growth and loot.** Level on `ItemInstance`, over the network and in the save (raise `GameSave.VERSION`: older saves
   are refused); one pool; the lean toward the player's class; no hero level on items.
3. **Weapons**, with icons. Items get perks of their own, as sets have.
4. **Armor sets**, with icons.
5. **Artefacts**, with icons. The second jump belongs in `physics/Movement`, so that prediction does the same.
6. **Blacksmith**, with a sprite.
7. **Balance**: growth of health, prices, and `WarlordBalanceTest` with the new items.

All sprites are first versions, to be redrawn at will.
