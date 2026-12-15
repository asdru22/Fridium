package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.systems.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.util.Locale;

/**
 * The room before a game: who has joined, and a {@link HeroCards card} per hero to pick one no one else plays, by its
 * number key or a click; the same again drops it. The host starts the game with ENTER or the start button once every
 * player has a hero. The server decides all of it: this screen only shows its {@link Protocol.RoomState} and asks.
 * When the server sends the level, the {@link Session} goes on to a {@link GameScreen}. ESC leaves.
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
        .on(Protocol.RoomState.class, (none, m) -> state = m)
        .on(Protocol.Refused.class, (none, m) -> refused(m.reason))
        .on(Protocol.LevelData.class, (none, m) -> play(m.json));
    private final Rectangle startButton = new Rectangle();
    /**
     * Null once handed to the game, or disposed.
     */
    private Session session;
    /**
     * The room as last reported; null until the server seats this player.
     */
    private Protocol.RoomState state;
    private float time;

    public RoomScreen(Main main, PixelKit kit, ClientSprites sprites, Session session) {
        this.main = main;
        this.kit = kit;
        this.session = session;
        cards = new HeroCards(kit, sprites.characters());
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
            main.showMenu("Disconnected");
            return;
        }

        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        int size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        int line = (PixelFont.HEIGHT + 4) * size;
        float y = h - line * 2;
        float titleY = y;
        y -= line * 2;
        float playersY = y;
        y -= line;
        float bottom = cards.layout(w, y, size);
        float startY = bottom - line * 2;
        String start = "START";
        float startW = kit.font().width(start) * size + 4 * size;
        startButton.set((w - startW) / 2, startY - 2 * size, startW, PixelFont.HEIGHT * size + 4 * size);

        input();

        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        kit.beginScreen();
        centered("CHOOSE YOUR HERO", titleY, size * 2, Palette.GOLD, w);
        if (state == null) {
            centered("JOINING...", playersY, size, DIM, w);
        } else {
            centered(players(), playersY, size, Color.WHITE, w);
            cards.draw(time, size, this::owner, mine());
            if (hosting()) {
                kit.rect(state.ready ? Palette.READY : Palette.LOCKED, 1, startButton.x, startButton.y, startButton.width,
                    startButton.height);
                if (state.ready) centered(start, startY, size, Palette.OUTLINE, Palette.WHITE_SHADOW, w);
                else centered(start, startY, size, DIM, w);
                if (!state.ready) centered("EVERYONE PICKS A HERO FIRST", startY - line * 2, size, DIM, w);
            } else {
                centered(state.ready ? "WAITING FOR THE HOST" : "EVERYONE PICKS A HERO", startY, size, DIM, w);
            }
        }
        centered("1-" + HeroCards.heroes().length + " OR CLICK: PICK / DROP   ESC: LEAVE", line, size, DIM, w);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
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
        if (Gdx.input.isButtonJustPressed(Buttons.LEFT)) {
            float x = Gdx.input.getX(), y = Gdx.graphics.getHeight() - Gdx.input.getY();
            var hero = cards.at(x, y);
            if (hero != null) toggle(hero);
            else if (startButton.contains(x, y)) start();
        }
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
            main.showMenu("Bad level from host");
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
     * Name of the player with {@code hero}, null if no one has it.
     */
    private String owner(HeroClass hero) {
        if (state == null) return null;
        for (int i = 0; i < state.names.length; i++) if (state.heroes[i] == hero) return state.names[i];
        return null;
    }

    /**
     * Every player's name in join order, the host marked.
     */
    private String players() {
        var text = new StringBuilder();
        for (int i = 0; i < state.names.length; i++) {
            if (i > 0) text.append("   ");
            text.append(state.names[i].toUpperCase(Locale.ROOT));
            if (i == state.host) text.append(" (HOST)");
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
