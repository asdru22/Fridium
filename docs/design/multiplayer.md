# Mobs that invite coordination

Agreed on 2026-12-26. It applies [principles.md](principles.md) to today's orcs: three of them get one ability each, used
only in games with 2 or more players, and fights are made of designed groups. `docs/claude/game.md` holds the rules as
built; each part moves there once it lands. Step 1 of the build order has: counting players, mob health by party size,
invulnerability per attacker and the even XP split.

Every number is a starting value to tune in playtests. "Default" marks a detail filled in while writing this down, not
one that was discussed: change it freely.

## Goals

- Each ability asks one clear question that a second player answers better.
- Every answer works with movement and basic attacks, so no mob needs a particular class.
- One hero can still handle every ability, as the others may be dead.
- What to do is readable on screen, without voice chat. There is no ping system.
- Keep it simple: no new timed effects, and no state that players set up for each other.

## Shared rules

### When abilities are on

- Players are counted each time the party leaves the lobby: everyone connected, alive or dead (`server/PartySize`). With
  2 or more, abilities are on.
- The number stays the same until the session ends. A death or a player leaving changes nothing.
- A resumed game starts in the lobby, so it counts again. The lobby's door already waits for missing players unless the
  host leaves them behind.
- In a solo game the same orcs appear, and fight as they do today.

### Interrupting

- A **charged ability** (the scout's aimed shot, the brute's bull rush) can be interrupted while it charges. The ability
  is lost, its full cooldown starts, and the mob goes back to its normal attacks. There is no other reward.
- **Basic attacks can never be interrupted**, as today. Otherwise steady hits would keep a mob from ever striking.
- Only hits that a hero lands itself count, with a basic attack or an ability. Hits by pets and totems do not, nor do
  dodged or blocked ones.
- Killing the mob ends its ability too.

## The orcs

The plain orc stays as it is: a simple body that fills fights and makes the others stand out.

### Lancer, spear wall: flank it

- While within 2 tiles of another lancer, both are linked, shown by a line on the floor between them.
- A linked lancer takes 60% less damage from the front. Hits from behind deal full damage.
- Always on while they are close: no charge, no cooldown, nothing to interrupt.
- Lancers do not seek each other out. They start next to each other and usually chase the same hero, so the wall forms by
  itself.

**Together:** one player holds their attention, another gets behind them.
**Alone:** step around one during its wind-up, or pull the pair apart. A hit makes a mob chase whoever dealt it.

Defaults:

- "Front" is the half circle it faces, everything else is behind. There are only four facings, so a narrower arc would
  feel unfair.
- Three or more lancers link in the same way. More links do not reduce damage further.

### Scout, aimed shot: reach it first

- Aims for 2 s at the farthest hero it can see within 8 tiles, shown by a line that follows the target. The line locks
  for the last 0.4 s, then the shot flies along it.
- Deals 3 times its normal damage (18 before defense) and flies twice as fast as its normal stone.
- At most every 8 s, with normal stones in between.
- Any hero's hit interrupts it.

**Together:** the target keeps out of the way while whoever is closest goes for the scout.
**Alone:** sidestep once the line locks, step behind a pillar, or hit it first. A room may have no pillars.

It never aims at pets or totems. A taunted scout aims at its taunter.

Defaults:

- It stands still while aiming. Losing sight of the target does not stop it: the shot hits the wall.
- It does not aim at an invisible hero.

### Brute, bull rush: get behind it

- Lowers its head for 1 s and shows a line on the floor, then rushes 6 tiles along it. It hits every hero in the way and
  knocks them aside.
- Deals twice its normal damage (32 before defense), with a strong push. At most every 10 s.
- A hero's hit **from behind** while it charges interrupts it. Hits from the front do not.

**Together:** the one it aims at gets ready to sidestep, another hits it from behind.
**Alone:** sidestep.

Defaults:

- It rushes at the hero it is chasing, when that one is 2 to 6 tiles away and in sight.
- The line is fixed as the charge starts, and the brute does not turn until the rush is over. So a hit from behind stays
  possible, and there is a full second to step aside.
- It hits each hero once per rush, also pets and totems, and stops at a wall.
- "Behind" is the same half circle as for the lancer.
- Once it runs, only its death stops it.

## Fights

### Designed groups

A fight is made of designed groups. Today each mob is rolled separately from one pool and gets its own random tile, so
two lancers side by side only appear by chance. Members of a group start next to each other.

| Depth | New groups |
|---|---|
| 1 | 2 to 3 plain orcs |
| 2 | Brute + plain orc |
| 3 | 2 lancers, sometimes + plain orc |
| 4 | Scout + 2 plain orcs |
| 5 and on | 2 lancers + scout, brute + 2 lancers, brute + scout |

- Groups of earlier depths keep appearing.
- Fights stay as big as today: 2 to 3 mobs at depth 1, one more every 2 depths, 8 at most. Bigger fights combine groups.
- Solo games use the same groups.
- Default: plain orcs fill what is left when no group fits any more.

## Where this departs from the principles

- Principle 5 wants a correct answer to leave a monster open to extra damage. Here it only prevents the attack, to keep
  the rules few.
