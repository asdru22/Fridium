package io.github.asdru22.fridium.level;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.Level;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Saved maps: one {@link LevelFormat JSON} file each in the {@value #FOLDER} folder beside the game, which is
 * {@code assets/maps} when run from Gradle. The built-in {@link Level#tutorial()} is always offered first.
 */
public final class MapFiles {
    public static final String FOLDER = "maps";
    /**
     * Name of the built-in map, which is never read from a file.
     */
    public static final String TUTORIAL = "tutorial";
    private static final String EXTENSION = ".json";

    private MapFiles() {
    }

    /**
     * The tutorial, then every saved map by name.
     */
    public static List<String> names() {
        var names = new ArrayList<String>();
        names.add(TUTORIAL);
        var folder = Gdx.files.local(FOLDER);
        if (folder.isDirectory()) {
            Arrays.stream(folder.list(EXTENSION))
                .map(FileHandle::nameWithoutExtension)
                .filter(name -> !name.equals(TUTORIAL))
                .sorted(Comparator.naturalOrder())
                .forEach(names::add);
        }
        return names;
    }

    /**
     * @throws IllegalArgumentException if the file is missing or not a valid level
     */
    public static Level load(String name) {
        if (name.equals(TUTORIAL)) return Level.tutorial();
        var file = file(name);
        if (!file.exists()) throw new IllegalArgumentException("No map " + name);
        return LevelFormat.read(file.readString("UTF-8"));
    }

    /**
     * Writes {@code level} as {@code name}, replacing a map of that name.
     */
    public static void save(String name, Level level) {
        file(name).writeString(LevelFormat.write(level), false, "UTF-8");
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
