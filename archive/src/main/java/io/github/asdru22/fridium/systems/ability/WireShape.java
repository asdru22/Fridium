package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Reach;

import java.util.List;
import java.util.Optional;

/**
 * How the wire between the places some shots stopped really runs.
 *
 * @param corners the points on the ground it runs between, in order
 * @param closed  whether it also runs from the last corner to the first, around a field
 */
record WireShape(List<Vector3> corners, boolean closed) {
    /**
     * The wire between {@code ends}: along its {@link WirePath} for two, a {@link #field} for three. Empty if there is no
     * room for it.
     */
    static Optional<WireShape> of(Level level, Vector3[] ends, float longest) {
        if (ends.length > 2) return field(level, ends, longest);
        return WirePath.of(level, ends[0], ends[1], longest)
            .map(path -> new WireShape(List.of(path.from(), path.to()), false));
    }

    /**
     * The triangle between the ground below each of {@code ends}, drawn in toward its middle until its longest side is
     * {@code longest} tiles long. It takes all three sides with nothing in their way: with less, those that are free stay
     * as a plain wire.
     */
    private static Optional<WireShape> field(Level level, Vector3[] ends, float longest) {
        var corners = List.of(WirePath.below(level, ends[0]), WirePath.below(level, ends[1]),
            WirePath.below(level, ends[2]));
        float side = 0;
        for (int i = 0; i < 3; i++) side = Math.max(side, corners.get(i).dst(corners.get((i + 1) % 3)));
        if (side < WirePath.STEP) return Optional.empty();
        if (side > longest) {
            var middle = new Vector3();
            for (var corner : corners) middle.mulAdd(corner, 1 / 3f);
            for (var corner : corners) corner.sub(middle).scl(longest / side).add(middle);
        }

        int free = 0, open = 0, blocked = 0;
        for (int i = 0; i < 3; i++) {
            if (Reach.clear(level, corners.get(i), corners.get((i + 1) % 3))) {
                free++;
                open = i;
            } else blocked = i;
        }
        return switch (free) {
            case 3 -> Optional.of(new WireShape(corners, true));
            // From one end of the blocked side to its other end, the long way round.
            case 2 -> Optional.of(new WireShape(List.of(corners.get((blocked + 1) % 3), corners.get((blocked + 2) % 3),
                corners.get(blocked)), false));
            case 1 -> {
                Vector3 from = corners.get(open), to = corners.get((open + 1) % 3);
                yield from.dst(to) < WirePath.STEP ? Optional.empty()
                    : Optional.of(new WireShape(List.of(from, to), false));
            }
            default -> Optional.empty();
        };
    }
}
