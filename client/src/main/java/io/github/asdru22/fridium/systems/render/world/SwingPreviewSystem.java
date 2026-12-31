package io.github.asdru22.fridium.systems.render.world;

import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.SwingPreviewComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Client side: while the player holds {@link Action#ATTACK} (left mouse button) for more than {@link #HOLD} seconds, makes a
 * {@link SwingPreviewComponent}: the area the equipped weapon's attack covers around their hero, toward the aim
 * ({@code reach} comes from the server in the hero's snapshot, since only it knows the
 * {@link io.github.asdru22.fridium.stats.Stat#RANGE}). A plain click shows nothing. {@link RenderSystem} draws it, so add
 * this before it.
 */
public final class SwingPreviewSystem implements GameSystem {
    /**
     * Seconds the button must be held before the area shows, then seconds it takes to fade in.
     */
    private static final float HOLD = 0.15f;
    private static final float FADE_IN = 0.1f;
    private static final float ALPHA = 0.22f;

    private final Controls controls;
    private final InventoryComponent inventory;
    private final Level level;
    /**
     * Whether a screen or an item under the cursor takes the click, so it is not an attack.
     */
    private final BooleanSupplier mouseTaken;
    private final List<SwingPreviewComponent> previews = new ArrayList<>();
    private float held;

    public SwingPreviewSystem(Controls controls, InventoryComponent inventory, Level level,
                              BooleanSupplier mouseTaken) {
        this.controls = controls;
        this.inventory = inventory;
        this.level = level;
        this.mouseTaken = mouseTaken;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(SwingPreviewComponent.class, (e, p) -> world.despawn(e));
        boolean down = controls.down(Action.ATTACK) && !mouseTaken.getAsBoolean();
        held = down ? held + delta : 0;
        var found = inventory.meleeWeapon();
        if (held <= HOLD || found.isEmpty()) return;
        var weapon = found.get();
        float alpha = ALPHA * Math.min(1, (held - HOLD) / FADE_IN);

        world.eachEntity(PlayerComponent.class, TransformComponent.class, (e, p, t) -> {
            var aim = e.getComponent(AimComponent.class);
            var replica = e.getComponent(ReplicaComponent.class);
            if (aim.isEmpty() || replica.isEmpty() || replica.get().reach <= 0) return;
            var polygon = weapon.shape().outline(aim.get().dir, replica.get().reach);
            for (int i = 0; i < polygon.length; i += 2) {
                polygon[i] += t.pos.x;
                polygon[i + 1] += t.pos.y;
            }
            previews.add(new SwingPreviewComponent(polygon,
                Collision.ground(level, HitboxComponent.of(e), t.pos.x, t.pos.y, t.pos.z), alpha));
        });
        // Spawned after iterating: World.spawn adds at once.
        for (var p : previews) world.spawn().addComponent(SwingPreviewComponent.class, p);
        previews.clear();
    }
}
