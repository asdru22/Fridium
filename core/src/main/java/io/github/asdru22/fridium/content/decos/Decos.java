package io.github.asdru22.fridium.content.decos;

import io.github.asdru22.fridium.sprites.Sprites;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every kind of decoration levels are dressed with, in the order the creative mode offers them. Add a new one here,
 * with its sprite under {@code sprites/deco/}.
 */
public final class Decos {
    private static final Map<String, DecoDef> BY_ID = new LinkedHashMap<>();

    /**
     * A tuft of tall grass.
     */
    public static final DecoDef GRASS = register(new DecoDef("grass", Sprites.DECO_GRASS));
    /**
     * A small shrub.
     */
    public static final DecoDef SHRUB = register(new DecoDef("shrub", Sprites.DECO_SHRUB));
    /**
     * A round bush.
     */
    public static final DecoDef BUSH = register(new DecoDef("bush", Sprites.DECO_BUSH));

    private Decos() {
    }

    private static DecoDef register(DecoDef def) {
        if (BY_ID.put(def.id(), def) != null) throw new IllegalStateException("Duplicate deco id " + def.id());
        return def;
    }

    /**
     * The decoration a saved map or the server called {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static DecoDef byId(String id) {
        var def = BY_ID.get(id);
        if (def == null) throw new IllegalArgumentException("Unknown deco " + id);
        return def;
    }

    public static Collection<DecoDef> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
