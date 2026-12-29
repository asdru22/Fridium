package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.route.Zones;
import io.github.asdru22.fridium.level.RoomTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * For tests: which depths of a game are what, and the special rooms' maps the game ships with, read without libGDX.
 */
public final class Depths {
    private static final Path MAPS = Path.of("..", "assets", "maps");

    private Depths() {
    }

    /**
     * The last depth of the first zone of the game of {@code seed}: a campfire room and a boss's room.
     */
    public static int last(long seed) {
        return Zones.of(seed, 1).length();
    }

    /**
     * The first big area from {@code depth} on: that depth, unless it ends a zone.
     */
    public static int areaFrom(long seed, int depth) {
        return Zones.of(seed, depth).last() ? depth + 1 : depth;
    }

    /**
     * The shipped map {@code name}.
     */
    public static Level map(String name) {
        return LevelFormat.read(text(name));
    }

    /**
     * Every shipped map that may be a room of the run, as {@link io.github.asdru22.fridium.level.MapFiles#rooms} gives
     * them.
     */
    public static Map<String, RoomTemplate> maps() {
        var rooms = new LinkedHashMap<String, RoomTemplate>();
        try (var files = Files.list(MAPS)) {
            files.map(file -> file.getFileName().toString().replace(".json", "")).sorted().forEach(name ->
                LevelFormat.placement(text(name)).ifPresent(p -> rooms.put(name, new RoomTemplate(map(name), p))));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return rooms;
    }

    private static String text(String name) {
        try {
            return Files.readString(MAPS.resolve(name + ".json"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
