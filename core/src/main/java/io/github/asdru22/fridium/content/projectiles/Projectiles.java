package io.github.asdru22.fridium.content.projectiles;

/**
 * Every kind of projectile in the game. Abilities and weapons name them here, so a misspelt one does not compile.
 */
public final class Projectiles {
    /**
     * A plain arrow: stops at the first target, no splash, and sticks in the ground. Its gravity is lower than actors',
     * so arrows fly flat and far.
     */
    public static final ProjectileDef ARROW = new ProjectileDef(ProjectileStyle.ARROW, 1, 12, 0, 0, true, 0);
    /**
     * A bolt of light: no gravity, so it flies straight, and it vanishes where it hits the floor or a wall instead of
     * sticking there. Flies through 5 targets, stops on the 6th.
     */
    public static final ProjectileDef LIGHT_BEAM = new ProjectileDef(ProjectileStyle.LIGHT_BEAM, 1, 0, 5, 0, false, 0);

    /**
     * A small bolt of light, as a sentry totem shoots: no gravity, stops at the first target and vanishes where it lands.
     */
    public static final ProjectileDef BOLT = new ProjectileDef(ProjectileStyle.LIGHT_BEAM, 0.6f, 0, 0, 0, false, 0);

    /**
     * A basic fireball, as a staff casts: no gravity, so it flies straight, stops at the first target and vanishes
     * where it lands.
     */
    public static final ProjectileDef FIREBALL = new ProjectileDef(ProjectileStyle.FIREBALL, 1, 0, 0, 0, false, 0);

    private Projectiles() {
    }
}
