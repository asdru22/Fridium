# The Archer

The whole tree is built (`content/skills/ArcherSkills`); its numbers are not balanced yet (plan: `docs/archive/plan-2026-22.md`). The
tree, with every node, link and cost, is drawn in `archer-skill-tree.drawio`; the rules it follows are in
`docs/skill-tree-design.md`. Costs, gates and numbers are placeholders.

**Fantasy:** the Archer picks the spot and the target: always out of reach, and whatever it aims at dies first.

## Abilities

Top to bottom on the spine. The Sentry and Healing Totems leave the tree; artefacts still plant such totems.

- **Arrow Rain** (`RRL`, the root): arrows fall on the spot under the cursor.
- **Powder Keg** (`RLR`): puts a keg at the cursor, up to 3 tiles away. Hitting it blows it up, which hurts foes only and
  pushes them away.
    - Whatever the Archer itself shoots sets it off: arrows of the bow, Light Beam, Arrow Rain, artefacts, in every version.
      Pets, totems, other heroes, burning or thorny ground and bursts of stuck arrows do not.
    - A keg uses up an arrow, or its pierce, as a foe does. A foe in front of it stops an arrow that does not pierce.
    - Foes ignore it. One that is replaced or stood for 10 s unused is gone without a blast.
- **Grappling Hook** (`RRR`): throws a hook to the cursor, up to 10 tiles away, that pulls the Archer to where it lands. A wall or
  raised block in the way catches it earlier, and the Archer is pulled up against that. Holes, invisible walls and the map's
  edge stop it, and the Archer lands just before them. No damage and no change.
    - Only High Ground (Deadeye) lifts the Archer on top of a block.
    - It cannot be thrown at a cursor less than a tile away.
- **Light Beam** (`RLL`): a fast bolt of light.

The shared stats between them: Light Feet (move speed), Deep Focus (max mana), Keen Eye (crit chance).

## Archetypes

All three deal damage, each in its own way.

| | Trapper | Skirmisher | Deadeye |
|---|---|---|---|
| Style | Area damage | Arrow spam | Single heavy shot |
| Signature ability | Powder Keg | Arrow Rain | Light Beam |
| Change | Minefield: three weaker kegs in a triangle, which also go off when a foe steps on them | Rain Shots: casting drops nothing, but for a few seconds each normal shot also drops arrows where it hits | Charged Shot: casting starts a charge, attacking releases it as one huge bolt |
| Milestone | Chain Reaction: two sets can stand at once, and a blast sets off the kegs in its reach, each harder than the one before | Pincushion: arrows stay stuck in foes, and the 8th in one foe makes them all burst | Overcharge: keep charging past full, draining mana, for an even bigger bolt |
| Final form | Big Bang: the last keg of a chain of three or more reaches twice as far, and hits harder for each keg before it | Recall: when Rain Shots ends, every stuck arrow flies back to the Archer, hurting all in its way | Eternal Light: casting starts a beam at once, which shines until the Archer attacks or runs out of mana |

- **Eternal Light** needs no charging and no second click: the beam starts with the cast, weak, and grows as the charge would
  have, up to the power of a full one, Overcharge included, about 3 seconds later. The beam trails the cursor with some
  weight, so it is harder to aim. The Archer walks slower while charging and firing, but can cast abilities, the hook too.
- **Burn Through** (Deadeye): the charged bolt ignores part of a foe's defense, and so does Eternal Light.
- **A chain** (Trapper) goes off one keg after another, the nearest first, so there is always one last keg for Big Bang. Its
  wider blast sets off no more kegs. The kegs of one Minefield stand 2.6 tiles apart and a blast reaches 2: they are in
  reach of one another thanks to Big Barrel, which everyone with Chain Reaction owns.
- **Scorched Earth** (Trapper): burning ground of several blasts does not add up where it overlaps.
- **Salvage** (Trapper): the limit of 3 s counts for each cast, so killing a crowd with one Minefield does not make the next
  one free.
- **Endless Rain** (Skirmisher): each Pincushion burst makes Rain Shots last a little longer, up to a limit.
- **Final forms have gate 7**, the default. A higher one would force a side node, and then Big Bang and Recall could not
  be reached with all four abilities.
- **Points to spare:** a pure build has 5 (Trapper), 6 (Skirmisher) or 3 (Deadeye) left at its final form. The Trapper and
  the Skirmisher skip more of the spine, and need 4 and 5 of them to own all four abilities.
- **Between milestone and final form** each archetype has an extra stat and version upgrade. They sit that low so that any
  two milestones still fit in 30 points.
- **Heavy Arrow** is the Deadeye's extra change, on Arrow Rain, and locks Rain Shots: one huge arrow lands after a short
  warning, hits hard and stays as a totem with health. Foes near it take more damage from everyone.
- **Deep Impact** (Deadeye, on Arrow Rain): the foe nearest the middle of where it lands takes double damage. It works with
  every version of Arrow Rain: needing Heavy Arrow, it was too expensive for any build with a final form.
- **Retrieval** (mana for walking over arrows in the ground) leaves the arrows where they are, so Recall still gets them.
- **Bosses:** Ambush stuns them like any foe.
- **Full Quiver** (more arrows fall) drops a few arrows around a Heavy Arrow.
- **Parting Shots** (Skirmisher, on Grappling Hook): as the hook pulls the Archer away, 4 arrows fly at the nearest foes, one
  each, then again from the nearest. It shoots none without a foe within 7 tiles that no block hides.
- **Nail Bomb** (Skirmisher, on Powder Keg): each blast throws 8 arrows in all directions. They set off no keg.
- **Long Shot** (Deadeye, on Powder Keg): a keg hit from at least 5 tiles away hurts more. That is further than a keg can be
  placed without Long Throw, so the Archer has to step back or use the hook first. One set off by a step or a chain gets
  nothing.
- **No node ties two abilities together**, such as "Arrow Rain hits harder on foes your kegs hurt". Abilities may combine
  well by what they do, but no node says so.

## Dropped ideas

- Recoil on the Light Beam to move with: the Grappling Hook does that.
- Markers under every arrow that turn into electric fields after 6 s: became the Electric Field, itself dropped now.
- Tripwire (an electric wire between the next two arrows) and its change Electric Field (a triangle between three), replaced
  by Powder Keg and Minefield. Their code is kept in `archive/`.
