# Designing skill trees with archetypes

Rules for designing a hero's skill tree, inspired by Wynncraft's class ability trees. Each hero has one tree; three
archetypes (play styles) live in it. Numbers here are starting points: they will be checked later by code that tests
how well builds cover the tree.

## Words

- **Ability**: one of the hero's four cast abilities, one per combo: `RRR`, `RRL`, `RLR`, `RLL`.
- **Spine**: the middle column of the tree. It holds the four abilities and a few shared stat nodes.
- **Root**: the first node of the tree. It is always an ability.
- **Archetype**: a play style of the hero (tank, damage, support). Each archetype is a **region** of the tree beside
  the spine.
- **Signature ability**: the one ability an archetype cares about most. Its change, milestone and final form are on it.
- **Theme**: what the archetype wants to happen in a fight (getting hit, killing, healing allies). Its nodes make that
  happen more or reward it.
- **Counter**: how many nodes of an archetype a build owns.
- **Upgrade**: the ability does the same job, better.
- **Change**: the ability does a different job.
- **Milestone**: a big upgrade halfway down an archetype, on its signature ability.
- **Final form**: the last, biggest upgrade of an archetype, on its signature ability.

## The shape of a tree

1. One tree per hero. The spine runs down the middle with the four abilities in order, top to bottom.
2. The root is an ability, at the top of the spine. Every build owns it.
3. Heroes start with no abilities: all four are bought on the spine, cheaply. The root ability cannot be skipped; any
   of the other three can, which leaves its combo empty and frees its points.
4. A few shared stat nodes sit on the spine between the abilities. They belong to no archetype, and paths between
   regions cross through them.
5. Three archetype regions sit beside the spine (left, centre, right). Top of the tree is early game, bottom is late
   game.
6. A node can be bought once it is connected to a node you own.
7. Each archetype's nodes are reached by walking its own region: a node links to the node above it in the region. Only
   the top of a region links to the spine. A node that upgrades or changes an ability also needs that ability.
8. Each archetype's nodes sit level with the ability they touch, so its path follows the spine down and ends at its
   final form.
9. Every node's column and row are chosen by the designer and stored with the node.

## The three archetypes

1. Every hero has exactly three: one tank or control, one damage, one support or utility. Since no two players share
   a hero, this lets any party cover every role.
2. Each has a different verb (hold, hit, heal), one theme and one signature ability. Archetypes do not share a
   signature ability. The root ability may be a signature ability.
3. Each must work for a solo player, and each must give something to the party.
4. Archetypes are never declared. A build's archetype is wherever its points went; the skill tab shows each
   archetype's counter.

## Kinds of node

| Node | What it does | Archetype | Locks anything? |
|---|---|---|---|
| Ability | One of the four abilities | None (spine) | No |
| Shared stat | Small bonus every archetype wants, connector between abilities | None (spine) | No |
| Stat | Small bonus to a stat the archetype uses | Its region | No |
| Shared upgrade | Improves something every version of the ability has: duration, area, cooldown, mana cost, how many at once | Its region | No |
| Power upgrade | "+20% totem power": each version of the ability reads it its own way (more damage, more healing) | Its region | No |
| Change | Gives the ability a different job (Spike Totem hurts enemies, Mending Totem heals allies) | Its region | Yes: the other change of the same ability |
| Version upgrade | Improves one version only ("Mending Totem also cleanses"); needs its change | Its region | No |
| Milestone | Big upgrade halfway down, on the signature ability | Its region | No |
| Final form | Last, biggest upgrade of the signature ability | Its region | No |

Every node belongs to one archetype or, on the spine, to none. There are no nodes shared by two archetypes: a hybrid
build mixes nodes from two regions instead.

Every node is tied to an ability or is a plain stat. No free-floating passive effects, and no extra key or extra cast:
the final form is a stronger version of an ability the hero already has.

## Rules for upgrades and changes

1. **An upgrade must make sense for every version of the ability it sits before.** "+damage" breaks once the totem
   heals, so before a change use only shared upgrades and power upgrades.
2. **A change is a new job, not a bigger number.** If two ideas could both be true at once, they are upgrades, not
   changes.
3. **Each archetype has exactly one change on its signature ability**, and at most one more change on another
   ability.
4. **The extra change may sit on another archetype's signature ability**, where it locks that archetype's change
   (Sentry Totem against Mending Totem). That only ever stops hybrids, never a pure build.
