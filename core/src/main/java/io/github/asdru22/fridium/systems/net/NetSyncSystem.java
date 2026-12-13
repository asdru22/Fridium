package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntMap;
import com.badlogic.gdx.utils.IntSet;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.camera.CameraShakeComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.PredictionComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.ArrowVisualComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.components.render.HitFlashComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.ArrowSprites;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.systems.input.ClientInputSystem;
import io.github.asdru22.fridium.systems.render.DamagePopupSystem;
import io.github.asdru22.fridium.systems.render.ParticleSystem;

import java.util.random.RandomGenerator;

/**
 * Client side: mirrors the server's world. Takes the messages {@link GameClient} received and keeps one replica entity,
 * marked with {@link ReplicaComponent}, per networked server entity, with the sprites, shadows and bars its kind
 * needs; the client's own hero also gets the camera, mouse aim, combo state and HUD.
 * <p>
 * The world is drawn {@link Network#INTERPOLATION_DELAY} ticks behind the newest snapshot, interpolating between the
 * two snapshots around that moment, so movement stays smooth at any frame rate. Hits are shown, and deaths, attacks
 * and dashes played, when the drawn moment reaches the tick they happened on. The client's own hero is the exception:
 * it follows the newest snapshot, and its position comes from {@link PredictionSystem}, fed through its
 * {@link PredictionComponent}. Add it first.
 */
public final class NetSyncSystem implements GameSystem {
	/** Ticks the drawn moment may drift from where it should be before it jumps there instead of easing. */
	private static final float RESYNC = Network.TICK_RATE / 4f;
	/** Share per second of the drift eased away, so the drawn moment follows the server's pace without jumps. */
	private static final float CATCH_UP = 4;

	private final GameClient client;
	private final CharacterSprites sprites;
	private final ArrowSprites arrows;
	private final RandomGenerator rng;
	private final IntMap<Entity> replicas = new IntMap<>();
	/** Snapshots from the one just before the drawn moment to the newest, oldest first. */
	private final Array<Protocol.Snapshot> snapshots = new Array<>();
	private final Array<Protocol.HitEvent> pendingHits = new Array<>();
	private final IntMap<Protocol.EntityState> before = new IntMap<>();
	private final IntSet present = new IntSet();
	private final Vector3 to = new Vector3();
	private final Vector2 dir = new Vector2();
	/** Network id of the client's own hero; -1 until the server welcomes us. */
	private int heroId = -1;
	/** The client's own hero in the newest snapshot, or null; and the tick of the last snapshot given to prediction. */
	private Protocol.EntityState heroNow;
	private int predictedTick = -1;
	/** The server tick being drawn, with a fraction; negative before the first snapshot. */
	private float renderTick = -1;

	public NetSyncSystem(GameClient client, CharacterSprites sprites, ArrowSprites arrows, RandomGenerator rng) {
		this.client = client;
		this.sprites = sprites;
		this.arrows = arrows;
		this.rng = rng;
	}

	@Override
	public void update(World world, float delta) {
		receive(world);
		if (snapshots.isEmpty()) return;
		advanceClock(delta);

		// The two snapshots around the drawn moment; both the newest once it is past every snapshot.
		var a = snapshots.first();
		var b = a;
		for (var s : snapshots) {
			b = s;
			if (s.tick > renderTick) break;
			a = s;
		}
		while (snapshots.first() != a) snapshots.removeIndex(0);
		float alpha = b.tick == a.tick ? 1 : Math.clamp((renderTick - a.tick) / (b.tick - a.tick), 0f, 1f);
		var newest = snapshots.peek();
		heroNow = null;
		for (var s : newest.entities) if (s.id == heroId) heroNow = s;
		apply(world, a, b, alpha, delta);
		predictedTick = newest.tick;

		while (!pendingHits.isEmpty() && pendingHits.first().tick <= renderTick) showHit(world, pendingHits.removeIndex(0));
	}

