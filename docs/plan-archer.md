# Plan: the Archer's archetype skill tree (December 2026)

Builds the tree agreed in `docs/design/archer.md` and drawn in `docs/design/archer-skill-tree.drawio`: 46 nodes, four
abilities, three archetypes (Trapper, Skirmisher, Deadeye). The rules it follows are in `docs/skill-tree-design.md`, and the
Paladin's plan, `docs/archive/plan-2026-16.md`, is the example for everything not said here.

"Default" marks a detail filled in while writing this down, not one that was discussed: change it freely. Every number is
a starting value to tune by playing.

After each step: `gradlew.bat test --parallel` passes, then a quick look in the game (`-Dfridium.room=testroom
-Dfridium.hero=archer`, and two copies for anything networked). Each step updates the `docs/claude/*.md` files it makes stale
and adds its texts to both bundles (`strings.properties`, `strings_it.properties`). The game stays playable after every
step, and the Mage and the Rouge keep their trees unchanged.

## Findings

What the code does today that the tree runs into.

### The tree as drawn breaks two tested rules

`ArchetypeRulesTest` checks every tree with archetypes. The drawn tree breaks two of its rules:

- **Detonation and Recall cannot be reached with all four abilities**: that takes 31 points, and a hero has 30. Raising the
  gates to 9 causes it, as it forces a side node.
- **Deep Impact is in no build that reaches a final form.** With Steady Hand and Heavy Arrow it takes 6 points, and since the
  new nodes no build has 6 left.

Two small changes fix both. The table below has them, and passes the real `ArchetypeRules` (tried on 2026-12-29):

- **All final forms go back to gate 7**, the default. `SkillNodeBuilder` then needs no gate of its own per node.
- **Deep Impact becomes an ordinary upgrade below Steady Hand**, for every version of Arrow Rain: the foe nearest the middle
  of where it lands takes double damage. It moves to column 7, row 3.

Pure builds then have 5 (Trapper), 6 (Skirmisher) and 3 (Deadeye) points to spare. The 2 or 3 of the design rules cannot be
had for all: reaching a final form with all four abilities needs at least 4 spare for the Trapper and 5 for the Skirmisher,
whose paths skip more of the spine. The finished Paladin has 8, 6 and 4.

### Missing for the tree

- The test wants one archetype per role, but the Archer has three of `Role.DAMAGE`.
- The test wants four abilities on the spine as soon as a tree has archetypes, so Grappling Hook and Tripwire come before
  the first region.
- `HeroSheetData.toStart` refuses a skill id its tree does not have, so an old save with an Archer in it would not load.
- A skill can give stats and `AbilityUpgrade`s, but no `Perk`. Quick Reload has to know of every weapon hit.
- The Mage and the Rouge use the Sentry Totem, the Healing Totem and `Stat.LIGHT_BEAM_BOUNCES`. They leave the Archer's tree
  only, not the code.

### Missing for the abilities

- **Nothing tells where a projectile ended.** `ProjectileSystem` despawns it on its last target, at the end of its range or
  outside the level, and sticks it in the ground for 1.2 s. Tripwire needs that place, Rain Shots too.
- **Nothing in the world is a line that hurts.** The warlord's spear wall links mobs and draws lines between them
  (`LinksField`, `LinkDraw`), but the lines do nothing and need an entity at each end.
- **A projectile can only be slowed** (`SlowedComponent`, a pace below 1), not sped up, and `ProjectileComponent.hit` cannot
  change in flight.
- **A left click always attacks.** A charge has to take the click before `ShootInputSystem` does, and the client's
  `AttackMirror` must not start its bar for it.
- **`Stun` may only be given to a mob that is not committed**: it takes the `CommittedComponent` off when it ends, which would
  break a rush or slam under way.
- **Hits cannot ignore defense**, which Burn Through needs.
- `TotemSpawner.plant` plants at its owner's feet. Heavy Arrow lands at the cursor.

What is there already: a dash is predicted by the client whatever starts it, with an upward push too (`LeapAbility`);
`Effects.STUNNED`; `Aftermath.Pull`, which leaves bosses alone; projectiles that turn to a goal (`ProjectileComponent.goal`);
totems with health that wear down.

## Decisions

The rules of each ability are in `docs/design/archer.md`. These fill its gaps.

### Rules

