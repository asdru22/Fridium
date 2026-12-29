package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.spawn.WeaponShot;
import io.github.asdru22.fridium.components.control.ControlComponent;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: the shots still to come of attacks made again ({@link io.github.asdru22.fridium.combat.AttackBoost}), which
 * {@link io.github.asdru22.fridium.systems.combat.RepeatShotSystem} shoots. They go with their shooter when it dies or
 * leaves.
 */
public final class RepeatShotsComponent implements ControlComponent {
    public final List<Pending> pending = new ArrayList<>();

    public static final class Pending {
        public final WeaponShot shot;
        /**
         * Ticks until it is shot.
         */
        public int ticks;

        public Pending(WeaponShot shot, int ticks) {
            this.shot = shot;
            this.ticks = ticks;
        }
    }
}
