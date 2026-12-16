package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.ui.Pointer;

/**
 * Client side: reads the mouse into the screen's {@link Pointer} once a frame. Add it before {@link AimSystem}, so
 * every system after it sees the same position.
 */
public final class PointerSystem implements GameSystem {
    private final Viewport viewport;
    private final Pointer pointer;

    public PointerSystem(Viewport viewport, Pointer pointer) {
        this.viewport = viewport;
        this.pointer = pointer;
    }

    @Override
    public void update(World world, float delta) {
        pointer.update(viewport);
    }
}
