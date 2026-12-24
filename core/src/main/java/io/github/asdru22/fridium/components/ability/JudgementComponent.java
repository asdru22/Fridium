package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side, on a hero whose Judgement holds: the one foe it has marked. Kept on the caster, so that marking another
 * can end the first mark. {@link io.github.asdru22.fridium.systems.ability.JudgementSystem} removes it once the mark is
 * gone.
 */
public final class JudgementComponent implements Component {
    public Entity marked;

    public JudgementComponent(Entity marked) {
        this.marked = marked;
    }
}
