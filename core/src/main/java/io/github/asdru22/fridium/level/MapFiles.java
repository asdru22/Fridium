package io.github.asdru22.fridium.level;

import com.badlogic.gdx.Gdx;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.Log;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Saved maps: one {@link LevelFormat JSON} file each in the {@value #FOLDER} folder beside the game, which is
 * {@code assets/maps} when run from Gradle, the {@value #LOBBY} every multiplayer game starts in among them. The maps the
 * game ships with are also inside its jar, for a game run without that folder; a map saved beside the game replaces the
 * shipped one of its name. The built-in {@link Level#testRoom()} is always offered first.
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
    /**
     * Every shipped asset's path, one a line, written by the build: a folder inside a jar cannot be listed.
     */
    private static final String ASSET_LIST = "assets.txt";

    private MapFiles() {
    }

    /**
     * The test room, then every saved or shipped map by name.
     */
    public static List<String> names() {
        var saved = new TreeSet<>(shipped());
        var folder = Gdx.files.local(FOLDER);
        if (folder.isDirectory())
            for (var file : folder.list(EXTENSION)) saved.add(file.nameWithoutExtension());
        saved.remove(TESTROOM);
        var names = new ArrayList<String>();
        names.add(TESTROOM);
        names.addAll(saved);
        return names;
    }

    /**
     * Names of the maps the game ships with, none if the build left no list. One listed but gone since is left out.
     */
    private static List<String> shipped() {
        var list = Gdx.files.internal(ASSET_LIST);
        if (!list.exists()) return List.of();
        return list.readString("UTF-8").lines()
            .filter(path -> path.startsWith(FOLDER + "/") && path.endsWith(EXTENSION))
            .map(path -> path.substring(FOLDER.length() + 1, path.length() - EXTENSION.length()))
            .filter(name -> !name.contains("/") && Gdx.files.internal(path(name)).exists())
            .toList();
    }

    /**
     * @throws IllegalArgumentException if the file is missing or not a valid level
     */
    public static Level load(String name) {
        if (name.equals(TESTROOM)) return Level.testRoom();
        return LevelFormat.read(text(name));
    }

    private static String text(String name) {
        var file = Gdx.files.local(path(name));
        if (!file.exists()) file = Gdx.files.internal(path(name));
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
        Gdx.files.local(path(name)).writeString(LevelFormat.write(level, placement), false, "UTF-8");
    }

    /**
     * {@code name} cleaned to what a file may be called: lower case letters, digits, {@code -} and {@code _}.
     * Empty if nothing is left.
     */
    public static String clean(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
    }

    private static String path(String name) {
        return FOLDER + "/" + name + EXTENSION;
    }
}
