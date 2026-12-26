package io.github.asdru22.fridium.content.npcs;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.List;

/**
 * Every NPC in the game. Add a new one here to make it known to maps, server and clients.
 */
public final class Npcs {
    /**
     * Declared before the constants: each registers itself here as {@link NpcDef#of} builds it.
     */
    static final Registry<String, NpcDef> REGISTRY = new Registry<>("npc", NpcDef::id);

    /**
     * Sells items of the depth's tier.
     */
    public static final NpcDef MERCHANT = NpcDef.of("merchant", Sprites.MISSING_ENTITY, NpcWindow.TRADE);

    private Npcs() {
    }

    /**
     * @throws IllegalArgumentException for an unknown id
     */
    public static NpcDef get(String id) {
        return REGISTRY.get(id);
    }

    public static List<NpcDef> all() {
        return REGISTRY.all();
    }
}
