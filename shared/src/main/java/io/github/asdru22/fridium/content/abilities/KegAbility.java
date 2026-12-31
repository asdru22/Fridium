package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.PlacingKegsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Powder Keg and Minefield: puts {@code kegs} kegs of powder on the ground at the cursor, at most {@link #range} tiles
 * away, which blow up once an attack of the caster's own strikes them
 * ({@link io.github.asdru22.fridium.components.combat.StruckComponent}) and hurt the foes around.
 * {@link io.github.asdru22.fridium.systems.ability.KegSystem} places and runs them. A hero has one set of them at a time,
 * and more with a {@link KegUpgrade#sets}: a new one takes the place of the oldest, which goes without a blast.
 *
 * @param id      unique, sent over the network
 * @param kegs    how many it puts: a single one at the cursor, several in a ring around it
 * @param damage  flat damage of each blast, before {@link Stat#KEG_POWER} and {@link Stat#ABILITY_DAMAGE}
 * @param reach   tiles each blast reaches, before {@link Stat#KEG_REACH}
 * @param seconds how long they stand if nothing sets them off
 * @param stepped whether a foe that steps on one sets it off too
 */
public record KegAbility(String id, int kegs, double damage, float reach, float seconds, boolean stepped)
    implements Ability {
    /**
     * Farthest from the caster they are put, in tiles, before {@link Stat#KEG_RANGE}.
     */
    public static final float RANGE = 3;
    private static final double COST = 25;
    private static final float COOLDOWN = 8;

    /**
     * Farthest a hero with {@code stats} puts a keg, in tiles.
     */
    public static float range(StatsComponent stats) {
        return RANGE + (float) stats.value(Stat.KEG_RANGE);
    }

    /**
     * How far each blast of a hero with {@code stats} reaches.
     */
    public ReachShape reach(StatsComponent stats) {
        return new Sphere(reach + (float) stats.value(Stat.KEG_REACH));
    }

    /**
     * What each blast of {@code caster} deals.
     */
    public Hit hit(Entity caster) {
        return Combat.abilityHit(caster,
            caster.getComponent(StatsComponent.class).map(s -> damage * s.power(Stat.KEG_POWER)).orElse(damage));
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return COST;
    }

    @Override
    public float cooldown() {
        return COOLDOWN;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("kegs", (double) kegs,
            "damage", stats.abilityDamage(damage * stats.power(Stat.KEG_POWER)),
            "reach", (double) reach(stats).width(),
            "range", (double) range(stats),
            "seconds", (double) seconds);
    }

    /**
     * Only says where: what room there is, the system knows.
     */
    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            float range = caster.getComponent(StatsComponent.class).map(KegAbility::range).orElse(RANGE);
            var from = new Vector2(t.pos.x, t.pos.y);
            caster.addComponent(PlacingKegsComponent.class,
                new PlacingKegsComponent(this, new Vector2(target).sub(from).limit(range).add(from)));
        });
    }

    @Override
    public void forgotten(Entity self) {
        self.removeComponent(PlacingKegsComponent.class);
    }
}
