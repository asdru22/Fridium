package io.github.asdru22.fridium.content.projectiles;

/**
 * A kind of projectile, such as {@link Projectiles#ARROW}: data only, spawned by
 * {@link io.github.asdru22.fridium.entities.ProjectileSpawner} and landed by
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}. Immutable: derive variants with {@link #piercing}
 * and {@link #splash}, e.g. {@code Projectiles.ARROW.piercing(2).splash(1)}.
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
 */
public record ProjectileDef(ProjectileStyle style, float scale, float gravity, int pierce, float splash,
                            boolean sticks, int bounces) {
    public ProjectileDef piercing(int pierce) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces);
    }

    public ProjectileDef bouncing(int bounces) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces);
    }

    public ProjectileDef splash(float splash) {
        return new ProjectileDef(style, scale, gravity, pierce, splash, sticks, bounces);
    }
}
