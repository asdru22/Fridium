package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.server.route.Exit;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What the creative mode is doing besides the map itself: the palette and its chosen tool, what is put down names
 * (the chosen spawn pool and the exit doors are), the map's name and whether it changed since it was saved, and the
 * last message for the player. The HUD and the screen both act through it.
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
    /**
     * Quarter turns, 0 to 3, given to what is put down: directional blocks such as paths, and props that
     * {@link PropDef.Placing#turns}.
     */
    private int turn;
    /**
     * What is put down names, by {@link Ref}; a ref without an entry has nothing chosen.
     */
    private final Map<Ref, String> chosen = new EnumMap<>(Ref.class);
    /**
     * Every name a ref may be, for the refs whose names do not depend on the map.
     */
    private final Map<Ref, List<String>> choices = new EnumMap<>(Ref.class);
    private String name;
    private boolean dirty;
    private String message;
    private float messageAge;
    /**
     * Whether the message shown is {@link #leave}'s warning and nothing changed since, so asking again leaves.
     */
    private boolean leaveArmed;
    /**
     * The other map {@link #save} last warned it would replace, while that warning shows; else null.
     */
    private String replacing;

    /**
     * {@code name} is what the map was loaded as, null for a new one.
     */
    EditorSession(EditorMap map, List<Tool> tools, String name) {
        this.map = map;
        this.tools = List.copyOf(tools);
        this.name = name;
        firstPool();
        chosen.put(Ref.EXIT, Exit.names().getFirst());
        chosen.put(Ref.NPC, Npcs.all().getFirst().id());
        for (var kind : MarkerKind.values()) if (kind.fallback != null) chosen.put(kind.ref, kind.fallback);
        for (var prop : Props.placeable())
            if (prop.placing().fallback() != null) chosen.put(prop.placing().ref(), prop.placing().fallback());
        choices.put(Ref.EXIT, Exit.names());
        choices.put(Ref.TABLE, LootTables.ids());
        choices.put(Ref.ITEM, Items.all().stream().map(ItemDef::id).toList());
        choices.put(Ref.NPC, Npcs.all().stream().map(NpcDef::id).toList());
    }

    void update(float delta) {
        messageAge += delta;
        if (messageAge >= MESSAGE_SECONDS) disarm();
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
     * Chooses the tool for what {@code hit} points at; false if none has it. Later palette entries win, so what is
     * placed on a block is picked over it.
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
        return chosen.get(Ref.POOL);
    }

    /**
     * What things naming a {@code ref} name when put down: an exit ({@link Exit#name}), a loot table or an item; null if nothing
     * is chosen.
     */
    String chosen(Ref ref) {
        return chosen.get(ref);
    }

    /**
     * Quarter turns, 0 to 3, given to what is put down.
     */
    int turn() {
        return turn;
    }

    /**
     * Turns what is put down from now on one quarter turn further.
     */
    void turnPlacing() {
        turn = (turn + 1) % 4;
    }

    /**
     * What is put down names, by ref, as it changes; a ref without an entry has nothing chosen.
     */
    Map<Ref, String> chosen() {
        return Collections.unmodifiableMap(chosen);
    }

    /**
     * Moves the choice for {@code ref}, one of those with fixed names, by {@code step}, wrapping around.
     */
    void cycle(Ref ref, int step) {
        var names = choices.get(ref);
        int at = Math.max(0, names.indexOf(chosen.get(ref)));
        chosen.put(ref, names.get(Math.floorMod(at + step, names.size())));
    }

    /**
     * Moves the map's slot by {@code step} through none and every {@link RoomPlacement.Slot}, wrapping around. A map
     * given a slot starts at every depth with weight 1.
     */
    void cycleSlot(int step) {
        var slots = RoomPlacement.Slot.values();
        var now = map.placement();
        int at = now == null ? 0 : now.slot().ordinal() + 1;
        int next = Math.floorMod(at + step, slots.length + 1);
        if (next == 0) place(null);
        else if (now == null) place(new RoomPlacement(slots[next - 1], 1, RoomPlacement.NO_LIMIT, 1));
        else place(new RoomPlacement(slots[next - 1], now.from(), now.to(), now.weight()));
    }

    /**
     * Moves the shallowest depth the map may be used at by {@code step}, from 1; a deepest one is pushed along.
     */
    void cycleFrom(int step) {
        var now = map.placement();
        if (now == null) return;
        int from = Math.max(1, now.from() + step);
        int to = now.to() == RoomPlacement.NO_LIMIT ? now.to() : Math.max(from, now.to());
        place(new RoomPlacement(now.slot(), from, to, now.weight()));
    }

    /**
     * Moves the deepest depth the map may be used at by {@code step}; below its shallowest there is no limit, and one
     * step up from no limit is the shallowest.
     */
    void cycleTo(int step) {
        var now = map.placement();
        if (now == null) return;
        int to = now.to() == RoomPlacement.NO_LIMIT ? now.from() - 1 + step : now.to() + step;
        place(new RoomPlacement(now.slot(), now.from(), to < now.from() ? RoomPlacement.NO_LIMIT : to, now.weight()));
    }

    /**
     * Changes the map's weight by {@code step}, never below 1.
     */
    void cycleWeight(int step) {
        var now = map.placement();
        if (now == null) return;
        place(new RoomPlacement(now.slot(), now.from(), now.to(), Math.max(1, now.weight() + step)));
    }

    private void place(RoomPlacement placement) {
        if (Objects.equals(placement, map.placement())) return;
        checkpoint();
        map.placement(placement);
        changed();
    }

    /**
     * Moves the chosen pool by {@code step}, wrapping around.
     */
    void cyclePool(int step) {
        var pools = map.pools();
        if (pools.isEmpty()) return;
        int at = Math.max(0, pools.indexOf(pool()));
        choosePool(pools.get(Math.floorMod(at + step, pools.size())));
    }

    /**
     * Chooses the map's first pool, or none while it has none.
     */
    private void firstPool() {
        var pools = map.pools();
        choosePool(pools.isEmpty() ? null : pools.getFirst());
    }

    private void choosePool(String pool) {
        if (pool == null) chosen.remove(Ref.POOL);
        else chosen.put(Ref.POOL, pool);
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
        var pool = pool();
        // The list of pools rejects a null argument, and no pool is chosen on a map without any.
        if (pool == null || !map.pools().contains(pool)) firstPool();
        dirty = true;
        return true;
    }

    void newPool() {
        checkpoint();
        var pool = map.addPool();
        choosePool(pool);
        changed();
        say(Text.get(Txt.EDITOR_MADE_POOL, pool));
    }

    void deletePool() {
        var pool = pool();
        if (pool == null) return;
        checkpoint();
        if (!map.removePool(pool)) {
            say(Text.get(Txt.EDITOR_POOL_IN_USE, pool));
            return;
        }
        say(Text.get(Txt.EDITOR_POOL_DELETED, pool));
        firstPool();
        changed();
    }

    /**
     * Changes the chosen pool's weight of {@code enemy} by {@code step}.
     */
    void weigh(EnemyDef enemy, int step) {
        var pool = pool();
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
     * Saves the map as {@code requested}, cleaned to a file name, and says how it went. The name of another map is
     * first only warned about: asking again for it while the warning shows replaces that map.
     *
     * @return whether the save was dealt with, false when it waits to be asked again
     */
    boolean save(String requested) {
        var clean = MapFiles.clean(requested);
        if (clean.isEmpty()) {
            say(Text.get(Txt.EDITOR_NAME_INVALID));
            return true;
        }
        if (clean.equals(MapFiles.TESTROOM)) {
            say(Text.get(Txt.EDITOR_TESTROOM_NAME));
            return true;
        }
        if (!clean.equals(name) && !clean.equals(replacing) && MapFiles.exists(clean)) {
            say(Text.get(Txt.EDITOR_REPLACES, clean));
            replacing = clean;
            return false;
        }
        try {
            MapFiles.save(clean, map.toLevel(), map.placement());
        } catch (IllegalArgumentException e) {
            say(Text.get(Txt.EDITOR_NOT_SAVED, e.getMessage()));
            return true;
        } catch (RuntimeException e) {
            say(Text.get(Txt.EDITOR_WRITE_FAILED, MapFiles.FOLDER + "/" + clean + ".json"));
            return true;
        }
        name = clean;
        dirty = false;
        say(Text.get(Txt.EDITOR_SAVED, MapFiles.FOLDER + "/" + clean + ".json"));
        return true;
    }

    boolean dirty() {
        return dirty;
    }

    /**
     * Whether the player may leave now: at once when all is saved, else only when it asks again while the warning this
     * gives still shows and nothing was changed meanwhile.
     */
    boolean leave() {
        if (!dirty || leaveArmed) return true;
        say(Text.get(Txt.EDITOR_UNSAVED));
        leaveArmed = true;
        return false;
    }

    void changed() {
        dirty = true;
        leaveArmed = false;
        if (pending == null) return;
        history.addLast(pending);
        pending = null;
        if (history.size() > MAX_UNDO) history.removeFirst();
    }

    void say(String text) {
        message = text;
        messageAge = 0;
        disarm();
    }

    /**
     * Forgets what the last warning asked about: it has to be asked again.
     */
    private void disarm() {
        leaveArmed = false;
        replacing = null;
    }

    /**
     * The last message, null once it has been shown long enough.
     */
    String message() {
        return messageAge < MESSAGE_SECONDS ? message : null;
    }
}
