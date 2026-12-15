package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;

/**
 * Every effect in the game, one constant each, and {@link #get} for an id that arrived over the network. Add a new
 * effect as a constant here; it registers itself in {@link EffectDef#of}.
 */
public final class Effects {
    /**
     * Declared before the constants: each registers itself here as {@link EffectDef#of} builds it.
     */
    static final Registry<String, EffectDef> REGISTRY = new Registry<>("effect", EffectDef::id);

    public static final EffectDef STRENGTH = EffectDef.of("strength", "Strength", Sprites.EFFECTS_STRENGTH,
        Bonus.percent(Stat.DAMAGE, 25));

    private Effects() {
    }

    /**
     * The effect with {@code id}, for the network, where an id is all there is; code names effects by constant.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static EffectDef get(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<EffectDef> all() {
        return REGISTRY.all();
    }
}
