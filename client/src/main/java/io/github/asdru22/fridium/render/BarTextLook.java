package io.github.asdru22.fridium.render;

import java.util.function.Consumer;

/**
 * Client side: how a HUD bar shows its number; one per {@link io.github.asdru22.fridium.client.BarTextStyle}.
 */
@FunctionalInterface
public interface BarTextLook {
    /**
     * Shows {@code text} about the bar filling {@code area}: in {@code tooltips}, through {@code inBar}, which writes it
     * inside the bar, or not at all.
     */
    void show(String text, HudLayout.Rect area, HudTooltips tooltips, Consumer<String> inBar);
}
