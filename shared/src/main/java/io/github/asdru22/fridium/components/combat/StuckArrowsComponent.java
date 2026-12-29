package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: the arrows stuck in a foe, those of each hero apart.
 * {@link io.github.asdru22.fridium.systems.combat.KeptArrowSystem} counts their time and shows them.
 */
public final class StuckArrowsComponent implements Component {
    public final List<Bunch> bunches = new ArrayList<>();

    /**
     * One more arrow of {@code hero}, whose arrows here all stay {@code seconds} from now.
     *
     * @return those of the hero, this one among them
     */
    public Bunch add(Entity hero, float seconds) {
        var bunch = bunches.stream().filter(b -> Credit.sameHero(b.by, hero)).findFirst().orElse(null);
        if (bunch == null) bunches.add(bunch = new Bunch(hero));
        bunch.count++;
        bunch.left = seconds;
        return bunch;
    }

    /**
     * Pulls out the arrows of {@code hero}.
     *
     * @return how many there were
     */
    public int take(Entity hero) {
        int taken = 0;
        for (var it = bunches.iterator(); it.hasNext(); ) {
            var bunch = it.next();
            if (!Credit.sameHero(bunch.by, hero)) continue;
            taken += bunch.count;
            it.remove();
        }
        return taken;
    }

    /**
     * The arrows of one hero.
     */
    public static final class Bunch {
        public final Entity by;
        public int count;
        /**
         * Seconds until they fall out.
         */
        public float left;
        /**
         * They burst as soon as this tick's hits are over.
         */
        public boolean bursting;

        private Bunch(Entity by) {
            this.by = by;
        }
    }
}
