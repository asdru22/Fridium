package io.github.asdru22.fridium;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import io.github.asdru22.fridium.audio.GdxSpeaker;
import io.github.asdru22.fridium.audio.Mood;
import io.github.asdru22.fridium.audio.MusicPlayer;
import io.github.asdru22.fridium.audio.SoundBoard;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.editor.EditorMap;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameEnd;
import io.github.asdru22.fridium.client.GameWindow;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.client.PreferencesSettingsStore;
import io.github.asdru22.fridium.client.DeviceId;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.launch.BackToEditor;
import io.github.asdru22.fridium.launch.GameShell;
import io.github.asdru22.fridium.launch.LaunchMode;
import io.github.asdru22.fridium.launch.LaunchModes;
import io.github.asdru22.fridium.launch.LaunchOptions;
import io.github.asdru22.fridium.server.start.Presets;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.looks.SpriteAtlas;
import io.github.asdru22.fridium.net.Acceptor;
import io.github.asdru22.fridium.net.Invite;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.net.kryo.KryoAcceptor;
import io.github.asdru22.fridium.net.rtc.Matchmaker;
import io.github.asdru22.fridium.net.rtc.RtcAcceptor;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.screens.CreativeScreen;
import io.github.asdru22.fridium.screens.GameScreen;
import io.github.asdru22.fridium.screens.HostScreen;
import io.github.asdru22.fridium.screens.JoinScreen;
import io.github.asdru22.fridium.screens.NameScreen;
import io.github.asdru22.fridium.screens.OptionsScreen;
import io.github.asdru22.fridium.screens.RoomScreen;
import io.github.asdru22.fridium.screens.SummaryScreen;
import io.github.asdru22.fridium.server.GameServer;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.server.Room;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.FileSaveStore;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Supplier;

/**
 * Loads what every screen draws with and switches between screens: the menu of the {@link LaunchMode} the JVM
 * properties picked, the {@link RoomScreen} where players pick heroes, a {@link GameScreen} for each level and the
 * {@link CreativeScreen}, which builds maps.
 */
