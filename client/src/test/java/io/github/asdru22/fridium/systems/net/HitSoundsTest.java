package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HitSoundsTest {
    private static final Hit HIT = new Hit(5, false, Hit.Kind.MELEE);

    private static List<SoundRef> heard(Hit hit, ActorSounds target) {
        var world = new World();
        HitSounds.play(world, hit, target, new Vector3());
        var heard = new ArrayList<SoundRef>();
        world.each(SoundComponent.class, s -> heard.add(s.sound()));
        return heard;
    }

    @Test
    void aHitThatLandsSoundsLikeItsTarget() {
        assertEquals(List.of(Sounds.COMBAT_HIT), heard(HIT, Heroes.PALADIN.sounds()));
        assertEquals(List.of(Sounds.COMBAT_KNOCK), heard(HIT, ActorSounds.OBJECT));
        assertEquals(List.of(Sounds.COMBAT_HURT), heard(HIT, Heroes.PALADIN.sounds().hurtBy(Sounds.COMBAT_HURT)));
    }

    @Test
    void aCriticalOneAddsACrunch() {
        var crit = new Hit(5, true, Hit.Kind.MELEE);
        assertEquals(List.of(Sounds.COMBAT_HIT, Sounds.COMBAT_CRIT), heard(crit, Heroes.PALADIN.sounds()));
    }

    @Test
    void anAvoidedOneSoundsTheSameOnAnyone() {
        assertEquals(List.of(Sounds.COMBAT_DODGE), heard(HIT.dodge(), Heroes.PALADIN.sounds()));
        assertEquals(List.of(Sounds.COMBAT_BLOCK), heard(HIT.block(), ActorSounds.OBJECT));
    }
}
