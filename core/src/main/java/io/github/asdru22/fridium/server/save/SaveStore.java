package io.github.asdru22.fridium.server.save;

import java.util.List;

/**
 * Where the host keeps its {@link GameSave}s: files for the game ({@link FileSaveStore}), memory for tests
 * ({@link MemorySaveStore}).
 */
public interface SaveStore {
    /**
     * Every save that could be read, the last played first.
     */
    List<GameSave> list();

    /**
     * The save with {@code id}, or null if there is none or it cannot be read.
     */
    GameSave load(String id);

    /**
     * Writes {@code save} under its {@link GameSave#id}, replacing any older one.
     */
    void save(GameSave save);

    /**
     * Removes the save with {@code id}; nothing happens if there is none.
     *
     * @throws java.io.UncheckedIOException if it is there but cannot be removed, such as a file another program holds
     */
    void delete(String id);
}
