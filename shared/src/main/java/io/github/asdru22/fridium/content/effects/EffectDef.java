package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Source;
import io.github.asdru22.fridium.stats.StatGiver;
import io.github.asdru22.fridium.stats.StatNode;

import java.util.List;

/**
 * A timed change to an entity's stats and rules, such as a potion's: data only, one instance per id in {@link Effects}. How long it
 * lasts and how strong it is are decided where it is applied, see {@link io.github.asdru22.fridium.components.combat.EffectsComponent#apply}.
 *
 * @param id            unique key in {@link Effects}, the only thing sent over the network; its name is the bundle's
 *                      {@code effect.<id>.name}
 * @param sprite        the 11x11 icon drawn under the entity; {@code Sprites.MISSING} for an effect nobody drew yet. A name
 *                      only: the server holds no textures.
 * @param bonuses       what it adds to the stats of whoever has it, at a power of 1
 * @param rules         what it does beyond stats while it lasts, such as hiding whoever has it
 * @param endedByAttack whether it ends as soon as a hero who has it attacks; casting an ability is no attack
 * @param sound         heard when it starts, or starts over, on whoever gets it; null for one that starts silently
 * @param renewed       whether it is given again and again for as long as its cause holds, so the seconds it has left say
 *                      nothing and are not shown
 * @param counted       whether its power is a number of things, shown on its icon
 */
public record EffectDef(String id, SpriteRef sprite, List<Bonus> bonuses, List<EffectRule> rules, boolean endedByAttack,
                        SoundRef sound, boolean renewed, boolean counted)
    implements StatGiver {
    public EffectDef {
        bonuses = List.copyOf(bonuses);
        rules = List.copyOf(rules);
    }

    /**
     * Starts an effect with {@code id} and {@code sprite}; it registers itself in {@link Effects} when its builder's
     * {@link EffectBuilder#register} is called.
     */
    static EffectBuilder builder(String id, SpriteRef sprite) {
        return new EffectBuilder(id, sprite);
    }

    /**
     * Tags this effect's stat modifiers with its {@link #id}, so they are removed together when it ends.
     */
    @Override
    public Source source() {
        return new Source.Effect(id);
    }

    /**
     * Its modifiers as defined, at a power of 1.
     */
    @Override
    public StatNode stats() {
        return stats(1);
    }

    /**
     * Its modifiers {@code power} times as strong as defined: 1.2 gives 20% more. A fresh tree each call: the stats
     * that have it own and change theirs.
     */
    public StatNode stats(float power) {
        var source = source();
        return StatNode.of(bonuses.stream().map(b -> b.scaled(power).build(source)).toArray(StatNode[]::new));
    }
}
