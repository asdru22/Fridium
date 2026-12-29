package io.github.asdru22.fridium.render;

import java.util.List;

/**
 * Client side: the one place HUD tooltips come from. During a frame any HUD system {@link #offer}s the areas it drew
 * with what to say about them; {@link io.github.asdru22.fridium.systems.render.hud.HudTooltipSystem} then shows the one
 * under the mouse, so no HUD part draws its own. Cleared every frame.
 */
public final class HudTooltips {
    private float x, y;
    private List<String> lines = List.of();

    /**
     * Starts a frame with the mouse at ({@code x}, {@code y}) in HUD game pixels, forgetting the last frame's areas.
     */
    public void clear(float x, float y) {
        this.x = x;
        this.y = y;
        lines = List.of();
    }

    /**
     * Says {@code tooltip} about {@code area}, the first line being its title. Of the areas under the mouse, the one
     * offered last wins: it was drawn on top.
     */
    public void offer(HudLayout.Rect area, List<String> tooltip) {
        if (hovers(area)) lines = tooltip;
    }

    /**
     * Whether the mouse is over {@code area}.
     */
    public boolean hovers(HudLayout.Rect area) {
        return x >= area.x() && x < area.x() + area.w() && y >= area.y() && y < area.y() + area.h();
    }

    /**
     * The tooltip under the mouse; empty when there is none.
     */
    public List<String> shown() {
        return lines;
    }
}
