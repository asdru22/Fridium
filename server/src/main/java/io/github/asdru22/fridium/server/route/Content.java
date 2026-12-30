package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.route.ContentKind;


import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * One kind of thing a room may hold, such as a fight or loot: it says which markers it puts in the room's map, and the
 * room's builder finds them a place. A new kind of content is a {@link ContentKind}, a new implementation and a constant
 * here, plus its odds in the tunings, or for an NPC its areas in
 * {@link io.github.asdru22.fridium.content.route.AreaNpcs}; no builder changes.
 */
public interface Content {
    /**
     * Mobs, in groups the depth knows.
     */
    Content FIGHT = new Fight();
    /**
     * The zone's boss, alone in its room.
     */
    Content BOSS = new Boss();
    /**
     * A chest.
     */
    Content LOOT = new Loot();
    /**
     * The merchant.
     */
    Content MERCHANT = new Trader(ContentKind.MERCHANT, Npcs.MERCHANT);
    /**
     * The enchanter.
     */
    Content ENCHANTER = new Trader(ContentKind.ENCHANTER, Npcs.ENCHANTER);
    /**
     * The blacksmith.
     */
    Content BLACKSMITH = new Trader(ContentKind.BLACKSMITH, Npcs.BLACKSMITH);
    /**
     * The Druid, only ever in a boss's room.
     */
    Content DRUID = new Trader(ContentKind.DRUID, Npcs.DRUID);
    /**
     * A campfire, only ever in a campfire room.
     */
    Content CAMPFIRE = new Rest();

    /**
     * Every kind, to be found by {@link #named}.
     */
    List<Content> ALL = List.of(FIGHT, BOSS, LOOT, MERCHANT, ENCHANTER, BLACKSMITH, DRUID, CAMPFIRE);

    /**
     * The kind called {@code id}.
     *
     * @throws IllegalArgumentException if there is none
     */
    static Content named(String id) {
        return ALL.stream().filter(content -> content.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No content " + id));
    }

    /**
     * The content tuning means by {@code kind}.
     *
     * @throws IllegalArgumentException if there is none
     */
    static Content of(ContentKind kind) {
        return ALL.stream().filter(content -> content.kind() == kind).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No content " + kind));
    }

    /**
     * What tuning calls it.
     */
    ContentKind kind();

    /**
     * Name in logs.
     */
    default String id() {
        return kind().name().toLowerCase(Locale.ROOT);
    }

    /**
     * What this content puts in the room of {@code request}, rolled from {@code rng}, which follows from the room's seed.
     */
    List<Cluster> clusters(RoomRequest request, SplittableRandom rng);

    /**
     * The NPC this content is, if it is one: a big area finds it a place of its own beside the way.
     */
    default Optional<NpcDef> npc() {
        return Optional.empty();
    }

    /**
     * Whether {@code level} holds this content, built or hand-made: it has the markers this content would put there.
     */
    boolean in(Level level);
}
