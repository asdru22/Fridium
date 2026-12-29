package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.scenes.scene2d.Actor;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.ui.stage.UiStage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Client side: acts and draws the {@link UiStage} over the game. Each {@link #window} is on the stage, filling it, only
 * while it is open, so a closed one takes no mouse, no wheel and no keys. Add it after the HUD and after the systems that
 * open and close the windows.
 */
public final class StageSystem implements GameSystem {
    private record Window(BooleanSupplier open, Actor actor) {
    }

    private final UiStage stage;
    private final List<Window> windows = new ArrayList<>();

    public StageSystem(UiStage stage) {
        this.stage = stage;
    }

    /**
     * Shows {@code actor} over the whole game while {@code open} says so. Later ones lie on top, whichever opened first.
     */
    public StageSystem window(BooleanSupplier open, Actor actor) {
        windows.add(new Window(open, actor));
        return this;
    }

    @Override
    public void update(World world, float delta) {
        boolean opened = false;
        for (var window : windows) {
            boolean open = window.open.getAsBoolean(), shown = window.actor.hasParent();
            if (open && !shown) {
                stage.cover(window.actor);
                opened = true;
            } else if (!open && shown) window.actor.remove();
        }
        // What just opened lies over all: put those above it back on top, in order.
        if (opened) for (var window : windows) if (window.actor.hasParent()) window.actor.toFront();
        stage.render(delta);
    }
}
