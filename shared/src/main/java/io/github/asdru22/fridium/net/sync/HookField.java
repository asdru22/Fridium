package io.github.asdru22.fridium.net.sync;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.components.render.HookLineComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Where the grappling hook a hero threw is, from the server's {@link HookComponent} to the client's
 * {@link HookLineComponent}. The rope starts at the hero itself, wherever it is drawn.
 */
final class HookField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(HookComponent.class).filter(hook -> hook.head != null)
            .ifPresent(hook -> s.hook = new float[]{hook.head.x, hook.head.y, hook.head.z});
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.hook == null) {
            e.removeComponent(HookLineComponent.class);
            return;
        }
        var head = e.getOrAdd(HookLineComponent.class, HookLineComponent::new).head.set(b.hook);
        if (a.hook != null) head.lerp(new Vector3(a.hook), 1 - alpha);
    }
}
