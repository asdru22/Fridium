package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.audio.SoundComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectileLookTest {
    @ParameterizedTest
    @EnumSource
    void everyProjectileIsHeardLeavingAndStriking(ProjectileStyle style) {
        var look = ProjectileSprites.LOOKS.get(style);
        var rng = new SplittableRandom(1);

        var launch = new World();
        look.launched(launch, new Vector3(), new Vector2(1, 0), rng);
        assertTrue(launch.first(SoundComponent.class).isPresent(), "launch");

        var impact = new World();
        look.impact(impact, new Vector3(), new Vector2(1, 0), rng);
        assertTrue(impact.first(SoundComponent.class).isPresent(), "impact");
    }
}
