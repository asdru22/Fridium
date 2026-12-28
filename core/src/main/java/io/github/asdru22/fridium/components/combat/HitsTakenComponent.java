package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.OptionalInt;

/**
 * Server side: hits that landed on the entity this tick. {@link io.github.asdru22.fridium.combat.HitResolver#land} adds them;
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem} sends each to clients, which show its feedback, and clears them.
 */
public final class HitsTakenComponent implements Component {
    public final Array<Taken> hits = new Array<>();

    /**
     * Keeps {@code hit}, dealt by {@code attacker}, which may be null.
     */
    public void add(Entity attacker, Hit hit) {
        hits.add(new Taken(hit, Credit.ownerOf(attacker)));
    }

    /**
     * A hit, and the connection id of the player it counts for ({@link Credit}); empty for a mob's.
     */
    public record Taken(Hit hit, OptionalInt dealer) {
    }
}
