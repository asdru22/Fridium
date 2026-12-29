package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.audio.HeardStateComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.WorldSound;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * Client side: what is heard when something a snapshot says of an entity starts: a dash, a taunt, a
 * charge or a beam of light, an effect.
 */
final class StateSounds {
    /**
     * Seconds less an effect must have been running than before to count as given again. One that is only made longer
     * has been running as long as it had, but for rounding.
     */
    private static final float RESTARTED = 0.05f;

    private StateSounds() {
    }

    /**
     * Plays what started on {@code e}, now at {@code pos}, since the state it was last given. Its first one is silent:
     * what it shows may have started long before it came into view. Spawns entities: call outside iteration.
     */
    static void follow(World world, Entity e, Protocol.EntityState s, Vector3 pos) {
        var known = e.getComponent(HeardStateComponent.class);
        var heard = known.orElseGet(HeardStateComponent::new);
        if (known.isEmpty()) e.addComponent(HeardStateComponent.class, heard);
        boolean first = known.isEmpty();

        // More left than before: a new dash, even right after another.
        if (!first && s.dashLeft > heard.dashLeft) WorldSound.play(world, Sounds.ABILITY_DASH, pos);
        heard.dashLeft = s.dashLeft;

        if (!first && s.taunts != heard.taunts) WorldSound.play(world, Sounds.ABILITY_TAUNT, pos);
        heard.taunts = s.taunts;

        if (!first && s.charge > 0 && heard.charge <= 0) WorldSound.play(world, Sounds.ABILITY_CHARGE, pos);
        if (!first && s.charge >= 1 && heard.charge < 1) WorldSound.play(world, Sounds.ABILITY_CHARGED, pos);
        heard.charge = s.charge;

        if (!first && s.beam != null && !heard.beam) WorldSound.play(world, Sounds.PROJECTILE_BEAM_LAUNCH, pos);
        heard.beam = s.beam != null;

        if (!first) startedEffects(world, s, heard, pos);
        heard.effects.clear();
        if (s.effects == null) return;
        for (int i = 0; i < s.effects.length; i++) heard.effects.put(s.effects[i], running(s, i));
    }

    private static void startedEffects(World world, Protocol.EntityState s, HeardStateComponent heard, Vector3 pos) {
        if (s.effects == null) return;
        for (int i = 0; i < s.effects.length; i++) {
            var before = heard.effects.get(s.effects[i]);
            if (before != null && running(s, i) > before - RESTARTED) continue;
            var sound = Effects.get(s.effects[i]).sound();
            if (sound != null) WorldSound.play(world, sound, pos);
        }
    }

    /**
     * Seconds the effect at {@code i} has been running.
     */
    private static float running(Protocol.EntityState s, int i) {
        return s.effectProgress[i] * s.effectDuration[i];
    }
}
