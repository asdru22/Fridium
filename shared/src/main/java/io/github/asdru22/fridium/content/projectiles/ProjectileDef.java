package io.github.asdru22.fridium.content.projectiles;

import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;

import java.util.Map;

/**
 * A kind of projectile, such as {@link Projectiles#ARROW}: data only, spawned by
 * {@link io.github.asdru22.fridium.combat.spawn.ProjectileSpawner} and landed by
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}. Immutable: start from {@link #of} and derive
 * variants with the other methods, e.g. {@code ProjectileDef.of(ProjectileStyle.ARROW).falling(12).sticking()} or
 * {@code Projectiles.ARROW.piercing(2).splash(1)}.
 *
 * @param style   how clients draw it
 * @param scale   sprite and shadow size, 1 for normal
 * @param gravity tiles per second squared pulling it down; 0 flies straight
 * @param pierce  how many more targets it flies through after the first; 0 stops at the first
 * @param splash  how far around where it hits a target others take the same hit, and whether walls stop it; null for
 *                none. Only hits on
 *                targets splash, not hitting the ground or a wall.
 * @param sticks  whether it stays stuck in the ground or a wall for a moment, like an arrow, or vanishes at once, like
 *                a bolt of light
 * @param bounces how many times it bounces off walls and sides of raised tiles instead of landing there; 0 for none
 * @param range   tiles it flies before it vanishes, up and down included, counted afresh from each bounce; 0 for no limit
 * @param jumps   how many times, out of {@link #pierce}, it turns to the nearest foe it has not hit yet within
 *                {@link #JUMP_REACH} instead of stopping; 0 for none
 * @param ghostly whether it flies through walls and blocks, so nothing but its targets, its range or whatever else ends
 *                it stops it
 */
public record ProjectileDef(ProjectileStyle style, float scale, float gravity, int pierce, HitArea splash,
                            boolean sticks, int bounces, float range, int jumps, boolean ghostly)
    implements DescriptionArgs {
    /**
     * A {@link #pierce} that no line of foes ever uses up.
     */
    public static final int EVERY = Integer.MAX_VALUE;
    /**
     * Farthest foe a {@link #jumps jump} reaches, in tiles from the one just hit.
     */
    public static final float JUMP_REACH = 3;

    /**
     * A projectile drawn as {@code style}, of normal size, that flies straight, stops at the first target, does not
     * splash, vanishes where it lands, does not bounce and flies any distance.
     */
    public static ProjectileDef of(ProjectileStyle style) {
        return new ProjectileDef(style, 1, 0, 0, null, false, 0, 0, 0, false);
    }

    public ProjectileDef scaled(float scale) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range, jumps, ghostly);
    }

    public ProjectileDef falling(float gravity) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range, jumps, ghostly);
    }

    /**
     * This projectile, staying stuck where it lands for a moment.
     */
    public ProjectileDef sticking() {
        return new ProjectileDef(style, scale, gravity, pierce, splash, true, bounces, range, jumps, ghostly);
    }

    public ProjectileDef piercing(int pierce) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range, jumps, ghostly);
    }

    public ProjectileDef bouncing(int bounces) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range, jumps, ghostly);
    }

    /**
     * This projectile, vanishing {@code range} tiles from where it started or last bounced.
     */
    public ProjectileDef reaching(float range) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range, jumps, ghostly);
    }

    /**
     * This projectile, turning up to {@code jumps} times to another foe near the one it hit.
     */
    public ProjectileDef jumping(int jumps) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range, jumps, ghostly);
    }

    /**
     * This projectile, flying through walls and blocks.
     */
    public ProjectileDef throughWalls() {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range, jumps, true);
    }

    /**
     * This projectile, whose hits others within {@code radius} tiles take too, unless a wall is in between.
     */
    public ProjectileDef splash(float radius) {
        return new ProjectileDef(style, scale, gravity, pierce, HitArea.blow(new Sphere(radius)), sticks, bounces, range, jumps, ghostly);
    }

    /**
     * The numbers a description of what shoots it may name: {@code pierce}, {@code jumps}, {@code reach} (of a jump) and
     * {@code radius} (of its splash), in tiles.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("pierce", (double) pierce, "jumps", (double) jumps, "reach", (double) JUMP_REACH,
            "radius", splash == null ? 0.0 : splash.width());
    }
}
