package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.level.MapFiles;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * What the creative mode is doing besides the map itself: the palette and its chosen tool, the chosen spawn pool and
 * door destination,
 * the map's name and whether it changed since it was saved, and the last message for the player. The HUD and the
 * screen both act through it.
 */
final class EditorSession {
    /**
     * Seconds a message stays on screen.
     */
    private static final float MESSAGE_SECONDS = 3;

    /**
     * Most undo steps kept.
     */
    private static final int MAX_UNDO = 100;

    private final Deque<EditorMap.Snapshot> history = new ArrayDeque<>();
    /**
     * The map before the change under way, filed by {@link #changed}; null when none is.
     */
    private EditorMap.Snapshot pending;
    final EditorMap map;
    final List<Tool> tools;
    private int selected;
    private String pool;
    /**
     * The map door markers lead to, null until one is chosen.
     */
    private String door;
    private String name;
    private boolean dirty;
    private String message;
    private float messageAge;

    /**
     * {@code name} is what the map was loaded as, null for a new one.
     */
    EditorSession(EditorMap map, List<Tool> tools, String name) {
        this.map = map;
        this.tools = List.copyOf(tools);
        this.name = name;
        var pools = map.pools();
        pool = pools.isEmpty() ? null : pools.getFirst();
    }

    void update(float delta) {
        messageAge += delta;
    }

    Tool tool() {
        return tools.get(selected);
    }

    int selected() {
        return selected;
    }

    void select(int index) {
        if (index >= 0 && index < tools.size()) selected = index;
    }

    /**
     * Chooses the tool for what {@code hit} points at; false if none has it. Later palette entries win, so a marker
     * or decoration is picked over the block it sits on.
     */
    boolean pick(BlockPicker.Hit hit) {
        for (int i = tools.size() - 1; i >= 0; i--) {
            if (tools.get(i).shows(map, hit)) {
                selected = i;
                return true;
            }
        }
        return false;
    }

    /**
     * Moves the choice by {@code step} palette entries, wrapping around.
     */
    void cycle(int step) {
        selected = Math.floorMod(selected + step, tools.size());
    }

    /**
     * The spawn pool mob markers get, null while the map has none.
     */
    String pool() {
        return pool;
    }

    /**
     * The map door markers lead to, null until one is chosen.
     */
    String door() {
        return door;
    }

    /**
     * Moves the map doors lead to by {@code step} through the saved maps, wrapping around.
     */
    void cycleDoor(int step) {
        var maps = MapFiles.names();
        if (maps.isEmpty()) return;
        int at = door == null ? (step > 0 ? -1 : 0) : Math.max(0, maps.indexOf(door));
        door = maps.get(Math.floorMod(at + step, maps.size()));
    }

    /**
     * Moves the chosen pool by {@code step}, wrapping around.
     */
    void cyclePool(int step) {
        var pools = map.pools();
        if (pools.isEmpty()) return;
        int at = Math.max(0, pools.indexOf(pool));
        pool = pools.get(Math.floorMod(at + step, pools.size()));
    }

    /**
     * Notes the map as it is now; the next {@link #changed} files it as an undo step.
     */
    void checkpoint() {
        pending = map.snapshot();
    }

    /**
     * Goes back one step; false if there is none.
     */
    boolean undo() {
        if (history.isEmpty()) return false;
        map.restore(history.removeLast());
        pending = null;
        var pools = map.pools();
        if (pool == null || !pools.contains(pool)) pool = pools.isEmpty() ? null : pools.getFirst();
        dirty = true;
        return true;
    }

    void newPool() {
        checkpoint();
        pool = map.addPool();
        changed();
        say(Text.get(Txt.EDITOR_MADE_POOL, pool));
    }

    void deletePool() {
        if (pool == null) return;
        checkpoint();
        if (!map.removePool(pool)) {
            say(Text.get(Txt.EDITOR_POOL_IN_USE, pool));
            return;
        }
        say(Text.get(Txt.EDITOR_POOL_DELETED, pool));
        var pools = map.pools();
        pool = pools.isEmpty() ? null : pools.getFirst();
        changed();
    }

    /**
     * Changes the chosen pool's weight of {@code enemy} by {@code step}.
     */
    void weigh(EnemyDef enemy, int step) {
        if (pool == null) return;
        int weight = map.weight(pool, enemy);
        if (weight + step < 0) return;
        checkpoint();
        map.weight(pool, enemy, weight + step);
        changed();
    }

    /**
     * Name to save as, null for a map never saved.
     */
    String name() {
        return name;
    }

    /**
     * Saves the map as {@code requested}, cleaned to a file name, and says how it went.
     */
    void save(String requested) {
        var clean = MapFiles.clean(requested);
        if (clean.isEmpty()) {
            say(Text.get(Txt.EDITOR_NAME_INVALID));
            return;
        }
        if (clean.equals(MapFiles.TESTROOM)) {
            say(Text.get(Txt.EDITOR_TESTROOM_NAME));
            return;
        }
        try {
            MapFiles.save(clean, map.toLevel());
        } catch (IllegalArgumentException e) {
            say(Text.get(Txt.EDITOR_NOT_SAVED, e.getMessage()));
            return;
        } catch (RuntimeException e) {
            say(Text.get(Txt.EDITOR_WRITE_FAILED, MapFiles.FOLDER + "/" + clean + ".json"));
            return;
        }
        name = clean;
        dirty = false;
        say(Text.get(Txt.EDITOR_SAVED, MapFiles.FOLDER + "/" + clean + ".json"));
    }

    boolean dirty() {
        return dirty;
    }

    void changed() {
        dirty = true;
        if (pending == null) return;
        history.addLast(pending);
        pending = null;
        if (history.size() > MAX_UNDO) history.removeFirst();
    }

    void say(String text) {
        message = text;
        messageAge = 0;
    }

    /**
     * The last message, null once it has been shown long enough.
     */
    String message() {
        return messageAge < MESSAGE_SECONDS ? message : null;
    }
}
