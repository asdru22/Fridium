package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The timed {@link EffectDef effects} an entity has, server side. Their stat changes live in its
 * {@link StatsComponent} while they last; {@link io.github.asdru22.fridium.systems.combat.EffectSystem} ends them.
 */
public final class EffectsComponent implements Component {
    private final List<Active> active = new ArrayList<>();

    /**
     * Gives {@code def} to the owner of {@code stats} for {@code seconds}. An effect it already has starts over
     * instead of stacking.
     */
    public void apply(StatsComponent stats, EffectDef def, float seconds) {
        for (var a : active) {
            if (a.def != def) continue;
            a.duration = a.remaining = seconds;
            return;
        }
        active.add(new Active(def, seconds));
        stats.addEffect(def);
    }

    /**
     * Gives {@code def} to the owner of {@code stats} as it was on an earlier body: {@code left} seconds still to run
     * of {@code total}. Nothing if it has run out.
     */
    public void resume(StatsComponent stats, EffectDef def, float left, float total) {
        if (left <= 0) return;
        apply(stats, def, total);
        for (var a : active) if (a.def == def) a.remaining = left;
    }

    /**
     * Ends {@code def} now, if the owner of {@code stats} has it.
     */
    public void end(StatsComponent stats, EffectDef def) {
        if (active.removeIf(a -> a.def == def)) stats.removeEffect(def);
    }

    /**
     * Counts every effect down by {@code delta} seconds and ends the ones that ran out.
     */
    public void tick(StatsComponent stats, float delta) {
        active.removeIf(a -> {
            a.remaining -= delta;
            if (a.remaining > 0) return false;
            stats.removeEffect(a.def);
            return true;
        });
    }

    /**
     * The running effects, in the order they were applied.
     */
    public List<Active> active() {
        return active;
    }

    public static final class Active {
        public final EffectDef def;
        /**
         * Seconds it lasts in all, and seconds left.
         */
        private float duration, remaining;

        private Active(EffectDef def, float seconds) {
            this.def = def;
            this.duration = this.remaining = seconds;
        }

        /**
         * Seconds it lasts in all.
         */
        public float duration() {
            return duration;
        }

        /**
         * Seconds left.
         */
        public float remaining() {
            return remaining;
        }

        /**
         * How much of it is over: 0 when it starts, 1 when it ends.
         */
        public float progress() {
            return 1 - Math.clamp(remaining / duration, 0f, 1f);
        }
    }
}
