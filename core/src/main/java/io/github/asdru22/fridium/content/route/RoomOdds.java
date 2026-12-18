package io.github.asdru22.fridium.content.route;

import java.util.List;

/**
 * The relative chance, {@code weight}, of a room holding exactly {@code holds}, none of them for a breather. Weights are
 * relative, as with {@code Weighted}.
 *
 * @param holds each kind once, in the order the room's builder places them
 */
public record RoomOdds(int weight, List<ContentKind> holds) {
    public RoomOdds {
        holds = List.copyOf(holds);
        if (weight < 1) throw new IllegalArgumentException("weight " + weight + " below 1");
    }

    public static RoomOdds of(int weight, ContentKind... holds) {
        return new RoomOdds(weight, List.of(holds));
    }
}