- **Grappling Hook** needs something to hold: it flies 6 tiles toward the cursor and pulls the hero up against the first
  wall or raised block it meets. On open floor it comes back and does nothing, mana and cooldown spent. It passes foes
  without hurting them. It is refused while another pull runs. With **High Ground** the pull goes in an arc onto the block
  it holds, up to 2 blocks higher (default).
- **Ambush**: a mob in the middle of a rush or slam is not stunned. The trap stays for it, the landing does nothing to it.
  The trap stuns the first foe that steps on it and is gone after 6 s (default).
- **Tripwire** uses the next two attacks, not shots that a perk repeats. Without a second one within 6 s it is lost
  (default). One wire or field stands per Archer; a new one replaces it (default).
- **A wire's end** is on the ground below where its arrow stopped, for bows whose arrows fly on or jump too: the last place.
- **Electric Field** needs all three sides free. If a wall blocks one, the free sides stay as plain wires (default).
- **Accelerator**: a projectile is boosted once, however many lines it crosses. It counts for all heroes, pets and totems.
- **Rain Shots** drops 15% of Arrow Rain's arrows around where each shot ends: two, three with Full Quiver (default). At most 40 arrows lie on the ground for one
  Archer; the oldest goes first (default), so snapshots stay small.
- **Recall**: arrows fly back through walls (default), and each hits a foe once, the one it was stuck in too.
- **Charging** slows the walk. Casting Light Beam again while charging does nothing. Dying, leaving through a door and
  changing weapon end a charge and an Eternal Light, and give no mana back (default).
- **Where time stands still**, as in the lobby, Overcharge and Eternal Light drain nothing, and both end after 5 s
  (default): mana does not refill there.
- **Burn Through** counts for Charged Shot and Eternal Light alike.

### How it is built

- **Hooks as the Paladin has them.** Each ability gets its own `AbilityUpgrade` interface (`HookUpgrade`, `WireUpgrade`,
  `RainUpgrade`, `BeamUpgrade`) with hooks that do nothing by default, and each node is one class in `combat/upgrades/`.
  Abilities never ask which skill a hero has.
- **Changes are abilities of their own**: `Abilities.ELECTRIC_FIELD`, `RAIN_SHOTS`, `HEAVY_ARROW` and `CHARGED_SHOT`, bound
  over the one they change.
- **Grappling Hook's pull is a `DashComponent`** whose `DashHits` hits nobody and calls the `HookUpgrade`s, so prediction needs
  nothing new.
- **A projectile tells its end once** through a `ProjectileEnd` it may carry: called with the place when it sticks,
  hits its last target, or runs out of range or level. `ProjectileSystem` knows nothing of wires.
- **A wire is an entity** with a `WireComponent`: its corners, whether it is closed, time left, owner and hit. `WireSystem`
  runs it, after `ProjectileSystem`. It is its own hit source, as Arrow Rain is, so its invulnerability frames do not
  shield foes from arrows. The crossing test is plain geometry in a class of its own, tested alone.
- **Clients draw it** as a new `NetKind.WIRE`, with its corners in a new `StateField`.
- **Charge and beam** are one `ChargeComponent` and one `BeamComponent`, both `ControlComponent`s so that `DeathSystem` strips
  them. `ChargeSystem` runs right after `PlayerInputSystem` and takes the attack click. A `StateField` sends the charge, for
  the HUD and so that `AttackMirror` leaves the click alone.
- **The beam's aim lags on the server**: it turns toward the cursor by a set number of degrees per second. The client draws
  the direction it is sent, nothing is predicted.
- **Heavy Arrow is a totem**: a `TotemDef` with a `TotemAction` that renews an effect with more `DAMAGE_TAKEN` on foes in
  reach, planted by a new `TotemSpawner.plantAt`.

## The tree

### Spine

