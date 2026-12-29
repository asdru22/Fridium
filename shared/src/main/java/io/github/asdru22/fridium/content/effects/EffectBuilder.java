package io.github.asdru22.fridium.content.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds an {@link EffectDef}, started by {@link EffectDef#builder}. Bonuses, rules and sound are optional: an
 * effect with none of them only shows its icon, such as {@link Effects#TAUNTED}.
 */
final class EffectBuilder {
    private final String id;
    private final SpriteRef sprite;
    private final List<Bonus> bonuses = new ArrayList<>();
    private final List<EffectRule> rules = new ArrayList<>();
    private boolean endedByAttack;
    private SoundRef sound;
    private boolean renewed;
    private boolean counted;

    EffectBuilder(String id, SpriteRef sprite) {
        this.id = id;
        this.sprite = sprite;
    }

    /**
     * Adds to the stats of whoever has it.
     */
    EffectBuilder bonus(Bonus bonus) {
        bonuses.add(bonus);
        return this;
    }

    /**
     * Does something beyond stats while it lasts, such as hiding whoever has it.
     */
    EffectBuilder rule(EffectRule rule) {
        rules.add(rule);
        return this;
    }

    /**
     * Ends it as soon as a hero who has it attacks.
     */
    EffectBuilder endedByAttack() {
        endedByAttack = true;
        return this;
    }

    /**
     * Heard when it starts. Not for one renewed all the time, such as standing in a dome: each time would be heard.
     */
    EffectBuilder sound(SoundRef sound) {
        this.sound = sound;
        return this;
    }

    /**
     * Given again and again for as long as its cause holds, so no seconds are shown for it.
     */
    EffectBuilder renewed() {
        renewed = true;
        return this;
    }

    /**
     * Its power is a number of things, such as arrows, which its icon shows.
     */
    EffectBuilder counted() {
        counted = true;
        return this;
    }

    /**
     * The effect, registered in {@link Effects}: only call it for a constant there.
     */
    EffectDef register() {
        return Effects.REGISTRY.register(new EffectDef(id, sprite, bonuses, rules, endedByAttack, sound, renewed, counted));
    }
}
