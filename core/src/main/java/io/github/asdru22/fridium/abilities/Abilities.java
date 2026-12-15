package io.github.asdru22.fridium.abilities;

import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.totems.Totems;

/**
 * Every ability in the game, one instance each: abilities hold no state of their own. Skill nodes grant them from
 * here, so naming one that does not exist does not compile.
 */
public final class Abilities {
    public static final Ability ARROW_RAIN = new ArrowRainAbility();
    public static final Ability LIGHT_BEAM = new LightBeamAbility();
    public static final Ability DASH = new DashAbility();
    public static final Ability SPIKE_TOTEM = new TotemAbility("Spike Totem", 30, Totems.SPIKES);
    public static final Ability SENTRY_TOTEM = new TotemAbility("Sentry Totem", 30, Totems.SENTRY);
    public static final Ability HEALING_TOTEM = new TotemAbility("Healing Totem", 35, Totems.HEALING);
    public static final Ability SUMMON_WOLF = new SummonAbility("Summon Wolf", 40, Pets.WOLF);

    private Abilities() {
    }
}
