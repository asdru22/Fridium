package io.github.asdru22.fridium.progression;

/**
 * A hero a player can pick to play, as sent in {@link io.github.asdru22.fridium.net.Protocol.PickHero}: only an id on
 * the wire. Everything about the hero, the weapons it uses included, is its
 * {@link io.github.asdru22.fridium.content.heroes.HeroDef}.
 */
public enum HeroClass {
    PALADIN,
    ARCHER,
    MAGE,
    ROUGE
}