| Id | Kind | Cost | Cell | Below | Touches | What it does |
|---|---|---|---|---|---|---|
| `arrow-rain` (`RRL`) | ABILITY | 1 | 4,0 |  |  | Arrows fall on the spot under the cursor |
| `light-feet` | STAT | 1 | 4,1 | arrow-rain |  | + move speed |
| `tripwire` (`RLR`) | ABILITY | 1 | 3,2 | light-feet |  | Your next 2 arrows get an electric wire between them that hurts foes crossing it |
| `deep-focus` | STAT | 1 | 4,3 | light-feet |  | + max mana |
| `grappling-hook` (`RRR`) | ABILITY | 1 | 3,4 | deep-focus |  | Throws a hook toward the cursor that pulls you up against the first wall or raised block it meets |
| `keen-eye` | STAT | 1 | 4,5 | deep-focus |  | + crit chance |
| `light-beam` (`RLL`) | ABILITY | 1 | 3,6 | keen-eye |  | A fast bolt of light that flies through foes |

### Trapper: area damage, signature Tripwire

| Id | Kind | Cost | Cell | Below | Touches | What it does |
|---|---|---|---|---|---|---|
| `preparation` | STAT | 1 | 1,1 | arrow-rain |  | + cooldown reduction |
| `long-wire` | UPGRADE | 2 | 1,2 | preparation | tripwire | The wire can be longer |
| `lasting-charge` | UPGRADE | 2 | 0,3 | long-wire | tripwire | Wire or field lasts longer |
| `thorny-ground` | UPGRADE | 2 | 2,3 | long-wire | arrow-rain | Where Arrow Rain lands, the ground hurts foes walking over it for a few seconds |
| `high-voltage` | POWER | 2 | 1,4 | long-wire | tripwire | +20% Tripwire power |
| `ambush` | UPGRADE | 2 | 0,5 | high-voltage | grappling-hook | Leaves a small trap where you took off and stuns foes near where you land |
| `electric-field` | CHANGE | 3 | 1,5 | high-voltage | tripwire | 3 arrows instead of 2: they close a triangle, and everything inside keeps taking damage |
| `blinding-light` | UPGRADE | 2 | 2,6 | high-voltage | light-beam | Light Beam slows the foes it hits for 2 s |
| `closing-net` | MILESTONE | 4 | 1,7 | electric-field | tripwire | The triangle slowly shrinks and drags foes to its middle |
| `feeding-current` | VERSION | 2 | 1,9 | closing-net | tripwire | Each foe that dies inside makes the field last longer |
| `storm-craft` | STAT | 1 | 1,10 | feeding-current |  | + ability damage |
| `overload` | VERSION | 2 | 1,11 | storm-craft | tripwire | The smaller the field gets, the harder it hurts |
| `detonation` | FINAL_FORM | 5 | 1,13 | overload | tripwire | The field explodes when its time is up, harder for each foe caught in it |

### Skirmisher: arrow spam, signature Arrow Rain

| Id | Kind | Cost | Cell | Below | Touches | What it does |
|---|---|---|---|---|---|---|
| `quick-fingers` | STAT | 1 | 6,2 | light-feet |  | + attack speed |
| `accelerator` | UPGRADE | 2 | 5,3 | quick-fingers | tripwire | Projectiles of you and your allies that fly through it get faster and deal more damage |
| `full-quiver` | UPGRADE | 2 | 6,3 | quick-fingers | arrow-rain | More arrows fall; a few also fall around a Heavy Arrow |
| `sharp-rain` | POWER | 2 | 6,4 | full-quiver | arrow-rain | +20% Arrow Rain power |
| `flying-start` | UPGRADE | 2 | 5,5 | sharp-rain | grappling-hook | You attack faster for a few seconds after landing |
| `rain-shots` | CHANGE | 3 | 6,5 | sharp-rain | arrow-rain | For a few seconds, each normal shot also drops arrows where it hits |
| `pincushion` | MILESTONE | 4 | 6,7 | rain-shots | arrow-rain | Arrows stay stuck in foes; the 8th in one foe makes them all burst |
| `quick-reload` | UPGRADE | 2 | 4,8 | sharp-rain | light-beam | Each normal hit makes your next Light Beam cheaper, up to half |
| `retrieval` | VERSION | 2 | 6,8 | pincushion | arrow-rain | Walking over arrows stuck in the ground gives back mana |
| `shrapnel` | VERSION | 2 | 5,9 | retrieval | arrow-rain | Pincushion's burst also hurts foes nearby |
| `barbed-tips` | STAT | 1 | 6,10 | retrieval |  | + crit damage |
| `endless-rain` | VERSION | 2 | 6,11 | barbed-tips | arrow-rain | Each Pincushion burst makes Rain Shots last a little longer, up to a limit |
| `recall` | FINAL_FORM | 5 | 4,13 | endless-rain | arrow-rain | When Rain Shots ends, every stuck arrow flies back to you, hurting all in its way |

