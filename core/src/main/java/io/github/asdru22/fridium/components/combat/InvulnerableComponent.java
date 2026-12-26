package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * Invulnerability frames: attacks of those it holds {@link #against} skip the entity.
 */
public final class InvulnerableComponent implements Component {
    /**
     * Seconds left against everyone.
     */
    private float remaining;
    /**
     * Seconds left against single attackers; one whose time is up is taken out.
     */
    private final Map<Entity, Float> byAttacker = new HashMap<>();

    /**
     * Protects from everyone.
     */
    public void grant(float seconds) {
        remaining = Math.max(remaining, seconds);
    }

    /**
     * Protects from {@code attacker} alone.
     */
    public void grantAgainst(Entity attacker, float seconds) {
        byAttacker.merge(attacker, seconds, Math::max);
    }

    public void tick(float delta) {
        remaining = Math.max(0, remaining - delta);
        byAttacker.replaceAll((attacker, left) -> left - delta);
        byAttacker.values().removeIf(left -> left <= 0);
    }

    /**
     * Whether {@code attacker} cannot hit the entity now.
     */
    public boolean against(Entity attacker) {
        return remaining > 0 || byAttacker.containsKey(attacker);
    }
}
