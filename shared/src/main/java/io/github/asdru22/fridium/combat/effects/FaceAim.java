package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.components.control.FaceAimComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Whoever has the effect faces where it aims, however it walks ({@link FaceAimComponent}).
 */
public record FaceAim() implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        e.addComponent(FaceAimComponent.class, new FaceAimComponent());
    }

    @Override
    public void end(World world, Entity e) {
        e.removeComponent(FaceAimComponent.class);
    }
}
