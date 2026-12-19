package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.combat.effects.Hide;
import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;
import java.util.List;

/**
 * Every effect in the game, one constant each, and {@link #get} for an id that arrived over the network. Add a new
 * effect as a constant here; it registers itself in {@link EffectDef#of}.
 */
public final class Effects {
    /**
     * Declared before the constants: each registers itself here as {@link EffectDef#of} builds it.
     */
    static final Registry<String, EffectDef> REGISTRY = new Registry<>("effect", EffectDef::id);

    public static final EffectDef STRENGTH = EffectDef.of("strength", Sprites.EFFECTS_STRENGTH,
        Bonus.percent(Stat.DAMAGE, 25));
    /**
     * Shows that a mob was taunted and chases its taunter alone; changes no stat. Given and ended with the taunt
     * ({@link io.github.asdru22.fridium.combat.artefacts.Taunt}, {@link io.github.asdru22.fridium.systems.ai.AggroSystem}).
     */
    public static final EffectDef TAUNTED = EffectDef.of("taunted", Sprites.EFFECTS_TAUNTED);

    /**
     * Standing in a shield totem's dome ({@link io.github.asdru22.fridium.content.totems.Totems#SHIELD}): renewed while
     * inside, gone shortly after leaving.
     */
    public static final EffectDef SHIELDED = EffectDef.of("shielded", Sprites.EFFECTS_BRACE,
        Bonus.flat(Stat.DEFENSE, 5));

    /**
     * Foes do not notice whoever has it, as long as it lasts: mobs stop chasing and striking it unless it hit them first,
     * and enemy totems pass it by. Hits still land on it, splash included, and allies' effects still reach it.
     */
    public static final EffectDef INVISIBLE = EffectDef.of("invisible", Sprites.EFFECTS_INVISIBLE,
        List.of(new Hide()));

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
