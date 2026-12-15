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
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.screens.CreativeScreen;
import io.github.asdru22.fridium.screens.GameScreen;
import io.github.asdru22.fridium.screens.MenuScreen;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.io.IOException;

/**
 * Loads what every screen draws with and switches between the {@link MenuScreen}, a {@link GameScreen}, which hosts a
 * game or joins one on localhost, and the {@link CreativeScreen}, which builds maps.
 */
public class Main extends Game {
    private SpriteAtlas atlas;
    private ClientSprites sprites;
    private SpriteBatch batch;
    private PixelKit kit;

    @Override
    public void create() {
        atlas = new SpriteAtlas();
        sprites = ClientSprites.load(atlas);
        batch = new SpriteBatch();
        kit = new PixelKit(batch);
        showMenu(null);
    }

    /**
     * Leaves the current screen, if any, for the menu, which shows {@code message} if not null.
     */
    public void showMenu(String message) {
        switchTo(new MenuScreen(this, kit, message));
    }

    /**
     * Hosts a game on the saved map {@code map}, playing {@code hero}; back to the menu with the reason if that fails.
     */
    public void host(String map, HeroClass hero) {
        Level level;
        try {
            level = MapFiles.load(map);
        } catch (RuntimeException e) {
            Gdx.app.error("Main", "Loading map " + map + " failed", e);
            showMenu("Bad map " + map + ": " + e.getMessage());
            return;
        }
        play(level, hero);
    }

    /**
     * Joins the game hosted on localhost, playing {@code hero}; back to the menu if there is none.
     */
    public void join(HeroClass hero) {
        play(null, hero);
    }

    /**
     * Opens the saved map {@code map} in creative mode, or a new map when it is null.
     */
    public void create(String map) {
        EditorMap editing;
        try {
            editing = map == null ? EditorMap.blank() : EditorMap.of(MapFiles.load(map));
        } catch (RuntimeException e) {
            Gdx.app.error("Main", "Loading map " + map + " failed", e);
            showMenu("Bad map " + map + ": " + e.getMessage());
            return;
        }
        switchTo(new CreativeScreen(this, kit, sprites, editing, map));
    }

    private void play(Level hosted, HeroClass hero) {
        try {
            switchTo(new GameScreen(this, kit, sprites, hosted, hero));
        } catch (IOException e) {
            Gdx.app.error("Main", hosted != null ? "Hosting failed" : "Joining failed", e);
            showMenu(hosted != null ? "Could not host: port " + Network.PORT + " in use?" : "No host found");
        }
    }

    /**
     * Game.setScreen only hides the old screen; these screens own resources, so dispose it too.
     */
    private void switchTo(Screen next) {
        var old = getScreen();
        setScreen(next);
        if (old != null) old.dispose();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        sprites.dispose();
        kit.dispose();
        batch.dispose();
        atlas.dispose();
    }
}
