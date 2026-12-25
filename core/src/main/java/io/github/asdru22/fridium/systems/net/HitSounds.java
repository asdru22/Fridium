package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.WorldSound;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.Map;

/**
 * Client side: what a hit sounds like: whoever took it, with a crunch over it for a critical one, or how it was avoided.
 */
final class HitSounds {
    /**
     * For each way a hit does not land, what is heard instead of its target.
     */
    private static final Map<Hit.Result, SoundRef> AVOIDED = Map.of(
        Hit.Result.DODGED, Sounds.COMBAT_DODGE,
        Hit.Result.BLOCKED, Sounds.COMBAT_BLOCK);

    private HitSounds() {
    }

    /**
     * Plays {@code hit} on a target at {@code pos} that sounds like {@code target}. Spawns entities: call outside
     * iteration.
     */
    static void play(World world, Hit hit, ActorSounds target, Vector3 pos) {
        WorldSound.play(world, AVOIDED.getOrDefault(hit.result(), target.hurt()), pos);
        if (hit.crit()) WorldSound.play(world, Sounds.COMBAT_CRIT, pos);
    }
}
