package io.github.asdru22.fridium.content.projectiles;

/**
 * A kind of projectile, such as {@link Projectiles#ARROW}: data only, spawned by
 * {@link io.github.asdru22.fridium.entities.ProjectileSpawner} and landed by
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}. Immutable: start from {@link #of} and derive
 * variants with the other methods, e.g. {@code ProjectileDef.of(ProjectileStyle.ARROW).falling(12).sticking()} or
 * {@code Projectiles.ARROW.piercing(2).splash(1)}.
 *
 * @param style   how clients draw it
 * @param scale   sprite and shadow size, 1 for normal
 * @param gravity tiles per second squared pulling it down; 0 flies straight
 * @param pierce  how many more targets it flies through after the first; 0 stops at the first
 * @param splash  radius in tiles around each target it hits where others take the same hit; 0 for none. Only hits on
 *                targets splash, not hitting the ground or a wall.
 * @param sticks  whether it stays stuck in the ground or a wall for a moment, like an arrow, or vanishes at once, like
 *                a bolt of light
 * @param bounces how many times it bounces off walls and sides of raised tiles instead of landing there; 0 for none
 * @param range   tiles along the floor it flies before it vanishes, counted afresh from each bounce; 0 for no limit
 */
public record ProjectileDef(ProjectileStyle style, float scale, float gravity, int pierce, float splash,
                            boolean sticks, int bounces, float range) {
    /**
     * A projectile drawn as {@code style}, of normal size, that flies straight, stops at the first target, does not
     * splash, vanishes where it lands, does not bounce and flies any distance.
     */
    public static ProjectileDef of(ProjectileStyle style) {
        return new ProjectileDef(style, 1, 0, 0, 0, false, 0, 0);
    }

    public ProjectileDef scaled(float scale) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range);
    }

    public ProjectileDef falling(float gravity) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range);
    }

    /**
     * This projectile, staying stuck where it lands for a moment.
     */
    public ProjectileDef sticking() {
        return new ProjectileDef(style, scale, gravity, pierce, splash, true, bounces, range);
    }

    public ProjectileDef piercing(int pierce) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range);
    }

    public ProjectileDef bouncing(int bounces) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range);
    }

    /**
     * This projectile, vanishing {@code range} tiles from where it started or last bounced.
     */
    public ProjectileDef reaching(float range) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range);
    }

    public ProjectileDef splash(float splash) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces, range);
    }
}
