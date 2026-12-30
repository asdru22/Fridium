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
    /**
     * The Deadeye's Light Beam.
     */
    public static final Ability CHARGED_SHOT = add(new ChargedShotAbility());
    public static final Ability DASH = add(new DashAbility());
    public static final Ability INTERCEPT = add(new LeapAbility());
    public static final Ability GRAPPLING_HOOK = add(new HookAbility());
    public static final KegAbility POWDER_KEG = add(new KegAbility("powder_keg", 1, 35, 3, 10, false));
    /**
     * The Trapper's Powder Keg. Its kegs wait longer, or with the cooldown two sets would hardly ever stand together.
     */
    public static final KegAbility MINEFIELD = add(new KegAbility("minefield", 3, 21, 2, 20, true));
    /**
     * The Skirmisher's Arrow Rain: drops nothing itself, but for a while each shot does.
     */
    public static final EffectAbility RAIN_SHOTS = add(EffectAbility.builder("rain_shots", Effects.RAIN_SHOTS)
        .manaCost(25)
        .duration(6)
        .cooldown(12)
        .build());
    /**
     * The Deadeye's Arrow Rain.
     */
    public static final Ability HEAVY_ARROW = add(new HeavyArrowAbility());
    public static final Ability SHIELD_TOTEM = add(new TotemAbility("shield_totem", 30, Totems.SHIELD));
    public static final Ability SENTRY_TOTEM = add(new TotemAbility("sentry_totem", 30, Totems.SENTRY));
    public static final Ability HEALING_TOTEM = add(new TotemAbility("healing_totem", 35,
        Totems.HEALING));
    public static final Ability MENDING_TOTEM = add(new TotemAbility("mending_totem", 30, Totems.MENDING));
    //public static final Ability SUMMON_WOLF = add(new SummonAbility("summon_wolf", 40, Pets.WOLF));
    public static final Ability TAUNT_TOTEM = add(new TotemAbility("taunt_totem", 30, Totems.TAUNT));
    public static final Ability BRACE = add(new BraceAbility(EffectAbility.builder("brace", Effects.BRACED)
        .manaCost(30)
        .duration(5)
        .cooldown(10)
        .secondsFrom(Stat.BRACE_SECONDS)
        .powerFrom(Stat.BRACE_POWER)
        .build()));
    /**
     * Its effect reads {@link Stat#BRACE_POWER} itself, for a wider guard: at a power of its own it would slow its hero
     * more.
     */
    public static final BraceAbility GUARD = add(new BraceAbility(EffectAbility.builder("guard", Effects.GUARDING)
        .manaCost(30)
        .duration(5)
        .cooldown(10)
        .secondsFrom(Stat.BRACE_SECONDS)
        .build()));
    public static final Ability JUDGEMENT = add(new JudgementAbility());

    private Abilities() {
    }

    private static <A extends Ability> A add(A ability) {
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
