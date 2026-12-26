package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Invite;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RoomCode;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.Arrays;

/**
 * The room before a game: who has joined, and a {@link HeroCards card} per hero to pick one no one else plays, by its
 * number key or a click; the same again drops it; its i button opens a {@link HeroInfoPopup}. The host starts the game with ENTER or the start button once every
 * player has a hero. The server decides all of it: this screen only shows its {@link Protocol.RoomState} and asks.
 * The host also sees the code its friends join with, and a button, or C, that copies it. In a saved game, the heroes
 * kept for away players show as theirs, and those players are listed. When the server sends the level, the
 * {@link Session} goes on to a {@link GameScreen}. ESC closes that window, else leaves.
 */
public final class RoomScreen extends MenuStage implements HeroCards.Players {
    /**
     * Font pixels between the parts of the page, which has no room to spare.
     */
    private static final int GAP = 2;
    /**
     * Milliseconds the copy button says it worked.
     */
    private static final long COPIED = 1500;

    private final Main main;
    private final ClientSprites sprites;
    private final MessageHandlers<Void> handlers = new MessageHandlers<Void>()
        .on(Protocol.RoomState.class, (none, m) -> report(m))
        .on(Protocol.Refused.class, (none, m) -> refused(m.reason))
        .on(Protocol.LevelData.class, (none, m) -> play(m.json));
    /**
     * Holds the code friends join with, or why there is none.
     */
    private final Table code = new Table();
    /**
     * What {@link #code} shows, or null.
     */
    private Invite invite;
    /**
     * The last info window opened, closed or not; null before the first.
     */
    private HeroInfoPopup info;
    /**
     * Null once handed to the game, or disposed.
     */
    private Session session;
    /**
     * The room as last reported; null until the server seats this player.
     */
    private Protocol.RoomState state;
    /**
     * When the code was last copied, as {@link System#currentTimeMillis} tells time.
     */
    private long copied;

    /**
     * {@code state} is the room when this player already sits in it, as after playing again; null while the server has yet
     * to seat it.
     */
    public RoomScreen(Main main, UiSkin skin, ClientSprites sprites, Session session, Protocol.RoomState state) {
        super(skin, Txt.ROOM_CHOOSE_HERO, true);
        this.main = main;
        this.sprites = sprites;
        this.session = session;
        page(null).add(text(Text.get(Txt.ROOM_JOINING), skin.dim)).growX();
        key(Keys.ESCAPE, this::leave);
        if (state != null) report(state);
    }

    /**
     * Shows the room, once this player is in it.
     */
    private void showRoom() {
        var page = page(Txt.ROOM_HINT, HeroCards.heroes().length);
        page.defaults().space(GAP);
        page.add(code).row();
        page.add(text(this::players, skin.plain)).growX().row();
        page.add(text(this::away, skin.dim)).growX().row();
        page.add(new HeroCards(skin, sprites.characters(), this, this::toggle, this::explain)).row();
        if (hosting()) page.add(button(Txt.ROOM_START, () -> state.ready, this::start)).row();
        page.add(text(this::waiting, skin.dim)).growX();

        key(Keys.ESCAPE, this::leave);
        enter(uncovered(this::start));
        key(Keys.C, uncovered(this::copy));
        var heroes = HeroCards.heroes();
        for (int i = 0; i < heroes.length && i < 9; i++) {
            var hero = heroes[i];
            key(Keys.NUM_1 + i, uncovered(() -> toggle(hero)));
        }
    }

    /**
     * {@code action}, but nothing while the info window is open.
     */
    private Runnable uncovered(Runnable action) {
        return () -> {
            if (!explaining()) action.run();
        };
    }

    private boolean explaining() {
        return info != null && info.hasParent();
    }

    private void explain(HeroClass hero) {
        info = new HeroInfoPopup(skin, hero);
        cover(info);
    }

    private void leave() {
        if (explaining()) info.remove();
        else main.showMenu(null);
    }

    @Override
    protected void update() {
        for (Object m; session != null && main.getScreen() == this && (m = session.client().poll()) != null; )
            handlers.handle(null, m);
        // Starting the game or leaving switched screens and disposed this one: nothing more to do with it.
        if (main.getScreen() != this) return;
        if (!session.client().connected()) {
            main.showMenu(Text.get(Txt.MENU_DISCONNECTED));
            return;
        }
        var now = session.invite().orElse(null);
        if (now != null && !now.equals(invite)) showInvite(now);
    }

