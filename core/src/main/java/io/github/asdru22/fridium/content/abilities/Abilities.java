package io.github.asdru22.fridium.content.abilities;

import io.github.asdru22.fridium.content.Registry;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Collection;

/**
 * Every ability in the game, one instance each: abilities hold no state of their own. Each one's name is the bundle's
 * {@code ability.<id>.name}. Skill nodes grant them from
 * here, so naming one that does not exist does not compile. The server sends an ability's id; {@link #get} turns it
 * back into the constant.
 */
public final class Abilities {
    /**
     * Declared before the constants: each registers itself through {@link #add}.
     */
    private static final Registry<String, Ability> REGISTRY = new Registry<>("ability", Ability::id);

    public static final Ability ARROW_RAIN = add(new ArrowRainAbility());
    public static final Ability LIGHT_BEAM = add(new LightBeamAbility());
    public static final Ability DASH = add(new DashAbility());
    public static final Ability SHIELD_TOTEM = add(new TotemAbility("shield_totem", 30, Totems.SHIELD));
    public static final Ability SENTRY_TOTEM = add(new TotemAbility("sentry_totem", 30, Totems.SENTRY));
    public static final Ability HEALING_TOTEM = add(new TotemAbility("healing_totem", 35,
        Totems.HEALING));
    public static final Ability MENDING_TOTEM = add(new TotemAbility("mending_totem", 30, Totems.MENDING));
    //public static final Ability SUMMON_WOLF = add(new SummonAbility("summon_wolf", 40, Pets.WOLF));
    public static final Ability BRACE = add(EffectAbility.builder("brace", Effects.BRACED)
        .manaCost(30)
        .duration(5)
        .cooldown(10)
        .secondsFrom(Stat.BRACE_SECONDS)
        .powerFrom(Stat.BRACE_POWER)
        .build());
    public static final Ability JUDGEMENT = add(new JudgementAbility());

    private Abilities() {
    }

    private static Ability add(Ability ability) {
        return REGISTRY.register(ability);
    }

    /**
     * The ability with this id, for ids that arrived over the network.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static Ability get(String id) {
        return REGISTRY.get(id);
    }

    public static Collection<Ability> all() {
        return REGISTRY.all();
    }
}
