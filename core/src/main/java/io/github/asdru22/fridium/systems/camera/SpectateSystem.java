package io.github.asdru22.fridium.systems.camera;

import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Client side: while the own hero is gone, dead outside the lobby, the camera follows a living teammate's hero
 * instead, moving on to another when that one dies. Once the own hero is back, as after a respawn or a revive, it has
 * the camera again. Add it before {@link CameraSystem}.
 */
public final class SpectateSystem implements GameSystem {
    /**
     * The teammate's hero given the camera, or null while the own hero has it.
     */
    private Entity watched;

    @Override
    public void update(World world, float delta) {
        if (world.first(PlayerComponent.class).isPresent()) {
            stopWatching();
            return;
        }
        if (watched != null && world.contains(watched) && !watched.hasComponent(DyingComponent.class)) return;
        var next = world.find(ReplicaComponent.class, TransformComponent.class,
            (e, r, t) -> r.kind == NetKind.HERO && !e.hasComponent(DyingComponent.class));
        if (next.isEmpty()) return;
        stopWatching();
        watched = next.get();
        watched.addComponent(CameraTargetComponent.class, new CameraTargetComponent());
    }

    private void stopWatching() {
        if (watched != null) watched.removeComponent(CameraTargetComponent.class);
        watched = null;
    }
}
