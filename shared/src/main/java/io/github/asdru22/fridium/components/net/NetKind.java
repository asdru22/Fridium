package io.github.asdru22.fridium.components.net;

/**
 * Which family of visuals a client builds for a networked entity. Each family needs its own client code; the look
 * within a family (sprite name, scale, radius) travels as data in the fields of
 * {@link io.github.asdru22.fridium.net.Protocol.EntityState}, named below, so a new enemy, projectile, area or prop needs no
 * new constant here. The server never sends sprites, only names.
 */
public enum NetKind {
    /**
     * A player character: an animated character sprite, plus camera, aim and prediction when it is the client's own.
     */
    HERO,
    /**
     * Any other animated character, an enemy or a pet, with a health bar in its team's colour;
     * {@code look} is the name of its {@code characters/} strip.
     */
    ACTOR,
    /**
     * A flying sprite that points along its velocity.
     */
    PROJECTILE,
    /**
     * A circle on the floor, {@code radius} tiles wide.
     */
    AREA,
    /**
     * An item lying on the floor; {@code look} is its item id.
     */
    ITEM,
    /**
     * A pile of coins lying on the floor, taken by walking over it.
     */
    COIN,
    /**
     * A thing standing on the floor, such as a chest or a door; {@code look} is the id of its
     * {@link io.github.asdru22.fridium.content.props.PropDef}, and {@code names} what it names.
     */
    PROP
}
