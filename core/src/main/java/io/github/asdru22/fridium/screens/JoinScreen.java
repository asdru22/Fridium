package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.discovery.FoundGame;
import io.github.asdru22.fridium.client.discovery.GameFinder;
import io.github.asdru22.fridium.client.discovery.KryoGameProbe;
import io.github.asdru22.fridium.client.discovery.TailscaleCli;
import io.github.asdru22.fridium.client.discovery.TailscaleStatus;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.net.InetAddress;
import java.util.List;

/**
 * Where a player chooses which game to join, among those a {@link GameFinder} finds on this computer and on the
 * player's Tailscale network; the list keeps itself up to date. Up and down and ENTER or the mouse pick; ESC or Back
 * goes back to the menu.
 */
public final class JoinScreen extends ScreenAdapter {
    /**
     * Lines under the list, for the button, the hint and the messages.
     */
    private static final int BELOW = 5;

    private final Main main;
    private final String name;
    private final MenuPage page;
    private final GameFinder finder = new GameFinder(TailscaleCli::status, new KryoGameProbe());
    private final Rectangle back = new Rectangle();
    /**
     * Address of the highlighted game, which keeps the highlight as others come and go; null before the first.
     */
    private InetAddress selected;
    /**
     * Whether the player picked a game of another version, which it cannot join.
     */
    private boolean wrongVersion;

    /**
     * Joins as {@code name} the game that is chosen.
     */
    public JoinScreen(Main main, PixelKit kit, String name) {
        this.main = main;
        this.name = name;
        page = new MenuPage(kit);
        finder.start();
    }

    @Override
    public void show() {
        page.show();
    }

    @Override
    public void hide() {
        page.hide();
    }

    @Override
    public void render(float delta) {
        int y = page.begin(Text.get(Txt.JOIN_TITLE), 5);
        page.ui().begin();
        var after = choose(y);
        page.ui().end();
        page.end();
        // Last, as joining or going back disposes this screen.
        if (after != null) after.run();
    }

    /**
     * The games and the button; what was chosen, to run once drawing ends, or null.
     */
    private Runnable choose(int y) {
        int line = page.line(), size = page.size();
        var games = finder.games();
        FoundGame picked = null;
        if (games.isEmpty()) {
            page.centered(Text.get(Txt.JOIN_SEARCHING), MenuPage.DIM, y);
            y -= line;
        } else {
            var choice = page.list(games.stream().map(JoinScreen::describe).toList(), y, index(games), BELOW);
            var game = games.get(choice.selected());
            selected = game.address();
            if (choice.picked()) picked = game;
            y -= line * page.listed(games.size());
        }
        y -= line;
        int width = 40 * size;
        back.set((page.width() - width) / 2f, y - line / 2f, width, line);
        boolean leave = page.ui().button(back, Txt.HOST_BACK, true) || Gdx.input.isKeyJustPressed(Keys.ESCAPE);
        page.centered(Text.get(Txt.JOIN_HINT), MenuPage.DIM, y - line * 2);
        var state = finder.tailscale();
        if (state == TailscaleStatus.State.MISSING) tailscale(Txt.JOIN_TAILSCALE_MISSING, y);
        if (state == TailscaleStatus.State.OFF) tailscale(Txt.JOIN_TAILSCALE_OFF, y);
        if (picked != null) wrongVersion = !picked.sameVersion();
        if (wrongVersion) page.centered(Text.get(Txt.JOIN_WRONG_VERSION), MenuPage.ERROR, y - line * 4);
        if (leave) return () -> main.showMenu(null);
        if (picked == null || wrongVersion) return null;
        var address = picked.address();
        return () -> main.join(name, address);
    }

    /**
     * Says why only games on this computer can be found.
     */
    private void tailscale(Txt why, int y) {
        page.centered(Text.get(why), MenuPage.DIM, y - page.line() * 3);
    }

    /**
     * Row of the highlighted game, the first if it is gone.
     */
    private int index(List<FoundGame> games) {
        for (int i = 0; i < games.size(); i++) if (games.get(i).address().equals(selected)) return i;
        return 0;
    }

    /**
     * One row: whose game it is, how many play, and whether it started already or cannot be joined.
     */
    private static String describe(FoundGame game) {
        var info = game.info();
        // Cleaned again: it comes from another computer.
        var host = PlayerNames.clean(info.host);
        if (!game.sameVersion()) return Text.get(Txt.JOIN_OTHER_VERSION, host);
        return Text.get(info.started ? Txt.JOIN_STARTED : Txt.JOIN_GAME, host, info.players, info.capacity);
    }

    @Override
    public void dispose() {
        finder.dispose();
    }
}
