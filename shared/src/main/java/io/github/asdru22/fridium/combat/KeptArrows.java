package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: the arrows shot and dropped while Rain Shots runs. They stay far longer than others where they land, for
 * what the skills of their hero do with them ({@link RainUpgrade}).
 * {@link io.github.asdru22.fridium.systems.combat.KeptArrowSystem} runs those that landed.
 */
public final class KeptArrows {
    /**
     * Seconds such an arrow stays in the ground, or all those in a foe after the last one hit it.
     */
    public static final float SECONDS = 10;

    private KeptArrows() {
    }

    /**
     * Makes {@code arrow}, still in flight, one of {@code self}'s that stay. Nothing for a projectile that never sticks
     * anywhere, such as a ray of light.
     */
    public static void keep(Entity self, ProjectileComponent arrow) {
        if (!arrow.type.sticks()) return;
        arrow.kept = true;
        arrow.stays = SECONDS;
        for (var upgrade : RainUpgrade.of(self)) arrow.strikes.add(foe -> upgrade.stuck(self, foe));
    }
}
