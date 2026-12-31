package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Sight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * As the hook pulls its hero away, {@code arrows} arrows of {@code damage} each fly from where it stood at the nearest
 * foes within {@code reach} tiles that no block hides: one at each, then again from the nearest until all are shot. None
 * without such a foe.
 */
public record PartingShots(int arrows, double damage, float reach) implements HookUpgrade {
    /**
     * Tiles per second along the floor, as of a plain bow.
     */
    private static final float SPEED = 16;
    /**
     * Closest a foe counts as for how steeply it is shot at, in tiles, so one right beside the hero is not shot at
     * straight up or down.
     */
    private static final float MIN_DISTANCE = 1;

    @Override
    public void tookOff(World world, Ground level, Entity self, Vector3 from) {
        var foes = foes(world, level, self, from);
        if (foes.isEmpty()) return;
        for (int i = 0; i < arrows; i++) shoot(world, self, from, foes.get(i % foes.size()).pos);
    }

    /**
     * A foe that can be shot at: where it stands, and tiles from the middle of the hero to its body.
     */
    private record Foe(Vector3 pos, float away) {
    }

    /**
     * The foes that can be shot at, the nearest first.
     */
    private List<Foe> foes(World world, Ground level, Entity self, Vector3 from) {
        var foes = new ArrayList<Foe>();
        var middle = HitboxComponent.middle(self, from);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (foe == self || !Combat.alive(foe) || HitResolver.allied(self, foe)) return;
            float away = HitboxComponent.of(foe).gap(middle, t.pos).length();
            if (away <= reach && Sight.clear(level, middle, t.pos, HitboxComponent.of(foe))) foes.add(new Foe(t.pos, away));
        });
        foes.sort(Comparator.comparingDouble(Foe::away));
        return foes;
    }

    /**
     * Shoots one arrow in an arc that ends as high above the feet of the foe as it started above those of the hero.
     */
    private void shoot(World world, Entity self, Vector3 from, Vector3 foe) {
        var dir = new Vector2(foe.x - from.x, foe.y - from.y).nor();
        if (dir.isZero()) dir.set(1, 0);
        float flight = (Math.max(Vector2.dst(from.x, from.y, foe.x, foe.y), MIN_DISTANCE) - Launch.AHEAD) / SPEED;
        float lift = (foe.z - from.z) / flight + Projectiles.ARROW.gravity() * flight / 2;
        var arrow = ProjectileSpawner.spawn(world, Projectiles.ARROW, self, Launch.start(from, dir),
            new Vector3(dir.x * SPEED, dir.y * SPEED, lift), dir, 0, Combat.abilityHit(self, damage));
        // Its own frames, or of several arrows at one foe only the first would hurt it.
        arrow.getComponent(ProjectileComponent.class).orElseThrow().source = arrow;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("arrows", (double) arrows, "damage", stats.abilityDamage(damage), "reach", (double) reach);
    }
}
