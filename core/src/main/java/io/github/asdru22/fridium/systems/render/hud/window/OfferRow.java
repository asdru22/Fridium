package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.Descriptions;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Client side: one offer of an enchanter: the enchantment with its level, its price, what it does, and which level of it
 * on the item it would replace, if any. What the player cannot pay for is grey, its price red. A click on it is for the
 * window to act on, whose choice its border shows. Sizes are in font pixels.
 */
final class OfferRow extends Table {
    private static final int PAD = 1, GAP = 6;

    private final Drawable plain, over, picked;
    private final BooleanSupplier chosen;
    private final ClickListener click;

    /**
     * {@code offer} for {@code item}, its description naming numbers from {@code stats}.
     */
    OfferRow(UiSkin skin, ItemInstance item, Enchant offer, Supplier<StatsComponent> stats, BooleanSupplier affordable,
             BooleanSupplier chosen, Runnable clicked) {
        this.chosen = chosen;
        plain = skin.box(Palette.OUTLINE, CellActor.BACK);
        over = skin.box(Color.WHITE, CellActor.BACK);
        picked = skin.box(Palette.GOLD, CellActor.BACK);
        setBackground(plain);
        padTop(PAD + 1).padBottom(PAD);
        defaults().left();
        add(new WindowText(skin, () -> affordable.getAsBoolean() ? Palette.ENCHANT : Palette.LOCKED,
            () -> ItemTooltip.name(offer))).expandX().spaceRight(GAP);
        add(new WindowText(skin, () -> affordable.getAsBoolean() ? Palette.GOLD : Palette.DENIED,
            () -> Numbers.compact(offer.price()))).row();
        var does = new WindowText(skin, () -> affordable.getAsBoolean() ? Palette.DETAIL : Palette.LOCKED,
            () -> Descriptions.of(offer.def().description(offer.level(), item.level()), stats.get()));
        does.setWrap(true);
        add(does).colspan(2).growX().row();
        int now = item.level(offer.def());
        if (now > 0) add(new WindowText(skin, Color.WHITE,
            () -> Text.get(Txt.ENCHANT_REPLACES, ItemTooltip.name(new Enchant(offer.def(), now))))).colspan(2);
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

    @Override
    public void act(float delta) {
        super.act(delta);
        setBackground(chosen.getAsBoolean() ? picked : click.isOver() ? over : plain);
    }
}
