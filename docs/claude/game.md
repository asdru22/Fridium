# Game rules

What Fridium is as a game: how a run goes, what players do, and the rules the code exists to enforce. Read it before
changing gameplay, balancing or adding content, so new work fits the game. How the code does it is in the other
`docs/claude/` files. Numbers below are today's tuning: the class named beside each one is where it lives and wins over
this file.

## The game

- Isometric pixel-art co-op action game. 1 to 4 players on one machine's network (localhost), each controlling one
  hero, fight monsters together through a chain of levels.
- One player hosts (and is the host for every rule that needs one), the others join by name. Each player picks a
  different hero class; no two players share a class, so the class count caps the party (`Room.MAX_PLAYERS`, 4).
- Heroes today: **Warrior** (melee, sword or spear, tougher: 100 health, 80 mana) and **Archer** (ranged, bow,
  frailer: 70 health, 100 mana, higher crits) (`content/heroes/Heroes`). A hero cannot attack without a weapon its
  class can use.

## A run

- Every game starts in the **lobby** (`maps/lobby.json`): a safe level with a training dummy that cannot die and gives
  nothing. Dying in the lobby respawns you; nothing done there counts toward the game's statistics.
- A **door** leads to another level; holding the button on it for a second opens it. Each player goes through doors on
  their own, so the party may be spread over several levels. The lobby's door is the host's alone and takes everyone in
  the lobby to the last level the host reached. A level is rebuilt fresh once nobody is left on it (mobs, chests, floor
  items, pets and totems do not carry over).
- Outside the lobby **death is permanent** for that hero in this game: it leaves a grave where it fell and its player
  watches a living teammate, on another level if nobody lives on theirs. Reviving at the grave is planned, not built.
- The game is **over** when no hero is alive on any level (players who left count as dead). Everyone sees a summary: awards, totals
  (kills, coins, XP, abilities used, mana spent) per player, and the game's length. Game over deletes the save.
- **Saves**: a hosted game is saved (heroes' level, XP, coins, skills, items, graves, totals, last level reached) and
  can be resumed from the host menu. A resumed game starts in the lobby; players come back by name and get their hero.
  Playtests, creative mode and preset starts are never saved.
- A player who leaves keeps their hero reserved under their name; rejoining under that name takes it back. Lobby doors
  wait for away players whose hero is alive, unless the host leaves them behind. A returning player comes back on the
  level they left.

## Fighting

- Left click attacks toward the mouse (warrior swings, archer shoots). Attack speed sets the wait between attacks.
- **Abilities** are cast with a click combo: right click starts it, then 3 clicks in all (left or right), such as
  `R-R-L` (`AbilitiesComponent.COMBO_LENGTH`). Each costs mana, which regenerates. A hero starts with no abilities:
  each one is a skill in its class's skill tree.
- **No friendly fire**: heroes, their pets and totems never hurt each other; projectiles fly through allies.
- Hits can crit (chance and multiplier are stats) and can be dodged; defense reduces damage; hits push targets back
  (knockback) and grant brief invulnerability. Ability damage never crits.
- **Mobs** wander around their spawn point, notice a hero within their aggro range, chase, and give up past a longer
  range. A hit makes a mob chase whoever dealt it (a pet's or totem's owner) for a few seconds, however far; a mob that
  strays too far from home walks back, ignoring heroes on the way. Today's mob is the orc: slower
  than a hero so it can be outrun, but it hops full blocks where heroes must jump (`content/enemies/Enemies`).
- **Pets** (summoned, one of each kind per owner, follow and fight for their owner, pulled back when too far) and
  **totems** (planted at the caster's feet, act on a timer in a radius: damage, shoot, heal; no health, mobs ignore
  them) come from abilities.
- **Effects** are timed buffs or debuffs that change stats while they last.

## Progression

- **XP** comes from mobs a player damaged: each mob's XP is split by share of damage dealt (pets and totems count for
  their owner), and reaches the hero even if it died meanwhile. Level cap 30; each level needs more XP
  (`content/progression/LevelCurve`).
- Each level gives **skill points** (1 per level, `progression/LevelRewards`), and some levels a one-off reward
  (level 5: second artefact slot), listed on the Level tab to spend in the class's **skill tree**. A skill needs its parent
  skills first (all of them, or for a skill where branches rejoin, any one) and either grants an ability or raises
  stats. Two ability skills of one tree with the same combo exclude each other: unlocking one locks the other for good. Some skills are shared by every class
  (`content/skills/CommonSkills`).
- **Coins** drop from mobs as piles on the floor, picked up by walking over them (no click). They are a number, not
  items. Items sell for coins (Shift + right click in the bag); rarity sets the price (`items/Rarity`).

## Items

- Worn slots: weapon, helmet, chestplate, boots, artefact 1, artefact 2 (opens at level 5; the same artefact can't be
  worn twice). Bag of 40 cells (`InventoryComponent`). Items may need a
  hero level to wear.
- Items give stat bonuses. Rarity: common, rare, epic, legendary, mythic.
- An item holds up to 3 **enchantments** (e.g. protection, growth, leech, thorns), some of which cannot share an item.
  Enchantments add stats or perks (effects on hit, on kill, on being hurt).
- **Armor sets**: wearing all three pieces of one set (helmet, chestplate, boots) adds the set's bonuses and perks.
- **Artefacts**: active ones are used with their slot's key (Ctrl for slot 1, Shift for slot 2 by default), may cost
  mana, and then cool down; passive ones (amulets) just give stats. Abilities may have cooldowns too; cooldown
  reduction shortens both.

## Loot is per player

- Every mob and chest rolls loot separately for each connected player, whoever did the damage. Each player sees and
  picks up only their own drops, so there is nothing to fight teammates over. Items dropped from a bag are public.
- A chest opens when a hero walks up to it and is then hidden from that player.

## Design rules

Keep new gameplay inside these unless the plan changes them:

- Co-op, never competitive: no friendly fire, no shared loot to race for, awards on the summary are for fun.
- The server decides every outcome; clients only show it. Feedback (flashes, numbers, shake, particles) is client side.
- A level is a fresh challenge: only what belongs to the hero (sheet, items, skills, coins, XP) carries between levels.
- Death matters outside the lobby; the lobby is for setup and practice.
- Content is data: a new mob, item, skill or totem is a new constant, not new special cases in systems.

Planned changes to these rules (per-player levels) are in
`docs/plan.md`; update this file as each lands.
