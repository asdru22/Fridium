package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Points {@link AimComponent} from the entity toward the mouse cursor. When the cursor is over a living entity's sprite,
 * the aim locks onto that entity's feet, so clicking a mob anywhere on its body hits it. Otherwise it aims at the ground
 * point drawn under the cursor, on top of the hill where the hill hides the floor behind it. The direction runs along the floor from the entity's feet to that target, which is the
 * line arrows and swings actually travel.
 */
public final class AimSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    private final Viewport viewport;
    private final Level level;
    private final Vector3 cursor = new Vector3();
    private final Vector2 screen = new Vector2();
    /**
     * The frontmost hovered entity found so far by {@link #hovered}, and its depth.
     */
    private TransformComponent best;
    private float bestDepth;

    public AimSystem(Viewport viewport, Level level, IsoView view) {
        this.view = view;
        this.viewport = viewport;
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        viewport.unproject(cursor.set(Gdx.input.getX(), Gdx.input.getY(), 0));
        world.eachEntity(MouseAimComponent.class, AimComponent.class, (self, m, aim) -> {
            var t = self.getComponent(TransformComponent.class);
            if (t.isEmpty()) return;
            var locked = hovered(world, self);
            if (locked != null) {
                aim.target.set(locked.pos.x, locked.pos.y);
            } else {
                ground(cursor.x - Iso.SPRITE_CENTER, cursor.y - Iso.FEET, aim.target);
            }
            aim.pointAt(t.get().pos);
        });
    }

    /**
     * The ground point drawn at screen point (x, y): tries each height from the highest top down, and takes the first
     * whose point lands on a tile with its top at that height. A higher top there usually hides the lower ground, as on
     * a hill, so the first is the one seen. Falls back to the floor.
     */
    private void ground(float x, float y, Vector2 out) {
        // Tops are multiples of half a block, so stepping down by halves tries every one.
        for (float blocks = level.maxBlocks(); blocks > 0; blocks -= 0.5f) {
            float h = Level.FLOOR_H + blocks;
            view.screenToWorld(x, y, h, out);
            if (!level.solidAt(out.x, out.y) && level.topAt(out.x, out.y) == h) return;
        }
        view.screenToWorld(x, y, Level.FLOOR_H, out);
    }

    /**
     * The frontmost living entity, other than {@code self}, whose sprite body is under the cursor, or null.
     */
    private TransformComponent hovered(World world, Entity self) {
        best = null;
        bestDepth = Float.NEGATIVE_INFINITY;
        world.eachEntity(HealthComponent.class, TransformComponent.class, (e, health, t) -> {
            if (e == self || health.isDead()) return;
            view.toScreen(t.pos, screen);
            if (!Iso.onBody(cursor.x - screen.x, cursor.y - screen.y)) return;
            float depth = view.depth(t.pos);
            if (depth <= bestDepth) return;
            bestDepth = depth;
            best = t;
        });
        return best;
    }
}
