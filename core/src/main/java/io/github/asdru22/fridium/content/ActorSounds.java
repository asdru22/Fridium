package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * What a hero, a creature or a totem sounds like in a fight. Only names, played by clients.
 *
 * @param attack heard as its attack starts, which for a creature is its wind-up; null for one that never attacks or whose
 *               attack is heard from the projectile it lets go
 * @param hurt   heard when a hit lands on it
 * @param death  heard as it starts dying
 */
public record ActorSounds(SoundRef attack, SoundRef hurt, SoundRef death) {
    /**
     * Something that is not alive and never attacks, such as a totem.
     */
    public static final ActorSounds OBJECT = new ActorSounds(null, Sounds.COMBAT_KNOCK, Sounds.COMBAT_BREAK);

    public ActorSounds {
        if (hurt == null || death == null) throw new IllegalArgumentException("Needs a sound for a hit and for death");
    }

    /**
     * A living creature that attacks with {@code attack}, null as in {@link ActorSounds}.
     */
    public static ActorSounds creature(SoundRef attack) {
        return new ActorSounds(attack, Sounds.COMBAT_HIT, Sounds.COMBAT_DEATH);
    }

    /**
     * A hero that attacks with {@code attack}, null as in {@link ActorSounds}.
     */
    public static ActorSounds hero(SoundRef attack) {
        return new ActorSounds(attack, Sounds.COMBAT_HIT, Sounds.COMBAT_HERO_DEATH);
    }

    /**
     * These, with {@code hurt} heard for a hit.
     */
    public ActorSounds hurtBy(SoundRef hurt) {
        return new ActorSounds(attack, hurt, death);
    }
}
