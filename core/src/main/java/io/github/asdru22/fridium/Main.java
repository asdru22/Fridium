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
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.Aim;
import io.github.asdru22.fridium.components.Animator;
import io.github.asdru22.fridium.components.Animator.Action;
import io.github.asdru22.fridium.components.Attacker;
import io.github.asdru22.fridium.components.CameraTarget;
import io.github.asdru22.fridium.components.Facing;
import io.github.asdru22.fridium.components.Gravity;
import io.github.asdru22.fridium.components.Health;
import io.github.asdru22.fridium.components.Jump;
import io.github.asdru22.fridium.components.MeleeAttack;
import io.github.asdru22.fridium.components.MouseAim;
import io.github.asdru22.fridium.components.Stats;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.components.Velocity;
import io.github.asdru22.fridium.components.Visual;
import io.github.asdru22.fridium.components.WasdMovement;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.Amulet;
import io.github.asdru22.fridium.items.Sword;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.AimSystem;
import io.github.asdru22.fridium.systems.AnimationSystem;
import io.github.asdru22.fridium.systems.AttackInputSystem;
import io.github.asdru22.fridium.systems.CameraSystem;
import io.github.asdru22.fridium.systems.DamagePopupSystem;
import io.github.asdru22.fridium.systems.DeathSystem;
import io.github.asdru22.fridium.systems.FacingSystem;
import io.github.asdru22.fridium.systems.HitReactionSystem;
import io.github.asdru22.fridium.systems.JumpInputSystem;
import io.github.asdru22.fridium.systems.MovementInputSystem;
import io.github.asdru22.fridium.systems.PhysicsSystem;
import io.github.asdru22.fridium.systems.RenderSystem;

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
	private DamagePopupSystem damagePopupSystem;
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

		world = new World()
				.addSystem(new MovementInputSystem())
				.addSystem(new JumpInputSystem())
				.addSystem(new PhysicsSystem())
				.addSystem(new HitReactionSystem())
				.addSystem(new FacingSystem())
				.addSystem(new AimSystem(viewport))
				.addSystem(new AttackInputSystem(new SplittableRandom()))
				.addSystem(new AnimationSystem())
				.addSystem(new DeathSystem())
				.addSystem(new CameraSystem(viewport))
				.addSystem(renderSystem)
				.addSystem(damagePopupSystem = new DamagePopupSystem(batch, viewport));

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

		world.spawn()
				.addComponent(Transform.class, new Transform(center + 3, center + 3, PhysicsSystem.FLOOR_H))
				.addComponent(Facing.class, new Facing(Facing.Direction.DOWN_LEFT))
				.addComponent(Stats.class, new Stats().with(Stat.MAX_HEALTH, 50))
				.addComponent(Health.class, new Health(500))
				.addComponent(Animator.class, new Animator())
				.addComponent(Visual.class, character(ORC));
	}

	/*
	 * The animations of a character in the atlas. Each character has 8 regions, 2 frames each: front idle at 0-1,
	 * front attack at 2-3, rear idle at 4-5 and rear attack at 6-7. There are no walk frames, so walking plays the
	 * idle frames faster with a 1-pixel hop on every other frame.
	 */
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
		damagePopupSystem.dispose();
		batch.dispose();
		atlas.dispose();
	}
}
