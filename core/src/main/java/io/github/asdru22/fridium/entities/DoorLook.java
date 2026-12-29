package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.List;

/**
 * How one kind of door looks: a name, and a drawing for each side of the wall it leans on. Only names, no textures, so
 * the server may name a look ({@link io.github.asdru22.fridium.server.route.Exit.Way#look}) and send it with the door.
 * {@link io.github.asdru22.fridium.looks.PropSprites} refuses to load without both drawings of every look in
 * {@link #ALL}: a new look is a constant here, listed there.
 *
 * @param name  sent with the door
 * @param right the door looking down-right, leaning on its tile's upper left edge
 * @param left  the door looking down-left, leaning on its upper right edge; each its own drawing, never mirrored, so the
 *              handle stays on its side
 */
public record DoorLook(String name, SpriteRef right, SpriteRef left) {
    /**
     * The entrance of a spine room: the way the party came from.
     */
    public static final DoorLook GATE = new DoorLook("gate", Sprites.PROPS_GATE_RIGHT, Sprites.PROPS_GATE);
    /**
     * The main exit, on to the next spine room, and the lobby's door into the run.
     */
    public static final DoorLook WOODEN = new DoorLook("wooden", Sprites.PROPS_WOODEN_DOOR_RIGHT,
        Sprites.PROPS_WOODEN_DOOR);
    /**
     * Every door of a side branch, on both sides of its passage.
     */
    public static final DoorLook TUNNEL = new DoorLook("tunnel", Sprites.PROPS_DOOR_TUNNEL_RIGHT,
        Sprites.PROPS_DOOR_TUNNEL);

    /**
     * Every look, to be found by {@link #named}.
     */
    public static final List<DoorLook> ALL = List.of(GATE, WOODEN, TUNNEL);

    /**
     * The look called {@code name}.
     *
     * @throws IllegalArgumentException if there is none
     */
    public static DoorLook named(String name) {
        return ALL.stream().filter(look -> look.name.equals(name)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No door look " + name));
    }
}
