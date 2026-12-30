package io.github.asdru22.fridium.content.props;

import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.List;

/**
 * How one kind of door looks: a name, and a drawing for each side of the wall it leans on, open and shut. Only names, no textures, so
 * the server may name a look ({@link io.github.asdru22.fridium.server.route.Exit.Way#look}) and send it with the door.
 * {@link io.github.asdru22.fridium.looks.PropSprites} refuses to load without all drawings of every look in
 * {@link #ALL}: a new look is a constant here, listed there.
 *
 * @param name sent with the door
 * @param open while one gets through
 * @param shut while one does not: a fight keeps it shut, or it waits for a player
 */
public record DoorLook(String name, Sides open, Sides shut) {
    /**
     * The drawings of one state of a door.
     *
     * @param right the door looking down-right, leaning on its tile's upper left edge
     * @param left  the door looking down-left, leaning on its upper right edge; each its own drawing, never mirrored, so
     *              the handle stays on its side
     */
    public record Sides(SpriteRef right, SpriteRef left) {
    }

    private static final Sides BARRED = new Sides(Sprites.PROPS_GATE_RIGHT, Sprites.PROPS_GATE);
    /**
     * The entrance of a spine room: the way the party came from, which never opens.
     */
    public static final DoorLook GATE = new DoorLook("gate", BARRED, BARRED);
    /**
     * The main exit, on to the next spine room, and the lobby's door into the run: its door is closed until it is
     * unlocked, and then stands open.
     */
    public static final DoorLook WOODEN = new DoorLook("wooden",
        new Sides(Sprites.PROPS_WOODEN_DOOR_OPEN_RIGHT, Sprites.PROPS_WOODEN_DOOR_OPEN),
        new Sides(Sprites.PROPS_WOODEN_DOOR_RIGHT, Sprites.PROPS_WOODEN_DOOR));
    /**
     * Every door of a side branch, on both sides of its passage: barred while shut.
     */
    public static final DoorLook TUNNEL = new DoorLook("tunnel",
        new Sides(Sprites.PROPS_DOOR_TUNNEL_RIGHT, Sprites.PROPS_DOOR_TUNNEL), BARRED);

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
