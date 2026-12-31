# Game rules

What Fridium is as a game: how a run goes, what players do, and the rules the code exists to enforce. Read it before
changing gameplay, balancing or adding content, so new work fits the game. How the code does it is in the other
`docs/claude/` files. Numbers below are today's tuning: the class named beside each one is where it lives and wins over
this file.

## The game

- Isometric pixel-art co-op action game. 1 to 4 players online, friends joining with the host's room code, each
  controlling one hero, fight monsters together through a chain of levels.
- One player hosts (and is the host for every rule that needs one), the others join under a name. Each player picks a
  different hero class; no two players share a class, so the class count caps the party (`Room.MAX_PLAYERS`, 4).
- Heroes today: **Paladin** (melee, sword or spear, most health), **Archer** (ranged, bow, higher crits), **Mage** (magic,
  staff, most mana, least health) and **Rouge** (melee, daggers) (`content/heroes/Heroes`). A hero cannot attack without a
  weapon its class can use.

## End goal

The game is heading for an **infinite dungeon**: the party goes ever deeper through rooms generated at random from the
game's seed, and what it did to each room lasts for the whole game. When every hero is dead the dungeon is over and the
next game starts a new one from the beginning. Judge new work against this, even where today's rules are simpler.

- Built: cleared rooms stay cleared, hero vitals carry over, each game has a saved seed, the game ends when all die.
- Built: the route of each depth (a big area, the spine room, whose main exit leads one-way down, and side rooms off
  it), from the seed, and every room generated from its own seed: its layout, doors, and what it holds. A generated room comes only from the seed and which room it is, so it is the same after loading the
  save, and the save need not hold its layout. Only the two rooms of a zone's last depth, the campfire room and the boss's, are hand-made maps, given the zone's boss and the loot of their depth.

## A run

- Every game starts in the **lobby** (`maps/lobby.json`): a waiting room, nothing more. No enemies, no chests, no
  other content, so nobody can die there; only a training dummy that cannot die, fights back or gives anything, and
  only before the run begins, so a resumed or rejoined game finds none. Nothing done there counts toward the game's
  statistics. Time stands still
  for heroes there: cooldowns and effects do not run, mana does not refill and nothing heals, so
  going back there gains nothing.
- A **door** leads to another room; holding the button on it for a second opens it, but only while every living hero
  of the party is near it. A fight shuts doors: every door of a side branch room while a mob of the room lives, and a
  spine room's main exit until its guards, the group of mobs nearest it, are dead (the rest of the room is optional); the
  way on from the boss's room until the boss is dead; a
  shut main exit is a closed wooden door, which stands open once it is unlocked, and a shut side door is barred by a
  gate; so is one that waits for a player who is away. A guard or side room mob that nobody can hit, and that hits nobody, goes back to where
  it started after 20 s, as hurt as it was. The party always travels together: a door takes everyone, the dead watchers too. The lobby's
  door leads to the last room the party reached, else the first spine room. Each depth has a **spine room**, whose main
  exit leads to the next depth's, and 1 to 3 **side rooms** off it, each a branch of a single room with a door back (per depth, from `content/route/RouteTunings`).
  The spine room is a **big area**, open land or a castle, with camps of mobs, 2 chests, and the main exit across it from
  where the party arrives. Open land is a winding strip about 20 tiles wide, 70 long with 15 to 20 mobs at depth 1,
  growing to 100 long with 24 to 34 from depth 10 on; the entrance is at one end and the exit at the other, side doors and
  chests are in pockets off it, and so is about every third camp. A castle has 4 to 5 halls and 4 side rooms at full size,
  with 25 mobs on average. **Vases** stand along the walls of its halls and side rooms: any attack of a hero breaks one, for
  1 to 3 coins for each player, and it stays broken for the run. About a third of the side rooms have a patch of
  **spikes**, out for 1 s in every 3, which take a tenth of the health of whoever stands on them, hero or mob, once each
  time. There is always a way around them, and mobs do not avoid them: they can be led across. No room is ringed by walls: its edge is an invisible barrier, and only doors have a piece of
  wall behind them. Depths come in **zones** of 4 to 6 (`content/route/Zones`): open land, never
  the same twice in a row, then a castle, then a last depth with no big area and no side rooms: the **campfire room**,
  whose main exit leads one-way to the **boss's room**, whose exit leads to the next depth. It holds the zone's boss
  (`ZoneDef.boss`), an arena with four pillars and a chest that appears once he is dead, with more and better loot than any other, legendary items too. A Druid appears with it.
