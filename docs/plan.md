# Plan: the Paladin's archetype skill tree (December 2026)

Builds the first tree made by the rules of `docs/skill-tree-design.md`: 40 nodes, four abilities, three archetypes
(Vanguard, Warden, Bulwark). The tree is drawn in `docs/design/paladin-skill-tree.drawio`; the node table below holds the
same tree in text. The previous plan is in `docs/archive/plan-2026-15.md`.

The other heroes keep their trees, and those trees must keep working unchanged on the new code.

Each step names the model best suited to it:

- **Opus 5.6** (`claude-opus-5-6`): new seams, network protocol, save format, changes many systems depend on.
- **Sonnet 5.6** (`claude-sonnet-5-6`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a two-client
run for anything networked). Each step updates the `docs/claude/*.md` file it makes stale, and adds its texts to both
bundles (`strings.properties`, `strings_it.properties`).

## Findings

What the code does today that the tree runs into.

### Bug to fix first

- **A taunted mob strikes whoever is nearest, not its taunter.** `ChaseSystem` walks it to `AggroComponent.target`, but
  `StrikeSystem` always strikes `Targeting.nearestHostile`. A hero standing beside a Taunt Totem would take the hits
  meant for it. The taunt amulet has the same fault today.

### Missing for the tree itself

- `SkillNode` knows a cost, needs and a combo. It has no archetype, kind, cell or gate, and no way to say "needs this
  ability" apart from "sits below this node": naming the ability in `Need.all` would draw a line to it.
- `SkillTree.rivals` are all ability nodes with the same combo. A change is bound to the combo of the ability it
  changes, so the ability would count as its own change's rival and lock it.
- `SkillsComponent.canUnlock` and `SkillPick.ALL` each check needs and rivals themselves. A gate added to one would be
  forgotten in the other.
- `SkillsTab` places nodes by depth, centres each row, and makes every column as wide as the longest name.

### Missing for the abilities

- **Totems have no health.** `Targeting` picks any living entity with a team and `HealthComponent`, so giving them health
  is enough for mobs to go for them. Two things follow: `Healing.heal` would heal them, and `TotemSystem` would keep a
  dying one acting. They cannot be shielded by `ShieldAllies`, which needs an `EffectsComponent`.
- **A totem's time is a second gauge**: `TotemComponent.lifeLeft`, sent by `LifetimeField` and drawn by
  `OverheadBarSystem` for things without health. With decaying health (below) it has no job left.
- **Nothing limits how many totems a hero has standing.** Twin Domes ("two can stand at once") means nothing without a
  limit of one. `SummonAbility` already replaces the owner's older pet of the same kind.
- **Effects have one fixed strength.** `EffectDef.bonuses` are constants, so "+20% totem power" and "+20% brace power"
  cannot reach the defense they give.
- **Perks only see hits that landed**, and `PerksComponent.perks` is overwritten whenever gear changes. Blocking,
  absorbing, surviving a killing hit and hitting harder all need a say before the damage is dealt.
- `EffectRule` has `start` and `end` but nothing while the effect lasts (Shared Vigil, Bastion).
- `Ability.manaCost()` cannot depend on the caster (cheaper or free casts), and a cast cannot be refused for lack of a
  target.
- `DashSystem` hits everything passed. A leap hits only where it lands.

## Decisions

### Rules agreed for the Paladin

- **Every totem in the game has health**: 50% of its owner's max health, 100% for Taunt Totem, fixed when planted. Mobs
  go for whatever is nearest, totems included. Totems are never healed or shielded.
- **A totem's health is its time to live**, like a building in Clash Royale. It loses the same amount every second, so
  that untouched it reaches 0 exactly when its lifetime is over: a totem of 100 health that lasts 20 s loses 5 a second.
  Every hit it takes brings the end closer (25 damage costs that totem 5 s). There is no separate timer.
- **More health does not mean more time.** The loss per second is max health divided by lifetime. Sturdy Totem and a
  tankier owner make a totem survive more hits; only Lasting Totem makes it stand longer.
