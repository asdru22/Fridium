package io.github.asdru22.fridium.net;

/**
 * Which family of visuals a client builds for a networked entity. Each family needs its own client code; the look
 * within a family (sprite name, scale, radius) travels as data in {@link Protocol.EntityState}, so a new enemy,
 * projectile or area needs no new constant here. The server never sends sprites, only names.
 */
public enum NetKind {
    /**
     * A player character: an animated character sprite, plus camera, aim and prediction when it is the client's own.
     */
    HERO,
    /**
     * Any other animated character, such as an enemy, with a health bar.
     */
    ACTOR,
    /**
     * A flying sprite that points along its velocity.
     */
    PROJECTILE,
    /**
     * A circle on the floor, {@link Protocol.EntityState#radius} tiles wide.
     */
    AREA,
    /**
     * An item lying on the floor; {@link Protocol.EntityState#look} is its item id.
     */
    ITEM,
    /**
     * A chest standing on the floor.
     */
    CHEST
}
