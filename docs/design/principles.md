# Game design principles

Agreed direction for gameplay and content. `docs/claude/game.md` holds the rules as built; a principle moves there once
it is implemented. Everything in `content/` except the heroes is example or test content, so no principle here depends
on it.

## Core

1. **Simple to play.** Sprites are small and controls are few. Depth comes from combining simple things.
2. **Timing and build decide fights**, mostly those two.
3. **Spam is allowed, reacting is better.** Attacking repeatedly is never punished. The reward comes from reading what
   the monster does and answering it, not from attacking it without pause. Abilities and artefacts give reasons to do
   more than click. Attack speed already limits spam in part.

## Monsters

4. **One behavior, one obvious answer.** Sidestep the charger, flank the shield bearer, reach the healer first, keep
   the bomber away from friends.
5. **Reacting opens the monster.** A correct answer (dodging a lunge, interrupting a cast) leaves it briefly open to
   extra damage.
6. **Every dangerous attack is announced**, early enough to react to despite network delay, and readable on a small
   sprite. Stronger attacks are announced longer.
7. **Depth adds behaviors.** Introduce a behavior alone, then mix it with earlier ones. Health and damage rise only
   enough to keep pace with the party.
8. **Early monsters are easy.** Walking and jumping are enough to avoid every early attack.
9. **Later monsters expect synergy.** They are strong enough that using abilities with your own kit, or with teammates,
   matters.

## Heroes, abilities and items

10. **About 60% of damage from attacks, 40% from abilities and artefacts** over a typical fight.
11. **Basic attacks can beat anything.** Abilities and artefacts give easier or stronger answers, never the only one.
12. **Mana regenerates passively** and is changed through stats. Artefacts may later grant more on kill or crit.
13. **No universal evade.** Defense comes from skills and artefacts and is needed only against later monsters. Every
    hero must be able to get one by then without relying on loot.
14. **Soft jobs.** Everyone deals damage, but the warrior holds and breaks, the archer removes priority targets and the
    mage controls space.
15. **Each source has one role:**
    - Weapons change how you attack: reach, shape, speed.
    - Armor gives survival stats.
    - Artefacts add actions or triggers (on kill, on crit, on jump).
    - Skills grant abilities, upgrade them and open different paths. Stat increases stay minor.
16. **Synergy over numbers.** Abilities should combine with the hero's own kit or with teammates. No build takes
    everything.

## Co-op

17. **Rewarded, never required.** Solo stays possible, so a dead or missing teammate does not end a run by itself.
18. **Set up and cash in.** A few visible states (for example dazed and airborne) let one player create an opening and
    another exploit it. Not a priority yet. They can later live in `content/effects/Effects.java`; an effect only changes
    stats today, so "cannot act" needs extra code.
19. **Balance for 2 to 3 players first**, solo playable, 4 later.
20. **More players means more and more varied monsters**, with only a small health increase. Bosses gain an attack that
    involves more than one hero.

## Bosses

21. A boss mostly combines behaviors the party has already met and adds one new twist per phase.
22. Arena height is part of the fight. Terrain changes only by opening up: a pillar a boss breaks falls for good.

## Challenge and reward

23. **Death stays harsh:** permanent unless revived, and the game ends when everyone is dead. More ways to aid and
    revive teammates will come.
24. **Good play pays in the moment** (faster kills, revive chances). Better loot comes from optional risk, such as harder
    side branches. Loot never depends on individual performance such as top damage. Drops are never shared; only a
    merchant's stock is, which costs coins and always has something for every hero class in the party.

## Checks for new content

- What does this monster ask the player to do, and can they see it coming?
- Does spamming still work, and is reacting clearly better?
- Does this item or skill give an option, or only a number?
- Is it fine solo and with three players?
