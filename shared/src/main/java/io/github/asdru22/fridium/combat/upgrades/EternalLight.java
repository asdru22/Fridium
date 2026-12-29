package io.github.asdru22.fridium.combat.upgrades;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.BeamComponent;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.content.abilities.BeamUpgrade;
import io.github.asdru22.fridium.content.abilities.ChargedShotAbility;
import io.github.asdru22.fridium.content.abilities.LightBeamAbility;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.Map;

/**
 * Casting a Charged Shot starts no charge to shoot, but a beam at once ({@link BeamComponent}), that shines until its hero
 * attacks or has no mana left. It hits every foe on it each {@code every} seconds for {@code share} of what a bolt charged for
 * as long as it shines would deal: weak at first, and as strong as it gets once the charge would be. It takes {@code mana} per
 * second, and follows its hero's aim no faster than {@code turn} degrees a second.
 */
public record EternalLight(double share, float every, double mana, float turn) implements BeamUpgrade {
    @Override
    public boolean began(Entity self, ChargeComponent charge) {
        return self.getComponent(AimComponent.class).map(aim -> {
            Combat.playAttack(self, aim.dir);
            // Else its mana would be gone before it is at its strongest.
            charge.paid = true;
            self.addComponent(BeamComponent.class, new BeamComponent(this, charge, aim.dir));
            return true;
        }).orElse(false);
    }

    /**
     * Its damage as it begins and fully charged, without what {@link Overcharge} adds.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("least", share * LightBeamAbility.damage(stats, LightBeamAbility.DAMAGE),
            "damage", share * LightBeamAbility.damage(stats, ChargedShotAbility.FULL_DAMAGE),
            "seconds", (double) ChargedShotAbility.SECONDS, "every", (double) every, "mana", mana);
    }
}
