package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.ui.GamePixels;

/**
 * Client side: one entry of the {@link TradeGoods}, looking like a cell of the inventory, empty once it was sold. A click
 * chooses it, which its border shows. As large as it is laid out, its one pixel border included.
 */
final class GoodsCell extends Widget {
    private final GamePixels canvas;
    private final InventorySprites sprites;
    private final TradeGoods goods;
    private final int entry;
    private final ClickListener click;

    GoodsCell(GamePixels canvas, InventorySprites sprites, TradeGoods goods, int entry, Runnable clicked) {
        this.canvas = canvas;
        this.sprites = sprites;
        this.goods = goods;
        this.entry = entry;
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

    int entry() {
        return entry;
    }

    boolean hovered() {
        return click.isOver();
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        int x = (int) getX() + 1, y = (int) getY() + 1, side = (int) getWidth() - 2;
        var item = goods.entries().get(entry).item();
        var border = goods.chosen() == entry ? Palette.GOLD : hovered() && item != null ? Color.WHITE : Palette.OUTLINE;
        canvas.framed(x, y, side, side, CellActor.BACK, border);
        if (item != null) ItemSprite.draw(canvas, sprites.item(item.def()), side, x + side / 2f, y + side / 2f);
    }
}
