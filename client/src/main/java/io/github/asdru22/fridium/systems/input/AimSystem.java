package io.github.asdru22.fridium.systems.input;

import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.ui.FrontmostHover;
import io.github.asdru22.fridium.ui.GroundPick;
import io.github.asdru22.fridium.ui.Pointer;

/**
 * Points {@link AimComponent} from the entity toward the mouse cursor. When the cursor is over a living entity's sprite,
 * as large as it is drawn, the aim locks onto the middle of that entity's hitbox, so clicking a mob anywhere on its body
 * hits it. Otherwise it aims at the {@link GroundPick point} of the block surface drawn under the cursor. The direction
 * runs along the floor from the entity's feet to below or above that target.
 */
public final class AimSystem implements GameSystem {
    private final Pointer pointer;
    private final GroundPick ground;
    private final FrontmostHover hover;
    /**
     * The frontmost hovered entity found so far by {@link #hovered}.
     */
    private Entity best;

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
                aim.target.set(HitboxComponent.middle(locked, locked.getComponent(TransformComponent.class).orElseThrow().pos));
            } else {
                ground.at(pointer.world.x - Iso.SPRITE_CENTER, pointer.world.y - Iso.FEET, aim.target);
            }
            aim.pointAt(t.get().pos);
        });
    }

    /**
     * The frontmost living entity, other than {@code self}, whose sprite body is under the cursor, or null.
     */
    private Entity hovered(World world, Entity self) {
        best = null;
        hover.reset();
        world.eachEntity(HealthComponent.class, TransformComponent.class, (e, health, t) -> {
            if (e == self || health.isDead()) return;
            if (hover.offerSized(t.pos, e.getComponent(VisualComponent.class).map(v -> v.size).orElse(1f))) best = e;
        });
        return best;
    }
}
