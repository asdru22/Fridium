# The Archer

The whole tree is built (`content/skills/ArcherSkills`); its numbers are not balanced yet (`docs/plan-archer.md`). The
tree, with every node, link and cost, is drawn in `archer-skill-tree.drawio`; the rules it follows are in
`docs/skill-tree-design.md`. Costs, gates and numbers are placeholders.

**Fantasy:** the Archer picks the spot and the target: always out of reach, and whatever it aims at dies first.

## Abilities

Top to bottom on the spine. The Sentry and Healing Totems leave the tree; artefacts still plant such totems.

- **Arrow Rain** (`RRL`, the root): arrows fall on the spot under the cursor.
- **Tripwire** (`RLR`): the next two arrows shot get an electric wire between them that hurts foes crossing it.
    - Both shots still do their normal damage. An end of the wire is where its arrow stops, also at the feet of a foe.
    - A wire past its longest length stops short, and walls block it.
    - It lasts about 6 s. A foe standing in it is hurt again about every half second.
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
| Signature ability | Tripwire | Arrow Rain | Light Beam |
| Change | Electric Field: three arrows close a triangle, and everything inside keeps taking damage | Rain Shots: casting drops nothing, but for a few seconds each normal shot also drops arrows where it hits | Charged Shot: casting starts a charge, attacking releases it as one huge bolt |
| Milestone | Closing Net: the triangle slowly shrinks and drags foes to its middle | Pincushion: arrows stay stuck in foes, and the 8th in one foe makes them all burst | Overcharge: keep charging past full, draining mana, for an even bigger bolt |
| Final form | Detonation: the field explodes when its time is up, harder for each foe caught | Recall: when Rain Shots ends, every stuck arrow flies back to the Archer, hurting all in its way | Eternal Light: casting starts a beam at once, which shines until the Archer attacks or runs out of mana |

- **Eternal Light** needs no charging and no second click: the beam starts with the cast, weak, and grows as the charge would
  have, up to the power of a full one, Overcharge included, about 3 seconds later. The beam trails the cursor with some
  weight, so it is harder to aim. The Archer walks slower while charging and firing, but can cast abilities, the hook too.
- **Burn Through** (Deadeye): the charged bolt ignores part of a foe's defense, and so does Eternal Light.
- **Overload** (Trapper): the smaller the field gets, the harder it hurts, so it is at its strongest just before Detonation.
- **Endless Rain** (Skirmisher): each Pincushion burst makes Rain Shots last a little longer, up to a limit.
- **Final forms have gate 7**, the default. A higher one would force a side node, and then Detonation and Recall could not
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
- **Bosses:** Ambush stuns them like any foe. Closing Net only slows them, it does not drag them.
- **Full Quiver** (more arrows fall) drops a few arrows around a Heavy Arrow.
- **Parting Shots** (Skirmisher, on Grappling Hook): as the hook pulls the Archer away, 4 arrows fly at the nearest foes, one
  each, then again from the nearest. It shoots none without a foe within 7 tiles that no block hides.
- **Accelerator** (Skirmisher, on Tripwire): projectiles of the Archer and its allies that fly through the wire or field get
  faster and deal more damage. Each projectile gets this once, however many lines it crosses.
- **No node ties two abilities together**, such as "Arrow Rain hits harder on foes your Tripwire hurt". Abilities may combine
  well by what they do, but no node says so.

## Dropped ideas

- Recoil on the Light Beam to move with: the Grappling Hook does that.
- Markers under every arrow that turn into electric fields after 6 s: became the Electric Field.
