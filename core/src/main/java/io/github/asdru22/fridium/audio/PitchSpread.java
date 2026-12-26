package io.github.asdru22.fridium.audio;

import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client side: how far each sound's pitch may stray from the recorded one, picked anew every time it plays, so a sound
 * heard often does not repeat itself. A sound with a melody, or one that tells the player something, should get 0.
 */
final class PitchSpread {
    /**
     * Share of the pitch, up or down, for a sound not listed here.
     */
    static final float DEFAULT = 0.08f;
    private static final Map<SoundRef, Float> SPREADS = new HashMap<>();

    static {
        // Heard over and over in a fight.
        for (var often : List.of(Sounds.ATTACK_SWORD, Sounds.ATTACK_DAGGERS, Sounds.ATTACK_ORC, Sounds.ATTACK_BRUTE,
            Sounds.COMBAT_HIT, Sounds.COMBAT_KNOCK, Sounds.PROJECTILE_ARROW_IMPACT, Sounds.PROJECTILE_BEAM_IMPACT,
            Sounds.PROJECTILE_FIREBALL_IMPACT, Sounds.PROJECTILE_STONE_IMPACT)) SPREADS.put(often, 0.12f);
        // They carry a tune, or tell the player something.
        for (var cue : List.of(Sounds.COMBAT_HERO_DEATH, Sounds.LIFE_REVIVE, Sounds.LOOT_LEVEL_UP, Sounds.WORLD_DOOR,
            Sounds.WORLD_GAME_OVER, Sounds.UI_REFUSED, Sounds.UI_SKILL)) SPREADS.put(cue, 0f);
    }

    private PitchSpread() {
    }

    static float of(SoundRef sound) {
        return SPREADS.getOrDefault(sound, DEFAULT);
    }
}
