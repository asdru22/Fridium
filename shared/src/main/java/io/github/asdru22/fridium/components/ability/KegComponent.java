package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.KegCast;
import io.github.asdru22.fridium.combat.KegChain;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.List;

/**
 * Server side: a keg of powder of a {@link io.github.asdru22.fridium.content.abilities.KegAbility}, on an entity of its
 * own with a {@link io.github.asdru22.fridium.components.physics.TransformComponent}.
 * {@link io.github.asdru22.fridium.systems.ability.KegSystem} runs it. It has neither health nor a team, so foes, totems
 * and other heroes pass it by; its owner strikes it through its
 * {@link io.github.asdru22.fridium.components.combat.StruckComponent}.
 */
public final class KegComponent implements Component {
    public final Entity owner;
    /**
     * What its blast deals, before its {@link #upgrades} change it.
     */
    public final Hit hit;
    /**
     * How far its blast reaches, walls or not, and within which it sets off others, always through walls, before its {@link #upgrades} change it.
     */
    public final HitArea reach;
    /**
     * Whether a foe that steps on it sets it off.
     */
    public final boolean stepped;
    /**
     * The cast it was placed with, the same object for all of its kegs.
     */
    public final KegCast cast;
    /**
     * What its owner's skills added as it was placed.
     */
    public final List<KegUpgrade> upgrades;
    /**
     * Seconds until it goes without a blast.
     */
    public float left;
    /**
     * Seconds it has stood.
     */
    public float age;
    /**
     * The chain it waits in for its turn to blow up; null while nothing set it off.
     */
    public KegChain chain;
    /**
     * It blew up, or its time was up, and it is about to be gone.
     */
    public boolean spent;

    public KegComponent(Entity owner, Hit hit, HitArea reach, boolean stepped, float seconds, KegCast cast,
                        List<KegUpgrade> upgrades) {
        this.owner = owner;
        this.hit = hit;
        this.reach = reach;
        this.stepped = stepped;
        this.left = seconds;
        this.cast = cast;
        this.upgrades = upgrades;
    }

    /**
     * Whether it stands there with nothing to set it off yet.
     */
    public boolean waiting() {
        return chain == null && !spent;
    }
}
