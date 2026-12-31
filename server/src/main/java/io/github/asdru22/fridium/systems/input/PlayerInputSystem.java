package io.github.asdru22.fridium.systems.input;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.AirJumps;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Movement;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Server side: acts on each hero's {@link PlayerInputComponent}. Movement and jumping go through
 * {@link Movement#steer}, at the {@link WasdMovementComponent} speed; the aim point sets the {@link AimComponent}; an attack
 * press swings or shoots this tick if the cooldown is over, and is dropped otherwise; a finished combo casts the bound
 * ability if its cooldown in the {@link CooldownsComponent} is over, it does not {@link Ability#refuse refuse}, and the
 * {@link ManaComponent} pays its {@link Ability#price}, then starts that cooldown
 * ({@link Combat#cooldown(Entity, float)}), and reports the result to the player; each cast is told to
 * the {@link Listener} by the hero's connection id, with the mana it paid, and answered by the hero's perks
 * ({@link io.github.asdru22.fridium.combat.Perk#onCast}).
 * Dying heroes ignore their input. Add it first.
 */
public final class PlayerInputSystem implements GameSystem {
    /**
     * Casts asked for this tick, decided and made one by one after iterating: casting may spawn entities, and may change
     * the price or cooldown of the next.
     */
    private final List<Cast> casts = new ArrayList<>();
    private final Level level;
    /**
     * For the perks that answer a cast.
     */
    private final HitResolver hits;
    private final Listener listener;

    /**
     * Tells nobody of casts.
     */
    public PlayerInputSystem(Level level) {
        this(level, (connection, mana) -> {
        });
    }

    /**
     * One whose casters' perks heal and hit for no statistics.
     */
    public PlayerInputSystem(Level level, Listener listener) {
        this(level, new HitResolver(new SplittableRandom(0)), listener);
    }

    public PlayerInputSystem(Level level, HitResolver hits, Listener listener) {
        this.level = level;
        this.hits = hits;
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

        for (var c : casts) cast(world, c.caster, c.ability);
        casts.clear();
    }

    private void cast(World world, Entity caster, Ability ability) {
        var aim = caster.getComponent(AimComponent.class);
        if (aim.isEmpty()) return;
        var target = aim.get().target;
        if (!caster.getComponent(CooldownsComponent.class).map(c -> c.cooldowns.ready(ability.id())).orElse(true)) {
            result(caster, ability, Protocol.CastResult.Outcome.ON_COOLDOWN);
            return;
        }
        var refusal = ability.refuse(world, caster, target);
        if (refusal.isPresent()) {
            result(caster, ability, refusal.get());
            return;
        }
        double price = ability.price(caster);
        if (price > 0 && !caster.getComponent(ManaComponent.class).map(m -> m.spend(price)).orElse(false)) {
            result(caster, ability, Protocol.CastResult.Outcome.NO_MANA);
            return;
        }
        Log.info("Ability", ability.id());
        ability.cast(world, caster, target);
        if (ability.cooldown() > 0) caster.getOrAdd(CooldownsComponent.class, CooldownsComponent::new).cooldowns
            .start(ability.id(), Combat.cooldown(caster, ability.cooldown()));
        result(caster, ability, Protocol.CastResult.Outcome.CAST);
        caster.getComponent(ClientConnectionComponent.class)
            .ifPresent(conn -> listener.cast(conn.connectionId(), price));
        caster.getComponent(PerksComponent.class).ifPresent(perks ->
            perks.all().forEach(perk -> perk.onCast(hits, world, caster, price)));
    }

    private void act(Entity e, PlayerInputComponent in) {
        var vel = e.getComponent(VelocityComponent.class);
        var t = e.getComponent(TransformComponent.class);
        if (vel.isPresent() && t.isPresent()) {
            var air = e.getComponent(JumpComponent.class).map(jump -> jump.air).orElseGet(AirJumps::new);
            Movement.steer(level, t.get().pos, vel.get().v, in.move.x, in.move.y, in.jumps > 0, air,
                Movers.of(e));
        }

        e.getComponent(AimComponent.class).ifPresent(aim -> {
            aim.target.set(in.aim);
            aim.ground = Collision.highestGround(level, HitboxComponent.of(e), in.aim.x, in.aim.y);
            t.ifPresent(tr -> aim.pointAt(tr.pos));
        });

        boolean attack = in.attacks > 0;
        Combat.clock(e).ifPresent(clock -> {
            clock.pressed = attack;
            clock.press = in.attackSeq;
        });

        var abilities = e.getComponent(AbilitiesComponent.class);
        for (var combo : in.combos) {
            var ability = abilities.map(a -> a.get(combo)).orElse(null);
            if (ability != null) casts.add(new Cast(e, ability));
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
