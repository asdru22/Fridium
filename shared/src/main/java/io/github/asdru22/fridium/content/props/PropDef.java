package io.github.asdru22.fridium.content.props;

import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.Objects;

/**
 * One kind of thing that stands in a level without being a character, loot or a block: how it is placed, sent and drawn.
 * What it does is up to its systems, such as {@link io.github.asdru22.fridium.systems.inventory.ChestSystem}. Data only;
 * what only one prop is drawn with besides is a {@code PropPart} of the client's. Build one with {@link #builder}.
 *
 * @param id        name in maps and over the network
 * @param look      what it is drawn as
 * @param shadow    width of its shadow in game pixels; 0 for none
 * @param upright   whether it is sorted among actors, by where it stands and how high, and not as a flat thing on the
 *                  floor below it
 * @param reach     how close a hero must be to use it; null for one the cursor does nothing with
 * @param hold      how the button is held on it to use it; null for one that a click uses, or nothing
 * @param mark      colour of its dot on the minimap, as RGBA8888; 0 for none
 * @param arrival   heard where one appears during play; null for nothing
 * @param departure heard where one was when it is gone from a player's view; null for nothing
 * @param placing   how maps place it; null for one that only the game puts down, such as a grave
 * @param live      whether something about it changes all the time, such as its health, so that every snapshot has it;
 *                  any other is sent once, and again only when something about it changes
 */
public record PropDef(String id, PropLook look, int shadow, boolean upright, Reach.Range reach, Hold hold, int mark,
                      SoundRef arrival, SoundRef departure, Placing placing, boolean live) {
    /**
     * How a prop is held to use it.
     *
     * @param seconds how long
     * @param cursor  shown over it in reach
     */
    public record Hold(float seconds, SpriteRef cursor) {
    }

    /**
     * How maps place a prop.
     *
     * @param ref      what a placed one names
     * @param fallback what it names when the map does not say; null if it must say, or names nothing
     * @param turns    whether it is turned as the map says; others look the same from everywhere
     */
    public record Placing(Ref ref, String fallback, boolean turns) {
    }

    public PropDef {
        Objects.requireNonNull(look, id + ": no look");
        if (hold != null && reach == null) throw new IllegalArgumentException(id + " is held, but from how close?");
    }

    public static PropBuilder builder(String id) {
        return new PropBuilder(id);
    }

    /**
     * The way one turned {@code turn} quarter turns looks in the unturned view: unturned, its front looks down-right, with
     * the wall it leans on up-left (+g). Null for one that looks the same from everywhere.
     */
    public Direction facing(int turn) {
        return placing != null && placing.turns() ? Direction.DOWN_RIGHT.turned(turn) : null;
    }

    @Override
    public String toString() {
        return id;
    }
}
