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
     * Sells items of the depth's level.
     */
    public static final NpcDef MERCHANT = NpcDef.of("merchant", Sprites.CHARACTERS_MERCHANT, NpcWindow.TRADE);
    /**
     * Sells enchantments for the items heroes carry.
     */
    public static final NpcDef ENCHANTER = NpcDef.of("enchanter", Sprites.CHARACTERS_ENCHANTER, NpcWindow.ENCHANT);
    /**
     * Raises the items heroes carry to the depth being played.
     */
    public static final NpcDef BLACKSMITH = NpcDef.of("blacksmith", Sprites.CHARACTERS_BLACKSMITH, NpcWindow.RAISE);
    /**
     * Resets a hero's skill tree. Stands in every boss's room, once the boss is dead.
     */
    public static final NpcDef DRUID = NpcDef.of("druid", Sprites.CHARACTERS_DRUID, NpcWindow.RESET);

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
