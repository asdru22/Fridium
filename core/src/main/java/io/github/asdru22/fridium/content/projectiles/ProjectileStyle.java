package io.github.asdru22.fridium.content.projectiles;

/**
 * How a projectile looks, by name only: the server sends the name and the client draws it with the matching
 * {@link io.github.asdru22.fridium.entities.ProjectileLook}. A new style is a constant here and an entry in
 * {@link io.github.asdru22.fridium.entities.ProjectileSprites}, which refuses to load without one for every constant.
 */
public enum ProjectileStyle {
    /**
     * A short line of pixels from fletching to tip.
     */
    ARROW,
    /**
     * A blaster bolt: a white-hot core inside a cyan glow.
     */
    LIGHT_BEAM,
    /**
     * A bolt like {@link #LIGHT_BEAM}'s, of golden sunlight.
     */
    SUNBEAM,
    /**
     * A bolt like {@link #LIGHT_BEAM}'s, of violet lightning.
     */
    STORM,
    /**
     * A ball of fire: a yellow-white core in an orange blaze, trailing red flame.
     */
    FIREBALL,
    /**
     * A small grey pebble, as a slingshot throws.
     */
    STONE
}
