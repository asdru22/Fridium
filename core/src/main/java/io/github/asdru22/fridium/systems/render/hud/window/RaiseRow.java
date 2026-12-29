package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.function.BooleanSupplier;

/**
 * Client side: one item a blacksmith can raise: its picture, its name, its level now and then, whether it is worn, and
 * the price, red when the player cannot pay it. A click on it is for the window to act on, whose choice its border shows.
 * Sizes are in font pixels.
 */
final class RaiseRow extends Table {
    private static final int PAD = 1, GAP = 4, CELL = InventorySprites.SIZE + 4;

    private final Drawable plain, over, picked;
    private final BooleanSupplier chosen;
    private final ClickListener click;
    private final PickCell cell;

    RaiseRow(GamePixels canvas, UiSkin skin, InventorySprites sprites, RaiseChoice.Entry entry, BooleanSupplier affordable,
             BooleanSupplier chosen, Runnable clicked) {
        this.chosen = chosen;
        plain = skin.box(Palette.OUTLINE, CellActor.BACK);
        over = skin.box(Color.WHITE, CellActor.BACK);
        picked = skin.box(Palette.GOLD, CellActor.BACK);
        setBackground(plain);
        pad(PAD + 1);
        // A click on the picture is one on the row.
        cell = new PickCell(canvas, sprites, entry.cell(), null, entry::item, () -> false, () -> {
        });
        add(cell).size(CELL).spaceRight(GAP);
        var words = new Table();
        words.defaults().left();
        words.add(new WindowText(skin, RarityLooks.color(entry.item().def().rarity()),
            () -> Text.item(entry.item().def()))).row();
        words.add(new WindowText(skin, Palette.DETAIL, () -> Text.get(
            entry.worn() ? Txt.RAISE_LEVEL_WORN : Txt.RAISE_LEVEL, entry.item().level(), entry.to())));
        add(words).left().expandX().spaceRight(GAP);
        add(new WindowText(skin, () -> affordable.getAsBoolean() ? Palette.GOLD : Palette.DENIED,
            () -> Numbers.compact(entry.price())));
        setTouchable(Touchable.enabled);
        click = new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                clicked.run();
            }
        };
        // Else a press let go over the next row still counts for this one.
        click.setTapSquareSize(0);
        addListener(click);
    }

    /**
     * The picture of the item.
     */
    PickCell cell() {
        return cell;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        setBackground(chosen.getAsBoolean() ? picked : click.isOver() ? over : plain);
    }
}
