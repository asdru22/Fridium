package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * How a living hero's body was when it left a level or the game was saved: health, mana, cooldowns and timed effects.
 * The hero's next body starts from it, so neither a door nor leaving the game heals. No time passes in between. Ids
 * only, plain fields for the JSON reader.
 */
public final class VitalsData {
    public double health, mana;
    public Timer[] cooldowns = new Timer[0];
    public Timer[] effects = new Timer[0];

    /**
     * The vitals of {@code hero} now, or null if it is dead: a hero that comes back from death starts full.
     */
    public static VitalsData of(Entity hero) {
        var health = hero.getComponent(HealthComponent.class);
        if (health.isEmpty() || health.get().isDead()) return null;
        var data = new VitalsData();
        data.health = health.get().current();
        hero.getComponent(ManaComponent.class).ifPresent(m -> data.mana = m.current());
        hero.getComponent(CooldownsComponent.class).map(c -> c.cooldowns).ifPresent(c ->
            data.cooldowns = c.running().stream().map(id -> new Timer(id, c.left(id), c.total(id), 1))
                .toArray(Timer[]::new));
        hero.getComponent(EffectsComponent.class).ifPresent(fx ->
            data.effects = fx.active().stream().map(a -> new Timer(a.def.id(), a.remaining(), a.duration(), a.power()))
                .toArray(Timer[]::new));
        return data;
    }

    /**
     * Gives them to {@code hero}, a body just spawned. Health and mana stay within its maxima.
     */
    public void applyTo(Entity hero) {
        hero.getComponent(EffectsComponent.class).ifPresent(fx -> hero.getComponent(StatsComponent.class)
            .ifPresent(stats -> {
                for (var e : effects) fx.resume(stats, Effects.get(e.id), e.left, e.total, e.power);
            }));
        hero.getComponent(HealthComponent.class).ifPresent(h -> h.set(health));
        hero.getComponent(ManaComponent.class).ifPresent(m -> m.set(mana));
        hero.getComponent(CooldownsComponent.class).ifPresent(c -> {
            for (var t : cooldowns) c.cooldowns.set(t.id, t.left, t.total);
        });
    }

    /**
     * Checks vitals read from a save, so a bad one is refused before the game starts.
     *
     * @throws IllegalArgumentException for an effect that does not exist or has no power, or a hero with no health
     */
    public VitalsData checked() {
        if (!(health > 0)) throw new IllegalArgumentException("Save has a living hero with " + health + " health");
        for (var e : effects) {
            Effects.get(e.id);
            if (!(e.power > 0)) throw new IllegalArgumentException("Save has " + e.id + " at a power of " + e.power);
        }
        return this;
    }

    /**
     * Something that runs out: {@link #left} seconds of {@link #total}.
     */
    public static final class Timer {
        public String id;
        public float left, total;
        /**
         * How strong an effect is ({@link EffectsComponent.Active#power}); always 1 for a cooldown.
         */
        public float power = 1;

        /**
         * For the JSON reader.
         */
        public Timer() {
        }

        Timer(String id, float left, float total, float power) {
            this.id = id;
            this.left = left;
            this.total = total;
            this.power = power;
        }
    }
}
