package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.hud.window.TooltipBox;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.ArrayList;
import java.util.function.BooleanSupplier;

/**
 * Client side: draws the {@link HudTooltips} under the mouse in a {@link TooltipBox}, the first line as its title and
 * the rest wrapped below it. Nothing while {@code covered} (a window lies over the HUD). Add it after every system that
 * offers a tooltip.
 */
public final class HudTooltipSystem implements GameSystem {
    /**
     * Widest a description line gets, in font pixels, before it wraps.
     */
    private static final int WIDTH = 100;

    private final HudTooltips tooltips;
    private final GamePixels canvas;
    private final TooltipBox box;
    private final BooleanSupplier covered;

    public HudTooltipSystem(HudTooltips tooltips, GamePixels canvas, BooleanSupplier covered) {
        this.tooltips = tooltips;
        this.canvas = canvas;
        this.box = new TooltipBox(canvas);
        this.covered = covered;
    }

    @Override
    public void update(World world, float delta) {
        var shown = tooltips.shown();
        if (shown.isEmpty() || covered.getAsBoolean()) return;
        var kit = canvas.kit();
        var lines = new ArrayList<ItemTooltip.Line>();
        lines.add(new ItemTooltip.Line(shown.getFirst(), Color.WHITE));
        for (var text : shown.subList(1, shown.size()))
            for (var line : TextWrap.lines(kit.font(), text, WIDTH))
                lines.add(new ItemTooltip.Line(line, Palette.DETAIL));
        kit.beginScreen();
        box.draw(lines, Palette.OUTLINE, 0);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }
}
