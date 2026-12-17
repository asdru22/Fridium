package io.github.asdru22.fridium.level;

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
     * Where a chest stands.
     */
    CHEST("chest", Ref.NONE, false),
    /**
     * Where an item lies; which item is up to the server.
     */
    ITEM("item", Ref.NONE, false),
    /**
     * Where a door stands, leaning on the wall behind it as the marker's {@link Marker#turn} says. The server decides
     * where it leads: on the level a game starts on, into the run; in a room, to the exit the marker names
     * ({@code io.github.asdru22.fridium.server.route.Exit#name}), else to the next exit in marker order.
     */
    DOOR("door", Ref.EXIT, true);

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

    MarkerKind(String id, Ref ref, boolean turns) {
        this.id = id;
        this.ref = ref;
        this.turns = turns;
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
        EXIT("to");

        /**
         * Key a saved map writes the ref under, next to the marker's kind; null for {@link #NONE}.
         */
        public final String key;

        Ref(String key) {
            this.key = key;
        }
    }
}
