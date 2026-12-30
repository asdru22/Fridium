package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.combat.EffectRule.Phase;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * The timed {@link EffectDef effects} an entity has, server side. Their stat changes live in its
 * {@link StatsComponent} while they last; {@link io.github.asdru22.fridium.systems.combat.EffectSystem} ends them.
 * Starts, renewals and ends are kept until {@link #drainChanges}, for their {@link EffectRule}s, which need the world.
 */
public final class EffectsComponent implements Component {
    private final List<Active> active = new ArrayList<>();
    /**
     * Effects started, renewed or ended since the last {@link #drainChanges}, in order.
     */
    private final List<Change> changes = new ArrayList<>();

    /**
     * {@link #apply(StatsComponent, EffectDef, float, float)} at a power of 1: the effect as defined.
     */
    public void apply(StatsComponent stats, EffectDef def, float seconds) {
        apply(stats, def, seconds, 1);
    }

    /**
     * Gives {@code def} to the owner of {@code stats} for {@code seconds}, its stat changes {@code power} times as
     * strong as defined. An effect it already has starts over instead of stacking, at the stronger of the two powers.
     */
    public void apply(StatsComponent stats, EffectDef def, float seconds, float power) {
        if (!(power > 0)) throw new IllegalArgumentException(def.id() + ": power must be positive");
        var a = find(def);
        if (a == null) {
            active.add(new Active(def, seconds, power));
            stats.addEffect(def, power);
            changes.add(new Change(def, Phase.STARTED));
            return;
        }
        a.duration = a.remaining = seconds;
        changes.add(new Change(def, Phase.RENEWED));
        if (power <= a.power) return;
        a.power = power;
        stats.removeEffect(def);
        stats.addEffect(def, power);
    }

    /**
     * Gives {@code def} to the owner of {@code stats} as it was on an earlier body: {@code left} seconds still to run
     * of {@code total}, at {@code power}. Nothing if it has run out.
     */
    public void resume(StatsComponent stats, EffectDef def, float left, float total, float power) {
        if (left <= 0) return;
        apply(stats, def, total, power);
        find(def).remaining = left;
    }

    /**
     * Makes {@code def} last {@code seconds} longer, if the entity has it, but never more than {@code max} seconds in
     * all, counted from when it was last applied. One that already lasts longer than that keeps its time.
     */
    public void extend(EffectDef def, float seconds, float max) {
        var a = find(def);
        if (a == null) return;
        float added = Math.clamp(max - a.duration, 0, seconds);
        a.duration += added;
        a.remaining += added;
    }

    /**
     * Makes {@code def} last at least {@code seconds} from now, if the entity has it. Unlike {@link #apply}, it does not
     * start over for its {@link EffectRule}s.
     */
    public void prolong(EffectDef def, float seconds) {
        var a = find(def);
        if (a != null && a.remaining < seconds) a.duration = a.remaining = seconds;
    }

    /**
     * Ends {@code def} now, if the owner of {@code stats} has it.
     */
    public void end(StatsComponent stats, EffectDef def) {
        if (!active.removeIf(a -> a.def == def)) return;
        stats.removeEffect(def);
        changes.add(new Change(def, Phase.ENDED));
    }

    /**
     * Ends {@code def} on {@code e} now, if it has it.
     */
    public static void end(Entity e, EffectDef def) {
        e.getComponent(EffectsComponent.class).ifPresent(effects -> e.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.end(stats, def)));
    }

    /**
     * The owner of {@code stats} attacked: ends every effect that lasts only until then
     * ({@link EffectDef#endedByAttack}).
     */
    public void attacked(StatsComponent stats) {
        for (var a : List.copyOf(active)) if (a.def.endedByAttack()) end(stats, a.def);
    }

    /**
     * Counts every effect down by {@code delta} seconds and ends the ones that ran out.
     */
    public void tick(StatsComponent stats, float delta) {
        active.removeIf(a -> {
            a.remaining -= delta;
            if (a.remaining > 0) return false;
            stats.removeEffect(a.def);
            changes.add(new Change(a.def, Phase.ENDED));
            return true;
        });
    }

    /**
     * Hands every effect started, renewed or ended since the last call to {@code visit}, oldest first, and forgets them.
     */
    public void drainChanges(BiConsumer<EffectDef, Phase> visit) {
        for (var c : changes) visit.accept(c.def, c.phase);
        changes.clear();
    }

    /**
     * The running effects, in the order they were applied.
     */
    public List<Active> active() {
        return active;
    }

    public boolean has(EffectDef def) {
        return find(def) != null;
    }

    /**
     * How strong {@code def} is now ({@link Active#power}), 0 without it.
     */
    public float power(EffectDef def) {
        var a = find(def);
        return a == null ? 0 : a.power;
    }

    /**
     * Seconds {@code def} still lasts, 0 without it.
     */
    public float left(EffectDef def) {
        var a = find(def);
        return a == null ? 0 : a.remaining;
    }

    /**
     * The running effect of {@code def}, or null.
     */
    private Active find(EffectDef def) {
        for (var a : active) if (a.def == def) return a;
        return null;
    }

    private record Change(EffectDef def, Phase phase) {
    }

    public static final class Active {
        public final EffectDef def;
        /**
         * Seconds it lasts in all, and seconds left.
         */
        private float duration, remaining;
        private float power;

        private Active(EffectDef def, float seconds, float power) {
            this.def = def;
            this.duration = this.remaining = seconds;
            this.power = power;
        }

        /**
         * How strong its stat changes are: 1 as defined, 1.2 for 20% more.
         */
        public float power() {
            return power;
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
