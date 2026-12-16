# Plan: todo.md (December 2026, second batch)

Implementation plan for `todo.md` (todo 1, coins per party, dropped: coins stay per player; gifting coins is for
later), plus dropping bag items for teammates, a smaller map format and a ranged aim fix. The previous plan (steps 1-14b: docs split, cooldowns, two
artefacts, skill exclusivity, per-player doors) is in `docs/archive/plan-2026-12.md`.

Each step names the model best suited to it:

- **Opus 5.5** (`claude-opus-5-5`): new seams, network protocol, save format, changes many systems depend on.
- **Sonnet 5.5** (`claude-sonnet-5-5`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a
two-client run for anything networked). Each step updates the `docs/claude/*.md` file it makes stale.

## Groups

The work falls into five groups:

- **Shared helpers:** number contraction (todo 6). Other UI steps print numbers through it, so it goes first.
- **Combat rules:** arrows overshooting near raised tiles (todo 8). Server, plus client aim.
- **Client UI and input:** bar text setting (5), scroll turning and Alt+scroll zoom (2), skill tree layout (7),
  live descriptions (3).
- **Items:** drop a bag item on the ground for teammates (new). Server, protocol and inventory input.
- **Map data:** grid rows as strings, one character per tile (new). `level/LevelFormat` only.

## Decisions

- **One number formatter.** `ui/Numbers.compact(double)` (pure, tested) is the only way a player-facing count is
  printed: below 1000 as is; then one decimal and a suffix per 10^3 (`k`, `m`, `b`, `t`), trailing `.0` dropped
  (`1200` -> `1.2k`, `12_400_000` -> `12.4m`, `1000` -> `1k`). Rounds down, so `999_999` never reads `1000k`. Callers:
  `PopupStyle`, `PlayerHudSystem` (bars, XP, coin counter), `StatsTab`, `SummaryScreen` totals, live descriptions.
  Stats that are fractions or percentages keep their own format; only counts go through it.
- **Bar text is a setting.** `Settings.barText`: `IN_BAR` (text drawn inside the bar while hovered), `TOOLTIP` (today's
  `HudTooltips` box), `NONE`. A `BarTextStyle` enum with one behaviour per value (like `AttackBarStyle`), so
  `PlayerHudSystem` never switches on it. Saved by `PreferencesSettingsStore`, picked in the options panel.
- **Wheel: turn by default, zoom with Alt.** One notch of plain scroll is one quarter turn of the view, as Q/E do now
  (`IsoView.turn`); Alt+scroll zooms as plain scroll does today. One system owns the wheel and its notch counting, so
  turn and zoom never count notches twice. Q/E stay. Windows still own the wheel while open.
- **Descriptions are templates over live stats.** A description in the bundle names its values
  (`Deals {damage} damage`); the def that owns it supplies them from the hero's stats through one interface,
  `DescriptionArgs` (`Map<String, String> args(StatsComponent stats)`), held on the def (`SkillNode`, `ItemDef`,
  enchantment, set). One module, `ui/Descriptions.of(def, stats)`, fills them in with `Numbers.compact`. No caller
  formats a description; no `switch` on kind. Defs without values keep static text (empty args).
- **Dropped items are public.** An item dropped from the bag spawns with `Item.spawn` (no `VisibilityComponent`), so
  any hero can pick it up, as `game.md` already says ("Items dropped from a bag are public"). Only bag items drop, like
  selling: an equipped item goes to the bag first. The server removes it from the sheet and spawns it; the client
  never spawns it. Dropped items are not saved: an item left on the ground is gone when the game is saved and quit.
