package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.JoinAttempt;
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
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.stage.CleanField;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

/**
 * Where a player types or pastes the code of the room to join, then waits while it connects. A game hosted on this very
 * computer is offered too, to test with two copies of the game: with no code typed, ENTER joins it. ESC gives up
 * connecting, or goes back to the menu.
 */
public final class JoinScreen extends MenuStage {
    /**
     * The code last typed, kept for the next time: a player who was cut off joins the same room again.
     */
    private static String code = "";

    private final Main main;
    private final String name;
    private final LocalGame local = new LocalGame(new KryoGameProbe());
    /**
     * Holds the row offering the game on this computer, while there is one.
     */
    private final Table here = new Table();
    /**
     * What that row says, or null.
     */
    private String offered;
    /**
     * The game being joined, or null.
     */
    private JoinAttempt attempt;
    /**
     * Why the last try failed, or null.
     */
    private String failure;

    /**
     * Joins as {@code name} the game that is chosen.
     */
    public JoinScreen(Main main, UiSkin skin, String name) {
        super(skin, Txt.JOIN_TITLE);
        this.main = main;
        this.name = name;
        message(() -> failure);
        choose();
        local.start();
    }

    /**
     * Shows the code and the buttons.
     */
    private void choose() {
        var field = new CleanField(skin, RoomCode.shown(code), text -> RoomCode.shown(RoomCode.clean(text)), text -> {
            code = RoomCode.clean(text);
            failure = null;
        });
        Runnable back = () -> main.showMenu(null);
        var page = page(Txt.JOIN_HINT);
        page.add(text(Text.get(Txt.JOIN_PROMPT), skin.dim)).growX().row();
        page.add(field).row();
        page.add(buttons(button(Txt.JOIN_JOIN, () -> RoomCode.complete(code), this::joinRoom),
            button(Txt.JOIN_PASTE, field::paste), button(Txt.HOST_BACK, back))).row();
        page.add(here);
        enter(() -> {
            if (!code.isEmpty()) joinRoom();
            else if (offered != null) joinLocal();
        });
        key(Keys.ESCAPE, back);
    }

    private void joinRoom() {
        if (!RoomCode.complete(code)) {
            failure = Text.get(Txt.JOIN_INCOMPLETE, RoomCode.LENGTH);
            return;
        }
        Matchmaker.standard().ifPresentOrElse(
            matchmaker -> connect(new RtcConnector(matchmaker, code), Text.get(Txt.JOIN_CODE, RoomCode.shown(code))),
            () -> failure = Text.get(Txt.JOIN_OFF));
    }

    private void joinLocal() {
        connect(new KryoConnector(), offered);
    }

    /**
     * Joins the game {@code connector} reaches, showing {@code game} meanwhile.
     */
    private void connect(Connector connector, String game) {
        failure = null;
        attempt = new JoinAttempt(connector);
        page(Txt.JOIN_CONNECTING).add(text(game, skin.plain)).growX();
        key(Keys.ESCAPE, () -> {
            attempt.dispose();
            attempt = null;
            choose();
        });
    }

    @Override
    protected void update() {
        if (attempt == null) offer();
        else if (attempt.done()) joined();
    }

    /**
     * Shows the game on this computer as it is now.
     */
    private void offer() {
        // Cleaned again: another copy of the game sent it.
        var row = local.info().filter(game -> game.version == WireVersion.CURRENT)
            .map(game -> Text.get(Txt.JOIN_LOCAL, PlayerNames.clean(game.host), game.players, game.capacity))
            .orElse(null);
        if (Objects.equals(row, offered)) return;
        offered = row;
        here.clearChildren();
        if (row != null) here.add(list(List.of(row), 0, picked -> joinLocal()));
    }

    /**
     * Goes on to the game just joined, or says why that failed.
     */
    private void joined() {
        var done = attempt;
        attempt = null;
        try {
            main.join(name, done.take());
        } catch (IOException e) {
            Log.error("Join", "Joining failed", e);
            failure = Text.get(e instanceof JoinFailure known ? known.reason() : Txt.JOIN_NOT_REACHED);
            choose();
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        local.dispose();
        if (attempt != null) attempt.dispose();
    }
}
