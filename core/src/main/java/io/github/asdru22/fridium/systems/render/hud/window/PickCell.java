package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Client side: a cell showing an item to choose in an NPC's window, looking like a cell of the inventory. A click on it
 * is for the window to act on, whose choice its border shows. As large as it is laid out, its one pixel border included.
 */
final class PickCell extends Widget {
    private final GamePixels canvas;
    private final InventorySprites sprites;
    private final int index;
    private final TextureRegion empty;
    private final Supplier<ItemInstance> item;
    private final BooleanSupplier chosen;
    private final ClickListener click;

    /**
     * Cell number {@code index}, showing {@code item}, asked every frame, or {@code empty} while that is null; either may
     * be null.
     */
    PickCell(GamePixels canvas, InventorySprites sprites, int index, TextureRegion empty, Supplier<ItemInstance> item,
             BooleanSupplier chosen, Runnable clicked) {
        this.canvas = canvas;
        this.sprites = sprites;
        this.index = index;
        this.empty = empty;
        this.item = item;
        this.chosen = chosen;
        click = new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                clicked.run();
            }
        };
        // Else a press let go over the next cell still counts for this one.
        click.setTapSquareSize(0);
        addListener(click);
    }

    int index() {
        return index;
    }

    /**
     * What it shows, or null while empty.
     */
    ItemInstance item() {
        return item.get();
    }

    /**
     * Whether the mouse is on it while there is an item in it.
     */
    boolean hovered() {
        return click.isOver() && item() != null;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        int x = (int) getX() + 1, y = (int) getY() + 1, side = (int) getWidth() - 2;
        var border = chosen.getAsBoolean() ? Palette.GOLD : hovered() ? Color.WHITE : Palette.OUTLINE;
        canvas.framed(x, y, side, side, CellActor.BACK, border);
        var region = item() == null ? empty : sprites.item(item().def());
        if (region != null) ItemSprite.draw(canvas, region, side, x + side / 2f, y + side / 2f);
    }
}
