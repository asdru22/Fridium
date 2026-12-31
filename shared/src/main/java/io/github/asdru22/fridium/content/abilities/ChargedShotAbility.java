package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.HeldWeapon;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.BeamComponent;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;

import java.util.Map;
import java.util.Optional;

/**
 * The Deadeye's Light Beam: casting it only starts a {@link ChargeComponent charge}, and the next attack shoots it, as
 * a bolt that deals from {@link LightBeamAbility#DAMAGE} at once to {@link #FULL_DAMAGE} after {@link #SECONDS}. Until
 * then its hero is {@link Effects#CHARGING}, and may cast anything else. A {@link BeamUpgrade} can make something else of the
 * charge as it begins, as {@link io.github.asdru22.fridium.combat.upgrades.EternalLight} does.
 * {@link io.github.asdru22.fridium.systems.ability.ChargeSystem} runs the charge and calls {@link #release}.
 */
public final class ChargedShotAbility implements Ability {
    /**
     * Seconds until it is full.
     */
    public static final float SECONDS = 1.2f;
    /**
     * Flat damage of a full one, grown as {@link LightBeamAbility#damage}.
     */
    public static final double FULL_DAMAGE = 80;

    /**
     * Flat damage of a bolt shot from {@code charge}.
     */
    static double damage(ChargeComponent charge) {
        return LightBeamAbility.DAMAGE + (FULL_DAMAGE - LightBeamAbility.DAMAGE) * charge.full + charge.extra;
    }

    /**
     * What {@code charge} of {@code hero} deals by now.
     */
    public static Hit hit(Entity hero, ChargeComponent charge) {
        var hit = LightBeamAbility.hit(hero, damage(charge));
        for (var upgrade : BeamUpgrade.of(hero)) hit = upgrade.charged(hero, hit);
        return hit;
    }

    /**
     * {@code charge} of {@code hero} goes on for {@code delta} seconds: it fills, and once it is full, the hero's
     * {@link BeamUpgrade}s decide what it does. Tells {@code record} of the mana that takes. False if it is lost.
     */
    public static boolean grow(Entity hero, ChargeComponent charge, float delta, CombatRecord record) {
        if (charge.full < 1) {
            charge.full = Math.min(1, charge.full + delta / SECONDS);
            return true;
        }
        charge.past += delta;
        for (var upgrade : BeamUpgrade.of(hero)) if (!upgrade.pastFull(hero, charge, delta, record)) return false;
        return true;
    }

    /**
     * {@code hero} lets go of {@code charge}, which it no longer has: shoots the bolt where it aims. Call outside
     * {@link World} iteration.
     */
    public static void release(World world, Entity hero, ChargeComponent charge) {
        var bolt = hit(hero, charge);
        hero.getComponent(AimComponent.class).ifPresent(aim ->
            LightBeamAbility.shoot(world, hero, aim.dir, bolt, 1 + charge.full + charge.over));
    }

    /**
     * Shoots nothing. What {@link Effects#CHARGING} does ends with it.
     */
    @Override
    public void forgotten(Entity self) {
        self.removeComponent(ChargeComponent.class);
        self.removeComponent(BeamComponent.class);
    }

    @Override
    public String id() {
        return "charged_shot";
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return LightBeamAbility.COST;
    }

    @Override
    public double price(Entity caster) {
        return LightBeamAbility.upgraded(caster, Ability.super.price(caster));
    }

    @Override
    public float cooldown() {
        return LightBeamAbility.COOLDOWN;
    }

    /**
     * Not while it holds one, charging or shooting.
     */
    @Override
    public Optional<Outcome> refuse(World world, Entity caster, Vector3 target) {
        return caster.hasComponent(ChargeComponent.class) || caster.hasComponent(BeamComponent.class)
            ? Optional.of(Outcome.ON_COOLDOWN) : Optional.empty();
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("least", LightBeamAbility.damage(stats, LightBeamAbility.DAMAGE),
            "damage", LightBeamAbility.damage(stats, FULL_DAMAGE),
            "seconds", (double) SECONDS,
            "slower", -DescriptionArgs.of(Effects.CHARGING.stats()).args(stats).get("move_speed"),
            "range", (double) LightBeamAbility.range(stats),
            "pierce", (double) Projectiles.LIGHT_BEAM.pierce());
    }

    @Override
    public void cast(World world, Entity caster, Vector3 target) {
        for (var upgrade : BeamUpgrade.of(caster)) upgrade.cast(caster);
        var charge = new ChargeComponent(HeldWeapon.of(caster));
        for (var upgrade : BeamUpgrade.of(caster)) if (upgrade.began(caster, charge)) return;
        caster.addComponent(ChargeComponent.class, charge);
    }
}
