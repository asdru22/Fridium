package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * Server side: a space around the entity's
 * {@link io.github.asdru22.fridium.components.physics.TransformComponent} in which the foes of {@link #owner} and what
 * they shot are slow, for as long as the entity is there.
 * {@link io.github.asdru22.fridium.systems.combat.SlowFieldSystem} runs it; how it looks and when it ends is up to the
 * {@link io.github.asdru22.fridium.combat.spawn.AreaFlash} it is on.
 */
public final class SlowFieldComponent implements Component {
    /**
     * Who made it: it goes when its owner leaves, and stays when it dies.
     */
    public final Entity owner;
    /**
     * How far it reaches.
     */
    public final ReachShape reach;
    /**
     * What foes in it have, renewed all the time.
     */
    public final EffectDef effect;
    /**
     * Share of their usual speed foes' projectiles fly at in it.
     */
    public final float pace;

    public SlowFieldComponent(Entity owner, ReachShape reach, EffectDef effect, float pace) {
        this.owner = owner;
        this.reach = reach;
        this.effect = effect;
        this.pace = pace;
    }
}
