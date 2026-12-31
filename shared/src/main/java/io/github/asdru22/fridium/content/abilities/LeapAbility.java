package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.dashes.Landing;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.LeapChainComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Intercept, the Vanguard's Dash: leaps to the ally or foe nearest the cursor, stopping {@link #SHORT} tiles before
 * them, or onto the cursor if nobody it can reach is within {@link #AIM_RADIUS} tiles of it. At most {@link #RANGE}
 * tiles. It passes over foes, walls stop it, and it hits every foe around where it lands ({@link Landing}). It is a dash
 * ({@link DashComponent}) with a push upward at the start, so the client predicts it like any other. A free leap of the
 * caster's {@link LeapChainComponent} costs nothing. Cannot be cast before the last one landed.
 */
public final class LeapAbility implements Ability {
    /**
     * Farthest the leap goes, in tiles.
     */
    public static final float RANGE = 5;
    /**
     * Farthest whom it leaps to can be from the cursor, in tiles.
     */
    public static final float AIM_RADIUS = 1.5f;
    private static final ReachShape AIM = new Sphere(AIM_RADIUS);
    /**
     * Tiles that whom it leaps to may stand higher than the caster: a leap gets up to nobody above that.
     */
    private static final float HIGHER = Collision.STEP_UP;
    /**
     * How far from whom it leaps to it lands, in tiles, so it does not land on top of them.
     */
    public static final float SHORT = 0.6f;
    /**
     * Seconds in the air, near or far, so that every leap has the same arc. Its top must stay under half a block: from
     * there a falling hero climbs {@link io.github.asdru22.fridium.physics.Collision#STEP_UP} more, and a leap must not
     * get over a wall one block high.
     */
    public static final float SECONDS = 0.35f;
    /**
     * Tiles per second upward at the start: back on level ground just as the leap ends.
     */
    private static final float RISE = GravityComponent.ACTOR * SECONDS / 2;
    private static final Impact IMPACT = new Impact(15, HitArea.blow(new Sphere(1)));

    @Override
    public String id() {
        return "intercept";
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return DashAbility.cost(stats);
    }

    @Override
    public double price(Entity caster) {
        boolean free = caster.getComponent(LeapChainComponent.class).map(chain -> chain.free() > 0).orElse(false);
        return free ? 0 : Ability.super.price(caster);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", DashBlow.damage(stats, IMPACT.damage), "range", (double) RANGE,
            "radius", (double) IMPACT.reach.width());
    }

    /**
     * Refused in the middle of a dash: one leap would replace the other, which would then never land.
     */
    @Override
    public Optional<Outcome> refuse(World world, Entity caster, Vector3 target) {
        return caster.hasComponent(DashComponent.class) ? Optional.of(Outcome.ON_COOLDOWN) : Optional.empty();
    }

    @Override
    public void cast(World world, Entity caster, Vector3 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            // Asked before the free leap is used up.
            double paid = price(caster);
            caster.getOrAdd(LeapChainComponent.class, LeapChainComponent::new).leap();

            var reached = nearest(world, caster, t.pos, target).orElse(null);
            var to = reached == null ? target : feet(reached);
            var way = new Vector2(to.x - t.pos.x, to.y - t.pos.y);
            float distance = reached == null ? Math.min(way.len(), RANGE) : Math.max(0, way.len() - SHORT);
            // Onto its own feet, it leaps on the spot.
            if (way.isZero(1e-3f))
                way.set(caster.getComponent(AimComponent.class).map(aim -> aim.dir).orElse(Vector2.X));
            way.nor();

            var impact = IMPACT;
            for (var upgrade : DashUpgrade.of(caster)) impact = upgrade.landing(impact);
            var landing = new Landing(DashBlow.of(caster, impact.damage), impact.reach, reached);
            caster.addComponent(DashComponent.class,
                new DashComponent(way, distance / SECONDS, SECONDS, landing, paid));
            caster.getComponent(VelocityComponent.class).ifPresent(v -> v.v.z = RISE);
            caster.getComponent(FacingComponent.class).ifPresent(f -> f.faceWorld(way));
        });
    }

    /**
     * The free leaps its upgrades gave are lost too.
     */
    @Override
    public void forgotten(Entity self) {
        DashAbility.stop(self);
        self.removeComponent(LeapChainComponent.class);
    }

    /**
     * The living ally or foe nearest {@code cursor} that a leap of {@code caster}, standing at {@code from}, can reach.
     * Hidden foes are left out.
     */
    private static Optional<Entity> nearest(World world, Entity caster, Vector3 from, Vector3 cursor) {
        var targets = new Targeting();
        targets.refresh(world);
        List<Entity> near = new ArrayList<>();
        targets.eachAlly(caster, cursor, AIM, near::add);
        targets.eachHostile(caster, cursor, AIM, near::add);
        var middle = HitboxComponent.middle(caster, from);
        return near.stream().filter(e -> e != caster && feet(e).z - from.z <= HIGHER
            && Targeting.gap(e, middle).length() <= RANGE).min(Targeting.nearestTo(cursor));
    }

    private static Vector3 feet(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    /**
     * How a leap lands.
     *
     * @param damage flat damage to each foe hit, before {@link Stat#DASH_POWER} and {@link Stat#ABILITY_DAMAGE}
     * @param reach  how far around the landing it reaches
     */
    public record Impact(double damage, HitArea reach) {
    }
}
