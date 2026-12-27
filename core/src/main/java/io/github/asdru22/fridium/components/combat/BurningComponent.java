package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.content.effects.Effects;

/**
 * Server side, on whoever burns: what is left of the fire {@link io.github.asdru22.fridium.combat.perks.Ignite} set, while
 * {@link Effects#BURNING} shows it. {@link io.github.asdru22.fridium.systems.combat.BurnSystem} deals its damage and
 * puts it out. One entity burns once: set alight again it burns as long as from the start, and at no moment for more than the stronger fire.
 */
public final class BurningComponent implements Component {
    /**
     * Seconds a fire lasts, and how many times it hurts, evenly spread over them.
     */
    public static final float SECONDS = 3;
    public static final int TICKS = 6;
    /**
     * Seconds between two of them.
     */
    public static final float PERIOD = SECONDS / TICKS;

    /**
     * The ticks still to come, soonest first, null after the last.
     */
    private final Tick[] coming = new Tick[TICKS];
    /**
     * Seconds until the next one.
     */
    public float next = PERIOD;

    /**
     * {@code caster} sets it alight for {@code total} damage in all. The wait for the next tick goes on, so steady hits
     * neither hurry nor hold up the burning. Ticks of a stronger fire already burning stay as they are, so a weaker one
     * neither quenches it nor makes it last.
     */
    public void light(Entity caster, double total, Hit.Kind kind) {
        var tick = new Tick(caster, total / TICKS, kind);
        for (int i = 0; i < TICKS; i++)
            if (coming[i] == null || coming[i].damage < tick.damage) coming[i] = tick;
    }

    /**
     * Takes the soonest tick out; null once the fire is over.
     */
    public Tick take() {
        var tick = coming[0];
        System.arraycopy(coming, 1, coming, 0, TICKS - 1);
        coming[TICKS - 1] = null;
        return tick;
    }

    public boolean over() {
        return coming[0] == null;
    }

    /**
     * @param caster who set the fire, whose player its damage and a kill count for
     * @param damage before the burning one's defense
     */
    public record Tick(Entity caster, double damage, Hit.Kind kind) {
    }
}
