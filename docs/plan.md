# Plan: Pixeloid Sans and Scene2D menus and windows (December 2026)

Replaces `font.png` with Pixeloid Sans everywhere, then moves the menus and the windows over the game from hand-computed
positions to libGDX's own UI toolkit, Scene2D (`com.badlogic.gdx.scenes.scene2d`, already inside the `gdx` jar). The
previous plan is in `docs/archive/plan-2026-16.md`.

Each step names the model best suited to it:

- **Opus 5.6** (`claude-opus-5-6`): new seams, changes many screens depend on.
- **Sonnet 5.6** (`claude-sonnet-5-6`): a feature that follows an existing pattern, touching a handful of files.
- **Haiku 5.5** (`claude-haiku-5-5`): small, mechanical, well-specified edits.

After each step: `gradlew.bat core:test` passes, then a look at every screen the step touched, at the default 720x630
window and maximized, in English and Italian. Each step updates the docs it makes stale and leaves the game playable, so
the work can stop after any of them. Good places to stop: after step 2 (new font only) and after step 6 (menus done).

## Findings

### The font

- Pixeloid Sans is under the SIL Open Font License 1.1: it may ship with the game, free or sold, with its licence text.
  "Pixeloid" is a reserved name, so a converted copy must be called something else.
- It is drawn on a grid of 9 pixels per em. Capitals are 7 pixels tall (5 today), lowercase 5, descenders 2 (1 today),
  accented capitals 9. One line needs 11 pixels.
- It has every character of both bundles. All digits are equally wide, so counters no longer shift as they change.
- Text gets about 8% narrower over both bundles together, but 133 of 897 strings get wider, by up to a quarter. Those are
  mostly short ones and templates.
- **Baking it works.** A trial read the glyph outlines with `java.awt.Font` and wrote a BMFont `.fnt` and a 128x128 PNG.
  189 of 190 Latin-1 glyphs match the outlines pixel for pixel (the other is the invisible soft hyphen), and libGDX's
  `BitmapFontData` reads the file with the right cap height. Two traps:
  - Read outlines at 1836 pt, the font's units per em, and sample the middle of each 204-unit pixel. At 9 pt the accents
    come out wrong.
  - FreeType with its default hinting moves the accents too, which is one reason not to use `gdx-freetype`.

### What a taller font breaks

Most sizes follow `PixelFont.HEIGHT`. These do not, or run out of room:

- `HudLayout.TEXT_HEIGHT` is a second copy of the 5.
- `ConsoleSystem.ROW` is 9, too short for 11 pixels of text.
- `CellTreeLook` and `SkillsTab` space lines by `HEIGHT + 2`, so descenders would touch the capitals below.
- **The key bindings page no longer fits.** 17 actions, reset and back make 19 rows. With the title that is 220 font
  pixels, and the default window has 210.
- `PixelFont.drawItalic` and `SLANT` assume 8x8 cells.
- `TextTest.everyCharacterHasAGlyph` reads `font.png` cells.

### The screens

- `Ui` handles clicks and lists well, but there is no layout. Every screen works out its own positions, and
  `HostScreen`, `RoomScreen`, `SummaryScreen`, `OptionsPanel` and `DoorWindowSystem` each place their buttons by hand.
- Screens already run what leaves them last in the frame, as leaving disposes them. Scene2D makes that rule stricter: its
  listeners run while events are handed out, before `render`.
- The inventory does not drag: a click picks an item up and another puts it down. Its tooltip shows at once and scrolls
  with the wheel. Scene2D's `DragAndDrop` and `Tooltip` do neither.

## Decisions

- **One font, baked at build time.** `packFont` in `build.gradle`, next to `packSprites`, turns
  `fonts/PixeloidSans.ttf` into `assets/ui.fnt` and `assets/ui.png`. No new dependency and no native library. The result
  is named `ui` because of the reserved name; `assets/Pixeloid-License.txt` ships with it. Regular weight only.
- **One font pixel is one unit.** Text is only ever drawn at whole multiples, with `Nearest` filtering. A menu's stage
  uses `ScreenViewport.setUnitsPerPixel(1f / size)`, so padding and sizes are written in font pixels.
- **Widgets read, nobody pushes.** An actor asks the model when it acts or draws (`InventoryComponent`,
  `Protocol.RoomState`, `Settings`), as the systems do today. A label that changes takes a `Supplier<String>`. Rows are
  rebuilt only when their list changes. This avoids widgets that show old state.
- **Listeners never switch screens.** They hand a `Runnable` to `UiStage.later`, which runs one after the frame is drawn.
  It also starts a key rebind: otherwise the ENTER that picks a row is still "just pressed" when `Controls.pressed` looks,
  and binds itself.
- **The skin is code, not JSON**: `UiSkin` builds the styles from `Palette`, the white pixel and the font, so colours keep
  living in one place.
- **Keys in game stay with `Controls`.** The stage over the game takes the mouse only. Menu screens may use stage key
  listeners.
