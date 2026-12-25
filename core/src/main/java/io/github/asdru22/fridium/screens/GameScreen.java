package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Cursor.SystemCursor;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.CommandLine;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.launch.GameEnd;
import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.CoinCounterComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.components.render.FlightTarget;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.entities.DecoOffsets;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.animation.SquishSystem;
import io.github.asdru22.fridium.systems.camera.CameraSystem;
import io.github.asdru22.fridium.systems.camera.CameraWheelSystem;
import io.github.asdru22.fridium.systems.camera.SpectateSystem;
import io.github.asdru22.fridium.systems.input.AimSystem;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;
import io.github.asdru22.fridium.systems.input.PointerSystem;
import io.github.asdru22.fridium.systems.input.WorldClickSystem;
import io.github.asdru22.fridium.systems.net.NetSyncSystem;
import io.github.asdru22.fridium.systems.net.PredictionSystem;
import io.github.asdru22.fridium.systems.render.*;
import io.github.asdru22.fridium.systems.render.window.InventoryTab;
import io.github.asdru22.fridium.systems.render.window.LevelTab;
import io.github.asdru22.fridium.systems.render.window.SkillsTab;
import io.github.asdru22.fridium.systems.render.window.StatsTab;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.OptionsPanel;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.Pointer;
import io.github.asdru22.fridium.ui.Ui;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.UiStage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * One level being played, seen by one player through its {@link Session}, which this screen disposes when it ends.
 * Its world holds only what is drawn: replicas of the server's entities, with every bar, number and particle made
 * here. The level's blocks are not entities: {@link RenderSystem} draws them. The host sends the level when the game
 * starts, so a joining player needs no copy of the map. {@link Action#TURN_LEFT} and {@link Action#TURN_RIGHT} turn the
 * {@link IsoView}, as does the mouse wheel ({@link CameraWheelSystem}, which zooms with Alt held). {@link Action#BACK} steps back in the character window, else opens and closes the
 * {@link OptionsPanel}; the game runs on under it while the hero stands still. Its "leave game", or losing the server,
 * leaves through its {@link GameEnd}, which may add a key of its own. {@link Action#CONSOLE} opens the
 * {@link ConsoleSystem}, which has the keys while a command is typed. While the own hero is dead, the camera watches a
 * teammate ({@link SpectateSystem}). When the server says the game is over, the session and its
 * {@link Protocol.GameSummary} go on to whoever shows it.
 */
public final class GameScreen extends ScreenAdapter {
    /**
     * Font pixels left free above and below the options.
     */
    private static final int OPTIONS_MARGIN = 5;
    private final GameEnd end;
    /**
     * Null once handed on with the game's summary.
     */
    private Session session;
    /**
     * Shows the game's summary, taking over the session.
     */
    private final BiConsumer<Session, Protocol.GameSummary> gameOver;
    /**
     * The summary of the game, once the server ended it; shown after this frame.
     */
    private Protocol.GameSummary summary;
    /**
     * Plays the level the server moved the party to, taking over the session.
     */
    private final BiConsumer<Session, Level> nextLevel;
    /**
     * The level the server moved the party to, once it did; played after this frame.
     */
    private Level next;
    private final Controls controls;
    private final OptionsPanel options;
    /**
     * Holds {@link #options}, over the whole window.
     */
    private final UiStage stage;
    /**
     * The widgets of the windows over the game, which also says when the mouse is theirs.
     */
    private final Ui ui;
    private final ExtendViewport viewport;
    private final World world;
    private final RenderSystem renderSystem;
    /**
     * The character window: inventory, stats and skill tree.
     */
    private final CharacterWindowSystem window;
    /**
     * The host's window over a door that waits for away players. Not final: the item hover, made first, asks it.
     */
    private DoorWindowSystem doors;
    private final CursorSystem cursor;
    private final MinimapSystem minimap;
    /**
     * How this player sees the world, turned by the player.
     */
    private final IsoView view;
    /**
     * The mouse and keyboard of the windows over the game and {@link CameraWheelSystem}. Its wheel hears input events while this
     * screen shows.
     */
    private final GdxRawInput raw = new GdxRawInput();
    /**
     * The command being typed.
     */
    private final CommandLine command = new CommandLine();
    /**
     * Hears input events while this screen shows: the console's typing first, then the options, then the wheel.
     */
    private final InputMultiplexer events = new InputMultiplexer();

    /**
     * {@code kit} is what {@link Main} draws with, shared by the render systems, and {@code skin} the look of the options. Plays {@code level}, which the server
     * just sent, as {@code hero}; the server's welcome to the hero and everything after it still wait in the session's
     * client. The command console opens only with {@code commands}. Leaving goes where {@code end} says; when the game is over, the session and the summary go to
     * {@code gameOver}; when the server moves the party to another level, the session and that level go to
     * {@code nextLevel}.
     */
    public GameScreen(PixelKit kit, UiSkin skin, ClientSprites sprites, Controls controls, Settings settings,
                      SettingsStore store, Session session, Level level, HeroClass hero, boolean commands,
                      GameEnd end, BiConsumer<Session, Protocol.GameSummary> gameOver,
                      BiConsumer<Session, Level> nextLevel) {
        this.controls = controls;
        this.nextLevel = nextLevel;
        this.gameOver = gameOver;
        this.end = end;
        this.session = session;
        GameClient client = session.client();

        // At least 240x210 pixels, shown at 3x in the default 720x630 window. A wider or taller window shows more of
        // the world instead of black bars.
        viewport = new ExtendViewport(240, 210, new OrthographicCamera());
        options = new OptionsPanel(skin, settings, store, controls, true, null, () -> {
        });
        stage = new UiStage(skin, () -> Iso.uiScale(viewport));
        stage.table().background(skin.backdrop(Palette.PANEL)).padTop(OPTIONS_MARGIN).padBottom(OPTIONS_MARGIN).add(options).grow();
        view = IsoView.of(level);
        var rng = new SplittableRandom();
        // Read once a frame by PointerSystem; aiming, hovering and the windows all use it.
        var pointer = new Pointer();
        var canvas = new GamePixels(kit, pointer);
        var tooltips = new HudTooltips();
        ui = new Ui(raw, new Ui.Mouse() {
            @Override
            public float x() {
                return pointer.uiX();
            }

            @Override
            public float y() {
                return pointer.uiY();
            }
        }, new PixelPainter(kit, pointer::scale, pointer::scale));
        // The server reports the points and unlocked skills; the tree itself both sides know from the hero class.
        var skills = new SkillsComponent(SkillTrees.of(hero), 0);
        // Empty until the server reports the player's items.
        var items = new InventoryComponent(hero);
        // Unknown until the server reports the player's level and XP.
        var progress = new ProgressViewComponent();
        // Where coins the hero takes fly to, placed by CoinHudSystem.
        var coins = new CoinCounterComponent();
        // The own hero's stats as the server last reported its skills and items, for descriptions to name its numbers.
        Supplier<StatsComponent> ownStats = () -> Hero.stats(Heroes.of(hero), skills, items);
        // The options or the console have the keys.
        BooleanSupplier keysTaken = () -> options.isOpen() || command.isOpen();
        var inventoryTab = new InventoryTab(canvas, controls, ui, raw, client, items, progress, skills, sprites.inventory(),
            sprites.characters(), sprites.effects(), sprites.ui().coin());
        window = new CharacterWindowSystem(canvas, controls, ui, keysTaken, List.of(inventoryTab,
            new StatsTab(canvas, skills, items),
            new LevelTab(canvas, progress, skills),
            new SkillsTab(canvas, ui, raw, client, skills, ownStats, sprites.ui().skillPoint(), sprites.ui()::skill)));
        // A window over the game takes the mouse, so the world under it is neither hovered nor clicked.
        var itemHover = new PropHoverSystem(kit, viewport, pointer,
            () -> window.isOpen() || keysTaken.getAsBoolean() || doors.isOpen(), view);
        boolean hosting = session.hosting();
        doors = new DoorWindowSystem(canvas, controls, ui, client, itemHover::hoveredId,
            () -> !hosting || window.isOpen() || keysTaken.getAsBoolean());
        var console = new ConsoleSystem(canvas, controls, command,
            () -> !commands || window.isOpen() || options.isOpen() || doors.isOpen(), line -> {
            var message = new Protocol.Command();
            message.line = line;
            client.send(message);
        });
        events.addProcessor(console.typing());
        events.addProcessor(stage);
        events.addProcessor(raw.wheel());
        BooleanSupplier mouseTaken = () -> ui.takesMouse() || keysTaken.getAsBoolean();
        BooleanSupplier attackBlocked = () -> mouseTaken.getAsBoolean() || itemHover.hovering();
        var heroDef = Heroes.of(hero);
        var attack = new AttackMirror();
        // XP the specks have yet to carry to the hero.
        var xp = new XpCounterComponent();
        world = new World()
            .addSystem(new NetSyncSystem(client, sprites, rng, skills, items, progress, coins,
                FlightTarget.screen(coins.icon, viewport, view), xp, m -> summary = m, this::moved, console::reply))
            .addSystem(new PointerSystem(viewport, pointer, tooltips))
            .addSystem(new AimSystem(pointer, level, view))
            .addSystem(new WorldClickSystem(controls, client, itemHover::hoveredId, mouseTaken))
            .addSystem(new ClientInputSystem(controls, client, keysTaken, attackBlocked,
                () -> window.isOpen() || keysTaken.getAsBoolean() || doors.isOpen(), view, attack,
                () -> Hero.stats(heroDef, skills, items), skills,
                () -> mouseTaken.getAsBoolean() ? -1 : itemHover.hoveredHeld()))
            .addSystem(new PredictionSystem(level))
            // After both have placed this frame's heights.
            .addSystem(new SquishSystem(level))
            .addSystem(new AnimationSystem())
            .addSystem(new HitFlashSystem())
            .addSystem(new FlightSystem())
            .addSystem(new SpectateSystem())
            .addSystem(new CameraWheelSystem(viewport, view, raw, settings, () -> store.save(settings),
                () -> mouseTaken.getAsBoolean() || window.isOpen() || doors.isOpen()))
            .addSystem(new CameraSystem(viewport, view, rng))
            .addSystem(new ProjectilePointingSystem(sprites.projectiles(), view))
            .addSystem(new SwingPreviewSystem(controls, items, attackBlocked))
            .addSystem(renderSystem = new RenderSystem(kit, viewport, level, view))
            .addSystem(new ParticleSystem(kit, viewport, level, view))
            .addSystem(new SpeckSystem(kit, viewport, view))
            .addSystem(new OverheadBarSystem(kit, viewport, pointer, view))
            .addSystem(new TauntMarkSystem(kit, viewport, view))
            .addSystem(itemHover)
            .addSystem(new EffectIconSystem(kit, viewport, sprites.effects(), view))
            .addSystem(new DamagePopupSystem(kit, viewport, view))
            .addSystem(new PlayerHudSystem(kit, viewport, progress, xp, tooltips,
                () -> settings.barText))
            .addSystem(new EffectHudSystem(kit, viewport, sprites.effects(), tooltips))
            .addSystem(new ArtefactHudSystem(kit, viewport, controls, items, ownStats, sprites.inventory(), tooltips))
            .addSystem(new CoinHudSystem(kit, viewport, progress, coins, sprites.ui().coin(), window::isOpen))
            .addSystem(minimap = new MinimapSystem(canvas, level, view, sprites.blockColors()))
            .addSystem(window)
            .addSystem(doors)
            .addSystem(new HudTooltipSystem(tooltips, canvas,
                () -> window.isOpen() || keysTaken.getAsBoolean() || doors.isOpen()))
            .addSystem(console)
            // Under the cursor, so it is drawn on top of the options too.
            .addSystem((w, delta) -> {
                if (options.isOpen()) stage.render(delta);
            })
            // Over a window or a thing in reach, the grab cursor shows; over a door or a grave in reach, its own cursor.
            .addSystem(cursor = new CursorSystem(kit, viewport, view, pointer, sprites.ui().cursor(heroDef),
                sprites.ui().grabCursor(),
                () -> mouseTaken.getAsBoolean() || itemHover.inReach(),
                () -> mouseTaken.getAsBoolean() ? Optional.empty() : itemHover.heldInReach(), attack,
                () -> settings.attackBar));

        addScenery(sprites, level);
    }

    /**
     * Reads the level the server moved the party to, to play it after this frame; a level that cannot be read ends
     * the game as a lost server would.
     */
    private void moved(String json) {
        try {
            next = LevelFormat.read(json);
        } catch (IllegalArgumentException e) {
            Gdx.app.error("Game", "Bad level from host", e);
            end.leave(Text.get(Txt.ROOM_BAD_LEVEL));
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(events);
        // CursorSystem draws its own.
        Gdx.graphics.setSystemCursor(SystemCursor.None);
    }

    @Override
    public void hide() {
        Gdx.graphics.setSystemCursor(SystemCursor.Arrow);
        if (Gdx.input.getInputProcessor() == events) Gdx.input.setInputProcessor(null);
    }

    /**
     * Gives {@link RenderSystem} one sprite per block of every tile: the bottom block in the floor layer, those above
     * it among the actors, so a hill hides what stands behind it. A tile's decoration goes among the actors too, drawn
     * as a block on top of the stack would be, moved a little off the tile's center by {@link DecoOffsets}. Hidden
     * blocks, such as barriers, are left out: only creative mode draws them.
     */
    private void addScenery(ClientSprites sprites, Level level) {
        var offset = new Vector2();
        // Blocks of a kind share their sprites: a big level has tens of thousands of blocks.
        var looks = new HashMap<BlockDef, List<Animation<AtlasSprite>>>();
        for (int f = 0; f < level.width(); f++) {
            for (int g = 0; g < level.height(); g++) {
                float h = 0;
                for (var block : level.column(f, g)) {
                    int layer = h == 0 ? VisualComponent.FLOOR : VisualComponent.ACTOR;
                    if (!block.hidden())
                        renderSystem.addScenery(f, g, h, looks.computeIfAbsent(block, b -> looks(sprites, b)), layer);
                    h += block.height();
                }
                var deco = level.deco(f, g);
                if (deco == null) continue;
                DecoOffsets.of(f, g, offset);
                var sprite = new AtlasSprite(sprites.decos().sprite(deco));
                renderSystem.addScenery(f + offset.x, g + offset.y, h, List.of(still(sprite)), VisualComponent.ACTOR);
            }
        }
    }

    /**
     * One look of {@code block} per view quarter, so a path or a bridge keeps its direction in the world as the view
     * turns.
     */
    private static List<Animation<AtlasSprite>> looks(ClientSprites sprites, BlockDef block) {
        var looks = new ArrayList<Animation<AtlasSprite>>(4);
        for (int q = 0; q < 4; q++) looks.add(still(new AtlasSprite(sprites.tiles().sprite(Blocks.inView(block, q)))));
        return looks;
    }

    private static Animation<AtlasSprite> still(AtlasSprite sprite) {
        return new Animation<>(1f, Array.with(sprite));
    }

    @Override
    public void render(float delta) {
        // Back (ESC) first steps back: out of the options, then in the character window; with neither, opens options.
        // The console closes by itself, later this frame.
        boolean typing = command.isOpen();
        if (!typing && controls.justPressed(Action.BACK) && !options.capturing()) {
            if (options.isOpen()) options.back();
            else if (!doors.back() && !window.back()) options.open();
        }
        if (!typing && !options.isOpen() && end.asked()) {
            end.leave(null);
            return;
        }
        if (!session.client().connected()) {
            end.leave(Text.get(Txt.MENU_DISCONNECTED));
            return;
        }
        // The view turns a quarter turn either way, unless a window over the game is open.
        if (!typing && !window.isOpen() && !options.isOpen() && !doors.isOpen()) {
            if (controls.justPressed(Action.TURN_LEFT)) view.turn(-1);
            if (controls.justPressed(Action.TURN_RIGHT)) view.turn(1);
        }
        view.update(delta);
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        ui.begin();
        world.update(delta);
        ui.end();
        raw.endFrame();
        // Last, as leaving disposes this screen.
        if (summary != null) {
            var playing = session;
            session = null;
            gameOver.accept(playing, summary);
            return;
        }
        if (next != null) {
            var playing = session;
            session = null;
            nextLevel.accept(playing, next);
            return;
        }
        if (options.leaveAsked()) end.leave(null);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
        stage.resize(width, height);
    }

    @Override
    public void dispose() {
        if (session != null) session.dispose();
        stage.dispose();
        renderSystem.dispose();
        cursor.dispose();
        minimap.dispose();
    }
}
