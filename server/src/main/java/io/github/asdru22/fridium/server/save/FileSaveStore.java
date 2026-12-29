package io.github.asdru22.fridium.server.save;

import com.badlogic.gdx.utils.Json;
import io.github.asdru22.fridium.Log;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Saves as JSON files, one per game, in a folder: {@link #FOLDER} beside the working directory for the game. A save is
 * written to a temporary file first and then moved over the old one, so a crash never leaves half a save.
 */
public final class FileSaveStore implements SaveStore {
    public static final String FOLDER = "saves";
    private static final String EXTENSION = ".json";

    private final Path folder;
    private final Json json = SaveJson.create();

    public FileSaveStore(Path folder) {
        this.folder = folder;
    }

    /**
     * The game's saves, in {@link #FOLDER}.
     */
    public static FileSaveStore standard() {
        return new FileSaveStore(Path.of(FOLDER));
    }

    @Override
    public List<GameSave> list() {
        if (!Files.isDirectory(folder)) return List.of();
        var saves = new ArrayList<GameSave>();
        try (Stream<Path> files = Files.list(folder)) {
            for (var file : (Iterable<Path>) files::iterator) {
                var name = file.getFileName().toString();
                if (!name.endsWith(EXTENSION)) continue;
                var id = name.substring(0, name.length() - EXTENSION.length());
                // Not one of ours, such as a copy the player made by hand.
                if (!isId(id)) continue;
                var save = load(id);
                if (save != null) saves.add(save);
            }
        } catch (IOException e) {
            Log.error("Saves", "Listing " + folder + " failed", e);
        }
        saves.sort(Comparator.comparingLong((GameSave s) -> s.played).reversed());
        return saves;
    }

    @Override
    public GameSave load(String id) {
        var file = file(id);
        if (!Files.isRegularFile(file)) return null;
        try {
            var save = json.fromJson(GameSave.class, Files.readString(file, StandardCharsets.UTF_8));
            if (save == null) return null;
            save.id = id;
            return save;
        } catch (IOException | RuntimeException e) {
            Log.error("Saves", "Reading " + file + " failed", e);
            return null;
        }
    }

    @Override
    public void save(GameSave save) {
        try {
            Files.createDirectories(folder);
            var temp = folder.resolve(save.id + EXTENSION + ".tmp");
            Files.writeString(temp, json.prettyPrint(save), StandardCharsets.UTF_8);
            Files.move(temp, file(save.id), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException("Writing save " + save.id + " failed", e);
        }
    }

    @Override
    public void delete(String id) {
        try {
            Files.deleteIfExists(file(id));
        } catch (IOException e) {
            throw new UncheckedIOException("Deleting save " + id + " failed", e);
        }
    }

    private static boolean isId(String id) {
        return id != null && id.matches("[A-Za-z0-9_-]+");
    }

    private Path file(String id) {
        if (!isId(id)) throw new IllegalArgumentException("Bad save id " + id);
        return folder.resolve(id + EXTENSION);
    }
}
