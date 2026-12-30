package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: a thing without health that the attacks of its owner strike, as they do a foe: its projectiles, which stop
 * at it unless they pierce, its beam and its heavy arrow. Those of anyone else pass, also of the owner's pets and totems.
 * Whoever put it there looks at {@link #struck} and does what comes of it.
 */
public final class StruckComponent implements Component {
    public final Entity owner;
    /**
     * Whether it was struck: from then on it is in the way of nothing.
     */
    public boolean struck;

    public StruckComponent(Entity owner) {
        this.owner = owner;
    }

    /**
     * Whether an attack of {@code attacker} strikes it now.
     */
    public boolean by(Entity attacker) {
        return !struck && attacker == owner;
    }
}
