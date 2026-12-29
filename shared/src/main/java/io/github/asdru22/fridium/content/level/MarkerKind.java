package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;

import java.util.function.Consumer;

/**
 * What a {@link Marker} on a level's tile stands for. The creative mode places them; the server reads them when the
 * level starts.
 */
public enum MarkerKind {
    /**
     * Where heroes appear, in join order; later ones reuse them.
     */
    HERO("hero", Ref.NONE, false),
    /**
     * Where a mob appears, picked from the {@link SpawnPool} the marker names.
     */
    MOB("mob", Ref.POOL, false),
    /**
     * Where a chest stands, giving each player a roll of the loot table the marker names.
     */
    CHEST("chest", Ref.TABLE, false, LootTables.CHEST_ID),
    /**
     * Where the item the marker names lies.
     */
    ITEM("item", Ref.ITEM, false, PaladinWeapons.DULL_SWORD.id()),
    /**
     * Where a door stands, leaning on the wall behind it as the marker's {@link Marker#turn} says. The server decides
     * where it leads: on the level a game starts on, into the run; in a room, to the exit the marker names
     * ({@code io.github.asdru22.fridium.server.route.Exit#name}), else to the next exit in marker order.
     */
    DOOR("door", Ref.EXIT, true),
    /**
     * Where the NPC the marker names stands. It blocks nothing, so it may stand anywhere there is floor.
     */
    NPC("npc", Ref.NPC, false),
    /**
     * Where a campfire burns, healing each hero once.
     */
    CAMPFIRE("campfire", Ref.NONE, false);

    /**
     * Name in saved maps.
     */
    public final String id;
    /**
     * What a marker of this kind names in its {@link Marker#ref}.
     */
    public final Ref ref;
    /**
     * Whether a marker of this kind keeps a {@link Marker#turn}; other kinds' markers always have turn 0.
     */
    public final boolean turns;
    /**
     * What a marker of this kind names when it says nothing, as maps made before its kind named anything do; null for
     * a kind that must say.
     */
    public final String fallback;

    MarkerKind(String id, Ref ref, boolean turns) {
        this(id, ref, turns, null);
    }

    MarkerKind(String id, Ref ref, boolean turns, String fallback) {
        this.id = id;
        this.ref = ref;
        this.turns = turns;
        this.fallback = fallback;
    }

    /**
     * The kind a saved map calls {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static MarkerKind byId(String id) {
        for (var kind : values()) if (kind.id.equals(id)) return kind;
        throw new IllegalArgumentException("Unknown marker " + id);
    }

    /**
     * What a marker's {@link Marker#ref} names, decided by its kind. A new kind of thing markers name is a new
     * constant here, with the key saved maps write it under.
     */
    public enum Ref {
        /**
         * Nothing: the marker's ref is null.
         */
        NONE(null),
        /**
         * One of the level's {@link SpawnPool}s, by name.
         */
        POOL("pool"),
        /**
         * Which exit of its room a door is, by name ({@code io.github.asdru22.fridium.server.route.Exit#name}, such as
         * {@code main} or {@code branch 2}); a name no exit has, as older maps' map ids, means the next exit.
         */
        EXIT("to"),
        /**
         * One of {@link LootTables}, by id.
         */
        TABLE("table", LootTables::get),
        /**
         * One of {@link Items}, by id.
         */
        ITEM("item", Items::get),
        /**
         * One of {@link Npcs}, by id.
         */
        NPC("npc", Npcs::get);

        /**
         * Key a saved map writes the ref under, next to the marker's kind; null for {@link #NONE}.
         */
        public final String key;

        private final Consumer<String> check;

        Ref(String key) {
            this(key, ref -> {
            });
        }

        Ref(String key, Consumer<String> check) {
            this.key = key;
            this.check = check;
        }

        /**
         * @throws IllegalArgumentException if {@code ref} names nothing of this kind that the game has; refs that a
         *                                  level or room resolves are not checked here
         */
        void check(String ref) {
            check.accept(ref);
        }
    }
}
