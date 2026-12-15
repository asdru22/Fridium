package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every effect in the game, one constant each, and {@link #get} for an id that arrived over the network. Add a new
 * effect as a constant here; it registers itself in {@link EffectDef#of}.
 */
public final class Effects {
    private static final Map<String, EffectDef> BY_ID = new LinkedHashMap<>();

    public static final EffectDef STRENGTH = EffectDef.of("strength", "Strength", Sprites.EFFECTS_STRENGTH,
        Bonus.percent(Stat.DAMAGE, 25));

    private Effects() {
    }

    static void register(EffectDef effect) {
        if (BY_ID.put(effect.id(), effect) != null) throw new IllegalStateException("Duplicate effect id " + effect.id());
    }

    /**
     * The effect with {@code id}, for the network, where an id is all there is; code names effects by constant.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static EffectDef get(String id) {
        var effect = BY_ID.get(id);
        if (effect == null) throw new IllegalArgumentException("Unknown effect " + id);
        return effect;
    }

    public static Collection<EffectDef> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
