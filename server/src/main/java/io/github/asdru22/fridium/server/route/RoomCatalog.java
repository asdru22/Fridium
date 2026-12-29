package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.level.RoomTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Builds every room of the run, from an ordered list of {@link RoomSource}s, such as hand-made maps before generated
 * rooms: the first whose answer fits the room ({@link RoomFit}) wins. An answer that does not fit, or a source that
 * fails, is logged and the next one asked, so a bad map costs a hand-made room, never the run.
 */
public final class RoomCatalog {
    private final List<RoomSource> sources;

    /**
     * Rooms from {@code sources}, asked in order; the last should answer every request.
     */
    public RoomCatalog(List<RoomSource> sources) {
        if (sources.isEmpty()) throw new IllegalArgumentException("A catalog needs a source");
        this.sources = List.copyOf(sources);
    }

    /**
     * The catalog of the run: every spine room is a big area, but in the last depth of a zone, whose campfire room and
     * boss's room are each one of {@code maps}; side rooms are generated. Should a big area ever fail to build, or no
     * map fit, a generated room holding the same stands in.
     */
    public static RoomCatalog ofRun(Map<String, RoomTemplate> maps) {
        return new RoomCatalog(List.of(new BigAreas(), new HandMadeRooms(maps), new GeneratedRooms()));
    }

    /**
     * The level of {@code request}'s room. With a {@code pin} from an earlier build, the level it names, if a source
     * still builds it the same and it fits; else, as with no pin (null), the first fitting answer. The pin of the result
     * then differs from {@code pin}: what was kept of the room by its old level no longer applies.
     *
     * @throws IllegalStateException if no source builds the room
     */
    public BuiltRoom build(RoomRequest request, String pin) {
        if (pin != null)
            for (var source : sources) {
                var built = tried(request, source, s -> s.rebuild(request, pin).filter(b -> b.pin().equals(pin)));
                if (built.isPresent()) return built.get();
            }
        for (var source : sources) {
            var built = tried(request, source, s -> s.answer(request));
            if (built.isPresent()) return built.get();
        }
        throw new IllegalStateException("No source builds room " + request.room());
    }

    private static Optional<BuiltRoom> tried(RoomRequest request, RoomSource source,
                                             Function<RoomSource, Optional<BuiltRoom>> ask) {
        try {
            var built = ask.apply(source);
            if (built.isEmpty()) return built;
            var misfit = RoomFit.misfit(request, built.get().level());
            if (misfit.isEmpty()) return built;
            Log.info("Rooms", built.get().pin() + " does not fit room " + request.room() + ": " + misfit.get());
        } catch (RuntimeException e) {
            Log.error("Rooms", "Room " + request.room() + " failed to build", e);
        }
        return Optional.empty();
    }
}
