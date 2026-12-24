package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.BastionComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Blocks every hit on its holder, from any side, and counts what it kept off for the {@code guard} it stands behind.
 */
public record Cover(BastionComponent guard) implements Perk {
    @Override
    public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        return hit.block();
    }

    @Override
    public void onBlock(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
        guard.blocked += blocked.amount();
    }
}
