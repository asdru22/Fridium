package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;

import java.util.function.Consumer;

/**
 * What a thing placed on a map names in its {@link Placed#ref}, decided by its {@link MarkerKind} or
 * {@link io.github.asdru22.fridium.content.props.PropDef}. A new kind of thing to name is a new constant here, with the
 * key saved maps write it under.
 */
public enum Ref {
    /**
     * Nothing: the ref is null.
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
     * Key a saved map writes the ref under, next to what names it; null for {@link #NONE}.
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
     * What a {@code who} says it names, {@code fallback} if it says nothing.
     *
     * @throws IllegalArgumentException if it must name one of these and does not, names something though it may not, or
     *                                  names one the game does not have; refs that a level or room resolves are not
     *                                  checked here
     */
    String checked(String ref, String fallback, String who) {
        if (ref == null) ref = fallback;
        boolean names = this != NONE;
        if (names != (ref != null && !ref.isBlank()))
            throw new IllegalArgumentException(names ? "A " + who + " needs a " + key : "A " + who + " names nothing");
        if (names) check.accept(ref);
        return ref;
    }
}
