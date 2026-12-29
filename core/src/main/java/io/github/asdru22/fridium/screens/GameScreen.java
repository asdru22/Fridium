package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.client.GameEnd;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.audio.LevelUpSoundSystem;
import io.github.asdru22.fridium.systems.audio.MovementSoundSystem;
import io.github.asdru22.fridium.text.Text;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Cursor.SystemCursor;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.CommandLine;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.GameWindow;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.client.LevelWatch;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.combat.AttackMirror;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.CoinCounterComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.components.render.FlightTarget;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.looks.Dust;
import io.github.asdru22.fridium.looks.WorldSound;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.animation.EffectSparkSystem;
import io.github.asdru22.fridium.systems.animation.SquishSystem;
import io.github.asdru22.fridium.systems.audio.SoundSystem;
import io.github.asdru22.fridium.systems.camera.CameraSystem;
import io.github.asdru22.fridium.systems.camera.CameraWheelSystem;
import io.github.asdru22.fridium.systems.camera.SpectateSystem;
import io.github.asdru22.fridium.systems.input.AimSystem;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;
import io.github.asdru22.fridium.systems.input.PointerSystem;
import io.github.asdru22.fridium.systems.input.WorldClickSystem;
import io.github.asdru22.fridium.systems.net.LevelSync;
import io.github.asdru22.fridium.systems.net.NetSyncSystem;
import io.github.asdru22.fridium.systems.net.PredictionSystem;
import io.github.asdru22.fridium.systems.render.hud.*;
import io.github.asdru22.fridium.systems.render.world.*;
import io.github.asdru22.fridium.systems.render.hud.BossBarSystem;
import io.github.asdru22.fridium.systems.render.hud.window.EnchantChoice;
import io.github.asdru22.fridium.systems.render.hud.window.EnchantWindow;
import io.github.asdru22.fridium.systems.render.hud.window.InventoryTab;
import io.github.asdru22.fridium.systems.render.hud.window.LevelTab;
import io.github.asdru22.fridium.systems.render.hud.window.RaiseChoice;
import io.github.asdru22.fridium.systems.render.hud.window.RaiseWindow;
import io.github.asdru22.fridium.systems.render.hud.window.SkillsTab;
import io.github.asdru22.fridium.systems.render.hud.window.StatsTab;
import io.github.asdru22.fridium.systems.render.hud.window.TradeGoods;
import io.github.asdru22.fridium.systems.render.hud.window.TradeWindow;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.OptionsPanel;
import io.github.asdru22.fridium.ui.Pointer;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.UiStage;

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
    /**
     * Why the game cannot go on, once that is so; shown after this frame.
     */
    private String failure;
    /**
     * For what is heard as the screen ends, which must outlast its world.
     */
    private final SoundBoard sounds;
    private final Controls controls;
    private final Settings settings;
    private final SettingsStore store;
    private final OptionsPanel options;
    /**
     * Holds the windows over the game, which also says when the mouse is theirs.
     */
    private final UiStage stage;
    private final ExtendViewport viewport;
    private final World world;
    private final RenderSystem renderSystem;
    private final LevelScenery scenery;
    /**
     * The character window: inventory, stats and skill tree.
     */
    private final CharacterWindowSystem window;
    /**
     * The host's window over a door that waits for away players. Not final: the item hover, made first, asks it.
     */
    private DoorWindowSystem doors;
    /**
     * The window of an NPC. Not final: the item hover, made first, asks it.
     */
    private NpcWindowSystem npcs;
    private final CursorSystem cursor;
    private final MinimapSystem minimap;
    /**
     * How this player sees the world, turned by the player.
     */
    private final IsoView view;
    /**
     * The level as it is drawn.
     */
    private final Level drawn;
    /**
     * For what looks a little different every time, such as dust.
     */
    private final SplittableRandom rng = new SplittableRandom();
    /**
     * The wheel for {@link CameraWheelSystem}: what no window over the game used of it. It hears input events while this
     * screen shows.
     */
    private final GdxRawInput raw = new GdxRawInput();
    /**
     * The command being typed.
     */
    private final CommandLine command = new CommandLine();
    /**
     * Hears input events while this screen shows: the console's typing first, then the stage, then the wheel.
     */
    private final InputMultiplexer events = new InputMultiplexer();

    /**
     * {@code kit} is what every screen draws with, shared by the render systems, and {@code skin} the look of the
     * options. {@code sounds} plays what is heard. Plays {@code level}, which the server just sent, as {@code hero}; the server's welcome to the hero and everything after it still wait in the session's
     * client. The command console opens only with {@code commands}. Leaving goes where {@code end} says; when the game is over, the session and the summary go to
     * {@code gameOver}; when the server moves the party to another level, the session and that level go to
     * {@code nextLevel}.
     */
    public GameScreen(PixelKit kit, UiSkin skin, ClientSprites sprites, SoundBoard sounds, Controls controls,
                      Settings settings, SettingsStore store, GameWindow gameWindow, Session session, Level level,
                      HeroClass hero, boolean commands, GameEnd end, BiConsumer<Session, Protocol.GameSummary> gameOver,
                      BiConsumer<Session, Level> nextLevel) {
        this.controls = controls;
        this.settings = settings;
        this.store = store;
        this.nextLevel = nextLevel;
        this.sounds = sounds;
        this.gameOver = gameOver;
        this.end = end;
        this.session = session;
        GameClient client = session.client();

        // At least 240x210 pixels, shown at 3x in the default 720x630 window. A wider or taller window shows more of
        // the world instead of black bars.
        viewport = new ExtendViewport(240, 210, new OrthographicCamera());
        options = new OptionsPanel(skin, settings, store, controls, gameWindow, true, null, () -> {
        });
        stage = new UiStage(skin, () -> Iso.uiScale(viewport));
        var pause = new Table().background(skin.backdrop(Palette.PANEL)).padTop(OPTIONS_MARGIN).padBottom(OPTIONS_MARGIN);
        pause.setTouchable(Touchable.enabled);
        pause.add(options).grow();
        view = IsoView.of(level);
        // What players see: some ticks behind level, which is the server's as it last said, for prediction (LevelSync).
        drawn = level.copy();
        // Read once a frame by PointerSystem; aiming, hovering and the windows all use it.
        var pointer = new Pointer();
        var canvas = new GamePixels(kit, pointer);
        var tooltips = new HudTooltips();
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
        // What actors on the stage draw with.
        var onStage = canvas.onStage();
        window = new CharacterWindowSystem(controls, keysTaken, List.of(
            new InventoryTab(onStage, skin, controls, client, items, progress, skills, sprites.inventory(),
                sprites.characters(), sprites.effects(), sprites.ui().coin(), sprites.ui().sellCursor(),
                this::ownEffects),
            new StatsTab(skin, skills, items),
            new LevelTab(skin, progress),
            new SkillsTab(onStage, skin, client, skills, ownStats, sprites.ui().skillPoint(), sprites.ui()::skill)),
            sounds::play);
        // A window over the game takes the mouse, so the world under it is neither hovered nor clicked.
        var itemHover = new PropHoverSystem(kit, viewport, pointer,
            () -> window.isOpen() || keysTaken.getAsBoolean() || doors.isOpen() || npcs.isOpen(), view);
        boolean hosting = session.hosting();
        doors = new DoorWindowSystem(controls, client::send, itemHover::hoveredId,
            () -> !hosting || window.isOpen() || keysTaken.getAsBoolean() || npcs.isOpen(), sounds::play);
        npcs = new NpcWindowSystem(client::send, sounds::play);
        var goods = new TradeGoods(client::send);
        var enchants = new EnchantChoice(items, client::send);
        var raises = new RaiseChoice(items, client::send);
        var console = new ConsoleSystem(canvas, controls, command,
            () -> !commands || window.isOpen() || options.isOpen() || doors.isOpen() || npcs.isOpen(), line -> {
            var message = new Protocol.Command();
            message.line = line;
            client.send(message);
        });
        events.addProcessor(console.typing());
        events.addProcessor(stage);
        events.addProcessor(raw.wheel());
        BooleanSupplier mouseTaken = () -> stage.takesMouse() || keysTaken.getAsBoolean();
        BooleanSupplier attackBlocked = () -> mouseTaken.getAsBoolean() || itemHover.hovering();
        var heroDef = Heroes.of(hero);
        var attack = new AttackMirror();
        // XP the specks have yet to carry to the hero.
        var xp = new XpCounterComponent();
        var levelUp = new LevelUpPopupSystem(new LevelWatch(progress, xp));
        world = new World()
            .addSystem(new NetSyncSystem(client, new LevelSync(level, drawn, this::tileShown), sprites, rng, skills,
                items, progress, coins,
                FlightTarget.screen(coins.icon, viewport, view), xp, m -> summary = m, this::moved, console::reply)
                .hear(Protocol.NpcVisit.class, m -> {
                    goods.forget();
                    enchants.visit(m.npc);
                    raises.visit(m.npc);
                    npcs.visit(m);
                })
                .hear(Protocol.StockState.class, goods::sync)
                .hear(Protocol.SmithState.class, raises::sync)
                .hear(Protocol.InventoryState.class, m -> {
                    enchants.inventoryChanged();
                    raises.inventoryChanged();
                })
                .hear(Protocol.Denied.class, m -> {
                    goods.refused();
                    enchants.refused();
                    raises.refused();
                    npcs.denied(m);
                }))
            .addSystem(new PointerSystem(viewport, pointer, tooltips))
            .addSystem(new AimSystem(pointer, drawn, view))
            .addSystem(new WorldClickSystem(controls, client, itemHover::hoveredId, mouseTaken))
            .addSystem(new ClientInputSystem(controls, client, keysTaken, attackBlocked,
                () -> window.isOpen() || keysTaken.getAsBoolean() || doors.isOpen() || npcs.isOpen(), view, attack,
                () -> Hero.stats(heroDef, skills, items), skills,
                () -> mouseTaken.getAsBoolean() ? -1 : itemHover.hoveredHeld()))
            .addSystem(new PredictionSystem(level))
            // After both have placed this frame's heights.
            .addSystem(new SquishSystem(drawn))
            .addSystem(new MovementSoundSystem())
            .addSystem(new AnimationSystem())
            .addSystem(new HitFlashSystem())
            .addSystem(new FlightSystem())
            .addSystem(new EffectSparkSystem(rng))
            .addSystem(new LevelUpSoundSystem(new LevelWatch(progress, xp)))
            .addSystem(levelUp)
            .addSystem(new SpectateSystem())
            .addSystem(new CameraWheelSystem(viewport, view, raw, settings, () -> store.save(settings),
                () -> mouseTaken.getAsBoolean() || window.isOpen() || doors.isOpen() || npcs.isOpen()))
            .addSystem(new CameraSystem(viewport, view, rng))
            .addSystem(new SoundSystem(sounds, view))
            .addSystem(new ProjectilePointingSystem(sprites.projectiles(), view))
            .addSystem(new SwingPreviewSystem(controls, items, drawn, attackBlocked))
            .addSystem(new LinkEndsSystem())
            .addSystem(renderSystem = new RenderSystem(kit, viewport, drawn, view))
            .addSystem(new ParticleSystem(kit, viewport, drawn, view))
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
            .addSystem(new BossBarSystem(kit, viewport, sprites.effects()))
            .addSystem(minimap = new MinimapSystem(canvas, drawn, view, sprites.blockColors(),
                () -> settings.minimap))
            .addSystem(window)
            .addSystem(doors)
            .addSystem(npcs)
            .addSystem(new StageSystem(stage)
                // Under every window, where it would hide what the player reads.
                .window(levelUp::showing, new LevelUpPopup(kit, levelUp))
                // Under the character window, so a player can look into the bag, and sell from it, while dealing.
                .window(() -> npcs.shows(NpcWindow.TRADE), new TradeWindow(onStage, skin, controls, npcs, goods,
                    progress, items, sprites.inventory(), ownStats))
                .window(() -> npcs.shows(NpcWindow.ENCHANT), new EnchantWindow(onStage, skin, controls, npcs, enchants,
                    progress, items, sprites.inventory(), ownStats))
                .window(() -> npcs.shows(NpcWindow.RAISE), new RaiseWindow(onStage, skin, controls, npcs, raises,
                    progress, items, sprites.inventory(), ownStats))
                .window(window::isOpen, new CharacterWindow(skin, window))
                .window(doors::isOpen, new DoorWindow(skin, doors))
                .window(options::isOpen, pause))
            .addSystem(new HudTooltipSystem(tooltips, canvas,
                () -> window.isOpen() || keysTaken.getAsBoolean() || doors.isOpen() || npcs.isOpen()))
            .addSystem(console)
            // Over a window or a thing in reach, the grab cursor shows, unless what is there has its own cursor.
            .addSystem(cursor = new CursorSystem(kit, viewport, view, pointer, sprites.ui().cursor(heroDef),
                sprites.ui().grabCursor(),
                () -> mouseTaken.getAsBoolean() || itemHover.hovering(),
                () -> mouseTaken.getAsBoolean() ? window.cursor() : itemHover.heldInReach(), attack,
                () -> settings.attackBar));

        scenery = new LevelScenery(sprites, drawn, renderSystem);
    }

    /**
     * The effects of the own hero; empty while it is dead.
     */
    private Optional<EffectIconsComponent> ownEffects() {
        return world.firstWith(PlayerComponent.class, EffectIconsComponent.class);
    }

    /**
     * Reads the level the server moved the party to, to play it after this frame; a level that cannot be read ends
     * the game then, as a lost server would.
     */
    private void moved(String json) {
        try {
            next = LevelFormat.read(json);
        } catch (IllegalArgumentException e) {
            Gdx.app.error("Game", "Bad level from host", e);
            failure = Text.get(Txt.ROOM_BAD_LEVEL);
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(events);
        stage.findMouse();
        // CursorSystem draws its own.
        Gdx.graphics.setSystemCursor(SystemCursor.None);
    }

    @Override
    public void hide() {
        Gdx.graphics.setSystemCursor(SystemCursor.Arrow);
        if (Gdx.input.getInputProcessor() == events) Gdx.input.setInputProcessor(null);
    }

    /**
     * A tile of the level just changed on screen, at the tick being drawn: its picture and the minimap follow, and what
     * stood there comes down in dust.
     */
    private void tileShown(World world, TileChange change) {
        scenery.levelChanged(change.f(), change.g());
        minimap.levelChanged();
        var at = new Vector3(change.f(), change.g(), drawn.top(change.f(), change.g()));
        Dust.collapse(world, at, rng);
        WorldSound.play(world, Sounds.COMBAT_BREAK, at);
    }

    @Override
    public void render(float delta) {
        // Back (ESC) first steps back: out of the options, then in the character window or an NPC's; with none, opens options.
        // The console closes by itself, later this frame.
        boolean typing = command.isOpen();
        if (!typing && controls.justPressed(Action.BACK) && !options.capturing()) {
            if (options.isOpen()) {
                options.back();
                // Closing has a sound of its own.
                if (options.isOpen()) sounds.play(Sounds.UI_CLICK);
            } else if (!doors.back() && !window.back() && !npcs.back()) options.open();
        }
        if (!typing && !options.isOpen() && end.asked()) {
            end.leave(null);
            return;
        }
        if (!session.client().connected()) {
            end.leave(Text.get(Txt.MENU_DISCONNECTED));
            return;
        }
        // The view turns a quarter turn either way and the minimap shows or hides, unless a window over the game is open.
        if (!typing && !window.isOpen() && !options.isOpen() && !doors.isOpen() && !npcs.isOpen()) {
            if (controls.justPressed(Action.TURN_LEFT)) view.turn(-1);
            if (controls.justPressed(Action.TURN_RIGHT)) view.turn(1);
            if (controls.justPressed(Action.MINIMAP)) {
                settings.minimap = !settings.minimap;
                store.save(settings);
            }
        }
        view.update(delta);
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        world.update(delta);
        raw.endFrame();
        // Last, as leaving disposes this screen.
        if (failure != null) {
            end.leave(failure);
            return;
        }
        if (summary != null) {
            var playing = session;
            session = null;
            sounds.play(Sounds.WORLD_GAME_OVER);
            gameOver.accept(playing, summary);
            return;
        }
        if (next != null) {
            var playing = session;
            session = null;
            sounds.play(Sounds.WORLD_DOOR);
            nextLevel.accept(playing, next);
            return;
        }
        if (options.leaveAsked()) end.leave(null);
    }

    @Override
    public void resize(int width, int height) {
        // A minimised window has no size, and nothing fits in it: what was laid out waits for it to come back.
        if (width == 0 || height == 0) return;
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
