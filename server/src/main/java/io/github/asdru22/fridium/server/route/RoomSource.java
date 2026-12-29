package io.github.asdru22.fridium.server.route;

import java.util.Optional;

/**
 * One way rooms of the run are made, such as hand-made maps or generation from the seed. The {@link RoomCatalog} asks
 * each in turn and checks what it answers ({@link RoomFit}), so a source need not be sure its level fits.
 */
@FunctionalInterface
public interface RoomSource {
    /**
     * A level for {@code request}, or empty if this source has none for it. The same request gets the same answer
     * every time.
     *
     * @throws RuntimeException if it fails to build one; the catalog asks the next source
     */
    Optional<BuiltRoom> answer(RoomRequest request);

    /**
     * The level {@code pin} names for {@code request}, if this source built it and builds it the same now; empty if
     * the pin is not this source's, or what it named is gone or changed. By default the answer, if it carries the
     * same pin: right for a source whose answer follows from the request alone.
     */
    default Optional<BuiltRoom> rebuild(RoomRequest request, String pin) {
        return answer(request).filter(built -> built.pin().equals(pin));
    }
}
