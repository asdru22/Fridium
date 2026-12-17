package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.client.PlayerIds;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.Ui;


/**
 * The room before a game: who has joined, and a {@link HeroCards card} per hero to pick one no one else plays, by its
 * number key or a click; the same again drops it. The host starts the game with ENTER or the start button once every
 * player has a hero. The server decides all of it: this screen only shows its {@link Protocol.RoomState} and asks.
 * In a saved game, the heroes kept for away players show as theirs, and those players are listed. When the server
 * sends the level, the {@link Session} goes on to a {@link GameScreen}. ESC leaves.
 */
public final class RoomScreen extends ScreenAdapter {
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    /**
     * Screen pixels per font pixel at the default 720x630 window, as in the menu.
     */
    private static final int MIN_SIZE = 2;

    private final Main main;
    private final PixelKit kit;
    private final HeroCards cards;
    private final MessageHandlers<Void> handlers = new MessageHandlers<Void>()
        .on(Protocol.Hello.class, (none, m) -> join(m.game))
        .on(Protocol.RoomState.class, (none, m) -> roomState(m))
        .on(Protocol.Refused.class, (none, m) -> refused(m.reason))
        .on(Protocol.LevelData.class, (none, m) -> play(m.json));
    private final Rectangle startButton = new Rectangle();
    private final Ui ui;
    private int size = MIN_SIZE;
    /**
     * Null once handed to the game, or disposed.
     */
    private Session session;
    private final String name;
    /**
     * The hero a playtest picks and starts with at once; null in a game.
     */
    private final HeroClass playtest;
    private final PlayerIds ids;
    /**
     * Id of the game, from its {@link Protocol.Hello}; null until then.
     */
    private String game;
    /**
     * The room as last reported; null until the server seats this player.
     */
    private Protocol.RoomState state;
    private float time;

    /**
     * Joins as {@code name}, with the ids {@code ids} keeps for the game; a playtest, never saved, as {@code playtest}
     * with none, picking that hero and starting.
     */
    public RoomScreen(Main main, PixelKit kit, ClientSprites sprites, Session session, String name,
                      HeroClass playtest, PlayerIds ids) {
        this.main = main;
        this.name = name;
        this.playtest = playtest;
        this.ids = ids;
        this.kit = kit;
        this.session = session;
        cards = new HeroCards(kit, sprites.characters());
        ui = new Ui(new GdxRawInput(), Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
    }

    @Override
    public void render(float delta) {
        time += delta;
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            main.showMenu(null);
            return;
        }
        receive();
        // Starting the game or leaving switched screens and disposed this one: nothing more to do with it.
        if (main.getScreen() != this) return;
        if (!session.client().connected()) {
            main.showMenu(Text.get(Txt.MENU_DISCONNECTED));
            return;
        }

        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        int line = (PixelFont.HEIGHT + 4) * size;
        float y = h - line * 2;
        float titleY = y;
        y -= line * 2;
        float playersY = y;
        y -= line;
        float bottom = cards.layout(w, y, size);
        float startY = bottom - line * 2;
        float startW = kit.font().width(Text.get(Txt.ROOM_START)) * size + 4 * size;
        startButton.set((w - startW) / 2, startY - 2 * size, startW, PixelFont.HEIGHT * size + 4 * size);

        input();

        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        kit.beginScreen();
        ui.begin();
        centered(Text.get(Txt.ROOM_CHOOSE_HERO), titleY, size * 2, Palette.GOLD, w);
        if (state == null) {
            centered(Text.get(Txt.ROOM_JOINING), playersY, size, DIM, w);
        } else {
            centered(players(), playersY, size, Color.WHITE, w);
            if (state.away != null && state.away.length > 0)
                centered(Text.get(Txt.ROOM_AWAY, away()), playersY - line, size, DIM, w);
            var mouse = Ui.Mouse.window();
            var hovered = cards.at(mouse.x(), mouse.y());
            if (hovered != null && ui.area(cards.bounds(hovered))) toggle(hovered);
            cards.draw(time, size, this::owner, mine(), hovered);
            if (hosting()) {
                if (ui.button(startButton, Txt.ROOM_START, state.ready)) start();
                if (!state.ready) centered(Text.get(Txt.ROOM_PICK_FIRST), startY - line * 2, size, DIM, w);
            } else {
                centered(Text.get(state.ready ? Txt.ROOM_WAITING_HOST : Txt.ROOM_EVERYONE_PICKS), startY, size, DIM, w);
            }
        }
        centered(Text.get(Txt.ROOM_HINT, HeroCards.heroes().length), line, size, DIM, w);
        ui.end();
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    /**
     * Sits down in the room of the game with id {@code game}, saying who this player was in it.
     */
    private void join(String game) {
        this.game = game;
        var join = new Protocol.Join();
        join.name = name;
        join.ids = playtest == null ? ids.of(game).toArray(String[]::new) : new String[0];
        session.client().send(join);
        if (playtest == null) return;
        var pick = new Protocol.PickHero();
        pick.hero = playtest;
        session.client().send(pick);
        session.client().send(new Protocol.StartMatch());
    }

    /**
     * Shows the room, and keeps this player's id in the game for the next time.
     */
    private void roomState(Protocol.RoomState room) {
        state = room;
        if (playtest == null) ids.remember(game, room.uid);
    }

    private void receive() {
        for (Object m; session != null && main.getScreen() == this && (m = session.client().poll()) != null; )
            handlers.handle(null, m);
    }

    private void input() {
        if (state == null) return;
        var heroes = HeroCards.heroes();
        for (int i = 0; i < heroes.length && i < 9; i++)
            if (Gdx.input.isKeyJustPressed(Keys.NUM_1 + i)) toggle(heroes[i]);
        if (Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.NUMPAD_ENTER)) start();
    }