### Deadeye: single heavy shot, signature Light Beam

| Id | Kind | Cost | Cell | Below | Touches | What it does |
|---|---|---|---|---|---|---|
| `steady-hand` | STAT | 1 | 8,1 | light-feet |  | + ability damage |
| `deep-impact` | UPGRADE | 2 | 7,3 | steady-hand | arrow-rain | The foe nearest the middle of where it lands takes double damage |
| `first-shock` | UPGRADE | 2 | 9,3 | steady-hand | tripwire | Your Tripwire hurts each foe twice as much the first time |
| `heavy-arrow` | CHANGE | 3 | 7,5 | steady-hand | arrow-rain | One huge arrow falls and stays as a totem; foes near it take more damage from everyone |
| `high-ground` | UPGRADE | 2 | 9,5 | steady-hand | grappling-hook | The hook also pulls you up onto the raised block it holds |
| `long-sight` | UPGRADE | 2 | 8,6 | steady-hand | light-beam | Light Beam reaches farther |
| `beam-power` | POWER | 2 | 8,7 | long-sight | light-beam | +20% Light Beam power |
| `charged-shot` | CHANGE | 3 | 8,8 | beam-power | light-beam | Casting starts a charge; attacking releases it as one huge bolt |
| `overcharge` | MILESTONE | 4 | 8,9 | charged-shot | light-beam | Keep charging past full, draining mana, for an even bigger bolt |
| `sure-footing` | VERSION | 2 | 8,10 | overcharge | light-beam | You are slowed less while charging or firing |
| `deep-breath` | STAT | 1 | 8,11 | sure-footing |  | + mana regen |
| `burn-through` | VERSION | 2 | 8,12 | deep-breath | light-beam | The charged bolt ignores part of a foe's defense |
| `eternal-light` | FINAL_FORM | 5 | 8,13 | burn-through | light-beam | Casting starts a beam at once, weak at first and soon at its strongest, until you attack or run out of mana |

Cells are column, row. Heavy Arrow and Rain Shots are rivals, side by side on row 5.

## Steps

1. **Fix the tree, and the rules it is tested by.** Done.
   - The two changes above, in the drawing and in `docs/design/archer.md`.
   - `ArchetypeRules` lets roles repeat; the Javadoc of `Archetype.Role` follows.
   - `PlannedArcher`, a test class like `PlannedPaladin` with the table above. `ArchetypeRulesTest` checks it.
   - The design rule about 2 or 3 spare points says instead: enough for all four abilities, and no more than about 8.

2. **Grappling Hook.** `HookAbility`, `HookSystem` and `HookUpgrade`, with its rope drawn, tested without a skill. Done.
   - Tests: it holds a wall and a full block and nothing else, never past its range, hurts nobody, and `MovementTest` finds
     prediction and server at the same place.

3. **Tripwire.** `ProjectileEnd`, `TripwireAbility`, `WireComponent`, `WireSystem`, the network kind and its drawing (a
   jagged line of pixels, flickering), and its sounds. Done.
   - Tests: a wire between two arrows; an end at the feet of a foe that was hit; cut short at its longest length and by a
     wall; a foe in it is hurt every half second and one beside it never; allies pass; a repeated shot does not count; it
     goes with its owner.
   - Casting gives an effect, `Effects.TRIPWIRE`, so the time left for the two shots shows as an icon.
   - Any block too high to step on cuts a wire short, not only a wall.
   - Left for step 5, where they are first used: `WireUpgrade`, and closing the wire into a field.

4. **The new spine.** `ArcherSkills` with the seven spine nodes and no archetypes yet. The skills of the old tree go from it,
   with the texts nobody else uses. Done.
   - No text went: the Mage and the Rouge still use every one.
   - Old saves: skills a tree no longer has are dropped, and the points spent on them are given back, up to what the level
     ever gave. So are skills the new tree would not open, such as Light Beam without Keen Eye. Default: this needs no new
     `GameSave.VERSION`, and games go on.
   - Until step 7 the Archer has fewer skills than before. Steps 4 and 5 should be released together.
   - Tests: an old Archer save loads with all its points.

