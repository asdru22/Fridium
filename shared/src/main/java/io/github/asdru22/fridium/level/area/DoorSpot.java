package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.Props;

import java.util.List;

/**
 * Where a door stands and which way it leans on a piece of wall of its own ({@link #wall}): rooms have no other walls,
 * as their edge is an invisible barrier.
 *
 * @param turn quarter turns as the map keeps them: {@link #BACK} or {@link #SIDE}
 */
public record DoorSpot(Spot at, int turn) {
    /**
     * Quarter turns of a door leaning on a wall toward +g, and on one toward +f: the two whose front the unturned view
     * shows.
     */
    public static final int BACK = 0, SIDE = 3;
    /**
     * The blocks of each tile of the wall, which nobody gets over.
     */
    public static final List<BlockState> WALL = Blocks.stack(Blocks.WALL, Blocks.WALL, Blocks.BARRIER);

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

    /**
     * The tiles of the wall it leans on: the one behind it and one more to each side.
     */
    public List<Spot> wall() {
        return List.of(ahead(-1, -1), ahead(-1, 0), ahead(-1, 1));
    }

    /**
     * The door itself, naming the exit {@code name}.
     */
    public PlacedProp door(String name) {
        return new PlacedProp(Props.DOOR, at.f(), at.g(), name, turn);
    }
}
