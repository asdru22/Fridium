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
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Invite;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RoomCode;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.Ui;


/**
 * The room before a game: who has joined, and a {@link HeroCards card} per hero to pick one no one else plays, by its
 * number key or a click; the same again drops it; its i button opens a {@link HeroInfoPopup}. The host starts the game with ENTER or the start button once every
 * player has a hero. The server decides all of it: this screen only shows its {@link Protocol.RoomState} and asks.
 * The host also sees the code its friends join with, and a button, or C, that copies it. In a saved game, the heroes
 * kept for away players show as theirs, and those players are listed. When the server sends the level, the
 * {@link Session} goes on to a {@link GameScreen}. ESC closes that window, else leaves.
 */
public final class RoomScreen extends ScreenAdapter {
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    /**
     * Screen pixels per font pixel at the default 720x630 window, as in the menu.
     */
    private static final int MIN_SIZE = 2;
    /**
     * In font pixels: from the window's top to the title's baseline, from there to the code's, from there to the
     * players', from the away players' to the cards, and from the cards to the start button's baseline.
     */
    private static final int TITLE_DROP = 20, TITLE_GAP = 17, CODE_GAP = 14, CARDS_GAP = 3, START_GAP = 14;
    /**
     * Font pixels from the window's bottom to the hint's baseline.
     */
    private static final int HINT_RISE = 5;
    /**
     * Seconds the copy button says it worked.
     */
    private static final float COPIED = 1.5f;

    private final Main main;
    private final PixelKit kit;
    private final HeroCards cards;
    private final MessageHandlers<Void> handlers = new MessageHandlers<Void>()
        .on(Protocol.RoomState.class, (none, m) -> state = m)
        .on(Protocol.Refused.class, (none, m) -> refused(m.reason))
        .on(Protocol.LevelData.class, (none, m) -> play(m.json));
    private final HeroInfoPopup info;
    private final Rectangle startButton = new Rectangle(), copyButton = new Rectangle();
    private final Ui ui;
    private int size = MIN_SIZE;
    /**
     * Null once handed to the game, or disposed.
     */
    private Session session;
    /**
     * The room as last reported; null until the server seats this player.
     */
    private Protocol.RoomState state;
    private float time;
    /**
     * Seconds the copy button still says it worked.
     */
    private float copied;

    public RoomScreen(Main main, PixelKit kit, ClientSprites sprites, Session session) {
        this.main = main;
        this.kit = kit;
        this.session = session;
        cards = new HeroCards(kit, sprites.characters());
        info = new HeroInfoPopup(kit);
        ui = new Ui(new GdxRawInput(), Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
    }

    @Override
    public void render(float delta) {
        time += delta;
        copied = Math.max(0, copied - delta);
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
            if (!info.open()) {
                main.showMenu(null);
                return;
            }
            info.close();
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
        int line = PixelFont.LINE * size;
        float y = h - TITLE_DROP * size;
        float titleY = y;
        y -= TITLE_GAP * size;
        float codeY = y;
        if (session.invite().isPresent()) y -= CODE_GAP * size;
        float playersY = y;
        // Room for the away players' line.
        y -= line + CARDS_GAP * size;
        // Under the cards: the button, what it waits for, and the hint.
        float hintY = HINT_RISE * size, under = START_GAP * size + 2 * line;
        float startY = cards.layout(w, y, y - hintY - under, size) - START_GAP * size;
        float waitY = startY - line - 2 * size;
        float startW = kit.font().width(Text.get(Txt.ROOM_START)) * size + 4 * size;
        startButton.set((w - startW) / 2, startY - 2 * size, startW, PixelFont.HEIGHT * size + 4 * size);

        input();

        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        kit.beginScreen();
        ui.begin();
        // Set by the click that opens the info window, which must not also close it.
        boolean opened = false;
        centered(Text.get(Txt.ROOM_CHOOSE_HERO), titleY, size * 2, Palette.GOLD, w);
        if (state == null) {
            centered(Text.get(Txt.ROOM_JOINING), playersY, size, DIM, w);
        } else {
            centered(players(), playersY, size, Color.WHITE, w);
            session.invite().ifPresent(invite -> draw(invite, codeY, w, info.open()));
            if (state.away != null && state.away.length > 0)
                centered(Text.get(Txt.ROOM_AWAY, away()), playersY - line, size, DIM, w);
            // While the info window is open, nothing under it takes the mouse.
            boolean covered = info.open();
            var mouse = Ui.Mouse.window();
            var hovered = covered ? null : cards.at(mouse.x(), mouse.y());
            if (hovered != null && cards.infoBounds(hovered).contains(mouse.x(), mouse.y())) hovered = null;
            if (hovered != null && ui.area(cards.bounds(hovered))) toggle(hovered);
            cards.draw(time, size, this::owner, mine(), hovered);
            for (var hero : HeroCards.heroes()) {
                if (ui.button(cards.infoBounds(hero), Txt.ROOM_INFO, true) && !covered) {
                    info.show(hero);
                    opened = true;
                }
            }
            if (hosting()) {
                if (ui.button(startButton, Txt.ROOM_START, state.ready) && !covered) start();
                if (!state.ready) centered(Text.get(Txt.ROOM_PICK_FIRST), waitY, size, DIM, w);
            } else {
                centered(Text.get(state.ready ? Txt.ROOM_WAITING_HOST : Txt.ROOM_EVERYONE_PICKS), startY, size, DIM, w);
            }
        }
        centered(Text.get(Txt.ROOM_HINT, HeroCards.heroes().length), hintY, size, DIM, w);
        if (info.open()) {
            ui.modal();
            info.draw(w, h, size);
            boolean crossed = ui.button(info.closeBounds(), Txt.ROOM_CLOSE, true);
            if (crossed || ui.clickedOutside(info.bounds()) && !opened) info.close();
        }
        ui.end();
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    /**
     * The code friends join with and the button that copies it, or why there is none.
     */
    private void draw(Invite invite, float y, int w, boolean covered) {
        if (invite.code() == null) {
            centered(Text.get(invite.problem()), y, size, DIM, w);
            return;
        }
        var text = Text.get(Txt.ROOM_CODE, RoomCode.shown(invite.code()));
        var label = copied > 0 ? Txt.ROOM_COPIED : Txt.ROOM_COPY;
        // Wide enough for either label, so it does not jump.
        int widest = Math.max(kit.font().width(Text.get(Txt.ROOM_COPY)), kit.font().width(Text.get(Txt.ROOM_COPIED)));
        float textW = kit.font().width(text) * size, gap = 4 * size, buttonW = (widest + 4) * size;
        float x = Math.round((w - textW - gap - buttonW) / 2);
        kit.text(text, x, y, size, Palette.GOLD, Palette.SHADOW, 1);
        copyButton.set(x + textW + gap, y - 2 * size, buttonW, PixelFont.HEIGHT * size + 4 * size);
        boolean copy = ui.button(copyButton, label, true) || Gdx.input.isKeyJustPressed(Keys.C);
        if (!copy || covered) return;
        Gdx.app.getClipboard().setContents(RoomCode.shown(invite.code()));
        copied = COPIED;
    }

    private void receive() {
        for (Object m; session != null && main.getScreen() == this && (m = session.client().poll()) != null; )
            handlers.handle(null, m);
    }

    private void input() {
        if (state == null || info.open()) return;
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
        main.showMenu(Text.refusal(reason));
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
