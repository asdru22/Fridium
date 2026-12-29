package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.systems.render.hud.TooltipBox;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.List;

/**
 * Client side: the {@link TooltipBox} beside the mouse over the inventory. An item's is outlined in a shade of its
 * rarity's colour, and scrolls when it is taller than the window.
 */
final class InventoryTooltip {
    /**
     * How bright an outline is next to its item's rarity colour: 40% darker.
     */
    private static final float OUTLINE_SHADE = 0.6f;

    private final TooltipBox box;
    private final Color outline = new Color();
    /**
     * The cell whose item is shown, or -1, and whether it is detailed: either changing scrolls back to the top.
     */
    private int cell = -1;
    private boolean detailed;
    /**
     * Game pixels the box is scrolled up by.
     */
    private int scroll;

    InventoryTooltip(GamePixels canvas) {
        box = new TooltipBox(canvas);
    }

    /**
     * Forgets the item shown, so the next one starts at its top.
     */
    void clear() {
        cell = -1;
    }

    /**
     * Scrolls the item shown by {@code notches} of the wheel.
     */
    void scroll(float notches) {
        scroll += Math.round(notches * TooltipBox.LINE);
    }

    /**
     * Draws {@code lines}, which tell of {@code item} in cell {@code cell}.
     */
    void item(int cell, boolean detailed, ItemInstance item, List<ItemTooltip.Line> lines) {
        if (cell != this.cell || detailed != this.detailed) {
            this.cell = cell;
            this.detailed = detailed;
            scroll = 0;
        }
        var rarity = RarityLooks.color(item.def().rarity());
        outline.set(rarity.r * OUTLINE_SHADE, rarity.g * OUTLINE_SHADE, rarity.b * OUTLINE_SHADE, rarity.a);
        int overflow = box.draw(lines, outline, scroll);
        scroll = Math.clamp(scroll, 0, overflow);
    }

    /**
     * Draws the level at which {@code slot} opens.
     */
    void locked(EquipSlot slot) {
        clear();
        var level = Integer.toString(LevelRewards.levelOf(slot.unlock));
        box.draw(List.of(new ItemTooltip.Line(Text.get(Txt.WINDOW_SLOT_LOCKED, level), Palette.LOCKED)), Palette.OUTLINE, 0);
    }

    void effect(List<ItemTooltip.Line> lines) {
        clear();
        box.draw(lines, Palette.OUTLINE, 0);
    }
}
