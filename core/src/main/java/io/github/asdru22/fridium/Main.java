package io.github.asdru22.fridium;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EnemyAttackComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Archer;
import io.github.asdru22.fridium.entities.ArrowSprites;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.entities.Warrior;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.camera.CameraSystem;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.combat.EnemyAttackSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.input.AbilityInputSystem;
import io.github.asdru22.fridium.systems.input.AimSystem;
import io.github.asdru22.fridium.systems.input.AttackInputSystem;
import io.github.asdru22.fridium.systems.input.JumpInputSystem;
import io.github.asdru22.fridium.systems.input.MovementInputSystem;
import io.github.asdru22.fridium.systems.input.ShootInputSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import io.github.asdru22.fridium.systems.render.AnimationSystem;
import io.github.asdru22.fridium.systems.render.DamagePopupSystem;
import io.github.asdru22.fridium.systems.render.HealthBarSystem;
import io.github.asdru22.fridium.systems.render.ParticleSystem;
import io.github.asdru22.fridium.systems.render.PlayerHudSystem;
import io.github.asdru22.fridium.systems.render.RenderSystem;

import java.util.SplittableRandom;

public class Main extends ApplicationAdapter {
	private static final String ATLAS_FILE = "isometric-trpg.atlas";
	private static final int FLOOR_SIZE = 16;
	/** Index of the grass tile in the atlas's "tile" regions. */
	private static final int GRASS_TILE = 1;

	private TextureAtlas atlas;
	private CharacterSprites sprites;
	private SpriteBatch batch;
	private RenderSystem renderSystem;
    private ParticleSystem particleSystem;
	private ArrowSprites arrows;
    private HealthBarSystem healthBarSystem;
	private DamagePopupSystem damagePopupSystem;
	private PlayerHudSystem playerHudSystem;
	private ExtendViewport viewport;
	private World world;

	@Override
	public void create() {
		atlas = new TextureAtlas(ATLAS_FILE);
		sprites = new CharacterSprites(atlas);
		arrows = new ArrowSprites();
		batch = new SpriteBatch();
		var camera = new OrthographicCamera();
		// At least 240x210 pixels, shown at 3x in the default 720x630 window. A wider or taller window shows more of
		// the world instead of black bars.
		viewport = new ExtendViewport(240, 210, camera);
		renderSystem = new RenderSystem(batch, viewport);

        var rng = new SplittableRandom();
		// Every floor tile is walkable for now; call nav.setBlocked for obstacles.
		var nav = new NavGrid(FLOOR_SIZE, FLOOR_SIZE);
		world = new World()
				.addSystem(new MovementInputSystem())
				.addSystem(new ChaseSystem(nav))
				.addSystem(new EnemyAttackSystem(rng))
				.addSystem(new JumpInputSystem())
				.addSystem(new DashSystem(rng))
				.addSystem(new PhysicsSystem())
				.addSystem(new ProjectileSystem(rng, arrows))
				.addSystem(new HitReactionSystem())
				.addSystem(new FacingSystem())
				.addSystem(new AimSystem(viewport))
				.addSystem(new ManaSystem())
				.addSystem(new AbilityInputSystem())
            .addSystem(new AttackInputSystem(rng))
				.addSystem(new ShootInputSystem(arrows))
				.addSystem(new ArrowRainSystem(rng, arrows))
				.addSystem(new AnimationSystem())
            .addSystem(new DeathSystem(rng))
				.addSystem(new CameraSystem(viewport))
				.addSystem(renderSystem)
            .addSystem(particleSystem = new ParticleSystem(batch, viewport))
				.addSystem(healthBarSystem = new HealthBarSystem(batch, viewport))
				.addSystem(damagePopupSystem = new DamagePopupSystem(batch, viewport))
				.addSystem(playerHudSystem = new PlayerHudSystem(batch, viewport));

		var grass = atlas.findRegions("tile").get(GRASS_TILE);
		for (int f = 0; f < FLOOR_SIZE; f++) {
			for (int g = 0; g < FLOOR_SIZE; g++) {
				world.spawn()
						.addComponent(TransformComponent.class, new TransformComponent(f, g, 0))
						.addComponent(VisualComponent.class, VisualComponent.of(still(new AtlasSprite(grass)), VisualComponent.FLOOR));
			}
		}

		float center = FLOOR_SIZE / 2f;

		// Swap for Warrior.spawn to play the sword fighter.
		Warrior.spawn(world, sprites, center, center);

        spawnOrc(world, center, 3, 3);
        spawnOrc(world, center, 3, 0);
        spawnOrc(world, center, 0, 5);

    }

    private void spawnOrc(World world, float center, int x, int y) {
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(center + x, center + y, PhysicsSystem.FLOOR_H))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            // Slower than the player, so they can be outrun; they notice the player at 5 tiles and give up past 8.
            .addComponent(ChaseAIComponent.class, new ChaseAIComponent(2.5f, 5, 8, 0.8f))
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_LEFT))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MAX_HEALTH, 5).with(Stat.DAMAGE, 8))
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE))
            // Strikes within 1 tile after a 0.35 s wind-up, at most every 1.2 s.
            .addComponent(EnemyAttackComponent.class, new EnemyAttackComponent(1.4f, 0.3f, 1.2f, 0.3f))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(HealthBarComponent.class, new HealthBarComponent())
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(9, 3))
            .addComponent(VisualComponent.class, sprites.visual(CharacterSprites.ORC));
    }

	private static Animation<AtlasSprite> still(AtlasSprite sprite) {
		return new Animation<>(1f, Array.with(sprite));
	}

	@Override
	public void render() {
		ScreenUtils.clear(.14f, .15f, .2f, 1f);
		world.update(Gdx.graphics.getDeltaTime());
	}

	@Override
	public void resize(int width, int height) {
		viewport.update(width, height);
	}

	@Override
	public void dispose() {
		renderSystem.dispose();
        particleSystem.dispose();
		arrows.dispose();
		healthBarSystem.dispose();
		damagePopupSystem.dispose();
		playerHudSystem.dispose();
		batch.dispose();
		atlas.dispose();
	}
}
