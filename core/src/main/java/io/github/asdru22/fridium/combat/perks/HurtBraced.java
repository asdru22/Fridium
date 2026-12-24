package io.github.asdru22.fridium.combat.perks;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Held while braced, by any version of Brace: tells its holder's {@link BraceUpgrade}s of each hit it takes.
 */
public record HurtBraced() implements Perk {
    @Override
    public void onHurt(HitResolver hits, Entity self, Entity attacker, Hit landed) {
        self.getComponent(AbilitiesComponent.class).ifPresent(abilities -> abilities.upgrades(BraceUpgrade.class)
            .forEach(upgrade -> upgrade.hurt(hits, self, attacker, landed)));
    }
}
