package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.combat.StunnedComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Hits from the half circle its holder faces do only {@code taken} of their damage. Hits from behind, and those from no
 * side, such as thorns, do all of it, and so does every hit while it is stunned.
 */
public record FrontArmor(double taken) implements Perk {
    @Override
    public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        return !self.hasComponent(StunnedComponent.class) && HitArc.fromFront(self, away) ? hit.scaled(taken) : hit;
    }
}