- A **campfire** heals a hero that holds the button on it for 2 s by 50% of its own max health, once per hero, for the
  whole game. At full health it refuses, and the use is kept. Each player sees whether it still burns for them. It
  brings nobody back to life, and neither does the way to the boss's room: only the next depth does.
  A side room is small and holds a **fight** (groups of mobs that start side by side, more mobs the deeper, a new kind of orc at each of depths 2 to 4, mixed from 5 on: `content/route/MobGroups`), **loot** (a chest), **both**, or
  **nothing**, a breather. What the party does to a level lasts for the whole game, saves included: killed mobs
  stay dead, taken items stay taken, and an opened chest stays gone for who opened it. A room of the depth being played
  stays as the party left it until the party comes back: mobs where they stood with the health they had, loot on the
  floor; pets and totems leave with their heroes, and no time passes there. Through the main exit the depth is
  forgotten, and so is the campfire room on the way to the boss's. Quitting and resuming the game changes none of it: every room of the depth comes back as it was, only
  calm (mobs forget whom they chased).
- A hero keeps its health, mana, cooldowns and timed effects through doors and through leaving and resuming the game:
  neither heals, and no time passes while away.
- Outside the lobby **death is permanent** for that hero in this game: it leaves a grave where it fell and its player
  watches a living teammate, until a living teammate holds the button on the grave for 5 s without taking damage: the hero
  comes back there with 10% of its max health.
- The game is **over** when no hero of the connected players is alive (players who left count as dead). Everyone sees a summary: awards, totals
  (kills, coins, XP, abilities used, mana spent) per player, and the game's length. Game over deletes the save.
  From the summary each player may ask to **play again**: once everyone still there has, all go back to the hero pick
  for a new game (new seed, no hero kept); who leaves is not waited for, and the host leaving ends it for all.
- **Saves**: a hosted game is saved (heroes' level, XP, coins, skills, items, health, mana, cooldowns,
  effects, graves, totals, last level reached; what was done on each level; the seed) and
  can be resumed from the host menu. A resumed game starts in the lobby; each player gets its hero back by its
  computer's id, whatever the player is called now (copies of the game on one computer, for testing only: in the order they join).
  Up to 60 s of play may be lost when the game is killed, but all of it together, so a mob killed again gives its
  loot only once; a death, an opened chest, a used campfire and a fallen pillar are saved at once. The host is told when the
  game cannot be saved. A save from an older version of the game is refused.
  Playtests, creative mode and preset starts are never saved.
- A player who leaves keeps their hero reserved for their id; rejoining takes it back. The name is chosen once, on
  first launch, and changed only from the main menu's options; it is only for show and may repeat. A player who rejoins a game in progress joins the
  party where it is. If the host leaves, everyone is sent back to the menu, and the game goes on from its save. Lobby
  doors wait for away players whose hero is alive, unless the host leaves them behind.

## Fighting

- Left click attacks toward the mouse (paladin and rouge swing, archer shoots, mage casts). Attack speed sets the wait between attacks.
- **Abilities** are cast with a click combo: right click starts it, then 3 clicks in all (left or right), such as
  `R-R-L` (`AbilitiesComponent.COMBO_LENGTH`). Each costs mana, which regenerates. A hero starts with no abilities:
  each one is a skill in its class's skill tree.
- **No friendly fire**: heroes, their pets and totems never hurt each other; projectiles fly through allies.
- **Walls protect**: a block between two people stops every blow, by heroes and mobs alike: swings, strikes, dashes, rushes, slams,
  explosions and splash. What stops an arrow stops a blow, so half a block does not, and a tree trunk or a vase only hides
  who is right behind it. What lies on the ground (thorns, fire), pulls, traps, taunts, heals, shields and other effects go through. Mobs do not
  strike or shoot at a wall: they walk around it. Someone on a ledge one block up and someone right below hit each other.
- **Bodies need room**: a creature fits through a gap as wide as its body, the one that is hit. All but the Warlord get through
  a gap of one tile, between two tree trunks side by side and under a bridge one block up; he needs two tiles, and two
  blocks of height. Whoever brushes a corner is pushed around it.
