package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: hits that landed on the entity this tick. {@link io.github.asdru22.fridium.combat.HitResolver#land} adds them;
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem} sends each to clients, which show its feedback, and clears them.
 */
public final class HitsTakenComponent implements Component {
    public final Array<Hit> hits = new Array<>();
}