- **Arrows go where the cursor points.** The aim target is the 3D point seen under the cursor: the frontmost surface
  drawn there (a block's top or its front face, or the floor), or the middle of a hovered mob's body. The arrow's arc
  passes through that point, then keeps falling until it hits something. Its distance is capped at `Stat.RANGE`
  (beyond it, the same direction and height difference at range). This also changes flat ground: a shot at the floor
  2 tiles away lands there, instead of flying on to full range as today. Abilities and swings keep using the
  target's floor position.
- **One character per map cell.** Maps already number their tiles (`tiles`/`decos` palettes, cells are indices);
  what costs space is the grid as JSON number arrays (`1, ` per cell). `rows` and `decoRows` become one string per
  row, one character per cell, from the alphabet `0-9a-zA-Z` (62 kinds; `0` still means nothing). A palette over 62
  kinds writes two characters per cell, told apart by the row's length (`2 * width`), so no flag is needed. The
  reader still accepts the old number arrays, so saved creative maps keep loading; every write uses the new form.
  Palettes stay readable names (`"grass"`), so maps survive new blocks.

## Open questions

1. **Bar text default (step 3).** `IN_BAR` assumed as the default, since the todo says hovering should be in the bars.
2. **Drop key (step 7).** Q while hovering a bag item, assumed: Q turns the view only with no window open, so it is
   free while the inventory is open. Alternative: a modifier plus right click, like selling.

## Order

| Step | Work | Todo | Model |
|---|---|---|---|
| 1 | `Numbers.compact` and every caller | 6 | Haiku 5.5 |
| 3 | Bar text setting: in bar, tooltip, none | 5 | Sonnet 5.5 |
| 4 | Scroll turns the view, Alt+scroll zooms | 2 | Sonnet 5.5 |
| 5 | Skill tree: vertical layout, panning | 7 | Sonnet 5.5 |
| 6 | Live descriptions | 3 | Opus 5.5 |
| 7 | Drop bag item for teammates | new | Sonnet 5.5 |
| 8 | Map rows as character strings | new | Sonnet 5.5 |
| 9 | Arrows go to the point under the cursor | 8 | Opus 5.5 |

Dependencies: step 1 before 3 and 6 (they print numbers through it). Step 5 before 6 (both edit `SkillsTab`;
6 changes its popup text). Steps 3, 4, 5 and 7 touch different files: any can run in parallel after 1. Step 7
touches `InventoryTab`, which no other step edits. Step 8 touches only `level/` and map files: any time.

---

## 1. Number contraction — Haiku 5.5

- New `ui/Numbers.compact(double)` per the decision above; `NumbersTest` covers 0, 999, 1000, 1200, 12_400_000,
  999_999, negatives, and the suffix past `t`.
- Use it in `components/render/PopupStyle` (damage, heal popups), `systems/render/PlayerHudSystem` (health and mana
  bar text, XP, level-up gain, coin counter), `systems/render/window/StatsTab` (count stats only), and
  `screens/SummaryScreen` totals.
- Done when: a 12.4m hit pops as `12.4m!`, the summary prints contracted totals, tests pass.

## 3. Bar text setting — Sonnet 5.5

- `client/Settings.barText` + `BarTextStyle` enum (`IN_BAR`, `TOOLTIP`, `NONE`), each with its own draw behaviour.
- `PreferencesSettingsStore`: save and load it (unknown value falls back to the default).
- `ui/OptionsPanel`: a row to cycle it, like the attack bar style; text in `assets/i18n/strings.properties`.
- `PlayerHudSystem`: health and mana bars ask the style: draw `current / max` inside the bar on hover, offer to
  `HudTooltips`, or nothing.
- Update `docs/claude/client-ui.md`.

## 4. Scroll turns the view, Alt+scroll zooms — Sonnet 5.5

- `systems/camera/CameraZoomSystem` becomes `CameraWheelSystem`: same `pending` notch counting and `blocked` check;
  each whole notch turns the view a quarter (`IsoView.turn`, the call `GameScreen` makes for Q/E) unless Alt is held,
  then it zooms as today. Ask `RawInput` whether Alt is held (add it beside `scrolled`).
- Turn direction per notch: wheel up = `TURN_RIGHT`, to match zoom-in on wheel up today; flip if it feels wrong.
- `GameScreen` Q/E handling unchanged. Fix the `GameScreen` javadoc that says the wheel zooms.
- Update `docs/claude/client-ui.md` (controls).

## 5. Skill tree: vertical layout, panning — Sonnet 5.5

- `content/skills/SkillTree.layout`: depth goes down (rows), siblings across (columns), so long names sit side by side
  with room, not stacked under each other. Keep the cell model; only swap what `col`/`row` mean, and widen the gap
  between siblings to fit the longest name (measure with `PixelFont`).
- `systems/render/window/SkillsTab`: drag with the mouse (and the wheel, while the window owns it) to pan when the tree
  is larger than the tab; clamp to the tree's bounds; clip drawing to the tab. Clicks after a drag do not open the
  unlock popup.
- Check: no overlapping names in either hero's tree at the smallest window size.
- Update `docs/claude/client-ui.md` (character window).

## 6. Live descriptions — Opus 5.5

- `DescriptionArgs` interface and `ui/Descriptions` module per the decision above; test it with a fake stats sheet.
- Bundle strings gain placeholders (`{damage}`, `{heal}`, `{range}`...). Each def that owns a description supplies
  its args: abilities from their base values scaled by `StatsComponent.abilityDamage`, enchantments from level,
  items from their stats. `SkillNode.ability`'s appended mana cost and cooldown come through the same path (cooldown
  after `Stat.COOLDOWN_REDUCTION`).
