package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;

/**
 * Where a door stands and which wall it leans on.
 *
 * @param turn quarter turns as its marker keeps them: {@link #BACK} or {@link #SIDE}
 */
public record DoorSpot(Spot at, int turn) {
    /**
     * Quarter turns of a door leaning on a wall toward +g, and on one toward +f: the two whose front the unturned view
     * shows.
     */
    public static final int BACK = 0, SIDE = 3;

    public DoorSpot {
        if (turn != BACK && turn != SIDE) throw new IllegalArgumentException("door turned " + turn);
    }

    /**
     * The tile {@code tiles} in front of the door, or behind it for a negative number, and {@code aside} along its
     * wall.
     */
    public Spot ahead(int tiles, int aside) {
        return turn == BACK ? new Spot(at.f() + aside, at.g() - tiles) : new Spot(at.f() - tiles, at.g() + aside);
    }

    /**
     * The tile heroes step onto from the door.
     */
    public Spot front() {
        return ahead(1, 0);
    }

    Marker marker(String name) {
        return new Marker(MarkerKind.DOOR, at.f(), at.g(), name, turn);
    }
}
