package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.KeptArrows;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * Held while Rain Shots runs: where each shot of its holder stops, a small rain falls, and all these arrows stay
 * ({@link KeptArrows}).
 *
 * @param share  how many of the arrows of a whole Arrow Rain fall (0.15 for 15%), so what adds to that adds here
 * @param radius tiles around the end of the shot they fall in
 * @param damage flat damage of each, before the caster's stats
 */
public record RainOnShot(double share, float radius, double damage) implements Perk {
    /**
     * Seconds between arrows: more than a foe's invulnerability frames, or only the first of them could hurt it.
     */
    private static final float INTERVAL = 0.16f;

    @Override
    public void onShot(Entity self, ProjectileComponent shot) {
        KeptArrows.keep(self, shot);
        shot.ends.add((world, at) -> drop(world, self, at));
    }

    private void drop(World world, Entity self, Vector3 at) {
        int arrows = arrows(self.getComponent(StatsComponent.class).orElseGet(StatsComponent::new));
        // Without a NetKindComponent: so many circles would hide the ground.
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(at.x, at.y, Level.FLOOR_H))
            .addComponent(ArrowRainComponent.class, new ArrowRainComponent(self, arrows, INTERVAL, 0,
                ArrowRainAbility.hit(self, damage)).keeping())
            .addComponent(AreaComponent.class, new AreaComponent(radius, AreaLook.DANGER));
    }

    private int arrows(StatsComponent stats) {
        return (int) Math.round(ArrowRainAbility.arrows(stats) * share);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("arrows", (double) arrows(stats), "radius", (double) radius,
            "damage", ArrowRainAbility.damage(stats, damage));
    }
}
