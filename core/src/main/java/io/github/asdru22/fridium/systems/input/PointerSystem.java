package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.ui.Pointer;

/**
 * Client side: reads the mouse into the screen's {@link Pointer} once a frame. Add it before {@link AimSystem}, so
 * every system after it sees the same position. Also empties the {@link HudTooltips} of the last frame.
 */
public final class PointerSystem implements GameSystem {
    private final Viewport viewport;
    private final Pointer pointer;

    private final HudTooltips tooltips;

    public PointerSystem(Viewport viewport, Pointer pointer, HudTooltips tooltips) {
        this.viewport = viewport;
        this.pointer = pointer;
        this.tooltips = tooltips;
    }

    @Override
    public void update(World world, float delta) {
        pointer.update(viewport);
        tooltips.clear(pointer.uiX(), pointer.uiY());
    }
}
