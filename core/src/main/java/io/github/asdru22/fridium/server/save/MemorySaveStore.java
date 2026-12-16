package io.github.asdru22.fridium.server.save;

import com.badlogic.gdx.utils.Json;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves kept in memory, for tests. Each is stored as JSON, as {@link FileSaveStore} writes it, so a test reads back a
 * copy and also checks that the save survives the JSON round trip.
 */
public final class MemorySaveStore implements SaveStore {
    private final Map<String, String> saves = new LinkedHashMap<>();
    private final Json json = SaveJson.create();

    @Override
    public List<GameSave> list() {
        return saves.keySet().stream().map(this::load)
            .sorted(Comparator.comparingLong((GameSave s) -> s.played).reversed()).toList();
    }

    @Override
    public GameSave load(String id) {
        var text = saves.get(id);
        return text == null ? null : json.fromJson(GameSave.class, text);
    }

    @Override
    public void save(GameSave save) {
        saves.put(save.id, json.toJson(save));
    }

    @Override
    public void delete(String id) {
        saves.remove(id);
    }
}
