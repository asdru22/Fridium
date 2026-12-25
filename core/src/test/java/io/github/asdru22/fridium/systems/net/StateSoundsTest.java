package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StateSoundsTest {
    private final World world = new World();
    private final Entity e = world.spawn();

    /**
     * What is heard as the entity's state becomes {@code s}.
     */
    private List<SoundRef> heard(Protocol.EntityState s) {
        StateSounds.follow(world, e, s, new Vector3());
        var heard = new ArrayList<SoundRef>();
        world.eachEntity(SoundComponent.class, (played, sound) -> {
            heard.add(sound.sound());
            world.despawn(played);
        });
        world.removeDespawned();
        return heard;
    }

    private static Protocol.EntityState dash(float left) {
        var s = new Protocol.EntityState();
        s.dashLeft = left;
        return s;
    }

    private static Protocol.EntityState taunts(int taunts) {
        var s = new Protocol.EntityState();
        s.taunts = taunts;
        return s;
    }

    /**
     * With {@code def}, {@code progress} of the way through its 5 seconds.
     */
    private static Protocol.EntityState effect(EffectDef def, float progress) {
        var s = new Protocol.EntityState();
        s.effects = new String[]{def.id()};
        s.effectProgress = new float[]{progress};
        s.effectDuration = new float[]{5};
        return s;
    }

    @Test
    void eachDashIsHeardOnce() {
        heard(dash(0));
        assertEquals(List.of(Sounds.ABILITY_DASH), heard(dash(0.2f)));
        assertEquals(List.of(), heard(dash(0.1f)));
        assertEquals(List.of(Sounds.ABILITY_DASH), heard(dash(0.2f)));
        assertEquals(List.of(), heard(dash(0)));
    }

    @Test
    void eachTauntIsHeard() {
        heard(taunts(1));
        assertEquals(List.of(), heard(taunts(1)));
        assertEquals(List.of(Sounds.ABILITY_TAUNT), heard(taunts(2)));
    }

    @Test
    void anEffectIsHeardWhenItStartsAndWhenItStartsOver() {
        heard(new Protocol.EntityState());
        assertEquals(List.of(Sounds.ABILITY_BRACE), heard(effect(Effects.BRACED, 0)));
        assertEquals(List.of(), heard(effect(Effects.BRACED, 0.5f)));
        assertEquals(List.of(Sounds.ABILITY_BRACE), heard(effect(Effects.BRACED, 0.1f)));
        assertEquals(List.of(), heard(new Protocol.EntityState()));
        assertEquals(List.of(Sounds.ABILITY_BRACE), heard(effect(Effects.BRACED, 0)));
    }

    /**
     * As each hit blocked by a Bulwark's guard does.
     */
    @Test
    void anEffectMadeLongerIsNotHeardAgain() {
        heard(effect(Effects.GUARDING, 0.4f));
        var longer = effect(Effects.GUARDING, 0.25f);
        longer.effectDuration[0] = 8;
        assertEquals(List.of(), heard(longer));
    }

    /**
     * A dome gives it again several times a second.
     */
    @Test
    void anEffectWithoutASoundIsSilent() {
        heard(new Protocol.EntityState());
        assertEquals(List.of(), heard(effect(Effects.SHIELDED, 0)));
    }

    @Test
    void whatStartedBeforeItCameIntoViewIsSilent() {
        var s = effect(Effects.MARKED, 0.3f);
        s.dashLeft = 0.1f;
        s.taunts = 2;
        assertEquals(List.of(), heard(s));
    }
}