- **Clicks act on release**, as Scene2D does, instead of on press. A press that slides off a button no longer counts.
- **What stays as it is**: HUD, overhead bars, console, minimap, editor HUD (font only), and the drawing inside
  `TreeLook`, `HeroRadar`, `HeroPortrait`, `ItemTooltip` and `TooltipBox`. An actor may call them; they are not rewritten.

## Steps

1. **Bake and load the font** (Opus).
   - `fonts/PixeloidSans.ttf` and `assets/Pixeloid-License.txt` from the download. `packFont` with the two traps above in
     mind: Latin-1 characters the font has, one empty pixel between glyphs, `xadvance` from the font, base 9, line height
     11. `processResources` depends on it, as on `packSprites`.
   - `PixelFont` reads `ui.fnt` through a `BitmapFont` and keeps its methods (`width`, `draw`, `drawItalic`), so its
     callers do not change. `HEIGHT` becomes 7; new `LINE` = 11; `SLANT` becomes 4. A character with no glyph still draws
     as `?` and is logged once. `PixelFont.bitmap()` gives the font to the skin.
   - Delete `font.png`.
   - Tests: `TextTest.everyCharacterHasAGlyph` asks `BitmapFontData`; a new one checks cap height 7 and that all digits
     are equally wide.

2. **Make everything fit** (Sonnet).
   - The places under "What a taller font breaks". The several private `LINE` constants use `PixelFont.LINE` unless a
     tighter one is needed, never under `HEIGHT + 3`.
   - `OptionsPanel` passes a `RowScroll` to `Ui.list`, so the key bindings follow the highlight.
   - Look at: HUD bars with their text inside (7 pixels in a 9 pixel bar), artefact keys, level number, item tooltips,
     stat sheet, level tab, skill window and tree names, summary, room cards and radar labels, door window, console,
     damage numbers, editor HUD and tool grid.
   - Docs: `CLAUDE.md`, `docs/claude/client-ui.md`, `docs/claude/content.md` and the `add-content` skill name `font.png`.

3. **Scene2D base, with `HostScreen` as the trial** (Opus).
   - `ui/stage/UiSkin`: made once in `Main` next to `PixelKit`. Styles for labels (plain, dim, title, error), buttons and
     rows, looking as `PixelPainter` draws them now. The text shadow is a `ShadowLabel` that draws twice, as
     `PixelKit.text` does.
   - `ui/stage/UiStage`: a `Stage` on the shared `SpriteBatch`, its scale, `later`, `takesMouse` (whether the mouse is
     over an actor right now) and its input processor.
   - `ui/stage/ChoiceList`: rows in a `ScrollPane`. Keeps today's behaviour: up and down wrap around, a mouse at rest does
     not undo the arrow keys, ENTER or a click picks, the highlight stays in view. The highlight rules sit in a plain
     class without libGDX, tested with the cases of `UiTest`.
   - `ui/stage/MenuStage`: what `MenuPage` is to the old screens: background, title, content table, hint and message.
   - `HostScreen` on top of them, the confirmation included. No position arithmetic may be left in it.
   - **Decide here whether to go on.** If `HostScreen` is not clearly shorter and easier to change, stop and give `Ui` a
     small row and column helper instead; steps 1 and 2 stand on their own.
   - **Done, and yes, go on.** `HostScreen` went from 93 lines of code to 57 with no position in it. The base is 720
     lines with its comments, which the other screens share. Learned on the way, for the next steps:
     - `MenuStage` is a base class that screens extend, so none repeats `show`, `hide`, `resize`, `render`, `dispose`.
     - `ScrollPane.scrollTo` takes the top edge of the rectangle as `y`, not the bottom.
     - A click still counts up to 14 units off a widget unless its `ClickListener` gets `setTapSquareSize(0)`.
     - Rows too wide for the window wrap. Saves with two heroes or more used to run off both sides.

4. **The simple menus** (Sonnet): `MenuScreen`, `CreativeMenuScreen`, `NameScreen`, `JoinScreen`. The last two get a
   `TextField` whose filter is `PlayerNames.clean` or `RoomCode.clean`; keep pasting a code, and ENTER with no code
   joining the game on this computer. Delete `MenuPage`.
   - **Done.** `CleanField` is the text field; a paste replaces what it holds. Learned on the way:
     - `MenuStage.update` runs after a frame in which no listener asked for anything: the place to follow a `JoinAttempt`
       or a session, as it may switch screens.
     - `Table.clear` removes listeners too; `clearChildren` does not.

5. **Room and summary** (Sonnet). `RoomScreen` with `HeroCards` as actors, `HeroInfoPopup` as a modal actor, copy and
   start buttons. `SummaryScreen` as a table, its bars drawn by an actor. Number keys still pick heroes. Check with two
   clients, one of them away in a saved game.
   - **Done.** `MenuStage` got pages that take the whole window (`full`), `cover` for a window over the menu, and picks a
     smaller size by itself when a page would not fit. The parts that draw themselves are actors of their own: `Portraits`,
     `StatLines`, `RadarGraph`, `SplitBar`.

