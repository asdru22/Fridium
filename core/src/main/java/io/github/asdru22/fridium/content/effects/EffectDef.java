package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Equippable;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;

/**
 * A timed change to an entity's stats, such as a potion's: data only, one instance per id in {@link Effects}. How long it
 * lasts is decided where it is applied, see {@link io.github.asdru22.fridium.components.combat.EffectsComponent#apply}.
 *
 * @param id      unique key in {@link Effects}, the only thing sent over the network
 * @param name    shown to the player
 * @param sprite  the 11x11 icon drawn under the entity; {@code Sprites.MISSING} for an effect nobody drew yet. A name
 *                only: the server holds no textures.
 * @param bonuses what it adds to the stats of whoever has it
 */
public record EffectDef(String id, String name, SpriteRef sprite, List<Bonus> bonuses) implements Equippable {
    public EffectDef {
        bonuses = List.copyOf(bonuses);
    }

    /**
     * An effect with {@code bonuses}. Registers itself in {@link Effects}, so only call it for a constant there.
     */
    static EffectDef of(String id, String name, SpriteRef sprite, Bonus... bonuses) {
        var effect = new EffectDef(id, name, sprite, List.of(bonuses));
        Effects.register(effect);
        return effect;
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
