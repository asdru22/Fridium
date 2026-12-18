package io.github.asdru22.fridium.level;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Saved maps: one {@link LevelFormat JSON} file each in the {@value #FOLDER} folder beside the game, which is
 * {@code assets/maps} when run from Gradle, the {@value #LOBBY} every multiplayer game starts in among them. The built-in
 * {@link Level#testRoom()} is always offered first.
 */
public final class MapFiles {
    public static final String FOLDER = "maps";
    /**
     * Name of the built-in map, which is never read from a file.
     */
    public static final String TESTROOM = "testroom";
    /**
     * Name of the saved map every multiplayer game starts in, built in creative mode like any other.
     */
    public static final String LOBBY = "lobby";
    private static final String EXTENSION = ".json";

    private MapFiles() {
    }

    /**
     * The test room, then every saved map by name.
     */
    public static List<String> names() {
        var names = new ArrayList<String>();
        names.add(TESTROOM);
        var folder = Gdx.files.local(FOLDER);
        if (folder.isDirectory()) {
            Arrays.stream(folder.list(EXTENSION))
                .map(FileHandle::nameWithoutExtension)
                .filter(name -> !name.equals(TESTROOM))
                .sorted(Comparator.naturalOrder())
                .forEach(names::add);
        }
        return names;
    }

    /**
     * @throws IllegalArgumentException if the file is missing or not a valid level
     */
    public static Level load(String name) {
        if (name.equals(TESTROOM)) return Level.testRoom();
        return LevelFormat.read(text(name));
    }

    private static String text(String name) {
        var file = file(name);
        if (!file.exists()) throw new IllegalArgumentException("No map " + name);
        return file.readString("UTF-8");
    }

    /**
     * Where the saved map {@code name} may go in a run, if it says; the built-in test room goes nowhere.
     *
     * @throws IllegalArgumentException if the file is missing or its room block is not valid
     */
    public static Optional<RoomPlacement> placement(String name) {
        return name.equals(TESTROOM) ? Optional.empty() : LevelFormat.placement(text(name));
    }

    /**
     * Every saved map that may be a room of the run ({@link RoomPlacement}), by id in order of {@link #names}. A map
     * that cannot be read is left out, and logged, so one bad map never stops a game.
     */
    public static Map<String, RoomTemplate> rooms() {
        var rooms = new LinkedHashMap<String, RoomTemplate>();
        for (var name : names()) {
            try {
                placement(name).ifPresent(placement -> rooms.put(name, new RoomTemplate(load(name), placement)));
            } catch (RuntimeException e) {
                Log.error("Maps", "Map " + name + " left out of the run", e);
            }
        }
        return rooms;
    }

    /**
     * Writes {@code level} as {@code name}, replacing a map of that name; {@code placement} is its room block, null
     * for none.
     */
    public static void save(String name, Level level, RoomPlacement placement) {
        file(name).writeString(LevelFormat.write(level, placement), false, "UTF-8");
    }

    /**
     * {@code name} cleaned to what a file may be called: lower case letters, digits, {@code -} and {@code _}.
     * Empty if nothing is left.
     */
    public static String clean(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
    }

    private static FileHandle file(String name) {
        return Gdx.files.local(FOLDER + "/" + name + EXTENSION);
    }
}
