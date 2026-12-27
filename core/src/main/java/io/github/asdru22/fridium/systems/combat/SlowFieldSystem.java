package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.SlowFieldComponent;
import io.github.asdru22.fridium.components.combat.SlowedComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: runs {@link SlowFieldComponent}s. Foes inside one have its effect, renewed all the time and gone shortly
 * after they leave; their projectiles are {@link SlowedComponent} exactly while inside, so they fly on at full speed past
 * its edge. Two at once do not add up: the slower one counts. Add it before {@link EffectRuleSystem}, which makes the
 * effect count, and before everything that moves.
 */
public final class SlowFieldSystem implements GameSystem {
    /**
     * Seconds a foe stays slow after it leaves, or the field ends: more than a tick, so that the effect never ends and
     * starts anew while it is inside.
     */
    public static final float LINGER = 0.1f;

    private final Targeting targets = new Targeting();
    /**
     * This tick's fields and where they lie.
     */
    private final List<Field> fields = new ArrayList<>();

    @Override
    public void update(World world, float delta) {
        fields.clear();
        world.each(SlowFieldComponent.class, TransformComponent.class, (field, t) -> fields.add(new Field(field, t.pos)));
        if (!fields.isEmpty()) targets.refresh(world);
        for (var field : fields) slowFoes(field);
        world.eachEntity(ProjectileComponent.class, TransformComponent.class, (e, shot, t) -> {
            float pace = pace(shot, t.pos);
            if (pace < 1) e.addComponent(SlowedComponent.class, new SlowedComponent(pace));
            else e.removeComponent(SlowedComponent.class);
        });
    }

    private void slowFoes(Field field) {
        targets.eachHostile(field.of.owner, field.at, field.of.radius, foe ->
            foe.getComponent(EffectsComponent.class).ifPresent(effects -> foe.getComponent(StatsComponent.class)
                .ifPresent(stats -> effects.apply(stats, field.of.effect, LINGER))));
    }

    /**
     * Share of its speed {@code shot} flies at when it is at {@code pos}: that of the slowest field it is in whose owner
     * is a foe of its shooter, else 1.
     */
    private float pace(ProjectileComponent shot, Vector3 pos) {
        float pace = 1;
        for (var field : fields)
            if (!HitResolver.allied(field.of.owner, shot.shooter)
                && Vector2.dst(pos.x, pos.y, field.at.x, field.at.y) <= field.of.radius)
                pace = Math.min(pace, field.of.pace);
        return pace;
    }

    private record Field(SlowFieldComponent of, Vector3 at) {
    }
}
