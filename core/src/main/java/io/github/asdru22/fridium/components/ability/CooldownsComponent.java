package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.Cooldowns;
import io.github.asdru22.fridium.ecs.Component;

/**
 * On a hero: its ability and artefact cooldowns. Server side
 * {@link io.github.asdru22.fridium.systems.ability.CooldownSystem} counts them down; clients keep a mirror on the own
 * hero, set from each snapshot, for the HUD's wipes.
 */
public final class CooldownsComponent implements Component {
    public final Cooldowns cooldowns = new Cooldowns();
}
