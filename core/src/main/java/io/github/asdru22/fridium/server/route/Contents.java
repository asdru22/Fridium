package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.npcs.NpcDef;

import java.util.List;
import java.util.stream.Collectors;

/**
 * What one room holds, rolled from its seed ({@link Route#contents}): a fight, loot, both, or nothing, a breather,
 * and in a big area whoever stands there.
 *
 * @param held each content once, in the order the room's builder places them
 */
public record Contents(List<Content> held) {
    /**
     * An empty room.
     */
    public static final Contents NONE = new Contents(List.of());

    public Contents {
        held = List.copyOf(held);
        if (held.stream().distinct().count() != held.size())
            throw new IllegalArgumentException("Content held twice: " + held);
    }

    public static Contents of(Content... held) {
        return new Contents(List.of(held));
    }

    public boolean has(Content content) {
        return held.contains(content);
    }

    /**
     * The NPCs among them, in order.
     */
    public List<NpcDef> npcs() {
        return held.stream().flatMap(content -> content.npc().stream()).toList();
    }

    public boolean empty() {
        return held.isEmpty();
    }

    @Override
    public String toString() {
        return empty() ? "none" : held.stream().map(Content::id).collect(Collectors.joining("+"));
    }
}
