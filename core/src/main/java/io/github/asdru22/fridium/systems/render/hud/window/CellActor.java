package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.Optional;

/**
 * Client side: one cell of the inventory, with the item the {@link InventoryComponent} has in it, or an empty slot's
 * silhouette. The {@link HeldItem} is left out, as it follows the mouse. A slot the held item cannot go in is dimmed, and
 * so is one the hero's level has not opened yet. As large as it is laid out, its one pixel border included.
 */
final class CellActor extends Widget {
    static final Color BACK = new Color(0.16f, 0.16f, 0.24f, 1f);
    private static final Color DIM = new Color(0, 0, 0, 0.6f);

    /**
     * Hears of clicks on cells, with the {@code Input.Buttons} pressed.
     */
    interface Clicks {
        void clicked(int cell, int button);
    }

    private final GamePixels canvas;
    private final InventorySprites sprites;
    private final InventoryComponent inventory;
    private final ProgressViewComponent progress;
    private final HeldItem held;
    private final int index;
    private final ClickListener click;

    CellActor(GamePixels canvas, InventorySprites sprites, InventoryComponent inventory, ProgressViewComponent progress,
              HeldItem held, int index, Clicks clicks) {
        this.canvas = canvas;
        this.sprites = sprites;
        this.inventory = inventory;
        this.progress = progress;
        this.held = held;
        this.index = index;
        // Any button.
        click = new ClickListener(-1) {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                clicks.clicked(index, event.getButton());
            }
        };
        // Else a press let go over the next cell still counts for this one.
        click.setTapSquareSize(0);
        addListener(click);
    }

    int index() {
        return index;
    }

    boolean hovered() {
        return click.isOver();
    }

    /**
     * The slot this is, if the hero's level has not opened it yet.
     */
    Optional<EquipSlot> locked() {
        return InventoryComponent.slotOf(index).filter(slot -> progress.known && !slot.open(progress.level));
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        int x = (int) getX() + 1, y = (int) getY() + 1, side = (int) getWidth() - 2;
        canvas.framed(x, y, side, side, BACK, hovered() ? Color.WHITE : Palette.OUTLINE);
        var item = inventory.get(index).filter(i -> index != held.cell());
        var sprite = item.isPresent() ? Optional.of(sprites.item(item.get().def()))
            : InventoryComponent.slotOf(index).map(slot -> sprites.emptySlot(slot, inventory.hero()));
        sprite.ifPresent(region -> ItemSprite.draw(canvas, region, side, x + side / 2f, y + side / 2f));
        if (locked().isPresent() || held.barredFrom(index)) canvas.fill(DIM, x, y, side, side);
    }
}
