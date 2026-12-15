package io.github.asdru22.fridium;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import io.github.asdru22.fridium.entities.ProjectileSprites;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.entities.EffectSprites;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.entities.SpriteAtlas;
import io.github.asdru22.fridium.entities.TileSprites;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.screens.GameScreen;
import io.github.asdru22.fridium.screens.MenuScreen;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.io.IOException;

/**
 * Loads what every screen draws with and switches between the {@link MenuScreen} and a {@link GameScreen}, which
 * hosts a game or joins one on localhost.
 */
public class Main extends Game {
    private SpriteAtlas atlas;
    private TileSprites tiles;
    private CharacterSprites sprites;
    private InventorySprites inventorySprites;
    private EffectSprites effectSprites;
    private ProjectileSprites arrows;
    private SpriteBatch batch;
    private PixelKit kit;

    @Override
    public void create() {
        atlas = new SpriteAtlas();
        tiles = new TileSprites(atlas);
        sprites = new CharacterSprites(atlas);
        inventorySprites = new InventorySprites(atlas);
        effectSprites = new EffectSprites(atlas);
        arrows = new ProjectileSprites();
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
     * Starts a game as {@code hero}, hosting it if {@code host}; back to the menu with the reason if that fails.
     */
    public void play(boolean host, HeroClass hero) {
        try {
            switchTo(new GameScreen(this, kit, tiles, sprites, inventorySprites, effectSprites, arrows, host, hero));
        } catch (IOException e) {
            Gdx.app.error("Main", host ? "Hosting failed" : "Joining failed", e);
            showMenu(host ? "Could not host: port " + Network.PORT + " in use?" : "No host found");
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
        arrows.dispose();
        kit.dispose();
        batch.dispose();
        atlas.dispose();
    }
}
