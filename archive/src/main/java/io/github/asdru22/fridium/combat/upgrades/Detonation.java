package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.spawn.AreaFlash;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * An Electric Field explodes when its time is up: every foe in the circle around its middle that reaches its corners, at
 * least {@code radius} tiles, takes {@code damage}, and the share {@code more} on top (0.2 for 20%) for each foe that was
 * in the field, up to {@code most} of them.
 */
public record Detonation(double damage, double more, int most, float radius) implements WireUpgrade {
    /**
     * Bright blue, filled: where electricity bursts. In the game it was {@code AreaLook.SHOCK}.
     */
    private static final AreaLook SHOCK = new AreaLook(0x9FE8FFFF, 0x4DB8FF90, true);
    /**
     * Seconds the circle it reached shows.
     */
    private static final float FLASH = 0.4f;

    @Override
    public void ended(World world, HitResolver hits, WireComponent wire) {
        if (!wire.closed) return;
        float reach = radius;
        for (var corner : wire.corners) reach = Math.max(reach, Vector2.dst(corner.x, corner.y, wire.middle.x, wire.middle.y));
        AreaFlash.spawn(world, wire.middle, reach, SHOCK, FLASH);
        burst(world, hits, wire, HitArea.blow(new Sphere(reach)));
    }

    private void burst(World world, HitResolver hits, WireComponent wire, HitArea reach) {
        // As high as the middle of someone standing there.
        var over = Hitbox.ACTOR.middle(wire.middle);
        var hit = TripwireAbility.hit(wire.owner, damage * (1 + more * Math.min(most, wire.caught.size())));
        float push = Combat.stat(wire.owner, Stat.KNOCKBACK);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            // The field may have hurt it this very moment, which must not save it from this.
            if (!hits.canFollowUp(wire.owner, foe) || !reach.reaches(hits, wire.middle, over, foe, t.pos)) return;
            hits.followUp(wire.owner, foe, hit, away(wire.middle, t.pos), push);
        });
    }

    private static Vector2 away(Vector3 middle, Vector3 pos) {
        return new Vector2(pos.x - middle.x, pos.y - middle.y).nor();
    }

    /**
     * What it deals before any foe counts, and how much {@code more} each does, in percent, up to {@code most} foes.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", TripwireAbility.damage(stats, damage), "more", more * 100, "most", (double) most);
    }
}
