# Plan: todo.md

Implementation plan for every item in `todo.md`. Three foundations come first: **K** (key bindings and settings), **L**
(UI text kept out of code) and **H** (one way to build a hero sheet, shared by presets and saves). The options screen,
the artefact key, every new piece of UI text and hero saves hang on them. Each step names the Claude model best suited
to it:

- **Opus 5.5** (`claude-opus-5-5`): new seams, network protocol, changes many systems depend on, whole-repo review.
- **Sonnet 5.5** (`claude-sonnet-5-5`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a quick in-game check (`-Dfridium.room=testroom`, and a two-client
run for anything networked).

## Decisions

- Every key the game reads in play goes through one module, `client/Controls`: callers ask about an `Action`, never a
  key. Rebinding, labels and the options screen all come from it. Menu and editor keys stay hardcoded (typing a name,
  editor shortcuts): only in-game actions are bindable.
- Settings (bindings, attack bar style) live behind one seam, `client/SettingsStore`: a libGDX `Preferences` adapter for
  the game and an in-memory one for tests. Two adapters, so a real seam.
- The attack bar style is a kind with behaviour, so one `AttackBarLook` class per style (`OnCursor`, `UnderHero`,
  `Hidden`) held on the enum, not a `switch` in `CursorSystem`.
- UI text: English only for now, but no display string in code. Each string has a key and a value in
  `assets/i18n/strings.properties` (`inventory.level_required=Level Required`), read through libGDX `I18NBundle`. Code
  names a string through an enum `Txt` (one constant per key, so a misspelt key fails to compile, like content).
  Content names are keyed by content id (`item.amulet.name`), so content keeps no display text. Adding a language
  later = adding a bundle file (and glyphs, if it needs non-ASCII letters).
- Caps: values are written in the bundle exactly as shown. Code never upper-cases text.
- A hero sheet is built in one place, `HeroSheet.of(HeroStart)`. `HeroStart` = constants (hero class, level, XP, coins,
  skills: none / all / listed, skill points, worn items, bag items). A launch preset is a `HeroPreset`, independent of
  the hero class, turned into a `HeroStart` for whichever hero was picked; a save is a `HeroSheetData` of ids turned
  into a `HeroStart` (refusing unknown ids). The `fullKit` boolean goes away.
- Server code does not import `launch/`: the `HeroStart` and `HeroPreset` records live in `server/`; `launch/Presets`
  holds every preset by name and the launch mode hands the chosen one to `GameServer`.
- Every screen and window takes the mouse as well as the keyboard: buttons and list rows highlight on hover and act on
  click, through one shared `ui/` module, so menus, the room, options and the summary behave the same.
- HUD layout: health and mana bars side by side at the bottom centre; one XP bar above them spanning both, the level
  number centred over it (Minecraft style), and `+N` beside the number for a moment after XP is gained. The equipped
  artefact sits right of the bars, with a radial cooldown; the own hero's effects sit left of the bars (the mirror
  side), as a grid that grows with their number. Other entities keep theirs under their feet. The "K: SKILLS" and "I: INVENTORY" hints go; keys are listed in options.
- Inventory, stats and skill tree become one character window with tabs (Inventory, default; Stats; Skills). I opens
  it on Inventory, K on Skills, Tab or a tab button cycles. The Inventory tab has an effects column (icon, name, time
  left; description on hover); Stats and Skills do not. While the window is open the cursor is `ui/cursor_grab`.
- Death: a dead hero stays dead (no automatic respawn) and watches a living teammate. A revive system comes later. The
  game is over when the last living hero dies. In the lobby heroes still respawn, so nobody loses before leaving it.
- Game statistics are recorded server side by one module per game, `server/GameRecord`, fed by the few places that
  already decide each fact (`HitResolver.land`, `Healing.heal`, `XpRewardSystem`, `DeathSystem`, `Match.rewardXp`,
  coin pickup). It outlives matches, like `Player`. The client only draws the summary it is sent.