5. **Trapper.** Its 13 nodes. New: Electric Field, `Effects` for the slow of Blinding Light, Closing Net's pull (bosses are
   slowed instead), Ambush's trap, Thorny Ground's area, Detonation. Preset `trapper`. The Archer joins `UNFINISHED` in
   `ArchetypeRulesTest`. Done, but for the look in the game.
   - Tests: inside and outside of a triangle; a blocked side makes no field; it shrinks to its middle and never turns inside
     out; a boss is not dragged; a mob in a rush is not stunned; Detonation counts whom it caught.
   - Electric Field with a side longer than allowed is drawn in toward its middle instead of failing (default). With one side
     blocked the other two stay as one plain wire, which Closing Net, Feeding Current, Overload and Detonation leave alone.
   - A field that a new one replaces does not explode; only one whose time is up does (default).
   - Closing Net shrinks evenly over the time that is left, so Feeding Current also slows the shrinking (default). It drags
     at 1.5 tiles per second, slower than mobs walk. Mobs in the middle of a rush or slam are slowed like bosses.
   - Bosses in the net and foes hit by Blinding Light get the same effect, `Effects.HINDERED`.
   - The trap (0.6 tiles), the thorns and the explosion show as coloured circles on the ground (`AreaLook`).

6. **Skirmisher.** Its 13 nodes. New: Rain Shots, arrows that stay (`StuckArrowsComponent` on a foe, a longer stay on the
   ground), Pincushion, Retrieval, Recall, Accelerator's boost, and `SkillNodeBuilder.perks(...)` for Quick Reload. Preset
   `skirmisher`. Done, but for the look in the game: it starts and Rain Shots drops arrows that hurt, nobody judged how it looks.
   - A foe shows how many arrows are in it by an effect icon with a number (default); arrows drawn on its body can come later.
   - Tests: the 8th arrow bursts and empties the count; arrows of two Archers count apart; the cap of 40; Recall hits each
     foe once per arrow; Retrieval leaves the arrows; a projectile is boosted once in a field; Quick Reload stops at half
     price and starts over after a cast.
   - Every arrow of Rain Shots, shot or dropped, stays 10 s, in the ground or in a foe (default). Each foe an arrow hits counts
     one, also when it flies on or jumps. Sunbeams do not stick, and shots a perk repeats drop nothing.
   - Dropped arrows fall 0.16 s apart, longer than a foe's invulnerability frames. Their circles are not shown.
   - Retrieval gives mana once per arrow, and an arrow walked over with full mana keeps it (default).
   - Recall also takes the arrows in foes, not those still in the air, and does nothing if the Archer died (default).
   - Quick Reload's hits are lost 10 s after the last one (default).
   - The icon on a foe shows the count of the Archer with the most arrows in it.
   - Thorny Ground no longer piles up: a rain on thorns that reach as far renews them instead.

7. **Deadeye.** Its 13 nodes. New: Heavy Arrow, Charged Shot, Overcharge, Eternal Light, Burn Through (a share of defense a
   `Hit` ignores), High Ground's arc. Preset `deadeye`. The Archer leaves `UNFINISHED`. Done. Filmed with scripted input in the
   test room; the 100 ms of delay is only simulated (`ChargeOverDelayTest`), nobody played it over the internet yet.
   - This is the riskiest step. Build Charged Shot first and try it with 100 ms of delay before going on to Eternal Light.
   - Tests: a click while charging fires the bolt and no arrow; the charge ends with death, a door and a change of weapon;
     the beam ends without mana and on a click; abilities can be cast meanwhile; it turns no faster than its limit; High
     Ground lands on a block of 2 and not of 3; Heavy Arrow and Rain Shots lock each other.
   - Changed after the first try: Eternal Light is not charged and released. Casting starts the beam at once, weak, and it grows
     as the charge would have, to a cap. Its mana drain no longer rises, and Overcharge grows the beam for no more mana: with it,
     the mana was gone before the cap.
   - A hit of the beam deals 15% of what a bolt charged for as long would (default). It gives no invulnerability frames and
     ignores those of others.
   - Overcharge takes 1.6 s, 40 mana in all, and stays as it is without mana. The charge bar turns yellow for it.
   - The preset spends its 3 spare points on side skills and has neither Heavy Arrow nor High Ground: like the other pure
     builds, it is no way to try every node.
   - Heavy Arrow's totem can be destroyed like any other. One aimed into a wall stands beside it, toward the archer.
   - Fixed on the way: projectiles were never drawn bigger than normal, whatever their scale, Fireballs of artefacts neither.