    /**
     * Asks to drop {@code hero} if it is this player's, or to take it if it is free. The server answers with the room.
     */
    private void toggle(HeroClass hero) {
        var pick = new Protocol.PickHero();
        if (hero == mine()) pick.hero = null;
        else if (owner(hero) == null) pick.hero = hero;
        else return;
        session.client().send(pick);
    }

    private void start() {
        if (hosting() && state.ready) session.client().send(new Protocol.StartMatch());
    }

    /**
     * Builds the level the server sent and hands the session to the game, which the welcome to this player's hero
     * reaches next.
     */
    private void play(String json) {
        Level level;
        try {
            level = LevelFormat.read(json);
        } catch (IllegalArgumentException e) {
            Gdx.app.error("Room", "Bad level from host", e);
            main.showMenu(Text.get(Txt.ROOM_BAD_LEVEL));
            return;
        }
        var hero = mine();
        var playing = session;
        session = null;
        main.play(playing, level, hero);
    }

    private void refused(String reason) {
        main.showMenu(reason);
    }

    private boolean hosting() {
        return state != null && state.you == state.host;
    }

    private HeroClass mine() {
        return state == null || state.you < 0 ? null : state.heroes[state.you];
    }

    /**
     * Name of the player with {@code hero}, or the away player of a saved game it is kept for; null if no one has it.
     */
    private String owner(HeroClass hero) {
        if (state == null) return null;
        for (int i = 0; i < state.names.length; i++) if (state.heroes[i] == hero) return state.names[i];
        if (state.away != null)
            for (int i = 0; i < state.away.length; i++) if (state.awayHeroes[i] == hero) return state.away[i];
        return null;
    }

    /**
     * The away players of a saved game, each with the hero kept for it.
     */
    private String away() {
        var text = new StringBuilder();
        for (int i = 0; i < state.away.length; i++) {
            if (i > 0) text.append(", ");
            text.append(Text.get(Txt.ROOM_AWAY_HERO, state.away[i], Text.hero(state.awayHeroes[i])));
        }
        return text.toString();
    }

    /**
     * Every player's name in join order, the host marked.
     */
    private String players() {
        var text = new StringBuilder();
        for (int i = 0; i < state.names.length; i++) {
            if (i > 0) text.append("   ");
            text.append(state.names[i]);
            if (i == state.host) text.append(" ").append(Text.get(Txt.ROOM_HOST));
        }
        return text.toString();
    }

    private void centered(String text, float y, int size, Color color, int w) {
        centered(text, y, size, color, Palette.SHADOW, w);
    }

    private void centered(String text, float y, int size, Color color, Color shadow, int w) {
        kit.text(text, Math.round((w - kit.font().width(text) * size) / 2f), y, size, color, shadow, 1);
    }

    @Override
    public void dispose() {
        if (session != null) session.dispose();
        session = null;
    }
}
