package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Aftermath;
import io.github.asdru22.fridium.ecs.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: what the hits an entity took this tick still do to the foes around it. Perks add to it as hits land;
 * {@link io.github.asdru22.fridium.systems.combat.AftermathSystem} does it and takes this away.
 */
public final class AftermathComponent implements Component {
    public final List<Aftermath> pending = new ArrayList<>();

    public void add(Aftermath aftermath) {
        pending.add(aftermath);
    }
}
