package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.ui.Pointer;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimSystemTest {
    private static final float FLOOR = Level.FLOOR_H;

    private final Level level = Level.parse(Collections.nCopies(12, ".".repeat(12)).toArray(String[]::new));
    private final IsoView view = IsoView.of(level);
    private final Pointer pointer = new Pointer();
    private final World world = new World().addSystem(new AimSystem(pointer, level, view));
    private final AimComponent aim = new AimComponent();

    AimSystemTest() {
        world.spawn().addComponent(TransformComponent.class, new TransformComponent(2, 2, FLOOR))
            .addComponent(MouseAimComponent.class, new MouseAimComponent()).addComponent(AimComponent.class, aim);
    }

    /**
     * A mob drawn {@code size} times as large as its sprite; returns where it stands.
     */
    private Vector3 mob(float f, float g, float h, float size) {
        var visual = VisualComponent.of(new Animation<>(1, new Array<AtlasSprite>()), VisualComponent.ACTOR);
        visual.size = size;
        var at = new TransformComponent(f, g, h);
        world.spawn().addComponent(TransformComponent.class, at)
            .addComponent(HealthComponent.class, new HealthComponent(10))
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.ACTOR.scaled(size)))
            .addComponent(VisualComponent.class, visual);
        return at.pos;
    }

    /**
     * Points {@code up} pixels over where the feet of someone standing {@code at} are drawn.
     */
    private Vector3 point(Vector3 at, float up) {
        var screen = view.toScreen(at, new Vector2());
        pointer.world.set(screen.x + Iso.SPRITE_CENTER, screen.y + Iso.FEET + up, 0);
        world.update(0);
        return aim.target;
    }

    @Test
    void overTheFloorItIsThePointThere() {
        var at = new Vector3(7, 4, FLOOR);
        assertTrue(point(at, 0).dst(at) < 0.05f, aim.target.toString());
        assertEquals(FLOOR, aim.target.z);
    }

    @Test
    void overACreatureItIsItsMiddleHoweverHighItIs() {
        for (float up : new float[]{0, 5}) {
            var mob = mob(7, 4, FLOOR + up, 1);
            assertEquals(new Vector3(7, 4, FLOOR + up + 0.5f), point(mob, 6));
            mob.set(0, 11, FLOOR);
        }
        // Along the floor, whatever the height.
        assertEquals(1, aim.dir.len(), 1e-4f);
    }

    @Test
    void aLargeMobIsPointedAtAsLargeAsItIsDrawn() {
        // Over the head of one of normal size, which is 12 pixels over its feet.
        var small = mob(9, 3, FLOOR, 1);
        assertTrue(point(small, 18).dst(small) > 1);
        var large = mob(5, 6, FLOOR, 1.7f);
        assertEquals(new Vector3(5, 6, FLOOR + 0.85f), point(large, 18));
        assertTrue(point(large, 22).dst(large) > 1, "over its head");
    }
}
