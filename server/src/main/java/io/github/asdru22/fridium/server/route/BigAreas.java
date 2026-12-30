package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.level.area.AreaOrder;

import java.util.Optional;

/**
 * Builds every spine room of the run but those of a zone's last depth ({@link RoomKind#AREA}) as a big area, from its
 * seed alone: open land or a castle, as its depth's place in its zone says
 * ({@link io.github.asdru22.fridium.content.route.Zones}), as big and with such mobs as the depth asks for. It has a
 * door per exit, named for it, and the NPCs the route says it holds. Answers no other room. Pure.
 */
public final class BigAreas implements RoomSource {
    /**
     * Which layout this builds. Raise it with any change that builds another level from the same request, a change of
     * the numbers in {@code content/terrain} included, so a saved room's state, kept by marker tile, is dropped rather
     * than applied to other tiles.
     */
    static final int VERSION = 11;
    /**
     * How the pin of every room built here starts; the id of its terrain follows.
     */
    static final String PIN = "area:" + VERSION + ":";

    @Override
    public Optional<BuiltRoom> answer(RoomRequest request) {
        if (request.kind() != RoomKind.AREA) return Optional.empty();
        return Optional.of(new BuiltRoom(area(request), pin(request)));
    }

    /**
     * Without building it again for a pin of another source.
     */
    @Override
    public Optional<BuiltRoom> rebuild(RoomRequest request, String pin) {
        return pin.equals(pin(request)) ? answer(request) : Optional.empty();
    }

    private static String pin(RoomRequest request) {
        return PIN + request.zone().terrain().id();
    }

    /**
     * The big area that is {@code request}'s room, a spine room.
     *
     * @throws IllegalArgumentException if it has no entrance or no main exit
     * @throws IllegalStateException    if not everything finds a place
     */
    private static Level area(RoomRequest request) {
        int depth = request.room().depth();
        var sides = request.exits().stream().filter(exit -> exit.way() == Exit.Way.BRANCH).map(Exit::name).toList();
        var order = new AreaOrder(depth, name(request, Exit.Way.ENTRANCE), name(request, Exit.Way.MAIN), sides,
            LootTables.CHEST, request.contents().npcs());
        return request.zone().terrain().area(order, request.seed());
    }

    private static String name(RoomRequest request, Exit.Way way) {
        return request.exits().stream().filter(exit -> exit.way() == way).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("room " + request.room() + " has no exit " + way.id)).name();
    }
}
