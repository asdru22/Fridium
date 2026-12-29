package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.GridPoint2;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.PillarBoundComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.Pillars;

import java.util.List;

/**
 * Server side: gives each {@link PillarBoundComponent} mob the effect of the pillars that stand now, and takes the other
 * away. Nothing remembers which it was, so it is right after a reload and in a kept match. Add it before
 * {@link EffectRuleSystem}, so the effect works in the same tick.
 */
public final class PillarBoundSystem implements GameSystem {
    /**
     * Seconds the effect lasts when it is not renewed; long enough never to run out between two ticks.
     */
    private static final float RENEWED = 1;

    private final Level level;
    /**
     * Where pillars stood when the match began: none appears later, so only these are looked at again.
     */
    private final List<GridPoint2> pillars;

    public PillarBoundSystem(Level level) {
        this.level = level;
        pillars = Pillars.standing(level);
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(PillarBoundComponent.class, EffectsComponent.class, (mob, bound, effects) ->
            mob.getComponent(StatsComponent.class).ifPresent(stats -> {
                boolean stand = pillars.stream().anyMatch(at -> Pillars.stands(level, at.x, at.y));
                effects.end(stats, stand ? bound.fallen() : bound.standing());
                effects.apply(stats, stand ? bound.standing() : bound.fallen(), RENEWED);
            }));
    }
}
