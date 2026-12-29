package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Taunts foes: each living one in reach that can get angry ({@link AggroComponent}) goes for the taunter alone, at any
 * range, and hits from anyone else do not turn it. A later taunt, by another taunter too, takes it over. Each taunted
 * foe shows {@link Effects#TAUNTED} while it lasts.
 */
public final class Taunting {
    /**
     * Seconds the circle of the area reached shows on the floor.
     */
    public static final float FLASH_SECONDS = 0.6f;

    private Taunting() {
    }

    /**
     * Taunts onto {@code taunter}, for {@code seconds}, its foes within {@code radius} tiles of {@code where} on the
     * floor, and flashes the area reached for {@link #FLASH_SECONDS}. {@code targets} must be refreshed. Spawns an
     * entity, so call it outside {@link World} iteration.
     */
    public static void taunt(World world, Targeting targets, Entity taunter, Vector3 where, float radius, float seconds) {
        taunt(targets, taunter, where, radius, seconds);
        AreaFlash.spawn(world, where.x, where.y, radius, AreaLook.DANGER, FLASH_SECONDS);
    }

    /**
     * {@link #taunt(World, Targeting, Entity, Vector3, float, float)} without the flash, for a taunter whose reach
     * shows anyway, such as a totem.
     */
    public static void taunt(Targeting targets, Entity taunter, Vector3 where, float radius, float seconds) {
        targets.eachHostile(taunter, where, radius, foe ->
            foe.getComponent(AggroComponent.class).ifPresent(aggro -> {
                aggro.taunt(taunter, seconds);
                foe.getComponent(EffectsComponent.class).ifPresent(fx -> foe.getComponent(StatsComponent.class)
                    .ifPresent(stats -> fx.apply(stats, Effects.TAUNTED, seconds)));
            }));
    }
}