5. **At most two changes per ability.** Some abilities get no change at all, only upgrades.
6. **One change per ability per build.** Two changes of the same ability lock each other: an ability does one job.
7. **Rival changes sit on the same row, next to each other where their two regions meet.** Each is still reached by
   walking its own region, so they do not share a parent, but the player sees both together. Each change's tooltip
   names the change it locks.
8. **Version upgrades come after their change** and need it. Players on the other change never see them; nothing is
   locked.
9. **A choice on one ability never locks a different ability.** That would leave a combo with nothing worth casting.
10. **The milestone and the final form build on the archetype's change of its signature ability.** They change how
    the ability works, through values the ability reads, not by adding a new cast.
11. **Upgrades from other archetypes always stay buyable.** That is where hybrids and experiments happen.

## The counter and gates

1. The counter counts the archetype's nodes a build owns. Every node of the region counts as one: stats, upgrades,
   changes, version upgrades, the milestone.
2. Because cheap stats count too, keep each region's stat nodes few, so a gate cannot be reached by buying filler.
3. The milestone needs about a third of its region's nodes; the final form about two thirds. Exact values are tuned
   later.
4. Nodes never require a hero level: the point budget (1 point per level, level cap 30) already paces them.

## Locks and freedom

1. Only changes lock. Upgrades, stats, milestones and final forms never lock anything.
2. Keep locks shallow: a change sits in the middle of the tree, with only a couple of nodes behind it before the final
   form. Regretting a change costs a few points, not a branch.
3. No region is reachable only through a change. Every archetype can also be entered through stats and shared
   upgrades.
4. No node needs another archetype's change.
5. Skipping an ability shuts off its changes, milestone and final form: an archetype whose signature ability is
   skipped cannot finish.
6. The point budget buys roughly a third of the tree. A pure build reaches its final form with 2 or 3 points to
   spare. A hybrid may own two milestones, but no build ever owns two final forms.
7. Every node should be in at least one sensible build. A node in no build is dead: make it cheaper, move it or cut it.
   A node in every build is mandatory: make it a shared spine node.

## How to design one tree

1. **Hero fantasy.** One sentence: what the hero feels like and what only it does.
2. **Three archetypes.** For each: role (tank or control, damage, support or utility), verb, theme, signature
   ability.
3. **Four abilities.** Pick the root. For each ability: its job, and the list of things every version of it will
   share (duration, area, cooldown, mana, count). Those are its shared upgrades.
4. **Final forms first.** One per archetype, on its signature ability: the moment that says "now I am a Bulwark".
   Then the milestone that leads to it.
5. **Ask each archetype about each ability.** "How would this archetype do this ability?" If the answer is the same
   job done better, it is an upgrade. If it is a different job, it is a change: one on the signature ability, at most
   one elsewhere.
6. **Fill each archetype's path, top to bottom:** a stat, shared or power upgrades, the change on its signature
   ability, version upgrades, the milestone, one upgrade that hints at the final form, the final form. Add stats only
   where the path needs filler.
7. **Place it.** Abilities and shared stats on the spine, each archetype in its region, each node level with the
   ability it touches, rival changes side by side where their regions meet.
8. **Connect it.** Each node links to the one above it in its region; only the top of a region links to the spine.
9. **Check builds.** Write the three pure builds and a few hybrids. Look for dead nodes, mandatory nodes, locks that
   cut off a region, and builds that reach two final forms.
10. **Numbers last.** Costs, values, gates and the budget get tuned once the structure holds, tested by code.

## Example: Paladin

Sample content to show the rules, not final design.

| | Bulwark | Zealot | Warden |
|---|---|---|---|
| Role | Tank | Damage | Support |
| Theme | Getting hit | Kills | Allies healed |
| Signature ability | Shield Bash (`RLL`) | Dash (`RRR`, the root) | Spike Totem (`RRL`) |
| Change | Guard: Bash becomes raising the shield, blocking hits from the front and taunting | Crusader Leap: Dash becomes a leap that smashes where you land | Mending Totem: the totem heals allies instead of hurting enemies |
| Final form | Bastion: while guarding, allies behind you take no damage and blocked hits charge a counter-bash | Comet: the leap calls down a pillar of light; kills reset its cooldown | Sanctum: healing totems link with beams; allies on a beam heal |

Zealot's extra change is Sentry Totem (the totem shoots enemies). It sits next to Mending Totem on the same row,
where the Zealot and Warden regions meet, and the two lock each other: a Zealot and Warden hybrid must pick one, while
a pure Warden never misses it. Shared upgrades of the totem (lasts longer, bigger area, "+totem power") come before
both changes and work with either. Strength gets no change: every archetype only upgrades it.