- **Intercept** lands on the ally or foe nearest the cursor, or on the cursor if nobody is there. It passes over foes;
  walls stop it.
- **Judgement** marks the foe nearest the cursor for 6 s, one at a time; a new mark replaces the old one. The marked foe
  takes 20% more damage from heroes, pets and totems.
- **Guard** lasts a set time like Brace. The hero walks slower, faces the cursor and can cast abilities. Attacking ends
  it, and that attack goes through.
- **Free leaps**: Chain Intercept gives one free leap within 2 s of a paid one. Fallen Star gives one more when a landing
  kills, once per paid leap however many foes die. So one paid leap leads to three at most.
- **Judgement has no change**, only upgrades. Nothing in it heals.

### How it is built

- **A node says where it belongs.** `SkillNode` gains a `SkillKind`, an `Archetype` (none on the spine), a cell, and the
  ability it touches. `SkillKind` holds what follows from the kind: its cost, whether it counts as a change, and its gate.
  Parents stay in `Need`, so every line drawn is still a `Need`; the touched ability is a separate requirement that draws
  no line.
- **One rule decides what can be bought**: `SkillTree.open(node, owned)` checks needs, the touched ability, rivals and
  the gate. `SkillsComponent` adds only points; `SkillPick.ALL` asks the same method.
- **Rivals are nodes with the same combo where neither needs the other.** Two changes of one ability still lock each
  other, two starting abilities with one combo still do (Archer, Mage, Rouge), and a change no longer clashes with the
  ability it changes. A change binds its own `Ability` to the combo, over the first one.
- **Numbers are stats, behaviour is an upgrade.** "Totem lasts 4 s longer" is a `Stat` in the `SKILL` group, as
  `LIGHT_BEAM_RANGE` is, so descriptions stay live. "Healing past full becomes a shield" is an upgrade object, held by
  `AbilitiesComponent` beside the bound abilities, so `SkillNode.grant` can already add it.
- **Each ability defines its own upgrade interface**, in the style of `Perk`, with methods that do nothing by default:
  `DashUpgrade`, `TotemUpgrade`, `BraceUpgrade`, `JudgementUpgrade`. The ability calls them; it never asks which node the
  hero owns. A new node is a new class.
- **`Perk` becomes the one place anything changes a hit.** New hooks: `outgoing` (the attacker changes the hit),
  `incoming` (the target changes, blocks or absorbs it) and `onBlock`. Guard, Bastion, Overflow, Sanctuary and Avenger
  all go through them, so `HitResolver` learns no skill by name.
- **Perks have two sources**: worn gear, replaced as a whole as today, and temporary ones that an effect or a totem adds
  and removes.
- **Effects carry a power** (1 = as defined) that scales their bonuses. Applying one again keeps the stronger power.
- **The mark is an effect** on the foe that raises a new stat, `DAMAGE_TAKEN` (percent). `HitResolver` reads the stat and
  knows nothing of marks.
