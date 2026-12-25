package io.github.asdru22.fridium;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import io.github.asdru22.fridium.editor.EditorMap;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.entities.SpriteAtlas;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.client.PreferencesSettingsStore;
import io.github.asdru22.fridium.client.DeviceId;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.launch.BackToEditor;
import io.github.asdru22.fridium.launch.GameEnd;
import io.github.asdru22.fridium.launch.LaunchMode;
import io.github.asdru22.fridium.launch.LaunchModes;
import io.github.asdru22.fridium.launch.Presets;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.screens.CreativeScreen;
import io.github.asdru22.fridium.screens.GameScreen;
import io.github.asdru22.fridium.screens.HostScreen;
import io.github.asdru22.fridium.screens.JoinScreen;
import io.github.asdru22.fridium.screens.NameScreen;
import io.github.asdru22.fridium.screens.OptionsScreen;
import io.github.asdru22.fridium.screens.RoomScreen;
import io.github.asdru22.fridium.screens.SummaryScreen;
import io.github.asdru22.fridium.server.GameServer;
import io.github.asdru22.fridium.server.HeroPreset;
import io.github.asdru22.fridium.server.Room;
import io.github.asdru22.fridium.server.route.GeneratedRooms;
import io.github.asdru22.fridium.server.route.HandMadeRooms;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.FileSaveStore;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.OptionsPanel;

import java.io.IOException;
import java.net.InetAddress;
import java.util.List;

/**
 * Loads what every screen draws with and switches between screens: the menu of the {@link LaunchMode} the JVM
 * properties picked, the {@link RoomScreen} where players pick heroes, a {@link GameScreen} for each level and the
 * {@link CreativeScreen}, which builds maps.
 */
public class Main extends Game {
    /**
     * Name a playtest plays under.
     */
    private static final String TESTER = "tester";
    private SpriteAtlas atlas;
    private ClientSprites sprites;
    private SpriteBatch batch;
    private PixelKit kit;
    private LaunchMode mode;
    private Settings settings;
    private Controls controls;
    private SettingsStore store;
    /**
     * The creative screen a game played from it goes back to, null when no such game is on. Kept, not disposed,
     * meanwhile, so the editor's unsaved map, undo steps and camera are still there.
     */
    private CreativeScreen editing;

    @Override
    public void create() {
        store = new PreferencesSettingsStore(Gdx.app.getPreferences(PreferencesSettingsStore.FILE));
        settings = store.load();
        Text.load(Gdx.files.internal("i18n/strings"), settings.language);
        mode = LaunchModes.fromSystemProperties();
        atlas = new SpriteAtlas();
        sprites = ClientSprites.load(atlas);
        batch = new SpriteBatch();
        kit = new PixelKit(batch);
        controls = new Controls(settings, new GdxRawInput());
        mode.start(this);
    }

    public PixelKit kit() {
        return kit;
    }

    /**
     * The name the player goes by; empty until it chose one ({@link #askName}).
     */
    public String lastName() {
        return settings.name;
    }

    /**
     * Keeps {@code name} for every later game.
     */
    public void rememberName(String name) {
        if (name.equals(settings.name)) return;
        settings.name = name;
        store.save(settings);
    }

    /**
     * Lets the player type its name, then goes on to {@code done}.
     */
    public void askName(Runnable done) {
        switchTo(new NameScreen(this, kit, done));
    }

    /**
     * Shows the options, which go back to the menu. Only these, not the options over a game, change the name.
     */
    public void options() {
        switchTo(new OptionsScreen(this, new OptionsPanel(kit, settings, store, controls, new GdxRawInput(), false,
            () -> askName(this::options))));
    }

    /**
     * Leaves the current screen, if any, for where the launch mode goes when a game or the editor ends, which shows
     * {@code message} if not null.
     */
    public void showMenu(String message) {
        if (editing == null) {
            mode.menu(this, message);
            return;
        }
        var back = editing;
        editing = null;
        switchTo(back);
        if (message != null) back.say(message);
    }

    /**
     * Lets {@code name} choose between a new game and a saved one, then hosts it. A game started from a preset is never
     * saved, so it hosts a new game at once.
     */
    public void chooseGame(String name) {
        if (mode.preset() != null) host(name, null);
        else switchTo(new HostScreen(this, kit, saves(), name));
    }

    /**
     * Hosts a game as {@code name}, the one {@code save} kept or a new one when it is null: players gather
     * in the room, then play the lobby, {@value MapFiles#LOBBY} in {@link MapFiles#FOLDER}. The game is saved unless
     * it starts from a preset. Back to the menu with the reason if that fails.
     */
    public void host(String name, GameSave save) {
        var lobby = load(MapFiles.LOBBY);
        if (lobby == null) return;
        GameServer server;
        try {
            server = save == null
                ? GameServer.fresh(lobby, MapFiles.LOBBY, Room.capacity(), mode.preset(), rooms(),
                mode.preset() == null ? saves() : null)
                : GameServer.restore(lobby, Room.capacity(), rooms(), saves(), save);
        } catch (IllegalArgumentException e) {
            Gdx.app.error("Main", "Save " + save.id + " cannot be played", e);
            showMenu(Text.get(Txt.HOST_BAD_SAVE, e.getMessage()));
            return;
        }
        open(() -> Session.host(server), name, null, "Could not host: port " + Network.PORT + " in use?");
    }

