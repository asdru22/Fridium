# Designing skill trees with archetypes

Rules for designing a hero's skill tree, inspired by Wynncraft's class ability trees. Each hero has one tree; three
archetypes (play styles) live in it. Numbers here are starting points: they will be checked later by code that tests
how well builds cover the tree.

## Words

- **Ability**: one of the hero's four cast abilities, one per combo: `RRR`, `RRL`, `RLR`, `RLL`.
- **Spine**: the middle of the tree. It holds the four abilities and a few shared stat nodes.
- **Side node**: a node its archetype's final form does not need. Skipping it blocks nothing on the way down.
- **Root**: the first node of the tree. It is always an ability.
- **Archetype**: a play style of the hero (such as tank, damage or support). Each archetype is a **region** of the tree
  beside the spine.
- **Signature ability**: the one ability an archetype cares about most. Its change, milestone and final form are on it.
- **Theme**: what the archetype wants to happen in a fight (getting hit, killing, healing allies). Its nodes make that
  happen more or reward it.
- **Counter**: how many nodes of an archetype a build owns.
- **Upgrade**: the ability does the same job, better.
- **Change**: the ability does a different job.
- **Milestone**: a big upgrade halfway down an archetype, on its signature ability.
- **Final form**: the last, biggest upgrade of an archetype, on its signature ability.

## The shape of a tree

1. One tree per hero. The spine runs down the middle: the root ability, then the shared stats in a chain below it. The
   other three abilities hang off that chain, one beside each stat, in order from top to bottom. No ability is linked
   below another, so skipping one never blocks the way down.
2. The root is an ability, at the top of the spine. Every build owns it.
3. Heroes start with no abilities: all four are bought on the spine, cheaply. The root ability cannot be skipped; any
   of the other three can, which leaves its combo empty and frees its points.
4. The shared stat nodes are few and cheap. They belong to no archetype, and paths between regions cross through them.
5. Three archetype regions sit beside the spine (left, centre, right). Top of the tree is early game, bottom is late
   game.
6. A node can be bought once it is connected to a node you own.
7. Each archetype's nodes are reached by walking its own region: a node links to the node above it in the region. Only
   the top of a region links to the spine. A node that upgrades or changes an ability also needs that ability.
8. No node sits above the ability it touches. An archetype's path follows the spine down and ends at its final form, at
   the bottom of the tree, however high up its signature ability is.
9. Every node's column and row are chosen by the designer and stored with the node.

## The three archetypes

1. Every hero has exactly three. Their roles are chosen for each hero and may repeat: the Paladin has a tank, a damage and
   a support archetype, while the Archer's three all deal damage, each in its own way.
2. Each has a different verb (the Paladin: hold, hit, heal; the Archer: trap, spam, aim), one theme and one signature
   ability. Archetypes do not share a signature ability. The root ability may be a signature ability.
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
| Power upgrade | "+20% totem power": each version of the ability reads it its own way (more defense, more healing) | Its region | No |
| Change | Gives the ability a different job (Shield Totem gives allies defense, Mending Totem heals them) | Its region | Yes: the other change of the same ability |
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
   (Taunt Totem against Mending Totem). That only ever stops hybrids, never a pure build.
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
12. **Nodes on any ability but the signature one are side nodes.** On the way to the final form they would force every
    build of the archetype to buy that ability, and skipping it would block the final form.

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
6. The point budget buys roughly a third of the tree. A pure build has enough points to spare at its final
   form for all four abilities, and no more than about 8. A hybrid may own two milestones, but no build ever owns two
   final forms.
7. Every node should be in at least one sensible build. A node in no build is dead: make it cheaper, move it or cut it.
   A node in every build is mandatory: make it a shared spine node.

## How to design one tree

1. **Hero fantasy.** One sentence: what the hero feels like and what only it does.
2. **Three archetypes.** For each: role (whatever suits the hero, see above), verb, theme, signature ability.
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
7. **Place it.** Abilities and shared stats on the spine, each archetype in its region, no node above the ability it
   touches, rival changes side by side where their regions meet.
8. **Connect it.** Each node links to the one above it in its region; only the top of a region links to the spine.
   Nodes on other abilities branch off as side nodes.
9. **Check builds.** Write the three pure builds and a few hybrids. Look for dead nodes, mandatory nodes, locks that
   cut off a region, and builds that reach two final forms.
10. **Numbers last.** Costs, values, gates and the budget get tuned once the structure holds, tested by code.

## Example: Paladin

The agreed tree, built in `content/skills/PaladinSkills`. Every node, with its links and costs, is drawn in `design/paladin-skill-tree.drawio`, along
with the detailed rules of the totems, Intercept, Judgement and Guard. Costs, values and gates there are placeholders.

The abilities, top to bottom: Dash (`RRR`, the root), Shield Totem (`RRL`: a dome that gives allies defense), Brace
(`RLR`: extra defense on yourself for 5 s) and Judgement (`RLL`: a marked foe takes more damage from everyone).

| | Vanguard | Warden | Bulwark |
|---|---|---|---|
| Role | Damage | Support | Tank |
| Theme | Foes threatening you or an ally | Allies inside its domes | Getting hit |
| Signature ability | Dash | Shield Totem | Brace |
| Change | Intercept: Dash becomes a leap to an ally or foe that hits everything where you land | Mending Totem: the dome heals allies instead of giving defense | Guard: Brace becomes a raised shield that blocks hits from the front; attacking lowers it |
| Milestone | Chain Intercept: a second leap within 2 s is free | Twin Domes: two Mending Totems can stand at once | Challenge: raising Guard taunts foes nearby, and each block makes it last longer |
| Final form | Fallen Star: landing smashes foes in a wide area; a kill there gives one more free leap, once per Dash | Sanctuary: domes heal and shield at once; once per dome, a hero who would die stays at 1 health | Bastion: allies behind Guard take no damage; blocked damage bursts out when it ends |

Bulwark's extra change is Taunt Totem (foes in reach must attack the totem). It sits next to Mending Totem on the same
row, where the Warden and Bulwark regions meet, and the two lock each other: a Warden and Bulwark hybrid must pick one,
while a pure Warden never misses it. Shared upgrades of the totem (lasts longer, more health, "+totem power") work with
either. Judgement gets no change: every archetype only upgrades it, in a side node.

## Example: Archer

The whole tree is built (`content/skills/ArcherSkills`). Every node, with its links and costs, is drawn in `design/archer-skill-tree.drawio`; the detailed
rules of its abilities are in `design/archer.md`.

The abilities, top to bottom: Arrow Rain (`RRL`, the root), Tripwire (`RLR`: an electric wire between the next two arrows
shot), Grappling Hook (`RRR`) and Light Beam (`RLL`). The last one is a signature ability, so the abilities sit closer
together than the Paladin's, to leave room below it.

| | Trapper | Skirmisher | Deadeye |
|---|---|---|---|
| Role | Damage, over an area | Damage, with many arrows | Damage, with one heavy shot |
| Signature ability | Tripwire | Arrow Rain | Light Beam |
| Change | Electric Field | Rain Shots | Charged Shot |
| Milestone | Closing Net | Pincushion | Overcharge |
| Final form | Detonation | Recall | Eternal Light |

Deadeye's extra change is Heavy Arrow, on Arrow Rain, next to Rain Shots on the same row; the two lock each other. The
Grappling Hook gets no change: every archetype only upgrades it, in a side node.