6. **Options** (Opus). `OptionsPanel` becomes an actor, one table per `Page`, in a `ScrollPane`. `OptionsScreen` shows it
   in a `MenuStage`; in game it still draws through its present system until step 7. While a key is being bound the stage
   ignores input. Tests: the ENTER that starts a rebind is not bound; ESC cancels it.
   - **Done.** One `ChoiceList` per `Page`, which has the `ScrollPane`. Binding a key is `client/Rebind`, tested without a
     stage. For step 7:
     - `GameScreen` already has a `UiStage` at `Iso.uiScale`, its processor between the console's typing and the wheel. It
       holds only the options, is drawn only while they are open, and has their backdrop as its table's background.
     - `OptionsPanel` is empty while closed, so it takes no mouse and no keys and may stay on the stage.
     - `Ui.list` and `RowScroll` have no users left but `UiTest`.

7. **Stage over the game** (Opus). One `UiStage` in `GameScreen`, drawn by a `StageSystem` where `window` and `doors`
   stand in the chain now, after the HUD and before `HudTooltipSystem`.
   - Its processor goes between the console's typing and the wheel in `events`. A scroll no actor used reaches the camera.
   - `mouseTaken` asks the stage as well as `Ui`, until `Ui` is gone. The stage's scale is `Iso.uiScale`.
   - Moves `OptionsPanel` and `DoorWindowSystem` (rules and closing stay, drawing goes to a window actor).
   - Check: a click on a window never attacks or grabs; the click that opens the door window presses nothing in it.
   - **Done.** `DoorWindowSystem` keeps the rules and is tested without a stage; `DoorWindow` is its actor. Learned on the
     way:
     - `StageSystem` puts a window's actor on the stage only while it is open. Closed ones then need no check of their own
       for mouse, wheel or keys.
     - Scene2D gives the wheel only to the actor with the scroll focus. `UiStage.scrolled` gives it to the one under the
       mouse instead.
     - `HeroInfoPopup` and `DoorWindow` share `Popup`.
     - The console draws after the stage, so the server's answers now lie over the options too.

8. **Character window** (Opus). `CharacterWindowSystem` keeps its keys and `back`; frame, tab bar and close button become
   a table (`TabBar.fit` still shortens titles). `WindowTab.draw` becomes `WindowTab.actor()`.
   - `StatsTab` and `LevelTab` as tables in a `ScrollPane`.
   - `InventoryTab` split up while it moves, as it is 513 lines: `CellActor` (one cell, reads `InventoryComponent`, dims
     itself), `HeldItem` (what is picked up and where it may go, no libGDX, tested), `EffectsColumn`, and the tab that
     lays them out. Item rules and messages to the server do not change.
   - `SkillsTab`: one actor draws the `TreeLook`, moved and clipped by a `ScrollPane` in place of `Pan` and
     `GamePixels.clipped`; the skill window is a table.
   - **Done.** `CharacterWindow` is the actor; the parts of each tab are classes of their own beside it. Learned on the way:
     - What drew itself with `GamePixels` (`TreeLook`, `TooltipBox`) works inside an actor through `GamePixels.onStage()`,
       whose unit is one font pixel instead of a window pixel.
     - A press in a `ScrollPane` takes the scroll focus, so `SkillsTab` clears it when it opens a skill's window.
     - Stats and level rows are 11 font pixels apart like all text, not 10; what no longer fits scrolls.
     - A tree that is only too wide (the mage's) now moves sideways with the wheel, which did nothing there before.
     - `Ui`, `PixelPainter`, `RowScroll` and `Pan` have no users left but their tests. `GamePixels.clipped` stays: `MinimapSystem` uses it.

9. **Clean up** (Haiku). Delete `Ui`, `PixelPainter`, `RowScroll`, `Pan` and `UiTest` once nothing uses them, and
   `GamePixels.clipped` if unused. Rewrite the first paragraph of `docs/claude/client-ui.md`: a new screen is a
   `MenuStage`, a new window an actor on the game's stage.
   - **Done.** `PanTest` went with `Pan`. `GamePixels.clipped` stays, as `MinimapSystem` uses it.

## Risks

- **Less text fits in a window.** Lines go from 8 to 10 or 11 pixels. Long item tooltips and the stat sheet feel it most.
  Tooltips scroll already and the stat sheet will in step 8; between steps 2 and 8 a full stat sheet may be cut at the
  smallest window.
- **Two UI systems at once** from step 3 to step 9. No screen uses both; only `GameScreen` holds both, in steps 7 and 8.
- **Odd window sizes** can leave a centred table on half a unit and blur or drop pixel columns. `Table` rounds its
  children, but the root must be rounded too. Check at 721x631.
- **A disposed stage still handing out events**, if a listener switches screens directly. `UiStage.later` is the only way
  out of a listener.

## Open questions

- Damage numbers and overhead text get 7 pixels tall over 16 pixel sprites. If that hides too much in a fight, should
  they shrink, or be shortened further by `Numbers.compact`?
- Should titles use Pixeloid Sans Bold? The plan leaves it out; it would be a second file from the same task.
