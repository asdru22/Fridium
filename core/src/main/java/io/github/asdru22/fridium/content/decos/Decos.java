package io.github.asdru22.fridium.content.decos;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Collection;

/**
 * Every kind of decoration levels are dressed with, in the order the creative mode offers them. Add a new one here,
 * with its sprite under {@code sprites/deco/}.
 */
public final class Decos {
    /**
     * Declared before the constants: each registers itself here as {@link DecoDef#of} builds it.
     */
    static final Registry<String, DecoDef> REGISTRY = new Registry<>("deco", DecoDef::id);

    /**
     * A tuft of tall grass.
     */
    public static final DecoDef GRASS = DecoDef.of("grass", Sprites.DECO_GRASS);
    /**
     * A small shrub.
     */
    public static final DecoDef SHRUB = DecoDef.of("shrub", Sprites.DECO_SHRUB);
    /**
     * A round bush.
     */
    public static final DecoDef BUSH = DecoDef.of("bush", Sprites.DECO_BUSH);

    private Decos() {
    }

    /**
     * The decoration a saved map or the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static DecoDef byId(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<DecoDef> all() {
        return REGISTRY.all();
    }
}