    /**
     * Shows the code friends join with and the button that copies it, or why there is none.
     */
    private void showInvite(Invite invite) {
        this.invite = invite;
        code.clearChildren();
        if (invite.code() == null) {
            code.add(new Label(Text.get(invite.problem()), skin.dim));
            return;
        }
        var copy = new PushButton(skin, () -> justCopied() ? Txt.ROOM_COPIED : Txt.ROOM_COPY, () -> true, this::copy);
        // Wide enough for either label, so it does not jump.
        float width = Math.max(button(Txt.ROOM_COPY, this::copy).getPrefWidth(),
            button(Txt.ROOM_COPIED, this::copy).getPrefWidth());
        code.add(new Label(Text.get(Txt.ROOM_CODE, RoomCode.shown(invite.code())), skin.title)).spaceRight(2 * GAP);
        code.add(copy).width(width);
    }

    private boolean justCopied() {
        return System.currentTimeMillis() - copied < COPIED;
    }

    private void copy() {
        if (invite == null || invite.code() == null) return;
        Gdx.app.getClipboard().setContents(RoomCode.shown(invite.code()));
        copied = System.currentTimeMillis();
    }

    /**
     * Asks to drop {@code hero} if it is this player's, or to take it if it is free. The server answers with the room.
     */
    private void toggle(HeroClass hero) {
        var pick = new Protocol.PickHero();
        if (hero == mine()) pick.hero = null;
        else if (owner(hero) == null) pick.hero = hero;
        else {
            skin.play(Sounds.UI_REFUSED);
            return;
        }
        session.client().send(pick);
    }

    private void start() {
        if (hosting() && state.ready) session.client().send(new Protocol.StartMatch());
        else skin.play(Sounds.UI_REFUSED);
    }

    private void report(Protocol.RoomState room) {
        boolean entered = state == null;
        state = room;
        if (entered) showRoom();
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
            Log.error("Room", "Bad level from host", e);
            main.showMenu(Text.get(Txt.ROOM_BAD_LEVEL));
            return;
        }
        var hero = mine();
        var playing = session;
        session = null;
        main.play(playing, level, hero);
    }

    private void refused(String reason) {
        main.showMenu(Text.refusal(reason));
    }

    private boolean hosting() {
        return state.you == state.host;
    }

    @Override
    public HeroClass mine() {
        return state == null || state.you < 0 ? null : state.heroes[state.you];
    }

    /**
     * Name of the player with {@code hero}, or the away player of a saved game it is kept for; null if no one has it.
     */
    @Override
    public String owner(HeroClass hero) {
        for (int i = 0; i < state.names.length; i++) if (state.heroes[i] == hero) return state.names[i];
        if (state.away != null)
            for (int i = 0; i < state.away.length; i++) if (state.awayHeroes[i] == hero) return state.away[i];
        return null;
    }

    /**
     * What the game waits for, or null when it only takes the host's start button.
     */
    private String waiting() {
        // Everyone has a hero, so the server holds the start back as none of them lives.
        if (!state.ready && !Arrays.asList(state.heroes).contains(null)) return Text.get(Txt.ROOM_NONE_ALIVE);
        if (hosting()) return state.ready ? null : Text.get(Txt.ROOM_PICK_FIRST);
        return Text.get(state.ready ? Txt.ROOM_WAITING_HOST : Txt.ROOM_EVERYONE_PICKS);
    }

    /**
     * The away players of a saved game, each with the hero kept for it, or null if there are none.
     */
    private String away() {
        if (state.away == null || state.away.length == 0) return null;
        var text = new StringBuilder();
        for (int i = 0; i < state.away.length; i++) {
            if (i > 0) text.append(", ");
            text.append(Text.get(Txt.ROOM_AWAY_HERO, state.away[i], Text.hero(state.awayHeroes[i])));
        }
        return Text.get(Txt.ROOM_AWAY, text);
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

    @Override
    public void dispose() {
        super.dispose();
        if (session != null) session.dispose();
        session = null;
    }
}