- **A leap is a dash with other hits.** `DashComponent` keeps its movement, so client prediction needs no change, and
  takes a `DashHits`: `Passing` (today's) or `Landing`. A small upward speed at the start gives the arc.
- **Upgrades belong to the ability that plants a totem.** The shield amulet's totem gets health like any other, but none
  of the Paladin's totem upgrades.
- **One totem standing per totem ability and owner**; planting again replaces the oldest. This applies to every hero, so
  Archer, Mage and Rouge lose stacked Sentry and Healing Totems.
- **Archer, Mage and Rouge declare no archetypes yet.** Their nodes have no cell, so `layout()` places them as today.

## The tree

Cell is column and row, as in the drawing. Every node below the root needs the node named in "Below". "Touches" is the
ability it also needs. Costs come from the kind and are placeholders: ability and stat 1; upgrade, power and version
upgrade 2; change 3; milestone 4; final form 5. The milestone opens at 4 other nodes of its archetype, the final form
at 7.

### Spine

| Node | Kind | Cell | Below | What it does |
|---|---|---|---|---|
| Dash (`RRR`) | Ability, root | 4,0 | none | Dash to the cursor, hurting foes passed |
| Toughness | Stat | 4,1 | Dash | Max health |
| Shield Totem (`RRL`) | Ability | 3,2 | Toughness | Dome: allies inside get defense |
| Deep Reserves | Stat | 4,5 | Toughness | Max mana |
| Brace (`RLR`) | Ability | 3,6 | Deep Reserves | Defense on yourself for 5 s |
| Drill | Stat | 4,8 | Deep Reserves | Attack speed |
| Judgement (`RLL`) | Ability | 3,9 | Drill | Mark a foe: it takes more damage |

### Vanguard: damage, signature Dash

| Node | Kind | Cell | Below | Touches | How |
|---|---|---|---|---|---|
| Sharp Edge | Stat | 1,1 | Dash | | `DAMAGE` |
| Light Step | Upgrade | 1,2 | Sharp Edge | Dash | Stat: mana off Dash |
| Momentum | Power | 1,3 | Light Step | Dash | Stat: dash power |
| Dome Rush | Upgrade | 2,3 | Light Step | Totem | `DashUpgrade`: crossing your totem's area gives back half the mana paid, once per dash |
| Intercept | Change | 1,4 | Momentum | Dash | Binds the leap to `RRR` |
| Bodyguard | Version | 2,5 | Intercept | Dash | `DashUpgrade`: after a leap, you and the ally you leapt to deal more damage for 3 s |
| Chain Intercept | Milestone | 1,6 | Intercept | Dash | `DashUpgrade`: a second leap within 2 s is free |
| Riposte | Upgrade | 0,7 | Momentum | Brace | `BraceUpgrade`: each hit taken or blocked adds damage to the next Dash |
| Avenger | Version | 1,8 | Chain Intercept | Dash | `DashUpgrade`: more damage to foes that hurt a hero, pet or totem in the last 3 s |
| Execute | Upgrade | 2,10 | Avenger | Judgement | `DashUpgrade`: double damage to the marked foe |
| Fallen Star | Final | 1,11 | Avenger | Dash | `DashUpgrade`: wide landing; a kill gives one more free leap |

### Warden: support, signature Shield Totem

| Node | Kind | Cell | Below | Touches | How |
|---|---|---|---|---|---|
| Devotion | Stat | 6,2 | Toughness | | `MANA_REGEN` |
| Lasting Totem | Upgrade | 6,3 | Devotion | Totem | Stat: seconds it stands untouched (slower decay) |
| Sturdy Totem | Upgrade | 5,4 | Lasting Totem | Totem | Stat: totem health (survives more hits, same decay time) |
| Totem Power | Power | 6,4 | Lasting Totem | Totem | Stat: more defense, more healing, or a wider taunt |
| Mending Totem | Change | 6,5 | Totem Power | Totem | Binds it to `RRL`. Rival: Taunt Totem |
| Twin Domes | Milestone | 6,6 | Mending Totem | Totem | Stat: totems that can stand at once |
| Overflow | Version | 6,7 | Twin Domes | Totem | `TotemUpgrade`: healing past full health becomes a small shield |
| Shared Vigil | Upgrade | 5,7 | Sturdy Totem | Brace | `BraceUpgrade`: while Brace or Guard is up, allies within 3 tiles take less damage |
| Last Light | Version | 5,9 | Overflow | Totem | `TotemUpgrade`: twice the healing below 40% health |
| Passing Judgement | Upgrade | 3,10 | Sturdy Totem | Judgement | `JudgementUpgrade`: when the marked foe dies, the mark jumps to the nearest foe |
| Sanctuary | Final | 4,11 | Overflow | Totem | `TotemUpgrade`: domes heal and shield; once per dome, a hero who would die stays at 1 health |

### Bulwark: tank, signature Brace

| Node | Kind | Cell | Below | Touches | How |
|---|---|---|---|---|---|
| Plating | Stat | 8,1 | Toughness | | `DEFENSE` |
| Quick Planting | Upgrade | 9,3 | Plating | Totem | Stat: mana off the totem |
| Taunt Totem | Change | 7,5 | Plating | Totem | Binds it to `RRL`. Rival: Mending Totem |
| Spite | Version | 7,6 | Taunt Totem | Totem | `TotemUpgrade`: gives the totem the `Thorns` perk |
| Long Stand | Upgrade | 8,6 | Plating | Brace | Stat: seconds it lasts |
| Iron Will | Power | 8,7 | Long Stand | Brace | Stat: more defense, or a wider guard |
| Guard | Change | 8,8 | Iron Will | Brace | Binds it to `RLR` |
| Challenge | Milestone | 8,9 | Guard | Brace | `BraceUpgrade`: raising Guard taunts nearby foes; each block makes it last longer |
| Shaken Faith | Upgrade | 9,10 | Iron Will | Judgement | `JudgementUpgrade`: the marked foe deals less damage |
| Spiked Shield | Version | 8,10 | Challenge | Brace | `BraceUpgrade`: blocked hits hurt the attacker |
| Bastion | Final | 8,11 | Spiked Shield | Brace | `BraceUpgrade`: allies behind Guard take no damage; blocked damage bursts out when it ends |

## Steps

1. **Taunted mobs strike only their taunter** (Sonnet). `StrikeSystem` strikes `AggroComponent.target` while `taunted`,
   else the nearest foe as today. A mob that is angry but not taunted keeps striking the nearest. `Targeting` gets the
   method both `ChaseSystem` and `StrikeSystem` ask, so they cannot disagree again. Move the body of the `Taunt` artefact
   action into `combat/Taunting` (who, where, radius, seconds), which Taunt Totem and Challenge will share. Test: a
   taunted mob with another hero nearer hits only its taunter.

2. **Totems with decaying health** (Opus).
   - `TotemSpawner` adds `HealthComponent` (the owner's `MAX_HEALTH` times the def's new `healthShare`, 0.5 by default),
     `ImmovableComponent`, and a new `UnhealableComponent` that `Healing.heal` respects.
   - `TotemSystem` takes `max health / lifetime * delta` straight from `HealthComponent` each tick, in place of counting
     `lifeLeft` down. Decay is not a hit: no flash, number, perk (Spite), anger or statistics. An action due on the tick
     it runs out still happens first, as today.
   - A totem ends one way, worn out or destroyed: at 0 health `DeathSystem` fades it and removes it. `TotemSystem` skips
     dying ones, so it stops acting at once and no longer despawns anything itself.
   - `TotemComponent` keeps its own `lifetime` and `radius`, copied from the def when planted, so later steps can change
     them for one totem.
   - The old gauge goes: `TotemComponent.lifeLeft`, `LifetimeField`, `EntityState.lifeLeft` and `lifetime`, the client's
     `LifetimeComponent`, `Palette.LIFETIME`, and the choice between two gauges in `OverheadBarSystem`.
   - One totem per ability and owner: `TotemComponent` records what planted it, and `TotemSpawner` removes the oldest over
     the limit. An artefact counts separately from an ability.
   - Client: `TotemVisuals` adds health and a hit flash like any body. The one bar over it is its health, which drains
     steadily and jumps down when hit; it shows on hover and after a hit, like other bars.
   - Tests: an untouched totem lasts its lifetime, whatever its health; a fresh one hit for half its health lasts half as
     long; decay makes no hit; a mob goes for and kills a totem; a dead totem does nothing; healing leaves it alone; a
     second one replaces the first; `CreditTest` and `BelongingsTest` still hold. `StateFieldsTest` loses its lifetime
     case.
   - `docs/claude/game.md` ("no health, mobs ignore them") and `combat.md` change with it.

3. **Hits that can be changed** (Opus). The seam the rest stands on.
   - `Perk.outgoing(self, target, hit)`, `Perk.incoming(self, attacker, hit, away)` and `Perk.onBlock`. `HitResolver.land`
     runs them in a fixed order: `outgoing`, dodge, `incoming`, `DAMAGE_TAKEN`, `DEFENSE`, absorb, survive. Both perk calls
     get the hit and return the hit to go on with.
   - `Hit.dodged` becomes `Hit.Result` (`LANDED`, `DODGED`, `BLOCKED`), in `Protocol.HitEvent` too, registered in
     `Network`. A blocked hit deals nothing and does not push, but grants invulnerability frames, as a dodge does.
     `PopupStyle` shows "BLOCK!". `GraveRule` reads the result.
   - `PerksComponent`: worn perks plus temporary ones, added and removed by a key. `Hero.equipmentChanged` replaces only
     the worn ones.
   - `Stat.DAMAGE_TAKEN` (basic group, percent, at least -80), counted by `DerivedStats.effectiveHealth`.
   - `AbsorbComponent` (amount, seconds left), its own `StateField`, drawn as a second colour on the health bar. It is
     what Overflow gives; `HitResolver` empties it before health.
   - Tests: the order above; a blocked hit runs `onBlock` and never `onHurt`; gear changes keep temporary perks.

4. **Effects with power and a tick** (Opus).
   - `EffectsComponent.apply(stats, def, seconds, power)`; `EffectDef.stats(power)` scales its bonuses. `extend(def,
     seconds, max)` for Challenge.
   - `EffectRule.tick(world, entity, delta)`, called by `EffectRuleSystem`. The system collects first and calls the hooks
     after iterating, so a rule may spawn an `AreaFlash`.
   - `VitalsData.Timer` keeps the power; `GameSave.VERSION` goes up, so older saves are refused as usual.
   - Tests: power 1.2 gives 20% more; it survives a door and a save; the stronger power wins.

5. **Tree model** (Opus).
   - `Archetype` (id, role, its name in the bundle) and `SkillKind`, as decided. `SkillNode` gets a builder for nodes with
     a cell; the factories other trees use stay.
   - `SkillTree.open(node, owned)`, `counter(archetype, owned)`, `gate(node)`, and the new meaning of rivals.
     `checkReachable` counts the touched ability among what a node forces.
   - `SkillsComponent` and `SkillPick.ALL` use `open`. The reason a node is shut comes back as data (needs, ability,
     rival, gate, points), so the skill tab words it without checking anything again.
   - Unlock order must survive the save, since a change has to bind after its ability: test it.
   - `SkillTreeTest` and `SkillsComponentTest` use the Paladin's old totems as rivals; move them to small trees built with
     `SkillTree.build`.

6. **The design rules as a test** (Sonnet). `ArchetypeRulesTest` runs on every tree that declares archetypes and checks
   what `docs/skill-tree-design.md` asks. It is the "tested by code" the doc promises.
   - Shape: no two nodes in one cell; no node above its ability; each region enters from the spine once; rival changes
     sit side by side on one row.
   - Content: exactly three archetypes with different signature abilities; one change on each signature ability and at
     most one elsewhere; at most two changes per ability; a milestone and a final form on the signature ability; nodes on
     other abilities are never on the way to the final form.
   - Builds, within 30 points: each final form is reachable with all four abilities; no build reaches two final forms;
     every pair of archetypes can reach both milestones; every node fits in some build that reaches a final form; every
     ability but the root can be skipped.
   - Each region has only 11 nodes, so listing every legal set of one region is quick (2,048 at most).

7. **Ability plumbing** (Opus).
   - `Ability.manaCost(StatsComponent)` for descriptions and `Ability.price(Entity caster)` for what a cast takes, which
     may be 0. `SkillNode.ability` describes the live cost. The cast listener gets the mana truly paid.
   - `Ability.refuse(World, Entity caster, Vector2 target)`, asked before paying. New `CastResult.Outcome.NO_TARGET`.
   - `AbilitiesComponent.upgrade(...)` and `upgrades(Class)`.
   - `EffectAbility` reads its seconds and power from stats when its builder names them.
   - The new `SKILL` stats: `DASH_MANA_CUT`, `DASH_POWER`, `TOTEM_MANA_CUT`, `TOTEM_SECONDS`, `TOTEM_HEALTH`,
     `TOTEM_POWER`, `TOTEM_COUNT`, `BRACE_SECONDS`, `BRACE_POWER`.
   - Tests: a free cast needs no mana; a refused cast costs none and starts no cooldown.

8. **The spine** (Sonnet). The new `PaladinSkills`: seven spine nodes, no regions yet.
   - Dash as today. Shield Totem plants `Totems.SHIELD`. Brace is an `EffectAbility` with a new effect (icon
     `effects/brace.png`). Judgement is a new ability: the foe nearest the cursor within reach, or `NO_TARGET`.
   - Two effects cannot share one mark: `JudgementComponent` on the caster remembers its marked foe, and marking another
     ends the first. `JudgementSystem`, before `DeathSystem`, notices when that foe dies.
   - `ShieldAllies` applies its effect at the totem's power.
   - The old Paladin skills go. `Abilities.SPIKE_TOTEM`, `Abilities.STRENGTH` and `Totems.SPIKES` have no other user, so
     they go too, with `PulseDamage` if nothing else needs it. `Effects.STRENGTH` stays: enemies use it.
   - Saves naming old skills must be refused: raise `GameSave.VERSION` again unless this ships with step 4.

9. **Skill tab** (Sonnet).
   - Nodes sit at their cells, with a tinted background per archetype. Lines run from parent to child only.
   - A node shows an icon (`skills/<id>`, or its cost while there is none); its name moves to the hover tooltip, so the
     columns can be narrow. Kinds differ by frame: ability, stat, upgrade, change, milestone, final form.
   - A header per archetype with its counter ("Warden 5") and the next gate.
   - Rival changes are joined by a dashed line, and each one's window names the one it locks before it is bought.
   - The window of a shut node says why: node above, ability, gate ("4 of 7 Warden skills"), rival or points.
   - Trees without cells look as they do today.

10. **Warden** (Opus). Eleven nodes.
    - `Totems.MENDING`: a dome in a healing colour, with an action that heals each ally and asks the `TotemUpgrade`s how
      much and what to do with the rest. The Archer's `Totems.HEALING` stays as it is.
    - `TotemSpawner` hands the ability's upgrades to the totem, so they hold even if the hero dies.
    - Overflow fills `AbsorbComponent`. Sanctuary adds the shield effect, and a temporary perk on heroes inside that
      leaves them at 1 health instead of dying and spends the dome's one rescue.
    - Shared Vigil is a tick rule on the Brace effect; Guard's effect will carry it too.
    - Tests: each upgrade alone; two domes stand and a third replaces the oldest; the rescue works once, for heroes only;
      totems get neither healing nor a shield.

11. **Bulwark** (Opus). Eleven nodes.
    - `Totems.TAUNT`: `healthShare` 1, no dome, and an action that taunts every foe in reach onto the totem each period.
      Its power widens its reach.
    - Guard: an effect with less `MOVE_SPEED` and a rule that adds the blocking perk. The perk compares the hit's
      direction with `AimComponent.dir`. `MovementStatsSystem` already carries the slower walk to the client's prediction.
    - While Guard is up the hero faces the cursor: `FacingSystem` on the server, `PredictionSystem.face` on the client.
      `Combat.startAttack` ends it.
    - Bastion's tick gives allies behind the guard a temporary perk that blocks everything. Damage blocked is added up
      and lands around the hero when Guard ends, for whatever reason but death.
    - Tests: front blocked and back not; Iron Will widens the arc; attacking ends Guard and the hit lands; Challenge
      never extends past its limit; Spiked Shield cannot start an endless exchange.

12. **Vanguard** (Opus). Eleven nodes. Last, because Riposte needs Guard's blocks and Dome Rush needs totems.
    - `DashHits.Passing` and `DashHits.Landing`. `LeapAbility` picks the landing point as decided, stopping short of the
      one it leaps to.
    - Free leaps live in one `LeapChainComponent` on the hero (free leaps, seconds left, whether Fallen Star was used).
      `LeapAbility.price` asks it.
    - `AggressorComponent` on a mob that hurt someone on the heroes' team, counted down in `HitReactionSystem`, for
      Avenger.
    - Tests: `MovementTest` gets a leap (prediction and server agree, walls stop it); foes flown over are not hit; a paid
      leap gives three leaps at most, however many foes die; it works with no ally in the room.

13. **Try it out** (Sonnet). `SkillPick.archetype(...)` and the presets `vanguard`, `warden` and `bulwark`: level 30, a pure
    build and the points left over. Other classes start with no skills under them. Play each one alone and with two
    clients, then tune the numbers below, costs and gates last. `docs/claude/` gets its final pass, and
    `docs/adding-content.md` learns how to add a tree with archetypes.

Steps 1 and 2 can ship alone. Steps 3, 4 and 5 do not depend on each other. Step 6 needs 5, step 7 needs 4 and 5, step 8
needs 2, 3 and 7, step 9 needs 8. The archetypes (10 to 12) each need 3, 7 and 8, in the order given.

## First numbers

Placeholders, to be tuned in step 13. They live in the content classes, nowhere else.

| What | Value |
|---|---|
| Toughness, Deep Reserves, Drill | +15 health, +20 mana, +0.2 attacks per second |
| Sharp Edge, Devotion, Plating | +2 damage, +1 mana per second, +5 defense |
| Dash | 30 mana, 4 tiles, 10 damage (as today); Light Step -8 mana; Momentum +20% |
| Intercept | 5 tiles, 15 damage within 1 tile of the landing; Fallen Star 25 within 3 tiles |
| Bodyguard, Avenger, Riposte | +25% damage for 3 s; +50%; +5 damage per hit, 5 hits at most |
| Shield Totem | 30 mana, 10 s, 5 tiles, +5 defense (today's amulet totem); Quick Planting -10 mana |
| Lasting Totem, Sturdy Totem, Totem Power | +4 s untouched, +50% health, +20% |
| Mending Totem | 4 health per second, 4 tiles; Overflow shield up to 10% of max health for 5 s |
| Taunt Totem | 5 tiles; Spite 5 damage |
| Brace | 30 mana, 10 s cooldown, 5 s, +30 defense; Long Stand +2 s; Iron Will +20% |
| Guard | blocks a 120° arc, 40% slower walk |
| Challenge | taunts within 4 tiles for 4 s; +0.3 s per block, 3 s at most |
| Spiked Shield, Bastion | 4 damage; allies within 3 tiles behind; bursts for half of what was blocked, 60 at most, within 3 tiles |
| Judgement | 25 mana, 6 s, +20% damage taken, foe within 2 tiles of the cursor and 8 of the hero |
| Shaken Faith, Shared Vigil | -15% damage dealt; -15% damage taken within 3 tiles |
| Passing Judgement | nearest foe within 6 tiles, for a fresh 6 s |

## Risks

- **Totems with health change every hero's game.** Today's orcs will now turn on Sentry and Healing Totems. Check those
  after step 2, before building on it.
- **Bastion or Sanctuary may make a party very hard to kill.** They never meet: no build reaches two final forms, and a
  party has one Paladin. Each alone still needs a hard look in step 13.
- **A totem at the door**: mobs that prefer the nearest target may stand around a totem while the party shoots them. The
  decay is the limit, and their own hits shorten it further; watch it in step 13.

## Open questions

- Icons for 40 nodes, plus effect icons for Guard, the mark, Bodyguard and Shared Vigil, and sprites for the totems
  (all use `missing_entity.png` today). The plan works without them; who draws them, and when?
- The tab is planned for 40 nodes without icons at first. If costs alone are too hard to read, should a node show its
  first letters until its icon exists?