- Principle 20 wants more monsters for more players. Here only health rises. Add monsters if playtests feel empty.

## Where it touches the code

- **Player count:** each `Match` is given its `PartySize`; ask it whether abilities are on. The count must not change how a
  room is generated, as rooms come from their seed alone.
- **Charged abilities are new.** `StrikeSystem` runs one basic attack per mob. An ability needs its own charge, cooldown
  and interrupt rule, as data on `EnemyDef` with one implementation per kind.
- **Interrupting:** `StrikeSystem` deliberately lets hits and knockback pass without cancelling a wind-up. Keep that. A
  projectile lands with its shooter as attacker, so "a hero's own hit" means the attacker itself is a hero, not only its
  `Credit`.
- **Spear wall:** the paladin's Guard already blocks by direction (`combat/perks/FrontBlock`), but by aim, which mobs do
  not have. Use `FacingComponent`, and reduce the hit instead of blocking it.
- **Aimed shot:** the projectile exists (`ShotBlow`, `Projectiles.STONE`). `STONE` vanishes after 8 tiles, so the aimed
  one needs a longer range.
- **Bull rush:** heroes' dashes (`DashComponent`, `combat/DashHits`) already move someone fast and hit whom they pass. See
  whether a mob can use them.
- **Lines on the floor:** the lancers' link, the aim and the rush each need a `net/sync/StateField`. Clients only learn
  of a wind-up through the attack animation today.
- **Groups:** `server/route/Fight` rolls each mob and `GeneratedRooms` places each on a random tile. Changing either
  raises `GeneratedRooms.VERSION`.
- **Depths:** `RouteTunings` starts new tunings at depths 1, 3 and 6. The table above needs 1 to 5.
- **Trying it out:** a playtest has one player, so abilities need a hosted game with two copies running.

## Build order

Each step can be played by itself.

1. **Done.** Player count, health scaling, invulnerability per attacker, even XP split.
2. Designed groups.
3. Lancer's spear wall.
4. Scout's aimed shot, with the rules for charging and interrupting.
5. Brute's bull rush.

Play every step alone and with two clients.

## Later

None of this is part of the build order. The healer and the possessor were designed when a correct answer still "dazed" a
mob, leaving it helpless and open to extra damage. That is dropped, so both need another look before they are built.

### Healer: reach it first

- Stays behind the others and channels a visible beam into its most hurt ally for 2 s.
- A full beam restores 20% of the target's maximum health. Then it pauses for 3 s.
- Any hit on the healer breaks the beam, which then heals nothing.
- Never heals itself or another healer, and does not run away.
- At most one per fight.

**Together:** some hold the front, someone dives or shoots the healer.
**Alone:** shoot it, or run past the front. Ignoring it still wins, only slower.

### Possessor: rescue a friend

- Fires a slow, visible bolt at a hero from about 5 tiles away.
- **Miss:** the possessor waits 4 s before the next bolt.
- **Hit:** the hero is possessed for up to 8 s. Meanwhile the possessor stands still, does nothing else and has a visible
  line to its victim. It has low health.
- It waits 10 s after a possession ends before the next bolt. Victims get no immunity, so this is the only thing that
  spaces possessions out, together with the limit of one possessor per fight.

**The victim** is moved by the game, not by its player:

- It walks to the nearest teammate and uses only its basic attack, for half damage. No abilities, no artefacts.
- Each of its attacks is visibly announced first.
- It **can** kill a teammate.
- Mobs ignore it, and teammates cannot hurt it.
- Its player sees the possessed effect's icon, as does everyone else.

**It ends** when the possessor dies, after 8 s, or as soon as no other hero is alive. Without the last rule a game could
be stuck with one living hero nobody controls.

**Together:** avoid the friend and kill the possessor.
**Alone:** sidestep the bolt. With only one hero alive, a bolt that hits deals damage and possesses nobody.

Defaults:

- The announcement of a victim's attack is about 0.5 s. A mage's attacks cost no mana meanwhile.
- A dodged or blocked bolt, or one that hits a pet or totem, is a miss.
- Possession also ends when the victim leaves the room or the game, and is never saved.
- Damage the victim deals to teammates counts for nobody's statistics.

It would be the one exception to "no friendly fire" in `game.md`. In the code:

- `Targeting` and `HitResolver` decide friend and foe from `TeamComponent` alone. Do not just switch the victim's team:
  teammates, pets and totems would then attack it.
- The victim's client must stop predicting its own hero and follow the server.
- A hero's timed effects go through doors and into saves, so possession has to be left out of both.
- Whether the bolt hit or missed must be reported back to the possessor, which no projectile does today.
- To settle: whether 8 s without control is too long for the victim's player.

### Other ideas

- **Ground slam** for the brute: it raises its blade while a circle grows around it, and two different heroes must hit it
  to stop it.
- **Orc toss** for the brute: it throws a plain orc next to it at the farthest hero.
- **Disruptor:** slows or knocks heroes back from range, so the party keeps moving.
- **Shielded construct:** makes one ally invulnerable through a visible tether. Break line of sight, or hit the construct
  during its charge.
- Bosses, and enemy stats that rise with depth. Neither depends on this document.
