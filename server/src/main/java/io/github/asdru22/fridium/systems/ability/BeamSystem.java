package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.AttackClock;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.ManaDrain;
import io.github.asdru22.fridium.combat.StruckThings;
import io.github.asdru22.fridium.components.ability.BeamComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.content.abilities.ChargedShotAbility;
import io.github.asdru22.fridium.content.abilities.LightBeamAbility;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: shines each {@link BeamComponent}: turns it toward its hero's aim, no faster than it may, lets it grow, takes
 * its mana, and hurts the foes in it every so often, which also strikes its hero's own things ({@link StruckThings}). Its hits neither grant invulnerability frames nor meet any, so they shield
 * no foe from other attacks. It ends as its hero clicks to attack, which makes no attack, without the mana, with a
 * change of weapon or with its hero's death; one through a door has a new body, which never had it. Add it after what
 * moves the hero and before anything that attacks.
 */
public final class BeamSystem implements GameSystem {
    private final Level level;
    private final HitResolver hits;

    public BeamSystem(Level level, HitResolver hits) {
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(BeamComponent.class, TransformComponent.class, (hero, beam, t) -> {
            if (goesOn(hero, beam, delta)) shine(world, hero, beam, t, delta);
            else hero.removeComponent(BeamComponent.class);
        });
    }

    private boolean goesOn(Entity hero, BeamComponent beam, float delta) {
        return Combat.alive(hero) && beam.charge.weapon.still(hero)
            // Not in the tick it was cast: that click came before it, and is an attack.
            && !(beam.time > 0 && Combat.clock(hero).map(AttackClock::take).orElse(false))
            && ManaDrain.holds(hero, beam.time)
            && ManaDrain.take(hero, beam.kind.mana() * delta, hits.record())
            && ChargedShotAbility.grow(hero, beam.charge, delta, hits.record());
    }

    private void shine(World world, Entity hero, BeamComponent beam, TransformComponent t, float delta) {
        var aim = hero.getComponent(AimComponent.class);
        aim.ifPresent(a -> turn(beam.dir, a.dir, beam.kind.turn() * delta));
        float range = LightBeamAbility.range(hero);
        // Level on flat ground, but toward a target higher or lower than the hero: at one tile a second, the speed up is
        // the rise each tile.
        float slope = aim.map(a -> Launch.rise(t.pos, a, 1, range, 0, 0)).orElse(0f);
        var path = BeamPath.of(level, Launch.start(t.pos, beam.dir), beam.dir, slope, range - Launch.AHEAD);
        beam.end = path.to();
        beam.wait -= delta;
        if (beam.wait <= 0) {
            beam.wait += beam.kind.every();
            hurt(world, hero, beam, path);
        }
        beam.time += delta;
    }

    private void hurt(World world, Entity hero, BeamComponent beam, BeamPath path) {
        var hit = ChargedShotAbility.hit(hero, beam.charge).scaled(beam.kind.share());
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, at) -> {
            if (!hits.canFollowUp(hero, foe) || !path.touches(at.pos, HitboxComponent.of(foe))) return;
            if (hits.followUp(hero, foe, hit, beam.dir, 0) != Hit.Result.LANDED) return;
            for (var upgrade : BeamUpgrade.of(hero)) upgrade.struck(hero, foe);
        });
        StruckThings.strike(world, hits, hero, path.struck());
    }

    /**
     * Turns {@code dir} toward {@code aim}, both unit vectors, the shorter way, by at most {@code most} degrees.
     */
    static void turn(Vector2 dir, Vector2 aim, float most) {
        float left = MathUtils.atan2(dir.crs(aim), dir.dot(aim)) * MathUtils.radiansToDegrees;
        // Set and not turned at the end, so it never drifts off the aim it caught up with.
        if (Math.abs(left) <= most) dir.set(aim);
        else dir.rotateDeg(Math.copySign(most, left)).nor();
    }
}
