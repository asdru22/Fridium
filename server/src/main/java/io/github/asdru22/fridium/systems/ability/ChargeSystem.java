package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.combat.AttackClock;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.content.abilities.ChargedShotAbility;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: fills each {@link ChargeComponent}, and shoots it as its hero clicks to attack, whatever its attack
 * cooldown: that click makes no attack. The charge is lost with its hero's death or a change of weapon; one through a
 * door has a new body, which never had it. Add it right after
 * {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem}, before anything that attacks.
 */
public final class ChargeSystem implements GameSystem {
    private final CombatRecord record;
    private final List<Entity> charging = new ArrayList<>();

    /**
     * Tells {@code record} of the mana charges take.
     */
    public ChargeSystem(CombatRecord record) {
        this.record = record;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ChargeComponent.class, (hero, charge) -> charging.add(hero));
        // After iterating, as a bolt is spawned.
        for (var hero : charging) run(world, hero, hero.getComponent(ChargeComponent.class).orElseThrow(), delta);
        charging.clear();
    }

    private void run(World world, Entity hero, ChargeComponent charge, float delta) {
        if (!Combat.alive(hero) || !charge.weapon.still(hero)) {
            hero.removeComponent(ChargeComponent.class);
            return;
        }
        // Not in the tick it was cast: that click came before it, and is an attack.
        if (charge.full > 0 && Combat.clock(hero).map(AttackClock::take).orElse(false)) {
            hero.removeComponent(ChargeComponent.class);
            ChargedShotAbility.release(world, hero, charge);
            return;
        }
        if (!ChargedShotAbility.grow(hero, charge, delta, record)) hero.removeComponent(ChargeComponent.class);
    }
}