    /**
     * How the rooms of the run are built: hand-made maps naming a depth for its spine room where one fits, generated
     * otherwise.
     */
    private static RoomCatalog rooms() {
        return new RoomCatalog(List.of(new HandMadeRooms(MapFiles.rooms()), new GeneratedRooms()));
    }

    /**
     * Where hosted games are saved.
     */
    private SaveStore saves() {
        return FileSaveStore.standard();
    }

    /**
     * Lets {@code name} choose among the games it can join.
     */
    public void findGames(String name) {
        switchTo(new JoinScreen(this, kit, name));
    }

    /**
     * Joins the game hosted at {@code host} as {@code name}; back to the menu if there is none.
     */
    public void join(String name, InetAddress host) {
        open(() -> Session.join(host), name, null, "No host found");
    }

    /**
     * Plays the saved map {@code map} alone as {@code hero}, starting from {@code preset} (basic when null): hosts it for one player,
     * who picks {@code hero} and starts at once, so a playtest goes through the same room and server as a game.
     */
    public void playtest(String map, HeroClass hero, HeroPreset preset) {
        var level = load(map);
        if (level != null) playtest(level, map, hero, preset);
    }

    /**
     * Plays {@code level}, the map {@code from} is editing, alone as {@code hero}, as {@link #playtest} does. Leaving
     * that game goes back to {@code from} as it was left.
     */
    public void playFromCreative(CreativeScreen from, Level level, HeroClass hero) {
        editing = from;
        playtest(level, null, hero, Presets.MAXED);
    }

    /**
     * {@code map} is the id {@code level} was loaded from, null for a map being edited. Never saved.
     */
    private void playtest(Level level, String map, HeroClass hero, HeroPreset preset) {
        open(() -> Session.host(GameServer.fresh(level, map, 1, preset, rooms(), null)), TESTER, hero,
            "Could not host: port " + Network.PORT + " in use?");
    }

    /**
     * Plays {@code level} as {@code hero} in {@code session}, which the new screen takes over. Leaving goes back to the
     * editor for a game played from creative mode, otherwise where the launch mode says; a game that ends shows its
     * {@link SummaryScreen} first; a move to another level plays that level the same way.
     */
    public void play(Session session, Level level, HeroClass hero) {
        GameEnd end = editing == null ? this::showMenu : new BackToEditor(this::showMenu);
        switchTo(new GameScreen(kit, sprites, controls, settings, store, new OptionsPanel(kit, settings, store, controls, new GdxRawInput(), true, null), session, level, hero, end,
            (playing, summary) -> switchTo(new SummaryScreen(kit, sprites.characters(), playing, summary, end)),
            (playing, next) -> play(playing, next, hero)));
    }

    /**
     * Opens the saved map {@code map} in creative mode, or a new map when it is null.
     */
    public void create(String map) {
        EditorMap editing;
        try {
            editing = map == null ? EditorMap.blank() : EditorMap.of(MapFiles.load(map));
            if (map != null) editing.placement(MapFiles.placement(map).orElse(null));
        } catch (RuntimeException e) {
            Gdx.app.error("Main", "Loading map " + map + " failed", e);
            showMenu("Bad map " + map + ": " + e.getMessage());
            return;
        }
        switchTo(new CreativeScreen(this, kit, sprites, editing, map));
    }

    /**
     * The saved map {@code map}, or null after going back to the menu with why it could not be loaded.
     */
    private Level load(String map) {
        try {
            return MapFiles.load(map);
        } catch (RuntimeException e) {
            Gdx.app.error("Main", "Loading map " + map + " failed", e);
            showMenu("Bad map " + map + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Opens a session, sits down in its room as {@code name}, from this computer ({@link DeviceId}), and shows the room;
     * when {@code hero} is not null, also picks it and starts the game, which a lone host may do at once. Back to the
     * menu with {@code failure} if the session cannot open.
     */
    private void open(Connect connect, String name, HeroClass hero, String failure) {
        Session session;
        try {
            session = connect.open();
        } catch (IOException e) {
            Gdx.app.error("Main", failure, e);
            showMenu(failure);
            return;
        }
        var join = new Protocol.Join();
        join.device = DeviceId.standard();
        join.name = name;
        join.version = WireVersion.CURRENT;
        session.client().send(join);
        if (hero != null) {
            var pick = new Protocol.PickHero();
            pick.hero = hero;
            session.client().send(pick);
            session.client().send(new Protocol.StartMatch());
        }
        switchTo(new RoomScreen(this, kit, sprites, session));
    }

    /**
     * Game.setScreen only hides the old screen; these screens own resources, so dispose it too.
     */
    public void switchTo(Screen next) {
        var old = getScreen();
        setScreen(next);
        // The creative screen waits for its game to end, and is still the current one when that game never started.
        if (old != null && old != next && old != editing) old.dispose();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        if (editing != null) editing.dispose();
        sprites.dispose();
        kit.dispose();
        batch.dispose();
        atlas.dispose();
    }

    private interface Connect {
        Session open() throws IOException;
    }
}