	private void receive(World world) {
		for (Object m; (m = client.poll()) != null; ) {
			switch (m) {
				case Protocol.Welcome w -> heroId = w.heroId;
				case Protocol.Snapshot s -> snapshots.add(s);
				case Protocol.HitEvent h -> pendingHits.add(h);
				case Protocol.CastResult r -> castResult(r);
				default -> {
				}
			}
		}
	}

	private void advanceClock(float delta) {
		int newest = snapshots.peek().tick;
		float target = newest - Network.INTERPOLATION_DELAY;
		if (renderTick < 0 || Math.abs(target - renderTick) > RESYNC) renderTick = target;
		else renderTick += delta * Network.TICK_RATE + (target - renderTick) * Math.min(1, delta * CATCH_UP);
		renderTick = Math.min(renderTick, newest);
	}

	/** Spawns, moves and despawns replicas to match the moment {@code alpha} of the way from {@code a} to {@code b}. */
	private void apply(World world, Protocol.Snapshot a, Protocol.Snapshot b, float alpha, float delta) {
		before.clear();
		for (var s : a.entities) before.put(s.id, s);
		present.clear();
		for (var s : b.entities) {
			present.add(s.id);
			var e = replicas.get(s.id);
			if (e == null) replicas.put(s.id, e = spawn(world, s));
			follow(world, e, before.get(s.id, s), s, alpha, delta);
		}
		var entries = replicas.entries();
		while (entries.hasNext()) {
			var entry = entries.next();
			if (present.contains(entry.key)) continue;
			world.despawn(entry.value);
			entries.remove();
		}
	}

	private void follow(World world, Entity e, Protocol.EntityState a, Protocol.EntityState drawn, float alpha, float delta) {
		var t = e.getComponent(TransformComponent.class).orElseThrow();
		var v = e.getComponent(VelocityComponent.class).orElseThrow().v;
		var prediction = e.getComponent(PredictionComponent.class);
		boolean predicted = prediction.isPresent() && heroNow != null;
		// The own hero skips the delay; prediction moves it, from the newest state.
		var b = predicted ? heroNow : drawn;
		if (predicted) {
			var p = prediction.get();
			p.serverPos.set(b.f, b.g, b.h);
			p.serverVel.set(b.vf, b.vg, b.vh);
			p.serverFacing = FacingComponent.Direction.values()[b.facing];
			p.ack = b.inputSeq;
			p.dashing = b.dashing;
			p.fresh |= predictedTick != snapshots.peek().tick;
			if (!p.started) {
				p.started = true;
				p.pos.set(p.serverPos);
				t.pos.set(p.serverPos);
			}
		} else {
			t.pos.set(a.f, a.g, a.h).lerp(to.set(b.f, b.g, b.h), alpha);
			v.set(a.vf, a.vg, a.vh).lerp(to.set(b.vf, b.vg, b.vh), alpha);
			e.getComponent(FacingComponent.class).ifPresent(f -> f.direction = FacingComponent.Direction.values()[b.facing]);
		}
		e.getComponent(HealthComponent.class).ifPresent(h -> h.set(b.health));
		e.getComponent(ManaComponent.class).ifPresent(m -> m.set(b.mana));

		var replica = e.getComponent(ReplicaComponent.class).orElseThrow();
		if (b.attackSeq != replica.attackSeq) {
			replica.attackSeq = b.attackSeq;
			e.getComponent(AnimatorComponent.class).ifPresent(anim -> anim.play(AnimatorComponent.Action.ATTACK));
		}
		if (b.dying && !replica.dying) {
			replica.dying = true;
			e.addComponent(DyingComponent.class, new DyingComponent());
			ParticleSystem.deathBurst(world, t.pos, rng);
		}
		e.getComponent(DyingComponent.class).ifPresent(d -> d.tick(delta));
		// The server only marks dash ticks on the floor as dusty, so a dash through the air leaves none.
		if (b.dashDust && !dir.set(v.x, v.y).isZero()) ParticleSystem.dashTrail(world, t.pos, dir.nor(), rng);
		// An arrow stuck in the floor has no velocity and keeps pointing the way it fell.
		e.getComponent(ArrowVisualComponent.class).ifPresent(arrow -> {
			if (!v.isZero()) arrow.sprite().setRegion(arrows.pointingAlong(v));
		});
	}