- Artefacts become active items: an artefact `ItemDef` may hold an `ArtefactAction` (one class per behaviour, like
  `TotemAction`), a cooldown and an aimed flag. One artefact slot, used with `Action.ARTEFACT` (default Ctrl,
  rebindable). Passive artefacts (today's `AMULET`) keep working with no action.
- "Code report/diagnosis" = a code health report of the repo, a document, not a game feature.

## Order

| Step | Work | Model |
|---|---|---|
| 1 | Code health report | Opus 5.5 |
| 2 | H Hero start + launch presets | Sonnet 5.5 |
| 3 | Training dummy in the lobby | Sonnet 5.5 |
| 4 | K Controls + settings store | Opus 5.5 |
| 5 | L Text bundle | Sonnet 5.5 |
| 6 | HUD redesign: bottom bars, XP bar, effects left of bars, hints removed | Sonnet 5.5 |
| 7 | Clickable UI: mouse on every screen and window | Sonnet 5.5 |
| 8 | Character window: inventory (with effects column), stats and skills tabs | Opus 5.5 |
| 9 | Options screen (bindings, attack bar style) | Sonnet 5.5 |
| 10 | Active artefacts | Opus 5.5 |
| 11 | No respawn, game over, statistics summary | Opus 5.5 |
| 12 | Text sweep: every string to the bundle, caps fixed | Haiku 5.5 |
| 13 | Game saves + lobby door | Opus 5.5 |

Steps 1, 2 and 3 touch different files and depend on nothing: they can run in parallel (step 1 only reads; run it
first so its findings can reshape later steps). Steps 4 and 5 are independent seams and can run in parallel. Step 6
needs 4 (it edits the same HUD systems that stop reading keys). Step 7 needs 4 (mouse state comes through its
`RawInput`). Step 8 needs 5 (effect names and descriptions), 6 (`RadialSlot`) and 7 (tab buttons). Step 9 needs 4, 5
and 7. Step 10 needs 4 (its key) and 6 (its HUD slot). Step 11 needs 5 for its labels and 7 for its buttons. Step 12
runs after every step that adds UI text, so the sweep happens once. Step 13 needs 2.

Sprites to draw (code uses `Sprites.MISSING_*` until they exist): `characters/dummy` (training dummy strip),
`items/<artefact id>` for new active artefacts.

---

## 1. Code health report — Opus 5.5

Read-only. Output: `docs/code-health.md`, one finding per entry with `file:line`, what is wrong, why it matters, and a
suggested fix sized as a plan step.

- Rules from `CLAUDE.md` broken: `if`/`switch` on kind, name or type; systems calling each other's statics; GL code in
  server systems; content depending on systems, screens or drawing classes; components holding behaviour; raw `Random`.
- Shallow modules (pass-throughs that fail the deletion test) and deep-module opportunities: clusters where callers
  repeat the same steps.
- Classes with more than one job (by `CLAUDE.md`'s "one reason to change"), very long classes and methods.
- Duplicated logic between server and client (movement, stat lookups, drawing helpers).
- Test coverage gaps: rules with no test through their interface (`HeroSheet`, `HitResolver`, `Room`, `Collision`).
- Dead code, unused sprites, stale Javadoc and stale `CLAUDE.md` statements.
- Ends with a ranked list: the five findings worth fixing first, and which later step of this plan each one touches.

## 2. Hero start + launch presets — Sonnet 5.5

Today `HeroSheet(HeroClass, boolean fullKit)` hardcodes two starts, and every playtest gets the maxed one.

- `server/HeroStart` record (bound to one hero class): hero class, level, XP, coins, `SkillPick` (none / all / listed
  `SkillNode`s), skill points, worn `ItemInstance`s, bag `ItemInstance`s. `HeroStart.basic(HeroClass)` = today's basic
  kit.
- `HeroSheet.of(HeroStart)` replaces the constructor; checks every worn item fits its slot and class, skills belong to
  the class's tree. `HeroSheet` keeps one way in.
- `server/HeroPreset` record, independent of the hero class: level, XP, coins, skills (none / all), skill points, items
  to wear, items for the bag. `HeroPreset.startFor(HeroClass)` turns it into a `HeroStart` for whichever hero was
  picked: each item to wear goes in its slot if that class can use it, else it is left out; if no weapon is left, the
  class's basic weapon is worn. So one preset serves every hero, and a new hero class needs no preset edits.
- `launch/Presets`: one class holding every preset by name (`Map<String, HeroPreset>`, registration order kept), e.g.
  `maxed` (today's full kit: every item, all skills, level cap), `mid_game`, `rich` (only coins). `Presets.get(name)`
  refuses an unknown name with the list of known ones.
- `-Dfridium.preset=<name>` picks one for every hero in the game; no property = basic start. `LaunchModes` parses it;
  `GameServer` takes an optional `HeroPreset` instead of `fullKit`. Testroom playtests now start basic unless a preset is
  given.
- `CLAUDE.md`: document `-Dfridium.preset`.
- Tests: `HeroSheet.of` keeps every part of the start; a worn item in the wrong slot is refused; `basic` equals the old
  basic kit; `maxed.startFor` gives each hero class only items it can use and always a weapon.

## 3. Training dummy in the lobby — Sonnet 5.5

- `Enemies.DUMMY`: no chase, no strike, no hop, no loot, 0 XP, 0 coins, high max health. `EnemyDef.chase`, `strike`,
  `hop` become optional, and `EnemySpawner` adds those components only when present.
- `components/combat/UnkillableComponent(seconds)`: health never drops below 1; after `seconds` without a hit it
  refills. Checked in `HitResolver.land` (the one place hits land), so death, loot and XP never trigger.
- Lobby: in creative mode, add a spawn pool `dummy` (only `DUMMY`) and a mob marker using it to `maps/lobby.json`.
- Damage numbers already show; no new client code beyond the `characters/dummy` sprite.
- Tests: a hit for more than the dummy's health leaves it at 1; it refills after the idle time; it grants no XP share.

## 4. K Controls + settings store — Opus 5.5

Keys are read straight from `Gdx.input` in `ClientInputSystem`, `GameScreen`, `InventorySystem`, `SkillTreeSystem`,
`DebugEnchantSystem` and `WorldClickSystem`.

- `client/Action` enum: `MOVE_UP/DOWN/LEFT/RIGHT`, `JUMP`, `ATTACK`, `COMBO` (right click), `INVENTORY`, `SKILLS`,
  `NEXT_TAB` (default Tab), `TURN_LEFT`, `TURN_RIGHT`, `ARTEFACT` (default Ctrl), `SELL_MODIFIER`,
  `DETAILS_MODIFIER`, `BACK`. Each has a default `Binding` (key or mouse button).
- `client/Controls`: the one module that reads input for actions. Interface: `down(Action)`, `justPressed(Action)`,
  `label(Action)` (for the options screen), `rebind(Action, Binding)` (refuses a binding another action holds, except
  modifier pairs that only act while a window is open, such as `ARTEFACT` and `DETAILS_MODIFIER` both on Ctrl),
  `reset()`. Reads raw state through a small `RawInput` seam (`Gdx.input` adapter; scripted adapter in tests).
- `client/SettingsStore` interface: `load()` and `save(Settings)`. `Settings` = bindings, attack bar style. Adapters:
  `PreferencesSettingsStore` (libGDX `Preferences`, file `fridium`), `MemorySettingsStore` (tests).
- `Main` owns one `Controls` and the loaded `Settings`; `GameScreen` passes `Controls` to every system that read keys.
  Every in-game `Gdx.input.isKeyPressed` above moves to it.
- Tests: rebind round trip through `MemorySettingsStore`; a clash is refused; `justPressed` fires once per press with
  the scripted `RawInput`.

## 5. L Text bundle — Sonnet 5.5

- `assets/i18n/strings.properties`: English values, keys grouped by screen (`menu.host_game`, `inventory.title`,
  `inventory.level_required`, `hud.level`, `summary.most_damage_dealt`).
- `text/Txt` enum: one constant per key (`INVENTORY_LEVEL_REQUIRED` = `inventory.level_required`).
- `text/Text`: `get(Txt, Object... args)` (formatting through `I18NBundle.format`, e.g. `hud.xp_gained=+{0}`), and
  content names by id: `item(ItemDef)`, `effect(EffectDef)`, `skill(SkillNode)`, `enchantment(EnchantmentDef)`. Server
  code never calls it: the server sends ids, the client names them.
- `PixelFont`: an unknown glyph draws `?` instead of throwing, logged once, so a stray character never crashes the HUD.
- `ContentTest`: every content id has a name in the bundle. New test: every `Txt` key exists in the bundle, and no
  bundle key is left without a `Txt`.
- Move only the strings of one screen here (`MenuScreen`) to prove the seam; step 12 does the rest.

## 6. HUD redesign — Sonnet 5.5

`systems/render/PlayerHudSystem` draws three stacked bars in the top-left today.

- Bottom centre, side by side: health bar (left) and mana bar (right), same width, a small gap between; `current/max`
  centred inside each in shadowed text. Keep the trail and the shake.
- Above them: one thin XP bar spanning both bars and the gap. The level number centred just above the XP bar.
- `+N` right of the level number when XP arrives (`Protocol.XpGained`, already sent to that player only): gains during
  the display add up; it fades out about 2 s after the last gain. The XP bar fills as each `XpDust` speck lands, like
  coins tick up, so the number and the bar agree.
- Combo text ("R-L", "NOT ENOUGH MANA") moves above the level number.
- Right of the bars: the artefact slot (step 10 fills it; hidden while no artefact is worn).
- Own effects: `EffectIconSystem` skips the entity with `PlayerComponent`. New `systems/render/EffectHudSystem` draws
  the own hero's `EffectIconsComponent` left of the bars group, mirroring the artefact slot on the right: a grid of
  full-size slots, filled from the bars outward, a new row above once a row holds 4, bottom row aligned with the bars.
- Move slot drawing (outline, icon, clockwise wipe, the `CLOCK` table) from `EffectIconSystem` into
  `render/RadialSlot`, used by both effect systems and by the artefact slot, so the wipe lives in one place.
- Delete `InventorySystem.drawHint` and the closed "K: SKILLS" hint in `SkillTreeSystem` (with its points line).
- `CoinHudSystem`: check its counter does not overlap the new layout.
- Layout is computed in one place (`render/HudLayout`: rectangles for bars, XP, level, artefact slot, effects grid (given the effect count) from
  the screen size and scale), so the systems drawing them never disagree.
- Javadoc of the changed systems updated; `CLAUDE.md` client chain notes the new system.

## 7. Clickable UI — Sonnet 5.5

Today only the room's hero cards and start button, the skill tree and the inventory take clicks; each reads
`Gdx.input` and tests its own rectangles. `MenuScreen` (host / join) and `CreativeMenuScreen` (new / edit, map choice)
are keyboard only.

- `ui/Ui`: one per screen, immediate mode, so a widget is one call that draws it and reports what happened:
  `button(Rect, Txt label, boolean enabled) -> boolean clicked`, `list(Rect, List<String> rows, int selected) -> int`
  (rows highlight on hover; click or up / down + ENTER pick), `begin()` / `end()` per frame. Hover look, pressed look,
  disabled look and the click sound (later) live here only.
- Keyboard and mouse share one highlight: moving the mouse over a row selects it, arrow keys move it, ENTER activates
  it. Text entry (the name in `MenuScreen`) stays keyboard.
- `ui.takesMouse()`: true while the pointer is over any widget or open window drawn this frame. It replaces the
  `mouseTaken` suppliers in `ClientInputSystem` and `WorldClickSystem`, so a click on UI never attacks or grabs.
- Move to it: `MenuScreen` options, `CreativeMenuScreen` (new map, each saved map as a row), `RoomScreen` start
  button, `SkillTreeSystem` confirm / cancel. Hero card
  picking keeps `HeroCards.at` but goes through `Ui` for hover.
- The character window (step 8), options (step 9) and the summary (step 11) are built on it from the start: every
  row and button clickable, ENTER on the summary becomes a "Back to menu" button too.
- Tests: `Ui` with the scripted `RawInput` from step 4: a click inside a button reports once, a click outside none, a
  disabled button never; hover and arrow keys move the same highlight.

## 8. Character window — Opus 5.5

Today the inventory (`InventorySystem`) and the skill tree (`SkillTreeSystem`) are separate windows; the inventory packs
portrait, slots, bag and the whole `StatsPanel` into one small panel.

- `systems/render/CharacterWindowSystem` replaces both as one larger window (most of the screen at the minimum
  viewport). It owns the frame, the tab bar and the close button; each tab is a
  `render/window/WindowTab` (`title()`, `draw(...)`, `handle(...)`), so a new tab is a new class plus one list entry.
  - `InventoryTab` (default): portrait, equip slots, bag with bigger cells (all the move / equip / sell logic of
    `InventorySystem` moves here unchanged). Beside it a short summary: a Level section ("Level 7 (120/310)" with a
    thin XP bar under it and "+1 skill point per level"), then DPS and True HP. On the right, the effects column
    (below). Nothing else.
  - `StatsTab`: the full `StatsPanel` (every stat not 0), moved from under the bag.
  - `SkillsTab`: the skill tree from `SkillTreeSystem`, drawn inside the window.
- Opening: I opens on Inventory, K on Skills; the same key again, ESC or the close button closes. Tab (new
  `Action.NEXT_TAB`, in `Controls`) or clicking a tab title switches. The window remembers the last tab only while open.
- Effects column, part of `InventoryTab` only (Stats and Skills tabs leave it out): one row per active effect with
  its icon (in a `RadialSlot` with the wipe), name and seconds left ("Haste 4s"). Hovering a row shows a tooltip with the
  effect's description and what it changes (its bonuses, through `StatLines`-style lines). Empty: "No active effects".
- Data: names and descriptions come from the bundle (`effect.<id>.name`, `effect.<id>.description`). Seconds left
  need the duration: `SnapshotSystem` also sends each effect's total seconds (`EntityState.effectDuration`), and
  `EffectIconsComponent` keeps it, so time left = `(1 - progress) * duration`.
- Skill points per level: shown from the one constant level-up uses (`HeroSheet` / `LevelCurve`, 1 for now), not a
  second literal.
- Cursor: `CursorSystem` draws `ui/cursor_grab` while the window (or any other `Ui` window: options) is open, through
  the same `ui.takesMouse()` / window-open check instead of only items in reach. No attack bar while it shows.
- `GameScreen` and `CLAUDE.md` updated: one window system in the client chain where the two were.
- Tests: none for drawing; `EffectIconsComponent` time left from progress and duration.

## 9. Options screen — Sonnet 5.5

- `screens/OptionsScreen`: opened from `MenuScreen` (third option) and in game from the ESC path in `GameScreen` (as an
  overlay; the game keeps running, input to the hero stops like with the skill tree open).
- Rows: each `Action` with `Controls.label`; click a row, press a key to rebind; clash shown in `Palette.DENIED`.
  Attack bar style (`OnCursor` / `UnderHero` / `Hidden`). "Reset to defaults". Saved through `SettingsStore` on every
  change.
- `AttackBarStyle` enum holds its `AttackBarLook`; `CursorSystem` draws the cursor and asks the look to draw the bar.
  `UnderHero` draws it under the own hero through the `IsoView`, like `OverheadBarSystem`.
- Tests: none for drawing; the style round-trips through `MemorySettingsStore`.

## 10. Active artefacts — Opus 5.5

- `combat/ArtefactAction` interface: `use(World, Entity user, Vector2 aim, ...)`; one class per behaviour in
  `combat/artefacts/` (start with one aimed, e.g. a blink or a bolt, and one self-cast, e.g. a heal burst).
- `ItemDef` gains an optional `Activation(ArtefactAction action, float cooldown, boolean aimed)`; only `ARTEFACT` items
  may hold one (checked in `ItemDef.of`). New constants in `Artefacts`.
- `Protocol.Input` gains `artefact` (boolean). Server `systems/ability/ArtefactSystem` (after `PlayerInputSystem`):
  checks the worn artefact has an activation and its cooldown (`ArtefactCooldownComponent`) is over, turns the hero's
  `FacingComponent` toward the aim when `aimed`, calls the action, starts the cooldown. The remaining cooldown goes to
  the owner in its `EntityState` (or a `Protocol.ArtefactState`), so the client's wipe follows the server.
- Client: `ClientInputSystem` sends `Controls.justPressed(Action.ARTEFACT)` only while no window is open (while the
  inventory is open Ctrl shows tooltip details).
- HUD: the slot from step 6 shows the worn artefact's sprite with a `RadialSlot` wipe over the cooldown; a passive
  artefact shows with no wipe.
- `CLAUDE.md`: artefacts in the items paragraph.
- Tests: on cooldown the action does not run; an aimed use turns the hero; a passive artefact ignores the key.

## 11. No respawn, game over, statistics summary — Opus 5.5

- `Match.respawnDead` runs only in the lobby (a `Match` flag set from `MapFiles.LOBBY`). Elsewhere a dead player keeps
  its `HeroSheet` with no body; its client's camera follows a living teammate (`CameraTargetComponent` moves on the
  client when the own hero is gone). A future revive spawns a body from the sheet, like a respawn.
- Game over: after `DeathSystem`, outside the lobby, no living hero and at least one player → `Match` sends
  `Protocol.GameSummary` to all and stops ticking the level. A leaving player counts as dead for this check.
- `server/GameRecord`: one per game, outlives matches. Interface: `damageDealt(conn, amount)`,
  `damageTaken(conn, amount)`, `healed(conn, amount)`, `kill(conn)`, `death(conn)`, `coins(conn, n)`, `xp(conn, n)`,
  `leftLobby(conn, seconds)`, `died(conn, seconds)`, and `summary(names)` returning `Protocol.GameSummary`. Leaders and
  ties are decided inside `summary`, so callers only report facts.
- Fed by: `HitResolver.land` (dealt, through `Credit.ownerOf`; taken), `Healing.heal` (gains a healer argument),
  `XpRewardSystem` (kill = largest damage share), `DeathSystem` (death), `Match.rewardXp` and the coin pickup in `Match`.
  `HitResolver` and `Healing` get the record passed in, not through a static.
- Time alive: seconds from leaving the lobby to the hero's death.
- `Protocol.GameSummary`: per player name, hero class, level, totals; registered in `Network.register`.
- Client `screens/SummaryScreen`:
  - Top: award cards, one per stat (most damage dealt, most damage taken, most deaths, most healing), each a hero
    portrait, the name (cut with "..." to a fixed width) and the value.
  - Below: totals (monsters killed, coins, XP), each one line with the total and under it a split bar, one colour per
    player, with one shared legend of names and levels ("Asdru (Lv 12)"). No per-row name columns, so names never take
    the space.
  - Time alive per player as a short list. ENTER returns to the menu (playtest: quits).
- Tests: `GameRecord.summary` leaders, ties, a player with no events; `Healing` records the healer; game over fires
  only when the last living hero dies, not in the lobby.

## 12. Text sweep — Haiku 5.5

- Move every remaining UI string in `screens/`, `systems/render/` and `editor/` to the bundle and `Txt`, each value
  written as shown (fixes the all-caps text). Content names through `Text.item` / `effect` / `skill` / `enchantment`.
- `ItemDef.name` and similar display fields deleted once nothing reads them.
- Done when `grep` for a string literal passed to `kit.text` / `text(` finds none outside debug logs.

## 13. Game saves + lobby door — Opus 5.5

A save is one game (the whole party), kept by the host. Players come back by name. The lobby gets a door, a prop
clicked like a chest, that leads the party to a level; a restored game's door leads back to the level the party was in.

### 13a. Door

- `MarkerKind.DOOR` (`door`): a marker naming a destination map id (`Marker.to`, JSON `"to"`), placed in creative mode
  (destination picked from `MapFiles` in the panel beside the pools; `MarkerLooks` has a door look). `lobby.json`
  gets one.
- Server: `entities/Door.spawn` (`DoorComponent`: destination, names still awaited; `NetKind.DOOR`), opened by
  `systems/inventory/DoorSystem` on `Protocol.Interact` like `ChestSystem` (living hero in reach). An open door hands
  the destination to `GameServer` through a `Match` listener; between ticks `GameServer` builds a `Match` on that level
  (from `MapFiles`) for the same `Player`s, and everyone enters it. One click moves the whole party.
- Locked while any saved player is missing: `GameServer` sets the awaited names on every door of the lobby; they reach
  clients through a `StateField` (`EntityState.waiting`). Client `DoorVisuals`: closed or open look, the awaited names
  on hover.
- Client: a `LevelData` during play makes `GameScreen` hand its `Session` to a new `GameScreen` on that level.

### 13b. Death keeps its grave

- `Player.grave` (`Grave`: level id, f, g, h): set when a hero dies outside the lobby; a player with a grave is dead,
  gets no body (also not in the lobby) and spectates. A future tombstone revive spawns a body from the sheet and clears
  it.

### 13c. What is saved

`server/save/GameSave` (JSON, `version` for migrations), ids only:

- id (file name), created, last played;
- `level`: last level reached outside the lobby, null while the party never left it;
- per player: name, `HeroSheetData` (hero class, level, XP, coins, skill points, unlocked skill ids, worn and bag items
  through `ItemInstance.toData`), grave or null;
- `GameRecord` totals and game length, so the final summary covers the whole game.

Not saved: bodies, health, mana, effects, cooldowns, pets, totems, floor items, chests, mobs: a level starts fresh.

`HeroSheet.toData()` / `HeroSheetData.toStart()` (refuses unknown ids, clamps level, XP, coins and points to the rules),
then `HeroSheet.of` as for presets.

### 13d. How a game is saved

- `server/save/SaveStore`: `list()`, `load(id)`, `save(GameSave)`, `delete(id)`. Adapters: `FileSaveStore` (`saves/`
  beside `maps/`, temp file then rename), `MemorySaveStore` (tests).
- `GameServer` saves between ticks: at start, on crossing a door, every 60 s, when a player leaves or is removed, and
  on dispose (host quits). Game over deletes the save.
- Never saved: playtests, creative mode's P, games started with `-Dfridium.preset`.

### 13e. How a game is restored

- "Host game" opens `screens/HostScreen` (`Ui.list`): "New game", then each save, newest played first (names, classes,
  levels, level name, date). ENTER or click continues it; a Delete button removes it after a confirmation.
- A restored `GameServer` starts on the lobby with a `Room` holding a reserved seat per saved player: joining under a
  saved name (any case) takes it with its hero fixed; a new name may take a class nobody saved and starts basic. The
  host may start before everyone came back; a saved name may still join after the start, straight into the current
  match with its saved (or, after leaving, last) sheet.
- Everyone respawns in the lobby, dead ones excepted (they spectate). The lobby door stays locked until every saved
  player is in; then it leads to the saved level, reset (or to its own destination if `level` is null).
- Host right-clicking a locked door: a window listing missing heroes, each with "Leave behind", confirmed; that hero is
  removed from the save and the door re-checks.

### Tests

- `of(toData().toStart())` keeps every part; unknown ids refused; out-of-range values clamped.
- Store round trip and delete (`MemorySaveStore`, `FileSaveStore` in a temp folder).
- `Room`: a saved name gets its seat and hero; another name cannot take a saved class; late join only for saved names.
- Door: locked while a saved name is missing; opens once all joined; leaving one behind opens it; crossing builds a
  match on the saved level.
- Graves: a hero dying outside the lobby keeps a grave and is not respawned in the lobby.
- Game over deletes the save; a playtest is never saved.
