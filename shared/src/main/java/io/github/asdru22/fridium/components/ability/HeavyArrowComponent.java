package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Where a Heavy Arrow ({@link io.github.asdru22.fridium.content.abilities.HeavyArrowAbility}) is about to land: in the
 * middle of the circle its entity shows ({@link AreaComponent}). {@link io.github.asdru22.fridium.systems.ability.HeavyArrowSystem}
 * lands it and despawns the entity. Server side.
 */
public final class HeavyArrowComponent implements Component {
    public final Entity shooter;
    /**
     * What it deals to the foes it lands on, how far around where it lands those are, and how many tiles it pushes them.
     */
    public final Hit hit;
    public final HitArea reach;
    public final float knockback;
    /**
     * Whether players see it fall already: from the first tick on, once its floor is known.
     */
    public boolean falls;
    /**
     * Seconds until it lands.
     */
    public float left;

    public HeavyArrowComponent(Entity shooter, Hit hit, HitArea reach, float knockback, float seconds) {
        this.shooter = shooter;
        this.hit = hit;
        this.reach = reach;
        this.knockback = knockback;
        this.left = seconds;
    }
}
