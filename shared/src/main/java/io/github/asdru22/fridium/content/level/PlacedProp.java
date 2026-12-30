package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.props.PropDef;

/**
 * A prop standing on tile (f, g) of a level as it starts.
 *
 * @param prop one that maps may place ({@link PropDef#placing})
 * @param ref  what it names, as its {@link PropDef.Placing#ref} says: a loot table for a chest, an exit for a door, an
 *             NPC for an NPC; null for one that names nothing. Null for one with a {@link PropDef.Placing#fallback}
 *             means that
 * @param turn quarter turns, 0 to 3, from the way it first looks, for one that {@link PropDef.Placing#turns}; always 0
 *             for the others
 */
public record PlacedProp(PropDef prop, int f, int g, String ref, int turn) implements Placed {
    public PlacedProp {
        var placing = prop.placing();
        if (placing == null) throw new IllegalArgumentException("No map places a " + prop.id());
        ref = placing.ref().checked(ref, placing.fallback(), prop.id());
        turn = placing.turns() ? Math.floorMod(turn, 4) : 0;
    }

    /**
     * An unturned prop.
     */
    public PlacedProp(PropDef prop, int f, int g, String ref) {
        this(prop, f, g, ref, 0);
    }

    /**
     * A prop naming nothing, as a campfire, or its fallback.
     */
    public PlacedProp(PropDef prop, int f, int g) {
        this(prop, f, g, null);
    }

    @Override
    public String id() {
        return prop.id();
    }

    @Override
    public Ref what() {
        return prop.placing().ref();
    }

    @Override
    public PlacedProp moved(int df, int dg) {
        return new PlacedProp(prop, f + df, g + dg, ref, turn);
    }

    /**
     * This prop naming {@code ref}, keeping everything else.
     */
    public PlacedProp naming(String ref) {
        return new PlacedProp(prop, f, g, ref, turn);
    }

    @Override
    public Direction facing() {
        return prop.facing(turn);
    }
}
