package io.github.asdru22.fridium.systems.input;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.Movement;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: acts on each hero's {@link PlayerInputComponent}. Movement and jumping go through
 * {@link Movement#steer}, at the {@link WasdMovementComponent} speed; the aim point sets the {@link AimComponent}; an attack
 * press swings or shoots this tick if the cooldown is over, and is dropped otherwise; a finished combo casts the bound
 * ability if its cooldown in the {@link CooldownsComponent} is over and the {@link ManaComponent} pays for it, then
 * starts that cooldown ({@link Combat#cooldown(Entity, float)}), and reports the result to the player; each cast is
 * told to the {@link Listener} by the hero's connection id.
 * Dying heroes ignore their input. Add it first.
 */
public final class PlayerInputSystem implements GameSystem {
    /**
     * Casts found this tick, made after iterating because casting may spawn entities.
     */
    private final List<Cast> casts = new ArrayList<>();
    private final Level level;
    private final Listener listener;

    /**
     * Tells nobody of casts.
     */
    public PlayerInputSystem(Level level) {
        this(level, (connection, mana) -> {
        });
    }

    public PlayerInputSystem(Level level, Listener listener) {
        this.level = level;
        this.listener = listener;
    }

    /**
     * Queues the result of a combo for the hero's player, who words it.
     */
    private static void result(Entity hero, Ability ability, Protocol.CastResult.Outcome outcome) {
        hero.getComponent(PlayerInputComponent.class).ifPresent(in -> in.report(ability.id(), false, outcome));
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(PlayerInputComponent.class, (e, in) -> {
            if (!e.hasComponent(DyingComponent.class)) act(e, in);
            in.jumps = 0;
            in.attacks = 0;
            in.combos.clear();
        });

        for (var c : casts) {
            var aim = c.caster.getComponent(AimComponent.class);
            if (aim.isEmpty()) continue;
            Log.info("Ability", c.ability.id());
            c.ability.cast(world, c.caster, aim.get().target);
            if (c.ability.cooldown() > 0) c.caster.getOrAdd(CooldownsComponent.class, CooldownsComponent::new).cooldowns
                .start(c.ability.id(), Combat.cooldown(c.caster, c.ability.cooldown()));
            result(c.caster, c.ability, Protocol.CastResult.Outcome.CAST);
            c.caster.getComponent(ClientConnectionComponent.class)
                .ifPresent(conn -> listener.cast(conn.connectionId(), c.ability.manaCost()));
        }
        casts.clear();
    }

    private void act(Entity e, PlayerInputComponent in) {
        var vel = e.getComponent(VelocityComponent.class);
        var t = e.getComponent(TransformComponent.class);
        if (vel.isPresent() && t.isPresent()) {
            Movement.steer(level, t.get().pos, vel.get().v, in.move.x, in.move.y, in.jumps > 0, Movement.Params.of(e));
        }

        e.getComponent(AimComponent.class).ifPresent(aim -> {
            aim.target.set(in.aim);
            t.ifPresent(tr -> aim.pointAt(tr.pos));
        });

        boolean attack = in.attacks > 0;
        e.getComponent(MeleeAttackComponent.class).ifPresent(m -> m.clock.pressed = attack);
        e.getComponent(RangedAttackComponent.class).ifPresent(r -> r.clock.pressed = attack);

        var abilities = e.getComponent(AbilitiesComponent.class);
        for (var combo : in.combos) {
            var ability = abilities.map(a -> a.get(combo)).orElse(null);
            if (ability == null) continue;
            boolean ready = e.getComponent(CooldownsComponent.class)
                .map(c -> c.cooldowns.ready(ability.id())).orElse(true);
            // A second combo in the same tick would find the cooldown not started yet.
            if (!ready || ability.cooldown() > 0 && casts.stream().anyMatch(c -> c.caster == e && c.ability == ability)) {
                result(e, ability, Protocol.CastResult.Outcome.ON_COOLDOWN);
                continue;
            }
            var mana = e.getComponent(ManaComponent.class);
            if (mana.isEmpty() || !mana.get().spend(ability.manaCost())) {
                result(e, ability, Protocol.CastResult.Outcome.NO_MANA);
                continue;
            }
            casts.add(new Cast(e, ability));
        }
    }

    private record Cast(Entity caster, Ability ability) {
    }

    @FunctionalInterface
    public interface Listener {
        /**
         * The hero of {@code connectionId} cast an ability, paying {@code mana}.
         */
        void cast(int connectionId, double mana);
    }
}
