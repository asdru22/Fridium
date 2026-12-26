# Mobs that invite coordination

Agreed on 2026-12-26, not built yet. It applies [principles.md](principles.md) to three new mobs, and says how fights
and rewards change with the party. `docs/claude/game.md` holds the rules as built; each part moves there once it lands.

Every number is a starting value to tune in playtests. "Default" marks a detail filled in while writing this down, not
one that was discussed: change it freely.

## Goals

- Each mob asks one clear question that a second player answers better: flank, dive or rescue.
- Every answer works with movement and basic attacks. Only the paladin can taunt or block, and the other classes share
  the archer's skills for now, so no mob may need a particular class.
- Every mob has a solo answer.
- What to do is readable on screen, without voice chat. There is no ping system.

## Shared rules

### Dazed

The common reward for a correct answer, and the opening anyone can cash in. This brings the "dazed" of principle 18
forward; "airborne" still waits.

- Lasts 1.5 s. The mob cannot move or strike, a wind-up it had started is lost, and it takes 30% more damage.
- For 4 s after it ends, that mob cannot be dazed again, so a party cannot lock one down.
- Only the answers below daze. Plain hits never fill towards it: attacking without pause is neither punished nor needed.
- Shown by its effect icon under the mob, like any other effect.

### Invulnerability per attacker

After a hit, a target ignores further hits for 0.15 s from **that attacker** only. Today it ignores everyone's, so
teammates striking the same dazed mob cancel each other's hits.

The frames must stay, per attacker, because they also stop two perks that hit back from answering each other forever,
splash from hitting its direct target twice, and one attack from rolling a dodge twice.

### XP

A mob's XP is split evenly among all players who landed at least one hit on it, whatever damage they did. Hits by a pet
or totem count for its owner. A player who landed none gets nothing. A hero that died after landing one still gets its
share.

Default: dodged and blocked hits do not count as landed.

## The mobs

### Phalanx orc: flank it

- While within 2 tiles of another phalanx orc, both are linked, shown by a line on the floor between them.
- A linked orc takes 60% less damage from the front.
- A hit from behind dazes it and breaks its link until it recovers.
- Its wind-up is about 0.7 s. A mob turns to its target as the wind-up starts and then stands still.

**Together:** one player holds its attention, another gets behind it.
**Alone:** step around it during the wind-up, or separate the orcs.

Default: "front" is the half circle it faces, everything else is behind. There are only four facings, so a narrower arc
would feel unfair.

### Healer: reach it first

- Stays behind the others and channels a visible beam into its most hurt ally for 2 s.
- A full beam restores 20% of the target's maximum health. Then it pauses for 3 s.
- Any hit on the healer breaks the beam, which then heals nothing, and dazes it.
- Never heals itself or another healer, and does not run away.

**Together:** some hold the front, someone dives or shoots the healer.
**Alone:** shoot it, or run past the front. Ignoring it still wins, only slower.

Default: a hit during the 4 s in which it cannot be dazed still breaks the beam.

### Possessor: rescue a friend

- Fires a slow, visible bolt at a hero from about 5 tiles away.
- **Miss:** the possessor is dazed, and waits 4 s before the next bolt.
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

This is the one exception to "no friendly fire". Change that rule in `game.md` when it is built.

## Fights

### Designed groups

A fight is made of designed groups, such as three phalanx orcs, or a healer behind two brutes. Today each mob is rolled
separately from one pool, so a mix that needs teamwork only appears by chance.

At most one healer and one possessor per fight.

| Depth | Fights |
|---|---|
| 1 to 2 | Today's orcs |
| 3 | Phalanx added |
| 4 | Healer added |
| 5 | Possessor added |
| 6 and on | Groups that mix the new mobs |

Before depth 6 a fight holds at most one of the three new kinds.

### Party size

| Players | Enemy health | Extra mobs |
|---|---|---|
| 1 | x1.0 | 0 |
| 2 | x1.2 | 1 |
| 3 | x1.35 | 2 |
| 4 | x1.5 | 3 |

- Enemy damage never changes with the party.
- Count the players in the session, not the living heroes, and fix the number when the room is first built. A death, a
  disconnect or a reload then never makes a fight easier.
- Default: the extra mobs come on top of the most a fight may have (8 today). A hand-made room keeps its own mobs, and
  only their health changes.

## Where it touches the code

- **Dazed and possessed** are `EffectDef`s in `content/effects/Effects`, with an `EffectRule` for what goes beyond stats.
  Dazed adds to `Stat.DAMAGE_TAKEN`. Half damage must be a multiplier, as a percent bonus would only be added to the
  hero's other ones.
- **Interrupting is new.** `StrikeSystem` deliberately lets hits and knockback pass without cancelling a wind-up. Keep
  that, and let only dazed cancel one.
- **Invulnerability:** `InvulnerableComponent` holds one timer for everyone, and `HitResolver` and `StrikeSystem` ask it.
- **XP:** `XpRewardSystem` splits by the shares in `DamageLedgerComponent`.
- **Phalanx front:** the paladin's Guard already blocks by direction (`combat/perks/FrontBlock`); reducing damage by
  direction can work the same way.
- **Possessor's bolt:** a `StrikeBlow` like the scout's `ShotBlow`. Whether it hit or missed must be reported back to the
  possessor, which no projectile does today.
- **Victim:** `Targeting` and `HitResolver` decide friend and foe from `TeamComponent` alone. Do not just switch the
  victim's team: teammates, pets and totems would then attack it.
- **Prediction:** the victim's client must stop predicting its own hero and follow the server.
- **Saved effects:** a hero's timed effects go through doors and into saves, so possession has to be left out of both.
- **Party size:** a room is built from its seed alone. The number of players must be saved with the room, which raises
  `GameSave.VERSION`; changing how fights are rolled raises `GeneratedRooms.VERSION`.
- **Depths:** `RouteTunings` starts new tunings at depths 1, 3 and 6. Depths 4 and 5 need their own.

## Build order

Each step can be played by itself.

1. Dazed, invulnerability per attacker, even XP split.
2. Designed groups and party size.
3. Phalanx orc.
4. Healer.
5. Possessor. Last, because it is the riskiest.

Use recolored orc sprites until the mobs prove fun. Play every step alone and with two clients.

## To settle while building

- Health, damage and speed of the three mobs, the healer's beam range and the speed of the bolt.
- The exact groups and how often each appears.
- Whether 8 s without control is too long for the victim's player.

## Later

- **Disruptor:** slows or knocks heroes back from range, so the party keeps moving.
- **Shielded construct:** makes one ally invulnerable through a visible tether. Break line of sight, or hit the construct
  during its charge.
- Bosses, and enemy stats that rise with depth. Neither depends on this document.
