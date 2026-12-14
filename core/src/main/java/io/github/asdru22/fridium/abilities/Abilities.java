package io.github.asdru22.fridium.abilities;

/**
 * Every ability in the game, one instance each: abilities hold no state of their own. Skill nodes grant them from
 * here, so naming one that does not exist does not compile.
 */
public final class Abilities {
    public static final Ability ARROW_RAIN = new ArrowRainAbility();
    public static final Ability LIGHT_BEAM = new LightBeamAbility();
    public static final Ability DASH = new DashAbility();

    private Abilities() {
    }
}
