package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.JoinAttempt;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.client.discovery.KryoGameProbe;
import io.github.asdru22.fridium.client.discovery.LocalGame;
import io.github.asdru22.fridium.net.Connector;
import io.github.asdru22.fridium.net.JoinFailure;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.net.RoomCode;
import io.github.asdru22.fridium.net.WireVersion;
import io.github.asdru22.fridium.net.kryo.KryoConnector;
import io.github.asdru22.fridium.net.rtc.Matchmaker;
import io.github.asdru22.fridium.net.rtc.RtcConnector;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.io.IOException;
import java.util.List;

/**
 * Where a player types or pastes the code of the room to join, then waits while it connects. A game hosted on this very
 * computer is offered too, to test with two copies of the game: with no code typed, ENTER joins it. ESC gives up
 * connecting, or goes back to the menu.
 */
public final class JoinScreen extends ScreenAdapter {
    /**
     * Seconds the cursor after the code stays on, then off.
     */
    private static final float BLINK = 0.5f;
    /**
     * The code last typed, kept for the next time: a player who was cut off joins the same room again.
     */
    private static String code = "";

    private final Main main;
    private final String name;
    private final MenuPage page;
    private final LocalGame local = new LocalGame(new KryoGameProbe());
    private final Rectangle join = new Rectangle(), paste = new Rectangle(), back = new Rectangle();
    /**
     * The game being joined, or null.
     */
    private JoinAttempt attempt;
    /**
     * Why the last try failed, or null.
     */
    private String failure;
    private float time;

    private final InputAdapter typing = new InputAdapter() {
        @Override
        public boolean keyTyped(char character) {
            // Backspace, Enter and Escape arrive as characters too.
            if (attempt != null || character < ' ') return false;
            type(code + character);
            return true;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (attempt != null) return false;
            if (keycode == Keys.BACKSPACE && !code.isEmpty()) type(code.substring(0, code.length() - 1));
            else if (keycode == Keys.V && control()) paste();
            else return false;
            return true;
        }
    };

    /**
     * Joins as {@code name} the game that is chosen.
     */
    public JoinScreen(Main main, PixelKit kit, String name) {
        this.main = main;
        this.name = name;
        page = new MenuPage(kit);
        local.start();
    }

    private static boolean control() {
        return Gdx.input.isKeyPressed(Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Keys.CONTROL_RIGHT)
            || Gdx.input.isKeyPressed(Keys.SYM);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(typing);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == typing) Gdx.input.setInputProcessor(null);
    }

    private void type(String text) {
        code = RoomCode.clean(text);
        failure = null;
    }

    private void paste() {
        type(Gdx.app.getClipboard().getContents());
    }

    @Override
    public void render(float delta) {
        time += delta;
        var joined = attempt != null && attempt.done() ? joined() : null;
        int y = page.begin(Text.get(Txt.JOIN_TITLE), 4);
        page.ui().begin();
        boolean leave = attempt == null ? choose(y) : connecting(y);
        page.ui().end();
        page.end();
        // Last, as joining or going back disposes this screen.
        if (joined != null) main.join(name, joined);
        else if (leave) main.showMenu(null);
    }

    /**
     * The game just joined, or null, saying why, if that failed.
     */
    private Session joined() {
        try {
            return attempt.take();
        } catch (IOException e) {
            Gdx.app.error("Join", "Joining failed", e);
            failure = Text.get(e instanceof JoinFailure known ? known.reason() : Txt.JOIN_NOT_REACHED);
            return null;
        } finally {
            attempt = null;
        }
    }

    /**
     * What shows while a game is being joined. Whether to go back to the menu: never.
     */
    private boolean connecting(int y) {
        page.centered(Text.get(Txt.JOIN_CODE, RoomCode.shown(code)), Color.WHITE, y);
        page.centered(Text.get(Txt.JOIN_CONNECTING), MenuPage.DIM, y - page.line() * 2);
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            attempt.dispose();
            attempt = null;
        }
        return false;
    }

    /**
     * The code and the buttons. Whether to go back to the menu.
     */
    private boolean choose(int y) {
        int line = page.line(), size = page.size();
        boolean cursor = (int) (time / BLINK) % 2 == 0 && !RoomCode.complete(code);
        page.centered(Text.get(Txt.JOIN_CODE, RoomCode.shown(code)) + (cursor ? "_" : " "), Color.WHITE, y);
        y -= line * 2;
        int width = page.buttonWidth(Txt.JOIN_JOIN, Txt.JOIN_PASTE, Txt.HOST_BACK), gap = 4 * size;
        float x = (page.width() - 3 * width - 2 * gap) / 2f;
        join.set(x, y - line / 2f, width, line);
        paste.set(x + width + gap, y - line / 2f, width, line);
        back.set(x + 2 * (width + gap), y - line / 2f, width, line);
        boolean enter = Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.NUMPAD_ENTER);
        if (page.ui().button(paste, Txt.JOIN_PASTE, true)) paste();
        boolean go = page.ui().button(join, Txt.JOIN_JOIN, RoomCode.complete(code)) || enter && !code.isEmpty();
        boolean leave = page.ui().button(back, Txt.HOST_BACK, true) || Gdx.input.isKeyJustPressed(Keys.ESCAPE);
        y -= line * 2;
        page.centered(Text.get(Txt.JOIN_PROMPT), MenuPage.DIM, y);
        page.centered(Text.get(Txt.JOIN_HINT), MenuPage.DIM, y - line);
        y -= line * 2;
        if (failure != null) y = page.wrapped(failure, MenuPage.ERROR, y);
        boolean here = here(y - line, enter);
        if (go) joinRoom();
        else if (here) attempt = new JoinAttempt(new KryoConnector());
        return leave;
    }

    /**
     * The game on this computer, if there is one, under the rest. Whether the player picked it.
     */
    private boolean here(int y, boolean enter) {
        var info = local.info().filter(game -> game.version == WireVersion.CURRENT);
        if (info.isEmpty()) return false;
        var game = info.get();
        // Cleaned again: another copy of the game sent it.
        var row = Text.get(Txt.JOIN_LOCAL, PlayerNames.clean(game.host), game.players, game.capacity);
        // With a code typed, ENTER is about the code.
        return page.list(List.of(row), y, 0).picked() && (!enter || code.isEmpty());
    }

    private void joinRoom() {
        failure = null;
        if (!RoomCode.complete(code)) {
            failure = Text.get(Txt.JOIN_INCOMPLETE, RoomCode.LENGTH);
            return;
        }
        Connector connector = Matchmaker.standard().map(matchmaker -> new RtcConnector(matchmaker, code)).orElse(null);
        if (connector == null) failure = Text.get(Txt.JOIN_OFF);
        else attempt = new JoinAttempt(connector);
    }

    @Override
    public void dispose() {
        local.dispose();
        if (attempt != null) attempt.dispose();
    }
}
