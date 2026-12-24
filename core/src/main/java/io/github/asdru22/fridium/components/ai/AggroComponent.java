package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: whom a mob is angry with since it was hit, so it chases them however far they stand. Set by
 * {@link io.github.asdru22.fridium.combat.HitResolver#land}; {@link io.github.asdru22.fridium.systems.ai.AggroSystem}
 * counts it down and drops a target that died or left; {@link io.github.asdru22.fridium.systems.ai.ChaseSystem}
 * chases {@link #target} over the nearest foe.
 */
public final class AggroComponent implements Component {
    /**
     * Seconds a hit keeps the mob angry.
     */
    public final float seconds;
    /**
     * Who hit it last, through pets and totems to their owner; null when calm.
     */
    public Entity target;
    /**
     * Seconds of anger left.
     */
    public float left;
    /**
     * Whether {@link #target} taunted it ({@link #taunt}): hits from anyone else leave it alone until it calms.
     */
    public boolean taunted;
    /**
     * How many times it was taunted so far, not counting a taunter renewing its own taunt: each new one shows the taunt
     * mark over it ({@code TauntField}).
     */
    public int taunts;

    public AggroComponent(float seconds) {
        this.seconds = seconds;
    }

    /**
     * Angry with {@code attacker} for {@link #seconds} from now, whoever it was angry with before; ignored while
     * {@link #taunted}.
     */
    public void provoke(Entity attacker) {
        if (taunted) return;
        target = attacker;
        left = seconds;
    }

    /**
     * Angry with {@code taunter} alone for {@code seconds}, whoever it was angry with before, an earlier taunter
     * included; hits from others do not turn it until then.
     */
    public void taunt(Entity taunter, float seconds) {
        if (!taunted || target != taunter) taunts++;
        target = taunter;
        left = seconds;
        taunted = true;
    }

    public void calm() {
        target = null;
        left = 0;
        taunted = false;
    }
}
