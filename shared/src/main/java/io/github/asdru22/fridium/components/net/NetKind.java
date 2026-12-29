package io.github.asdru22.fridium.components.net;

/**
 * Which family of visuals a client builds for a networked entity. Each family needs its own client code; the look
 * within a family (sprite name, scale, radius) travels as data in the fields of
 * {@link io.github.asdru22.fridium.net.Protocol.EntityState}, named below, so a new enemy, projectile or area needs no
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
     * A chest standing on the floor.
     */
    CHEST,
    /**
     * A door standing on the floor; {@code waiting} names who it waits for.
     */
    DOOR,
    /**
     * A totem standing on the floor, with a ring {@code radius} tiles wide;
     * {@code look} is its totem id.
     */
    TOTEM,
    /**
     * A pile of coins lying on the floor, taken by walking over it.
     */
    COIN,
    /**
     * A dead hero's grave standing on the floor, which a living teammate holds to bring the hero back;
     * {@code look} is the name of the dead hero's player.
     */
    GRAVE,
    /**
     * An NPC standing on the floor, clicked to open its window; {@code look} is its npc id.
     */
    NPC,
    /**
     * A campfire on the floor; {@code look} says whether it still burns for the client's player.
     */
    CAMPFIRE,
    /**
     * An electric wire near the ground, running through the points in {@code wire}.
     */
    WIRE
}