public class Main extends Game implements GameShell {
    /**
     * Name a playtest plays under.
     */
    private static final String TESTER = "tester";
    private SpriteAtlas atlas;
    private ClientSprites sprites;
    private SpriteBatch batch;
    private PixelKit kit;
    private UiSkin skin;
    private GdxSpeaker speaker;
    private SoundBoard sounds;
    private MusicPlayer music;
    /**
     * Whether the player is at this window: it makes no sound while not, so two copies on one computer do not play over
     * each other.
     */
    private boolean focused = true;
    private LaunchMode mode;
    private LaunchOptions launchOptions;
    private Settings settings;
    private Controls controls;
    private SettingsStore store;
    private GameWindow window;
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
        launchOptions = LaunchOptions.fromSystemProperties();
        window = new GameWindow(settings, launchOptions.fullscreen());
        atlas = new SpriteAtlas();
        sprites = ClientSprites.load(atlas);
        batch = new SpriteBatch();
        kit = new PixelKit(batch);
        speaker = new GdxSpeaker();
        sounds = new SoundBoard(speaker, new SplittableRandom(), () -> System.nanoTime() / 1_000_000,
            () -> focused ? settings.effects.gain() : 0);
        music = new MusicPlayer(tune -> Gdx.audio.newMusic(Gdx.files.internal(tune.file)),
            () -> focused ? settings.music.gain() : 0);
        skin = new UiSkin(kit, sounds::play);
        controls = new Controls(settings, new GdxRawInput());
        mode.start(this);
    }

    @Override
    public PixelKit kit() {
        return kit;
    }

    @Override
    public UiSkin skin() {
        return skin;
    }

    @Override
    public LaunchOptions launchOptions() {
        return launchOptions;
    }

    @Override
    public String lastName() {
        return settings.name;
    }

    /**
     * Keeps {@code name} for every later game.
     */
    private void rememberName(String name) {
        if (name.equals(settings.name)) return;
        settings.name = name;
        store.save(settings);
    }

    @Override
    public void askName(Runnable done) {
        switchTo(new NameScreen(skin, settings.name, this::rememberName, done));
    }

    @Override
    public void options() {
        switchTo(new OptionsScreen(this, skin, settings, store, controls, window));
    }

    /**
     * Leaves the current screen, if any, for where the launch mode goes when a game or the editor ends, which shows
     * {@code message} if not null.
     */
    @Override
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
    @Override
    public void chooseGame(String name) {
        if (mode.preset() != null) host(name, null);
        else switchTo(new HostScreen(this, skin, saves(), name));
    }

    /**
     * Hosts a game as {@code name}, the one {@code save} kept or a new one when it is null: players gather
     * in the room, then play the lobby, {@value MapFiles#LOBBY} in {@link MapFiles#FOLDER}. The game is saved unless
     * it starts from a preset. Friends join over the internet with the room's code, if there is a {@link Matchmaker}.
     * Back to the menu with the reason if that fails.
     */
    @Override
    public void host(String name, GameSave save) {
        var lobby = load(MapFiles.LOBBY);
        if (lobby == null) return;
        var acceptors = new ArrayList<Acceptor>(List.of(new KryoAcceptor()));
        Supplier<Invite> invite = () -> Invite.none(Txt.JOIN_OFF);
        var matchmaker = Matchmaker.standard();
        if (matchmaker.isPresent()) {
            var online = new RtcAcceptor(matchmaker.get());
            acceptors.add(online);
            invite = online::invite;
        }
        GameServer server;
        try {
            server = save == null
                ? GameServer.fresh(acceptors, lobby, MapFiles.LOBBY, Room.capacity(), mode.preset(), rooms(),
                mode.preset() == null ? saves() : null)
                : GameServer.restore(acceptors, lobby, Room.capacity(), rooms(), saves(), save);
        } catch (IllegalArgumentException e) {
            Gdx.app.error("Main", "Save " + save.id + " cannot be played", e);
            showMenu(Text.get(Txt.HOST_BAD_SAVE, e.getMessage()));
            return;
        }
        open(server, invite, name, null);
    }

    /**
     * How the rooms of the run are built, side rooms from the hand-made maps where one fits.
     */
    private static RoomCatalog rooms() {
        return RoomCatalog.ofRun(MapFiles.rooms());
    }

    /**
     * Where hosted games are saved.
     */
    private SaveStore saves() {
        return FileSaveStore.standard();
    }

    @Override
    public void findGames(String name) {
        switchTo(new JoinScreen(this, skin, name));
    }

    @Override
    public void join(String name, Session session) {
        sit(session, name, null);
    }

    /**
     * Plays the saved map {@code map} alone as {@code hero}, starting from {@code preset} (basic when null): hosts it for one player,
     * who picks {@code hero} and starts at once, so a playtest goes through the same room and server as a game.
     */
    @Override
    public void playtest(String map, HeroClass hero, HeroPreset preset) {
        var level = load(map);
        if (level != null) playtest(level, map, hero, preset);
    }

    @Override
    public void playtest(Level level, HeroClass hero, HeroPreset preset) {
        playtest(level, null, hero, preset);
    }

    @Override
    public void playFromCreative(CreativeScreen from, Level level, HeroClass hero) {
        editing = from;
        playtest(level, null, hero, Presets.MAXED);
    }

    /**
     * {@code map} is the id {@code level} was loaded from, null for a map being edited. Never saved.
     */
    private void playtest(Level level, String map, HeroClass hero, HeroPreset preset) {
        open(GameServer.fresh(List.of(new KryoAcceptor()), level, map, 1, preset, rooms(), null), () -> null, TESTER, hero);
    }

    /**
     * Plays {@code level} as {@code hero} in {@code session}, which the new screen takes over. Leaving goes back to the
     * editor for a game played from creative mode, otherwise where the launch mode says; a game that ends shows its
     * {@link SummaryScreen} first, from where everyone playing again goes back to the room; a move to another level plays that level the same way.
     */
    @Override
    public void play(Session session, Level level, HeroClass hero) {
        GameEnd end = editing == null ? this::showMenu : new BackToEditor(this::showMenu);
        switchTo(new GameScreen(kit, skin, sprites, sounds, controls, settings, store, window, session, level, hero,
            launchOptions.commands(), end,
            (playing, summary) -> switchTo(new SummaryScreen(skin, sprites.characters(), playing, summary, end,
                (again, room) -> switchTo(new RoomScreen(this, skin, sprites, again, room)))),
            (playing, next) -> play(playing, next, hero)));
        music.mood(Mood.of(level));
    }

    @Override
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
     * Hosts {@code server}, which friends may join as {@code invite} says, and {@link #sit}s down in its room. Back to the
     * menu with the reason if it cannot open.
     */
    private void open(GameServer server, Supplier<Invite> invite, String name, HeroClass hero) {
        Session session;
        try {
            session = Session.host(server, invite);
        } catch (IOException e) {
            var failure = "Could not host: port " + Network.PORT + " in use?";
            Gdx.app.error("Main", failure, e);
            showMenu(failure);
            return;
        }
        sit(session, name, hero);
    }

    /**
     * Sits down in the room of {@code session} as {@code name}, from this computer ({@link DeviceId}), and shows the room;
     * when {@code hero} is not null, also picks it and starts the game, which a lone host may do at once.
     */
    private void sit(Session session, String name, HeroClass hero) {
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
        switchTo(new RoomScreen(this, skin, sprites, session, null));
    }

    @Override
    public boolean shows(Screen screen) {
        return getScreen() == screen;
    }

    /**
     * Game.setScreen only hides the old screen; these screens own resources, so dispose it too. The music is the
     * menu's, unless the caller then says otherwise.
     */
    @Override
    public void switchTo(Screen next) {
        var old = getScreen();
        setScreen(next);
        music.mood(Mood.MENU);
        // The creative screen waits for its game to end, and is still the current one when that game never started.
        if (old != null && old != next && old != editing) old.dispose();
    }

    @Override
    public void render() {
        super.render();
        music.update(Gdx.graphics.getDeltaTime());
    }

    /**
     * The window lost the focus or was minimized; the game goes on.
     */
    @Override
    public void pause() {
        focused = false;
        // Minimized, no frame may follow.
        music.update(0);
        super.pause();
    }

    @Override
    public void resume() {
        focused = true;
        super.resume();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        if (editing != null) editing.dispose();
        speaker.dispose();
        music.dispose();
        sprites.dispose();
        kit.dispose();
        batch.dispose();
        atlas.dispose();
    }
}
