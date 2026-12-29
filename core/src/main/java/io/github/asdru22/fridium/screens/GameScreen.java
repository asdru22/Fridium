package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.client.GameEnd;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Cursor.SystemCursor;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameWindow;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.systems.camera.CameraWheelSystem;
import io.github.asdru22.fridium.systems.camera.SpectateSystem;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.OptionsPanel;
import io.github.asdru22.fridium.ui.Pointer;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * One level being played, seen by one player through its {@link Session}, which this screen disposes when it ends.
 * Its world holds only what is drawn: replicas of the server's entities, with every bar, number and particle made
 * here, by the {@link ClientSystems}. The host sends the level when the game starts, so a joining player needs no copy
 * of the map. {@link Action#TURN_LEFT} and {@link Action#TURN_RIGHT} turn the {@link IsoView}, as does the mouse wheel
 * ({@link CameraWheelSystem}, which zooms with Alt held). {@link Action#BACK} steps back in the {@link GameWindows},
 * else opens the {@link OptionsPanel}; the game runs on under it while the hero stands still. Its "leave game", or
 * losing the server, leaves through its {@link GameEnd}, which may add a key of its own. {@link Action#CONSOLE} opens
 * the command console, which has the keys while a command is typed. While the own hero is dead, the camera watches a
 * teammate ({@link SpectateSystem}). When the server says the game is over, the session and its
 * {@link Protocol.GameSummary} go on to whoever shows it.
 */
public final class GameScreen extends ScreenAdapter {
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
    private final ExtendViewport viewport;
    private final World world;
    /**
     * Those of {@link #world}.
     */
    private final ClientSystems systems;
    /**
     * The windows over the game.
     */
    private final GameWindows windows;
    /**
     * How this player sees the world, turned by the player.
     */
    private final IsoView view;
    /**
     * The wheel for {@link CameraWheelSystem}: what no window over the game used of it. It hears input events while this
     * screen shows.
     */
    private final GdxRawInput raw = new GdxRawInput();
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

        // At least 240x210 pixels, shown at 3x in the default 720x630 window. A wider or taller window shows more of
        // the world instead of black bars.
        viewport = new ExtendViewport(240, 210, new OrthographicCamera());
        view = IsoView.of(level);
        var pointer = new Pointer();
        var canvas = new GamePixels(kit, pointer);
        var own = new OwnHero(hero);
        var options = new OptionsPanel(skin, settings, store, controls, gameWindow, true, null, () -> {
        });
        windows = new GameWindows(kit, skin, sprites, sounds, controls, options, session, viewport, view, pointer, canvas,
            own, this::ownEffects, commands);
        events.addProcessor(windows.typing());
        events.addProcessor(windows.input());
        events.addProcessor(raw.wheel());
        world = new World();
        systems = new ClientSystems(world, level, own, windows, session.client(), kit, sprites, sounds, controls, raw,
            settings, store, viewport, view, pointer, canvas, m -> summary = m, this::moved);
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
        windows.findMouse();
        // CursorSystem draws its own.
        Gdx.graphics.setSystemCursor(SystemCursor.None);
    }

    @Override
    public void hide() {
        Gdx.graphics.setSystemCursor(SystemCursor.Arrow);
        if (Gdx.input.getInputProcessor() == events) Gdx.input.setInputProcessor(null);
    }

    @Override
    public void render(float delta) {
        if (controls.justPressed(Action.BACK)) windows.back();
        if (!windows.keysTaken() && end.asked()) {
            end.leave(null);
            return;
        }
        if (!session.client().connected()) {
            end.leave(Text.get(Txt.MENU_DISCONNECTED));
            return;
        }
        // The view turns a quarter turn either way and the minimap shows or hides, unless a window over the game is open.
        if (!windows.anyOpen()) {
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
        if (windows.leaveAsked()) end.leave(null);
    }

    @Override
    public void resize(int width, int height) {
        // A minimised window has no size, and nothing fits in it: what was laid out waits for it to come back.
        if (width == 0 || height == 0) return;
        viewport.update(width, height);
        windows.resize(width, height);
    }

    @Override
    public void dispose() {
        if (session != null) session.dispose();
        windows.dispose();
        systems.dispose();
    }
}