- Hits can crit (chance and multiplier are stats) and can be dodged or blocked; defense reduces damage; hits push targets back
  (knockback) and grant brief invulnerability (0.15 s): a mob only from whoever hit it, so teammates never cancel each
  other's hits; a hero, pet or totem from everyone, so a pack striking at once lands one blow. Ability damage never crits. A shield over health takes damage first and
  shows in its own colour on the health bar (the paladin's Overflow skill gives one; its Guard blocks).
- **Party size**: mobs have more health the more players there are, x1, x1.2, x1.35 and x1.5 for 1 to 4
  (`server/PartySize`); their number and damage stay the same. Players are counted as the party leaves the lobby, the
  dead too, and the number holds until the session ends, whoever dies or leaves. From 2 players on, mobs also use the
  **abilities** that take two to answer, so far the lancers' spear wall; alone, the same mobs do without. A boss uses all it
  has against one player too, and a brute its rush.
- **Growth by depth**: each depth multiplies a mob's health, its damage and the XP it gives
  (`content/progression/MobGrowth`); the first depth, and a level that is no room of the run, change nothing. The
  number beside an enemy's health bar is that depth, the same for every enemy of a room, brutes and bosses too, and 1
  where there is no depth. Heroes stop growing at level 30 and mobs never do. The training dummy does not grow.
- **Spear wall** (lancers' ability): lancers within 2 tiles of each other, up and down included, are linked, shown by an orange line on the
  floor between them. A linked one takes 60% less damage from the half circle it faces, however many it is linked to, and
  full damage from behind. It is always on while they are close, and they do not seek each other out: get behind one, or
  pull them apart.
- **Bull rush** (brutes' ability, against one player too): a brute chasing a hero 2 to 6 tiles away, with a clear
  way, stands still for a second while a red lane on the floor fills up, then rushes 6 tiles along it in half a second. It hits everyone in the lane once,
  pets and totems too, for twice its damage, and throws them out of the way. The lane is fixed once it shows, and cut short
  where something stops the brute: step aside, or jump over it just as it passes, as it hits only as high as the brute
  is. A hero's own hit from behind while the lane fills up ends it. At most every
  10 s, interrupted ones included.
- **The Orc Warlord** (`Enemies.ORC_WARLORD`, the boss of every zone so far; drawn as a large brute for now) shows his
  name, health and effects at the top of the window. Nothing pushes him. While a pillar stands he is **armored**: hits from
  the half circle he faces do little, those from behind everything. He does one thing at a time, each shown first:
  - **Charge**, at heroes in range, behind cover or not: a lane as the brute's, which no hit interrupts, shown for less
    time once he is enraged, and run faster than anyone. He is so tall that only a second jump in the air (Cloud Charm)
    clears it. Into a pillar, the pillar falls and he is **stunned**: he stands
    still, takes more damage and his armor does not help. Into a wall, nothing.
  - **Slam**, with a hero near him in sight: the floor around him turns red for over a second, then everyone on it is hit.
    A pillar is cover, and what it covers stays clear. No jump saves near him; a second one in the air does at the very
    edge.
  - **Call**, from some seconds into the fight on: orcs come to his side, up to 2 at once and 1 more for each
    further living hero. They give no XP, coins or items, keep no door shut, die with him, and are gone after a reload.

  With no pillar left his armor is off for good, and he is **enraged**: more damage, faster, shorter waits. All of
  that follows from the pillars that stand, so a reload changes nothing: it keeps them and his share of health. Where there
  are no pillars, as when summoned elsewhere, he is enraged from the start. He is meant for every class to win 4 to 7
  careful fights of 10 alone, on average over depths 4 to 6, with the gear a lone hero has found by then, the weapon alone
  raised to the boss's depth by the blacksmith right before him (test helper `server/FoundGear`), and without skills,
  artefacts or enchantments; `WarlordBalanceTest` plays it and notes what they win now. Measure again after changing him, armor or
  weapons.
- **Distance** is one and the same on the floor and up or down: being high up is being far away, for blows, shots, areas,
  notice and using things. A mob's strike reaches a body, not its middle: from middle to middle an orc hits a hero up to
  1.4 tiles away, a brute 1.5, a lancer 2 and the Warlord 2.35; at the top of a jump 0.97, 1.12, 1.76 and 2.29. With a
  second jump only the Warlord reaches, up to 1.11.
- **Mobs** wander around their spawn point, notice a hero within their aggro range, chase, and give up past a longer
  range. A hit makes a mob chase whoever dealt it (a pet's or totem's owner) for a few seconds, however far, and
  wakes the rest of its camp (the mobs that start within 3 tiles of each other), except those already after somebody; a mob
  that strays too far from home walks back, ignoring heroes on the way. Today's mobs are four orcs (plain, lancer with a
  long reach, slow tough brute, frail scout that slings stones). All are slower than any hero, so they can be outrun, the
  plain orc only just, but they hop full blocks where heroes must jump (`content/enemies/Enemies`).
- **Pets** (summoned, one of each kind per owner, follow and fight for their owner, pulled back when too far) and
  **totems** (planted at the caster's feet, act on a timer in a radius: damage, shoot, heal, shield) come from
  abilities and artefacts. A pet called by an artefact also dies when its owner takes that artefact off.
- An attack stays that of the weapon it started with: taking another in hand while an arrow flies, or between two cuts,
  changes neither its damage and crits nor the enchantments and special effects it meets.
- A **totem** has health, half its owner's max health when planted, and mobs go for it like for anyone else when it is
  nearest. Its health is also its time to live: it wears down steadily, to nothing at the end of its lifetime, so every
  hit it takes makes it stand shorter, and more health makes it survive more hits but never stand longer. Nothing heals,
  shields or pushes it. Each hero has one standing per totem ability or artefact (two for a paladin's ability with Twin
  Domes): planting again replaces the oldest.
- **Effects** are timed buffs or debuffs that change stats while they last. One can be stronger or weaker than usual; getting
  it again starts it over, at the stronger of the two strengths.

## Progression

- **XP** comes from mobs a player hit: each mob's XP is split evenly among the players who landed at least one hit on it,
  whatever damage they did (pets and totems count for their owner; dodged and blocked hits do not count; a player who
  left takes no share), and reaches the hero even if it died meanwhile. Level cap 30; each level needs more XP
  (`content/progression/LevelCurve`).
- Each level gives **skill points** (1 per level, `progression/LevelRewards`), and some levels a one-off reward
  (level 5: second artefact slot), listed on the Level tab to spend in the class's **skill tree**. A skill needs its parent
  skills first (all of them, or for a skill where branches rejoin, any one) and either grants an ability or raises
  stats. Two ability skills of one tree with the same combo exclude each other: unlocking one locks the other until a Druid resets the tree. Some skills are shared by every class
  (`content/skills/CommonSkills`; the paladin's tree starts at Dash and the archer's at Arrow Rain instead). The paladin's four abilities are Dash, Shield
  Totem (a dome that gives allies defense), Brace (defense on itself for a while) and Judgement (marks one foe, which
  takes more damage from everyone). Beside them its tree has three archetypes. The **Vanguard**
  (damage): Dash becomes Intercept, a leap to the ally or foe nearest the cursor that passes over foes and hits everyone
  where it lands; a second leap soon after is free, foes that hurt an ally lately take more, and at the end it lands wide and
  hard and a kill gives one more free leap, three leaps at most for one paid. Side skills strengthen the hero and the ally it
  leapt to, give mana back for crossing its own totem's area, add the hits taken while braced to the next dash and double the
  dash on the marked foe. The **Warden** (support): the Shield
  Totem becomes a Mending Totem that heals, two can stand at once, healing past full becomes a shield, and at the end each
  totem also gives defense and once saves a hero inside from death, leaving it at 1 health. Side skills let Brace protect allies near and the
  mark jump to another foe when its foe dies. The **Bulwark** (tank): Brace becomes Guard, a raised shield that blocks every
  hit from the front while the hero faces the cursor and walks slower, until it attacks; raising it taunts foes nearby,
  each block makes it last longer and hurts the attacker, and at the end allies behind it take no damage and what was blocked
  bursts out when it ends. The Shield Totem can become a Taunt Totem instead of a Mending Totem: foes in reach attack only it.
  A side skill makes the marked foe deal less damage. The big ones open only with enough skills of their archetype owned.
  The archer's four abilities are Arrow Rain (arrows fall around the cursor), Powder Keg (a keg at the cursor, up to
  3 tiles away, that blows up when the archer hits it with anything of its own), Grappling Hook (pulls it to the cursor, up to 10 tiles away, or up against the first wall, trunk or raised block in the way) and Light Beam
  (a fast bolt through many foes), with a little move speed, mana and crit chance between them.
  The **Trapper** (damage over an
  area): Powder Keg becomes Minefield, three weaker kegs around the cursor that also blow up when a foe steps on them; later two
  such sets can stand at once and a blast sets off the other kegs in its reach, one after another, each hurting more than the
  one before, kills shorten the cooldown, blasts leave burning ground, and the last keg of a chain of three or more reaches
  twice as far. Side skills leave thorns where Arrow Rain fell, make
  Light Beam slow whom it hits, and let Grappling Hook leave a trap behind that stuns and stun foes where it lands. The **Skirmisher** (damage with many
  arrows): Arrow Rain becomes Rain Shots, a few seconds in which each shot also drops arrows where it stops, and all of them
  stay in the ground or in the foe they hit. The eighth in one foe makes them all burst, hurting those around it too, and
  each burst makes Rain Shots last longer; walking over arrows gives mana, and at the end all of them fly back to the archer
  through everyone in the way. Side skills make each keg throw arrows in all directions, make Light
  Beam cheaper with each hit of the bow, and let four arrows fly at the nearest foes as Grappling Hook pulls it away. The **Deadeye** (damage with few
  heavy shots): Light Beam becomes Charged Shot. Casting it only starts a charge, during which the archer walks slower but can
  cast anything else, and the next attack shoots it, whenever that is: the fuller, the harder. A full one can be charged further
  for mana. Later it ignores half of a foe's defense, and at the end there is nothing left to shoot: casting starts a beam at once that
  slowly follows the cursor, weak at first and at its strongest after about three seconds, until the archer attacks or has no mana left. Death,
  a door or another weapon end charge and beam. Arrow Rain can become Heavy Arrow instead of Rain Shots: one huge arrow lands after a
  short warning and stays as a totem, near which foes take more damage from everyone. Side skills double the damage to the
  foe in the middle of a rain, make kegs hit from far away hurt more, and let Grappling Hook pull the archer up onto blocks up
  to two higher.
- **Coins** drop from mobs, and from vases, as piles on the floor, picked up by walking near them (no click). A player's piles
  within 3 tiles of each other slide together into one. They are a number, not items. Items sell for coins (Shift + right click in the bag); rarity sets the price, whatever the level (`items/Rarity`).
- **NPCs** stand in some rooms. Clicking one near by opens its window, at any time, mid-fight too; the game goes on
  meanwhile, and walking away or dying closes it. Nothing hurts an NPC, mobs ignore it, and it blocks nobody. The lobby
  has none.
- The **merchant** stands beside the way in every big area of the run (`content/route/AreaNpcs`) and near the fire in every campfire
  room. It sells 2 items
  per player plus 1, of the depth's level, at least one for each hero class in the party, each for a multiple of what it
  sells for (`server/Stock`). The stock is one for the whole party, first come first served, and never comes back: it is rolled as the party
  first arrives, and neither coming back nor resuming the game with more players changes it. What players sell is gone.
- The **enchanter** stands beside the way in every 2nd big area: the 1st, 3rd, 5th, ... It sells enchantments for the
  items a hero wears or carries (offers, see Items below), each player for their own.
- The **blacksmith** stands only near the fire in every campfire room, so once per zone, right before its boss. For coins it raises an item a hero wears or carries to exactly the depth being played; one of
  that depth or deeper it cannot raise. The item keeps its enchantments and offers. Raising what is worn counts at once;
  a higher maximum gives no health, as with any change of equipment. The price depends on the levels gained alone, never
  on the item or its rarity, and several at once cost their sum. A level costs 42 to 70 coins, so raising
  all six worn items by a depth takes about 4.2 times the coins one player finds there: players pick one or two items per
  zone and replace the rest with what they find (`content/progression/RaisePrice`).
- The **Druid** stands in every boss's room, but nobody sees or clicks him until the boss is dead. He resets a hero's whole
  skill tree and gives back every point, for free and as often as its player likes; his window asks once more before he does
  it. Cooldowns run on. Everything the skills gave goes at once: stats, perks, abilities, their effects, and whatever was
  under way (a charge, a beam, a hook, a dash, a guard), without its last burst; the hero's pets, totems, arrows and kegs
  disappear too. Health and mana drop to the lower maxima, and learning the skills again fills neither. He looks like the
  blacksmith for now.

## Items

- Worn slots: weapon, helmet, chestplate, boots, artefact 1, artefact 2 (opens at level 5; the same artefact can't be
  worn twice). Bag of 40 cells (`InventoryComponent`). Every hero can wear any armor and
  artefact at once, whatever its level.
- Rarity (common, rare, epic, legendary; mythic is unused) says how unusual an item is, never how strong: at one level all
  of a kind are about equal. Commons have plain stats, rares an unusual mix or a simple action, epics one special effect,
  legendaries change how you play, maybe at a price.
- Every item has a **level**: the depth it was found at, 1 where there is no depth. Only a blacksmith raises it, and it
  never goes down. The level raises the item's fixed damage and health, health faster (`content/progression/ItemGrowth`);
  every other stat, and every percentage, chance, time and distance, is the same at any level. An armor set's bonus has the
  level of the lowest piece worn.
- Heroes have no damage of their own: all of it is the weapon's, so all of it grows with the weapon's level. A bonus to
  damage that comes from no item (skills, effects) is a percentage, as a fixed one would fade with depth.
- The level of the worn weapon also raises, as its damage, all damage of abilities, artefacts, totems and pets, and, as
  health grows, the healing of abilities. What an artefact heals, and the health of a pet it calls, grow with the
  artefact's own level. A totem, a pet and a projectile in flight keep the strength of the weapon worn when they were made.
- The same items are found at every depth, common ones most often. **Legendary** ones are only found from the first boss's
  chest on: in it, and in every zone after the first. An item a map maker placed by hand is exempt, but has the place's
  level.
- **Weapons**: four for each class, one per rarity.
  - Paladin: Dull Sword (a plain swing); Spear (fast, narrow, long reach); War Axe (slow, more than half way around; a
    swing that kills makes the next one ready almost at once); Blood Oath (hits hard; each swing costs health, each kill with it
    gives some back).
  - Archer: Bow (a plain arrow); Longbow (slow, far, through two foes); Ricochet Bow (an arrow jumps to up to two more foes
    near, none twice); Sunpiercer (straight light through every foe, for mana).
  - Mage, whose staffs cost mana: Crooked Staff (a plain fireball); Spark Wand (weak, fast, short, free); Ember Staff (the
    fireball explodes and everyone hit burns); Storm Staff (each shot spends a share of the mana left, and hits harder the
    more it spent).
  - Rouge: Daggers (two cuts); Stiletto (one long, narrow thrust, often a hard crit); Fangs (three bites, the third always
    crits); Whirl Blades (full circle; each attack that hits makes the next faster, up to a limit, until one hits nobody
    or a pause).
- Blood Oath never kills its wielder: with too little health left a swing costs nothing and deals half damage.
- A dodged or blocked hit lights no fire and does not count as a hit for the Whirl Blades, but uses up pierce, and a
  ricochet arrow jumps on from it. What an attack costs, in health or mana, is paid whatever it hits, but nothing where
  time stands still.
- An item holds up to 3 **enchantments**, some of which cannot share an item. They add stats or perks (effects on hit,
  on kill, on being hurt), at up to 3 or 4 levels. The fixed amounts of leech, growth, thorns,
  focus and last stand grow with the level of the item they are on. Those of a weapon act on its own hits only, never on abilities or
  artefacts. Artefacts hold none.
  - Every weapon: leech (heals on hit), ambush (more damage to unhurt foes), finisher (more to badly hurt ones), and one
    of its kind. Sword, the War Axe too: riposte (more on the next hit after being hurt). Spear: skewer (more to foes over
    2 tiles away). Daggers: backstab (more from behind). Bow: gravity (pulls foes near whoever is hit together, not bosses, once a
    second). Staff: overkill (a killing hit's excess damage goes to each foe within 2 tiles).
  - Helmet: siphon (mana on kill), clarity (mana regen), focus (ability damage). Chestplate: protection or thorns, growth
    (health), last stand (survives a killing hit, then recharges for minutes). Boots: getaway (faster for a moment when
    hurt), swiftness (faster always), evasion (dodge chance).
- Each item has up to 3 **offers** of its own, enchantments it can take or higher levels of those it has, high levels
  rarer. They are made when an enchanter first sees the item and stay with it, in any hands; only buying one makes new
  ones, so raising the item changes none. Each level costs more than the one before (`EnchantmentDef.price`), in full also
  as an upgrade. A higher level replaces the lower one. Once an item holds 3, only higher levels of those are offered.
- **Armor sets**: eight, two for each class (a rare and an epic one), though anyone may wear them. Every piece gives
  health and a share of the set's other stats. All three pieces worn (helmet, chestplate, boots) add the set's bonus; two
  give none (`content/sets/ArmorSets`).
  - Paladin. Ironclad (defense): 30% of the damage taken, after defense and shields, is stored for the next weapon hit
    that lands, on one foe; up to a share of max health, and lost some seconds after the last hurt. Templar (mana regen,
    cooldown reduction): an ability that costs mana heals its caster and allies near.
  - Archer. Hunter (crit chance, range): after 2.5 s without attacking, the whole next attack does 80% more, used up even
    if it hits nobody. Gale (attack and move speed): every 6th attack is made twice, for free.
  - Mage. Spellblade (ability damage, mana regen): the next weapon hit soon after a cast does 60% more. Void (much max
    mana, half the health of the others): 30% of the damage that defense and shields let through comes off mana, each
    point taking more at higher levels.
  - Rouge. Shadow (dodge, move speed): each dodge makes invisible for 1.5 s and shakes off every mob but those its wearer
    taunted; attacking does not end it, but a mob that is hit strikes back. Cutthroat (crit chance and damage): a weapon's
    crit kills a foe below 20% health, whatever its defense; a boss takes 50% more from it instead.
- **Artefacts**: active ones are used with their slot's key (Ctrl for slot 1, Shift for slot 2 by default), may cost
  mana, and then cool down; passive ones work by being worn. Abilities may have cooldowns too; cooldown reduction
  shortens both (`content/items/Artefacts`).
  - Common, passive, only stats: Ruby Ring (health), Sapphire Ring (mana), Whetstone (crit chance).
  - Rare, active: Storm Orb (a bolt), Mending Charm (heals allies near), Shield Amulet, Life Seed and Sentry Idol (a shield,
    healing or shooting totem), War Horn (allies near hit harder), Swift Feather (a burst of speed).
  - Epic: Shadow Cloak (invisible), Meteor Shard (a big exploding fireball), Wolf Whistle (a spirit wolf, one per owner,
    gone at the next door), Wooden Spoon (the same with a siamese cat); passive: Vampire Fang (a kill heals), Cloud Charm (one more jump in the air).
  - Legendary: Champion's Amulet (use: taunt; worn: more damage per foe near, up to a limit), Hourglass (foes and their
    projectiles go at half speed around where it was used, for some seconds).
  - Vampire Fang and Champion's Amulet count every hit of the hero itself (weapon, abilities, artefacts), never those of
    its pets and totems.
  - A mob slowed by an Hourglass, bosses too, walks, waits between attacks and winds up at half speed. Exempt: a rush that
    already runs, hops, falling and knockback, the calling of reinforcements, and how long effects last.

## Loot is per player

- Every mob and chest rolls loot separately for each connected player, whoever did the damage. Each player sees and
  picks up only their own drops, so there is nothing to fight teammates over. Items dropped from a bag are public.
  Nothing can be dropped in the lobby, as what lay there would be lost.
- Of the weapons a player finds, 60% are for its class and 40% for others; so with armor, by the class its set is made for.
  Artefacts are the same for everyone (`content/loot/LootPool`).
- A mob drops an item 8% of the time and a chest gives one, so a big area gives each player 3 to 4 at depth 1
  (`content/loot/LootTables`). The first boss's chest gives two, those of later ones three, with better odds.
- A chest opens when a hero walks up to it and is then hidden from that player. A boss's is not there until he is dead, nor is the Druid.

## Design rules

Keep new gameplay inside these unless the plan changes them:

- Co-op, never competitive: no friendly fire, no shared loot to race for, awards on the summary are for fun. The one
  exception is a merchant's stock, which the party shares: it is paid for, and there is something for everyone.
- The server decides every outcome; clients only show it. Feedback (flashes, numbers, shake, particles) is client side.
- What is done stays done: no reward (mob, chest, item, a merchant's goods) can be had twice by leaving a level or reloading the save.
- Leaving the game and coming back must never pay: no healing, no waiting out, no second roll, nothing undone. What a
  hero brought (pets, totems, projectiles) goes when it leaves; when the whole party leaves, so does everything in flight.
- Anything random that must be the same after loading comes from the game's seed, never from a fresh roll.
- Death matters outside the lobby; the lobby is only a waiting room, where nobody can die.
- Content is data: a new mob, item, skill or totem is a new constant, not new special cases in systems.

Planned changes to these rules are in
`docs/plan.md`, while there is one; update this file as each lands.
