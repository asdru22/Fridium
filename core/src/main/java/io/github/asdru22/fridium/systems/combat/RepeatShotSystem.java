package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.combat.spawn.WeaponShot;
import io.github.asdru22.fridium.components.combat.RepeatShotsComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Shoots what {@link RepeatShotsComponent} holds once its time has come: from where the first shot started and just as
 * fast, wherever its shooter is by now, so it goes everywhere the first one did. Add it before {@link ShootInputSystem},
 * which leaves them there, so the tick of the attack does not count.
 */
public final class RepeatShotSystem implements GameSystem {
    /**
     * Shots to spawn after iterating, because spawning while iterating would change the entity list.
     */
    private final List<WeaponShot> due = new ArrayList<>();

    @Override
    public void update(World world, float delta) {
        world.eachEntity(RepeatShotsComponent.class, (shooter, shots) -> {
            if (TimeStop.stopped(shooter) || !Combat.alive(shooter)) return;
            shots.pending.removeIf(next -> {
                if (--next.ticks > 0) return false;
                due.add(next.shot);
                return true;
            });
        });
        for (var shot : due) shot.flyAgain(world);
        due.clear();
    }
}
