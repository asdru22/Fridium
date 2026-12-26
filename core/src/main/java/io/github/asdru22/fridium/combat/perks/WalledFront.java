package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.SpearWallComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * While its holder is linked to another ({@link SpearWallComponent}), hits from the half circle it faces do only
 * {@code taken} of their damage. Hits from behind, and those from no side, such as thorns, do all of it.
 */
public record WalledFront(double taken) implements Perk {
    /**
     * Degrees of the front.
     */
    private static final double FRONT = 180;

    @Override
    public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        boolean linked = self.getComponent(SpearWallComponent.class).map(w -> !w.linked.isEmpty()).orElse(false);
        boolean front = linked && self.getComponent(FacingComponent.class).map(f -> f.direction)
            .map(d -> HitArc.covers(new Vector2(d.worldF, d.worldG), FRONT, away)).orElse(false);
        return front ? hit.scaled(taken) : hit;
    }
}