- Callers: `SkillsTab` popup, item hover (`ItemHoverSystem`), artefact HUD tooltips. All read the own hero's synced
  stats; check the client has every stat the args need, else sync it via a `StateField`.
- Update `docs/claude/content.md` (UI text bundle).

## 7. Drop bag item for teammates — Sonnet 5.5

- `client/Action.DROP_ITEM`, default Q, `When.WINDOW`; label in `assets/i18n/strings.properties`. Check
  `Controls`/options accept Q bound to both `TURN_LEFT` (no window) and `DROP_ITEM` (window); if the rebind screen
  flags it as a clash, make clashes count only between actions that can be active together.
- `net/Protocol.DropItem { int cell; }`, registered in `Network.register`. `InventoryTab`: pressing `DROP_ITEM` over a
  bag item sends it (ignored for equip slots and while holding an item).
- Server: `HeroSheet.drop(cell)` removes a bag item and returns it with the changed `Part`s (like `sell`); `Match`
  spawns it public with `Item.spawn` a short way in front of the hero (aim direction), with `ItemComponent.delay` so
  the dropper does not pick it straight back up, and sends the sheet update. Ignored for a dying hero.
- Tests: `MatchTest` (drop removes the item from the bag, a public item appears, a second player can pick it up);
  `HeroSheet` test for empty cell and equip slot.
- Update `docs/claude/client-ui.md` (controls, inventory) and `docs/claude/multiplayer.md` (loot: public drops).

## 8. Map rows as character strings — Sonnet 5.5

- `level/LevelFormat`: a small `CellCodec` (index to characters and back, one or two per cell) used by both `write`
  and `read`. `LevelFile.rows`/`decoRows` become `String[]`; reading also takes the old `int[][]` form (check the
  JSON value's type per row). Update the class javadoc and its example.
- Errors: a character outside the alphabet, or an index past its palette, throws `IllegalArgumentException` naming
  the row, as other bad levels do.
- Re-save `assets/maps/*.json` in the new form (load and `write` each, or open and save in creative mode), and check
  each file shrank and still plays.
- Tests in `LevelFormatTest`: round trip; old-format map still reads; 63+ kinds use two characters; bad character
  and bad index rejected. `EditorMapTest` still passes.
- Update `docs/claude/creative.md` (map data).

## 9. Arrows go to the point under the cursor — Opus 5.5

Bug: aiming at a tile 1-2 blocks higher, 1-2 tiles from the hero, sends the arrow over it, as if aimed higher. Two
causes: `AimSystem.ground` keeps only a floor position (and may settle behind a block's face), and
`ShootInputSystem` shapes every arc to land at full range, then tilts it by the height difference, so near the
shooter the arrow is already above the tile.

- Aim point in 3D: `AimComponent.target` gains a height (`h`, world blocks). `AimSystem` finds the frontmost surface
  under the cursor: walk the view ray (through `IsoView`, so turned views work) from front to back and stop at the
  first block top, block front face or floor it meets. A hovered mob gives its feet plus half its body height.
  Shared ray code goes in `IsoView` or a small `level/` helper, tested without GL.
- Network: `Protocol.Input` gains `aimH` next to `aimF`/`aimG` (`ClientInputSystem` writes it, `PlayerInputSystem`
  reads it into the target). Abilities keep casting at the floor position.
- Launch: `ShootInputSystem` solves the upward speed so the arc, at its fixed horizontal speed, passes through the
  target point: with `t = distance / speed`, `lift = (dh + gravity * t * t / 2) / t`, from the bow's height. Distance
  clamped between a small minimum (no near-vertical shots) and `Stat.RANGE`. `MIN_TILT_DISTANCE` and the full-range
  arc go away.
- Tests: server test (no GL) with a 1- and 2-block step 1 and 2 tiles away: aiming at its top, the arrow comes down
  on the top; with a mob there it hits the mob; aiming at its front face, the arrow strikes the face. Flat ground: the
  arrow lands at the aim point, and never beyond `Stat.RANGE`. Ray test: top, face and floor picked correctly in each
  of the four view turns.
- Update `docs/claude/combat.md` (projectiles) and `docs/claude/client-ui.md` (aim).
