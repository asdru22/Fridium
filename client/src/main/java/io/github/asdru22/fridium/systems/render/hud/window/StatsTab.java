package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.scenes.scene2d.Actor;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.StatLines;
import io.github.asdru22.fridium.systems.render.hud.WindowTab;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WheelPane;

import java.util.function.Supplier;

/**
 * Client side: the character window's stat sheet, every stat that is not 0 ({@link StatSheet}), worked out from the
 * hero's base stats, unlocked skills and worn items as the server last reported them, so timed effects do not show.
 * Scrolls when it does not fit.
 */
public final class StatsTab implements WindowTab {
    private final Actor page;

    /**
     * {@code stats} are the own hero's, asked every frame.
     */
    public StatsTab(UiSkin skin, Supplier<StatsComponent> stats) {
        page = new WheelPane(skin, new StatSheet(skin, () -> StatLines.of(stats.get())));
    }

    @Override
    public Txt title() {
        return Txt.WINDOW_STATS;
    }

    @Override
    public Action key() {
        return null;
    }

    @Override
    public Actor actor() {
        return page;
    }
}
