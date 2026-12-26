package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Its holder's raised guard: blocks every hit that comes from within {@code arc} degrees in all around where the holder
 * aims, and tells its {@link BraceUpgrade}s of each. A hit that pushes nowhere, such as one from thorns, comes from no
 * side and is not blocked.
 */
public record FrontBlock(double arc) implements Perk {
    @Override
    public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
        boolean front = self.getComponent(AimComponent.class).map(aim -> HitArc.covers(aim.dir, arc, away)).orElse(false);
        return front ? hit.block() : hit;
    }

    @Override
    public void onBlock(HitResolver hits, Entity self, Entity attacker, Hit blocked) {
        self.getComponent(AbilitiesComponent.class).ifPresent(abilities -> abilities.upgrades(BraceUpgrade.class)
            .forEach(upgrade -> upgrade.blocked(hits, self, attacker, blocked)));
    }
}
