package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.math.Vector2;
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
import io.github.asdru22.fridium.ui.FrontmostHover;
import io.github.asdru22.fridium.ui.GroundPick;
import io.github.asdru22.fridium.ui.Pointer;

/**
 * Points {@link AimComponent} from the entity toward the mouse cursor. When the cursor is over a living entity's sprite,
 * the aim locks onto that entity's feet, so clicking a mob anywhere on its body hits it. Otherwise it aims at the
 * {@link GroundPick spot} the block surface under the cursor stands for. The direction runs along the floor from the entity's feet to that target, which is the
 * line arrows and swings actually travel.
 */
public final class AimSystem implements GameSystem {
    private final Pointer pointer;
    private final GroundPick ground;
    private final FrontmostHover hover;
    /**
     * The frontmost hovered entity found so far by {@link #hovered}.
     */
    private TransformComponent best;

    public AimSystem(Pointer pointer, Level level, IsoView view) {
        this.pointer = pointer;
        ground = new GroundPick(level, view);
        hover = new FrontmostHover(pointer, view);
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(MouseAimComponent.class, AimComponent.class, (self, m, aim) -> {
            var t = self.getComponent(TransformComponent.class);
            if (t.isEmpty()) return;
            var locked = hovered(world, self);
            if (locked != null) {
                aim.target.set(locked.pos.x, locked.pos.y);
            } else {
                ground.at(pointer.world.x - Iso.SPRITE_CENTER, pointer.world.y - Iso.FEET, aim.target);
            }
            aim.pointAt(t.get().pos);
        });
    }

    /**
     * The frontmost living entity, other than {@code self}, whose sprite body is under the cursor, or null.
     */
    private TransformComponent hovered(World world, Entity self) {
        best = null;
        hover.reset();
        world.eachEntity(HealthComponent.class, TransformComponent.class, (e, health, t) -> {
            if (e == self || health.isDead()) return;
            if (hover.offer(t.pos)) best = t;
        });
        return best;
    }
}