	private Entity spawn(World world, Protocol.EntityState s) {
		var e = world.spawn()
				.addComponent(TransformComponent.class, new TransformComponent(s.f, s.g, s.h))
				.addComponent(VelocityComponent.class, new VelocityComponent())
				.addComponent(ReplicaComponent.class, new ReplicaComponent(s.id, s.kind, s.attackSeq));
		switch (s.kind) {
			case WARRIOR -> hero(e, s, CharacterSprites.WARRIOR);
			case ARCHER -> hero(e, s, CharacterSprites.ARCHER);
			case ORC -> actor(e, s, CharacterSprites.ORC)
					.addComponent(HealthBarComponent.class, new HealthBarComponent());
			case ARROW -> {
				var sprite = new AtlasSprite(arrows.pointingAlong(to.set(s.vf, s.vg, s.vh)));
				e.addComponent(ArrowVisualComponent.class, new ArrowVisualComponent(sprite))
						.addComponent(GroundDepthComponent.class, new GroundDepthComponent())
						.addComponent(ShadowComponent.class, new ShadowComponent(3.6f, Iso.FEET))
						.addComponent(VisualComponent.class,
								VisualComponent.of(new Animation<>(1f, Array.with(sprite)), VisualComponent.ACTOR));
			}
			case ARROW_RAIN -> e.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent(s.radius));
		}
		return e;
	}

	private void hero(Entity e, Protocol.EntityState s, int character) {
		actor(e, s, character).addComponent(ManaComponent.class, new ManaComponent(s.maxMana));
		if (s.id != heroId) {
			e.addComponent(HealthBarComponent.class, new HealthBarComponent());
			return;
		}
		e.addComponent(PlayerComponent.class, new PlayerComponent())
				.addComponent(CameraTargetComponent.class, new CameraTargetComponent())
				.addComponent(AimComponent.class, new AimComponent())
				.addComponent(MouseAimComponent.class, new MouseAimComponent())
				.addComponent(AbilitiesComponent.class, new AbilitiesComponent())
				// What PredictionSystem moves it with; the values match the server's Hero.
				.addComponent(PredictionComponent.class, new PredictionComponent())
				.addComponent(WasdMovementComponent.class, new WasdMovementComponent(Hero.SPEED))
				.addComponent(JumpComponent.class, new JumpComponent(Hero.JUMP_SPEED))
				.addComponent(GravityComponent.class, new GravityComponent(Hero.GRAVITY));
	}

	private Entity actor(Entity e, Protocol.EntityState s, int character) {
		return e.addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.values()[s.facing]))
				.addComponent(HealthComponent.class, new HealthComponent(s.maxHealth))
				.addComponent(AnimatorComponent.class, new AnimatorComponent())
				.addComponent(ShadowComponent.class, new ShadowComponent(9, 3))
				.addComponent(VisualComponent.class, sprites.visual(character));
	}

	private void showHit(World world, Protocol.HitEvent h) {
		var target = replicas.get(h.targetId);
		if (target == null) return;
		target.getOrAdd(HitFlashComponent.class, HitFlashComponent::new).trigger(Combat.FLASH);
		target.getComponent(HealthBarComponent.class).ifPresent(HealthBarComponent::reveal);
		if (target.hasComponent(CameraTargetComponent.class))
			target.getOrAdd(CameraShakeComponent.class, CameraShakeComponent::new).trigger(Combat.SHAKE, Combat.SHAKE_TIME);
		DamagePopupSystem.show(world, target, new Hit(h.amount, h.crit, h.kind));
	}

	private void castResult(Protocol.CastResult r) {
		var hero = replicas.get(heroId);
		if (hero == null) return;
		hero.getComponent(AbilitiesComponent.class).ifPresent(a -> {
			if (r.failed) a.denials++;
			a.show(r.text, r.failed, ClientInputSystem.MESSAGE_SHOWN);
		});
	}
}
