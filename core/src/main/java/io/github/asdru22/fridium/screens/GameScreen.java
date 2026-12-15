package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.entities.TileSprites;
import io.github.asdru22.fridium.entities.TileSprites.Block;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.GameServer;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.camera.CameraSystem;
import io.github.asdru22.fridium.systems.input.AimSystem;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;
import io.github.asdru22.fridium.systems.input.InteractSystem;
import io.github.asdru22.fridium.systems.input.ItemPickupSystem;
import io.github.asdru22.fridium.systems.net.NetSyncSystem;
import io.github.asdru22.fridium.systems.net.PredictionSystem;
import io.github.asdru22.fridium.systems.render.*;

import java.io.IOException;
import java.util.SplittableRandom;
import java.util.function.BooleanSupplier;

/**
 * A game in progress, seen by one player. When hosting it also runs the {@link GameServer}; either way it joins over
 * localhost as a client, whose world holds only what is drawn: replicas of the server's entities, with every bar,
 * number and particle made here. The level's blocks are not entities: {@link RenderSystem} draws them. Server and client both build the level from
 * {@link Level#tutorial()}; it is not sent. ESC, or losing the server, goes back to the menu.
 */
public final class GameScreen extends ScreenAdapter {
    private final Main main;
    private final GameServer server;
    private final GameClient client = new GameClient();
    private final ExtendViewport viewport;
    private final World world;
    private final RenderSystem renderSystem;
    private final SkillTreeSystem skillTree;
    private final InventorySystem inventory;

    /**
     * {@code kit} is what {@link Main} draws with, shared by the render systems.
     */
    public GameScreen(Main main, PixelKit kit, ClientSprites sprites, boolean host, HeroClass hero) throws IOException {
        this.main = main;
        var level = Level.tutorial();
        server = host ? new GameServer(level) : null;
        try {
            if (server != null) server.start();
            client.connect();
        } catch (IOException e) {
            client.dispose();
            if (server != null) server.dispose();
            throw e;
        }

        // At least 240x210 pixels, shown at 3x in the default 720x630 window. A wider or taller window shows more of
        // the world instead of black bars.
        viewport = new ExtendViewport(240, 210, new OrthographicCamera());
        var rng = new SplittableRandom();
        // The server reports the points and unlocked skills; the tree itself both sides know from the hero class.
        var skills = new SkillsComponent(SkillTrees.of(hero), 0);
        skillTree = new SkillTreeSystem(kit, viewport, client, skills);
        // Empty until the server reports the player's items.
        var items = new InventoryComponent(hero);
        inventory = new InventorySystem(kit, viewport, client, items, sprites.inventory(), skillTree::isOpen);
        // A screen over the game takes the mouse, so the world under it is neither hovered nor clicked.
        BooleanSupplier menuOpen = () -> skillTree.isOpen() || inventory.isOpen();
        var itemHover = new ItemHoverSystem(kit, viewport, menuOpen);
        world = new World()
            .addSystem(new NetSyncSystem(client, sprites, rng, skills, items))
            .addSystem(new AimSystem(viewport, level))
            .addSystem(new ItemPickupSystem(client, itemHover::hoveredId, menuOpen))
            .addSystem(new InteractSystem(client, itemHover::hoveredId, menuOpen))
            .addSystem(new ClientInputSystem(client, () -> menuOpen.getAsBoolean() || itemHover.hovering()))
            .addSystem(new PredictionSystem(level))
            .addSystem(new AnimationSystem())
            .addSystem(new HitFlashSystem())
            .addSystem(new PickupFlightSystem())
            .addSystem(new CameraSystem(viewport))
            .addSystem(renderSystem = new RenderSystem(kit, viewport, level))
            .addSystem(new ParticleSystem(kit, viewport, level))
            .addSystem(new HealthBarSystem(kit, viewport))
            .addSystem(itemHover)
            .addSystem(new EffectIconSystem(kit, viewport, sprites.effects()))
            .addSystem(new DamagePopupSystem(kit, viewport))
            .addSystem(new PlayerHudSystem(kit, viewport))
            .addSystem(inventory)
            .addSystem(skillTree);

        addBlocks(sprites.tiles(), level);

        var join = new Protocol.Join();
        join.hero = hero;
        client.send(join);
    }

    /**
     * Gives {@link RenderSystem} one sprite per block of every tile: the bottom block in the floor layer, those above it among the actors, so
     * a hill hides what stands behind it. Grass tops the ground, dirt fills the hill under its grass, walls are stone.
     */
    private void addBlocks(TileSprites tiles, Level level) {
        for (int f = 0; f < level.width(); f++) {
            for (int g = 0; g < level.height(); g++) {
                float top = level.blocks(f, g);
                // Whole blocks from the floor up, then, on a half-block top, a half block on them.
                for (int h = 0; h <= top; h++) addBlock(tiles, level, f, g, h, h == top ? Block.GRASS : Block.DIRT);
                if (top != (int) top) addBlock(tiles, level, f, g, (int) top + 1, Block.HALF_GRASS);
            }
        }
    }

    private void addBlock(TileSprites tiles, Level level, int f, int g, int h, Block block) {
        if (level.solid(f, g)) block = Block.WALL;
        int layer = h == 0 ? VisualComponent.FLOOR : VisualComponent.ACTOR;
        renderSystem.addBlock(f, g, h, new Animation<>(1f, Array.with(new AtlasSprite(tiles.sprite(block)))), layer);
    }

    @Override
    public void render(float delta) {
        // ESC first closes the skill tree's and inventory's windows, and only then leaves the game.
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE) && !skillTree.back() && !inventory.back()) {
            main.showMenu(null);
            return;
        }
        if (!client.connected()) {
            main.showMenu("Disconnected");
            return;
        }
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        world.update(delta);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    @Override
    public void dispose() {
        client.dispose();
        if (server != null) server.dispose();
        renderSystem.dispose();
    }
}