8. **Balance and clean-up.** Tune the numbers below by playing each preset alone and in a party, look at the size of
   snapshots with Rain Shots, bring `docs/claude/game.md` up to date, and move this plan to `docs/archive/`.

## First numbers

They live in the content classes, nowhere else.

| What | Value |
|---|---|
| Light Feet, Deep Focus, Keen Eye | +0.3 tiles per second, +20 mana, +5% crit chance |
| Preparation, Quick Fingers, Steady Hand | +10% cooldown reduction, +0.2 attacks per second, +10% ability damage |
| Storm Craft, Barbed Tips, Deep Breath | +10% ability damage, +25% crit damage, +1 mana per second |
| Arrow Rain | as today: 25 mana, 15 arrows of 10 damage; Full Quiver +5 arrows, 5 around a Heavy Arrow |
| Tripwire | 25 mana, 8 s cooldown, 6 tiles at most, 6 s, 6 damage every 0.5 s |
| Long Wire, Lasting Charge | +3 tiles, +3 s |
| Grappling Hook | 20 mana, 6 s cooldown, 6 tiles, thrown at 30 and pulls at 18 tiles per second |
| Ambush, Flying Start | stuns 1.5 s within 1.5 tiles; +30% attack speed for 3 s |
| Light Beam | as today: 30 mana, 1 s cooldown, 20 damage, 15 tiles; Long Sight +5 tiles |
| Power nodes | +20% |
| Thorny Ground, Blinding Light | 4 damage every 0.5 s for 4 s; -30% move speed for 2 s |
| Electric Field, Closing Net | 6 damage every 0.5 s inside; shrinks to 40% of its size |
| Feeding Current, Overload | +0.5 s per kill, 3 s at most; up to +50% damage at its smallest |
| Detonation | 30 damage, +20% per foe caught, up to 5 |
| Accelerator | +40% speed, +20% damage |
| Rain Shots, Endless Rain | 6 s, 25 mana, 12 s cooldown, 2 arrows of 6 damage per shot, 3 with Full Quiver; +0.5 s per burst, 3 s at most |
| Pincushion, Shrapnel | 40 damage at the 8th arrow; half of it within 1.5 tiles |
| Retrieval, Recall | 1 mana per arrow; 8 damage per arrow |
| Quick Reload | -10% of the price per hit, 50% at most |
| Heavy Arrow | lands after 0.8 s, 60 damage within 1 tile, stands 8 s, +15% damage taken within 4 tiles |
| Deep Impact, First Shock | double damage |
| Charged Shot | full after 1.2 s, up to 80 damage, -40% move speed; Sure Footing halves the slow |
| Overcharge | up to 160 damage, for 25 mana per second |
| Burn Through | ignores 50% of defense |
| Eternal Light | a hit every 0.2 s for 15% of the bolt, growing as the charge does (1.2 s, and 1.6 s of Overcharge); 15 mana per second; turns 90 degrees per second |

## Risks

- **Eternal Light feels late over the internet.** Its aim lags on purpose, which hides part of the delay. If it still feels
  wrong, the client can draw its own turn ahead of the server's.
- **Rain Shots with fast bows** makes many projectiles and sounds at once. The cap of 40 limits arrows on the ground, not
  those in the air: watch it with Gale worn.
- **Accelerator with a Mage in the party** boosts every fireball. It is meant to, but check it in step 8.
- **Damage that ignores the weapon.** Wires, fields and arrows of an ability must go through `Combat.abilityHit`, or they stop
  growing with the item level.

## Open questions

- Should Detonation get a sound of its own? Now only the wire's end and the hits are heard.
- Sprites and effect icons: the trap, Electric Field and Hindered (now the icons of Tripwire and Slowed), the Heavy Arrow totem, charging;
  Rain Shots, Pincushion, Flying Start and Quick Reload (now icons of other effects); arrows drawn on a foe's body.
  `missing_entity.png` works until they are drawn.
- Should the charge show as a bar over the hero, or in place of the attack bar? Default: in place of the attack bar.
