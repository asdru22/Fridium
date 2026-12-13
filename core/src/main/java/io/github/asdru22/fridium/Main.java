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
import io.github.asdru22.fridium.components.*;
import io.github.asdru22.fridium.components.Animator.Action;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.Amulet;
import io.github.asdru22.fridium.items.Sword;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.*;

import java.util.Map;
import java.util.SplittableRandom;

public class Main extends ApplicationAdapter {
	private static final String ATLAS_FILE = "isometric-trpg.atlas";
	private static final int FLOOR_SIZE = 16;
	/** Index of the grass tile in the atlas's "tile" regions. */
	private static final int GRASS_TILE = 1;
	/** Index of a human and of an orc in the atlas's "entity" regions; each character uses 8 regions. */
	private static final int HUMAN = 0;
	private static final int ORC = 4;

	private TextureAtlas atlas;
	private SpriteBatch batch;
	private RenderSystem renderSystem;
    private ParticleSystem particleSystem;
    private HealthBarSystem healthBarSystem;
	private DamagePopupSystem damagePopupSystem;
	private PlayerHudSystem playerHudSystem;
	private ExtendViewport viewport;
	private World world;

	@Override
	public void create() {
		atlas = new TextureAtlas(ATLAS_FILE);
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
				.addSystem(new PhysicsSystem())
				.addSystem(new HitReactionSystem())
				.addSystem(new FacingSystem())
				.addSystem(new AimSystem(viewport))
            .addSystem(new AttackInputSystem(rng))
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
						.addComponent(Transform.class, new Transform(f, g, 0))
						.addComponent(Visual.class, Visual.of(still(new AtlasSprite(grass)), Visual.FLOOR));
			}
		}

		float center = FLOOR_SIZE / 2f;

		var playerStats = new Stats()
				.with(Stat.MAX_HEALTH, 100)
				.with(Stat.DAMAGE, 10)
				.with(Stat.CRIT_CHANCE, 0.2)
				.with(Stat.CRIT_MULTIPLIER, 2);
		playerStats.equip(new Amulet());
		// The weapon decides the attack's shape; its stats set the range and knockback.
		var sword = new Sword();
		playerStats.equip(sword);
		world.spawn()
				.addComponent(Transform.class, new Transform(center, center, PhysicsSystem.FLOOR_H))
				.addComponent(Velocity.class, new Velocity())
				.addComponent(Gravity.class, new Gravity(30))
				.addComponent(WasdMovement.class, new WasdMovement(4))
				.addComponent(Jump.class, new Jump(9))
				.addComponent(CameraTarget.class, new CameraTarget())
				.addComponent(Player.class, new Player())
				.addComponent(Facing.class, new Facing(Facing.Direction.DOWN_RIGHT))
				.addComponent(Stats.class, playerStats)
				.addComponent(Health.class, new Health(playerStats.get(Stat.MAX_HEALTH).orElseThrow()))
				.addComponent(Attacker.class, new Attacker(Hit.Kind.MELEE))
				.addComponent(Aim.class, new Aim())
				.addComponent(MouseAim.class, new MouseAim())
				// For a pierce, use new Spear() here and in the stats above. The cooldown is under
				// DamagePopup.MERGE_WINDOW, so quick consecutive hits add up in one damage number.
				.addComponent(MeleeAttack.class, new MeleeAttack(sword, 0.3f))
				.addComponent(Animator.class, new Animator())
				.addComponent(Visual.class, character(HUMAN));

        spawnOrc(world, center, 3, 3);
        spawnOrc(world, center, 3, 0);
        spawnOrc(world, center, 0, 5);

    }

	/*
	 * The animations of a character in the atlas. Each character has 8 regions, 2 frames each: front idle at 0-1,
	 * front attack at 2-3, rear idle at 4-5 and rear attack at 6-7. There are no walk frames, so walking plays the
	 * idle frames faster with a 1-pixel hop on every other frame.
	 */

    private void spawnOrc(World world, float center, int x, int y) {
        world.spawn()
            .addComponent(Transform.class, new Transform(center + x, center + y, PhysicsSystem.FLOOR_H))
            .addComponent(Velocity.class, new Velocity())
            // Slower than the player, so they can be outrun; they notice the player at 5 tiles and give up past 8.
            .addComponent(ChaseAI.class, new ChaseAI(2.5f, 5, 8, 0.8f))
            .addComponent(Facing.class, new Facing(Facing.Direction.DOWN_LEFT))
            .addComponent(Stats.class, new Stats().with(Stat.MAX_HEALTH, 5).with(Stat.DAMAGE, 8))
            .addComponent(Attacker.class, new Attacker(Hit.Kind.MELEE))
            // Strikes within 1 tile after a 0.35 s wind-up, at most every 1.2 s.
            .addComponent(EnemyAttack.class, new EnemyAttack(1.4f, 0.3f, 1.2f, 0.3f))
            .addComponent(Health.class, new Health(500))
            .addComponent(HealthBar.class, new HealthBar())
            .addComponent(Animator.class, new Animator())
            .addComponent(Visual.class, character(ORC));
    }

	private Visual character(int character) {
		int first = character * 8;
		return new Visual(Map.of(
				Action.IDLE, new Visual.Clip(frames(first, 0.4f, true), frames(first + 4, 0.4f, true), 0),
				Action.WALK, new Visual.Clip(frames(first, 0.15f, true), frames(first + 4, 0.15f, true), 1),
				Action.ATTACK, new Visual.Clip(frames(first + 2, 0.12f, false), frames(first + 6, 0.12f, false), 0)
		), Visual.ACTOR);
	}

	private Animation<AtlasSprite> frames(int index, float frameDuration, boolean loop) {
		var regions = atlas.findRegions("entity");
		return new Animation<>(frameDuration,
				Array.with(new AtlasSprite(regions.get(index)), new AtlasSprite(regions.get(index + 1))),
				loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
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
		healthBarSystem.dispose();
		damagePopupSystem.dispose();
		playerHudSystem.dispose();
		batch.dispose();
		atlas.dispose();
	}
}
