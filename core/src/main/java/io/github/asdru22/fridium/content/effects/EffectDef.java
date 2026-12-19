package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Equippable;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;

/**
 * A timed change to an entity's stats and rules, such as a potion's: data only, one instance per id in {@link Effects}. How long it
 * lasts is decided where it is applied, see {@link io.github.asdru22.fridium.components.combat.EffectsComponent#apply}.
 *
 * @param id      unique key in {@link Effects}, the only thing sent over the network; its name is the bundle's
 *                {@code effect.<id>.name}
 * @param sprite  the 11x11 icon drawn under the entity; {@code Sprites.MISSING} for an effect nobody drew yet. A name
 *                only: the server holds no textures.
 * @param bonuses what it adds to the stats of whoever has it
 * @param rules   what it does beyond stats while it lasts, such as hiding whoever has it
 */
public record EffectDef(String id, SpriteRef sprite, List<Bonus> bonuses, List<EffectRule> rules) implements Equippable {
    public EffectDef {
        bonuses = List.copyOf(bonuses);
        rules = List.copyOf(rules);
    }

    /**
     * An effect with {@code bonuses}. Registers itself in {@link Effects}, so only call it for a constant there.
     */
    static EffectDef of(String id, SpriteRef sprite, Bonus... bonuses) {
        return of(id, sprite, List.of(), bonuses);
    }

    /**
     * An effect with {@code rules} and {@code bonuses}. Registers itself in {@link Effects}, so only call it for a
     * constant there.
     */
    static EffectDef of(String id, SpriteRef sprite, List<EffectRule> rules, Bonus... bonuses) {
        return Effects.REGISTRY.register(new EffectDef(id, sprite, List.of(bonuses), rules));
    }

    /**
     * Tags this effect's stat modifiers with its {@link #id}, so they are removed together when it ends.
     */
    @Override
    public Source source() {
        return new Source.Effect(id);
    }

    /**
     * A fresh tree of its modifiers each call: the stats that have it own and change theirs.
     */
    @Override
    public StatNode stats() {
        var source = source();
        return StatNode.of(bonuses.stream().map(b -> b.build(source)).toArray(StatNode[]::new));
    }
}
