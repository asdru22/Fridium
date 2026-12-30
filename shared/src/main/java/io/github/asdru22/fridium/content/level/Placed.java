package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;

/**
 * Something a map puts on its tile (f, g): a {@link Marker} or a {@link PlacedProp prop}. What a party did to it is kept
 * by that tile, so a map puts one thing on a tile at most.
 */
public sealed interface Placed permits Marker, PlacedProp {
    /**
     * What it is called in saved maps: the id of its kind or definition.
     */
    String id();

    int f();

    int g();

    /**
     * What it names, as its {@link #what} says; null for one that names nothing.
     */
    String ref();

    /**
     * What kind of thing it names.
     */
    Ref what();

    /**
     * The way it looks in the unturned view; null for one that looks the same from everywhere.
     */
    Direction facing();

    /**
     * The same moved {@code df}, {@code dg} tiles.
     */
    Placed moved(int df, int dg);

    /**
     * Whether it names {@code ref} as a {@code what}.
     */
    default boolean names(Ref what, String ref) {
        return what() == what && ref.equals(ref());
    }
}
