package io.github.asdru22.fridium.content.projectiles;

/**
 * Every kind of projectile in the game. Abilities and weapons name them here, so a misspelt one does not compile.
 */
public final class Projectiles {
    /**
     * A plain arrow: stops at the first target, no splash, and sticks in the ground. Its gravity is lower than actors',
     * so arrows fly flat and far.
     */
    public static final ProjectileDef ARROW = ProjectileDef.of(ProjectileStyle.ARROW).falling(12).sticking();
    /**
     * An arrow on its way back to its archer ({@link io.github.asdru22.fridium.combat.upgrades.Recall}): no gravity, flies
     * through every foe, wall and block.
     */
    public static final ProjectileDef RETURNING_ARROW = ProjectileDef.of(ProjectileStyle.ARROW)
        .piercing(ProjectileDef.EVERY).throughWalls();
    /**
     * A bolt of light: no gravity, so it flies straight, and it vanishes where it hits the floor or a wall instead of
     * sticking there. Flies through 5 targets, stops on the 6th.
     */
    public static final ProjectileDef LIGHT_BEAM = ProjectileDef.of(ProjectileStyle.LIGHT_BEAM).piercing(5);

    /**
     * A small bolt of light, as a sentry totem shoots: no gravity, stops at the first target and vanishes where it lands.
     */
    public static final ProjectileDef BOLT = ProjectileDef.of(ProjectileStyle.LIGHT_BEAM).scaled(0.6f);

    /**
     * A ray of sunlight: no gravity, flies through every foe and vanishes where it lands.
     */
    public static final ProjectileDef SUNBEAM = ProjectileDef.of(ProjectileStyle.SUNBEAM)
        .piercing(ProjectileDef.EVERY);

    /**
     * A bolt of lightning: no gravity, stops at the first target and vanishes where it lands.
     */
    public static final ProjectileDef STORM = ProjectileDef.of(ProjectileStyle.STORM);

    /**
     * A basic fireball, as a staff casts: no gravity, so it flies straight, stops at the first target and vanishes
     * where it lands.
     */
    public static final ProjectileDef FIREBALL = ProjectileDef.of(ProjectileStyle.FIREBALL);

    /**
     * A slung stone: flies straight, stops at the first target and vanishes where it lands or after 8 tiles.
     */
    public static final ProjectileDef STONE = ProjectileDef.of(ProjectileStyle.STONE).reaching(8);

    private Projectiles() {
    }
}
