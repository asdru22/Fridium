package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.ArrowSprites;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.GameServer;
import io.github.asdru22.fridium.systems.camera.CameraSystem;
import io.github.asdru22.fridium.systems.input.AimSystem;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;
import io.github.asdru22.fridium.systems.net.NetSyncSystem;
import io.github.asdru22.fridium.systems.net.PredictionSystem;
import io.github.asdru22.fridium.systems.render.AnimationSystem;
import io.github.asdru22.fridium.systems.render.DamagePopupSystem;
import io.github.asdru22.fridium.systems.render.HealthBarSystem;
import io.github.asdru22.fridium.systems.render.HitFlashSystem;
import io.github.asdru22.fridium.systems.render.ParticleSystem;
import io.github.asdru22.fridium.systems.render.PlayerHudSystem;
import io.github.asdru22.fridium.systems.render.RenderSystem;

import java.io.IOException;
import java.util.SplittableRandom;

/**
 * A game in progress, seen by one player. When hosting it also runs the {@link GameServer}; either way it joins over
 * localhost as a client, whose world holds only what is drawn: the level's blocks and replicas of the server's
 * entities, with every bar, number and particle made here. Server and client both build the level from
 * {@link Level#tutorial()}; it is not sent. ESC, or losing the server, goes back to the menu.
 */
public final class GameScreen extends ScreenAdapter {
	/** Indices in the atlas's "tile" regions: a grass-topped block, a plain dirt block and a stone brick block. */
	private static final int GRASS_TILE = 1, DIRT_TILE = 0, WALL_TILE = 89;

	private final Main main;
	private final GameServer server;
	private final GameClient client = new GameClient();
	private final ExtendViewport viewport;
	private final World world;
	private final RenderSystem renderSystem;
	private final ParticleSystem particleSystem;
	private final HealthBarSystem healthBarSystem;
	private final DamagePopupSystem damagePopupSystem;
	private final PlayerHudSystem playerHudSystem;

	public GameScreen(Main main, SpriteBatch batch, TextureAtlas atlas, CharacterSprites sprites, ArrowSprites arrows,
	                  boolean host, NetKind hero) throws IOException {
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
		world = new World()
				.addSystem(new NetSyncSystem(client, sprites, arrows, rng))
				.addSystem(new AimSystem(viewport, level))
				.addSystem(new ClientInputSystem(client))
				.addSystem(new PredictionSystem(level))
				.addSystem(new AnimationSystem())
				.addSystem(new HitFlashSystem())
				.addSystem(new CameraSystem(viewport))
				.addSystem(renderSystem = new RenderSystem(batch, viewport, level))
				.addSystem(particleSystem = new ParticleSystem(batch, viewport, level))
				.addSystem(healthBarSystem = new HealthBarSystem(batch, viewport))
				.addSystem(damagePopupSystem = new DamagePopupSystem(batch, viewport))
				.addSystem(playerHudSystem = new PlayerHudSystem(batch, viewport));

		spawnBlocks(atlas, level);

		var join = new Protocol.Join();
		join.hero = hero;
		client.send(join);
	}

	/**
	 * One sprite per block of every tile: the bottom block in the floor layer, those above it among the actors, so
	 * a hill hides what stands behind it. Grass tops the ground, dirt fills the hill under its grass, walls are stone.
	 */
	private void spawnBlocks(TextureAtlas atlas, Level level) {
		var tiles = atlas.findRegions("tile");
		for (int f = 0; f < level.width(); f++) {
			for (int g = 0; g < level.height(); g++) {
				int top = level.blocks(f, g);
				for (int h = 0; h <= top; h++) {
					int tile = level.solid(f, g) ? WALL_TILE : h == top ? GRASS_TILE : DIRT_TILE;
					int layer = h == 0 ? VisualComponent.FLOOR : VisualComponent.ACTOR;
					world.spawn()
							.addComponent(TransformComponent.class, new TransformComponent(f, g, h))
							.addComponent(VisualComponent.class, blockVisual(tiles.get(tile), layer));
				}
			}
		}
	}

	private static VisualComponent blockVisual(TextureAtlas.AtlasRegion region, int layer) {
		return VisualComponent.of(new Animation<>(1f, Array.with(new AtlasSprite(region))), layer);
	}

	@Override
	public void render(float delta) {
		if (Gdx.input.isKeyJustPressed(Keys.ESCAPE)) {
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
		particleSystem.dispose();
		healthBarSystem.dispose();
		damagePopupSystem.dispose();
		playerHudSystem.dispose();
	}
}
