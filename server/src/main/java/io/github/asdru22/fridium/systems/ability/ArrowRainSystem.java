package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.KeptArrows;
import io.github.asdru22.fridium.combat.ProjectileStrike;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Drops the arrows of each {@link ArrowRainComponent}, which it puts on the floor below the point it was called on: each starts {@link #HEIGHT} tiles up, falls at a slight slant and lands
 * on a random spot inside the rain's circle (its {@link AreaComponent}, which it must have), then {@link ProjectileSystem} lands it like a shot arrow. Despawns a rain
 * once its last arrow is down, and tells the {@link RainUpgrade}s of its shooter. Clients draw the rain's circle from its radius in snapshots.
 */
public final class ArrowRainSystem implements GameSystem {
    /**
     * Tiles above the floor they are to land on that arrows start falling from.
     */
    private static final float HEIGHT = 7;
    /**
     * Downward speed arrows start with, in tiles per second.
     */
    private static final float FALL_SPEED = 13;
    /**
     * Sideways drift in tiles per second, so arrows come in at a slant, from behind the area as seen on screen.
     */
    private static final Vector2 DRIFT = new Vector2(-1.2f, -1.2f);
    /**
     * Exponent on the random landing distance: 0.5 is uniform over the circle, 1 crowds the middle hard.
     */
    private static final double CONVERGENCE = 0.8;
    /**
     * Seconds from an arrow's drop to its landing, under the {@link Projectiles#ARROW} gravity.
     */
    private static final float FALL_TIME = falling(HEIGHT);

    private final Level level;
    private final RandomGenerator rng;
    private final List<Drop> drops = new ArrayList<>();
    /**
     * What this tick's last arrows leave to do, once iteration ends.
     */
    private final List<Runnable> landed = new ArrayList<>();

    public ArrowRainSystem(Level level, RandomGenerator rng) {
        this.level = level;
        this.rng = rng;
    }

    /**
     * Seconds an arrow takes to fall the first {@code tiles}.
     */
    private static float falling(float tiles) {
        float gravity = Projectiles.ARROW.gravity();
        return (-FALL_SPEED + (float) Math.sqrt(FALL_SPEED * FALL_SPEED + 2 * gravity * tiles)) / gravity;
    }

    /**
     * Tiles over {@code floor} that an arrow landing on (f, g) starts from: under a bridge if the floor is that below one,
     * as it would never get through. Trees are no roof: what falls on them stays there.
     */
    private float height(float f, float g, float floor) {
        if (level.topAt(f, g) <= floor + Collision.EPSILON) return HEIGHT;
        float roof = level.ceiling(Ground.tile(f), Ground.tile(g), f, g, 0, floor + Collision.EPSILON) - floor;
        // Beside the middle there may be a wall, which it falls onto.
        return roof > Collision.EPSILON ? Math.min(HEIGHT, roof) : HEIGHT;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ArrowRainComponent.class, TransformComponent.class, (e, rain, at) -> {
            // The floor below the point it was called on, whatever becomes of it meanwhile.
            at.pos.z = level.landing(at.pos.x, at.pos.y, at.pos.z);
            if (rain.remaining == 0) {
                rain.linger -= delta;
                if (rain.linger > 0) return;
                world.despawn(e);
                var reached = new Sphere(e.getComponent(AreaComponent.class).orElseThrow().radius());
                for (var upgrade : RainUpgrade.of(rain.shooter))
                    landed.add(() -> upgrade.landed(world, rain.shooter, at.pos, reached));
                return;
            }
            rain.timer -= delta;
            float radius = e.getComponent(AreaComponent.class).orElseThrow().radius();
            while (rain.remaining > 0 && rain.timer <= 0) {
                // An exponent of 0.5 would spread the spots evenly over the circle; a higher one gathers them toward the middle.
                float r = radius * (float) Math.pow(rng.nextDouble(), CONVERGENCE);
                float angle = (float) rng.nextDouble() * MathUtils.PI2;
                var offset = new Vector2(MathUtils.cos(angle) * r, MathUtils.sin(angle) * r);
                drops.add(new Drop(e, rain, at.pos.x + offset.x, at.pos.y + offset.y, offset, at.pos));
                rain.remaining--;
                rain.timer += rain.interval;
            }
            if (rain.remaining == 0) rain.linger = FALL_TIME + 0.1f;
        });

        for (var d : drops) {
            float height = height(d.f, d.g, d.middle.z), passed = falling(HEIGHT - height), left = FALL_TIME - passed;
            var start = new Vector3(d.f - DRIFT.x * left, d.g - DRIFT.y * left, d.middle.z + height);
            var vel = new Vector3(DRIFT.x, DRIFT.y, -FALL_SPEED - Projectiles.ARROW.gravity() * passed);
            // Push hit targets away from the middle of the area.
            var away = d.offset.isZero(0.01f) ? new Vector2(0, -1) : d.offset.nor();
            ProjectileSpawner.spawn(world, Projectiles.ARROW, d.rain.shooter, start, vel, away, d.rain.knockback, d.rain.hit)
                .getComponent(ProjectileComponent.class).ifPresent(arrow -> {
                    arrow.source = d.cast;
                    if (!RainUpgrade.of(d.rain.shooter).isEmpty())
                        arrow.strikes.add(new RainStrike(d.rain.shooter, d.middle));
                    if (d.rain.keeps) KeptArrows.keep(d.rain.shooter, arrow);
                });
        }
        drops.clear();
        landed.forEach(Runnable::run);
        landed.clear();
    }

    private record Drop(Entity cast, ArrowRainComponent rain, float f, float g, Vector2 offset, Vector3 middle) {
    }

    /**
     * Has the {@link RainUpgrade}s of {@code shooter} change the hits of an arrow that falls around {@code middle}.
     */
    private record RainStrike(Entity shooter, Vector3 middle) implements ProjectileStrike {
        @Override
        public Hit striking(World world, Entity target, Hit hit) {
            for (var upgrade : RainUpgrade.of(shooter)) hit = upgrade.striking(world, shooter, target, middle, hit);
            return hit;
        }

        @Override
        public void struck(Entity target) {
        }
    }
}
