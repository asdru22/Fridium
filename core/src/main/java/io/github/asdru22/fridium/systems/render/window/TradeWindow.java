package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.systems.render.ItemTooltip;
import io.github.asdru22.fridium.systems.render.NpcWindowSystem;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Numbers;
import io.github.asdru22.fridium.ui.stage.Popup;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client side: the window of a merchant: its {@link TradeGoods} in cells with their prices under them, the player's
 * coins, and a button that buys the chosen one. A click on an item only chooses it, as the second click of a double
 * click on the merchant may land on one; a click beside the window does nothing, for the same reason. Hovering an item
 * shows its {@link ItemTooltip}, as in the inventory. Sizes are in font pixels.
 */
public final class TradeWindow extends Popup {
    private static final int PAD = 6, WIDTH = 170, GAP = 2, CELL = 17;
    /**
     * Cells in a row, and how wide the column of each is, for its price.
     */
    private static final int COLUMNS = 5, COLUMN_WIDTH = 32;
    private static final int BUTTON_WIDTH = 60, BUTTON_HEIGHT = 14;

    private final GamePixels canvas;
    private final UiSkin skin;
    private final Controls controls;
    private final NpcWindowSystem npcs;
    private final TradeGoods goods;
    private final ProgressViewComponent progress;
    private final InventoryComponent inventory;
    private final InventorySprites sprites;
    private final Supplier<StatsComponent> stats;
    private final InventoryTooltip tooltip;
    private final List<GoodsCell> cells = new ArrayList<>();
    private final Table shelf = new Table();

    /**
     * {@code canvas} is the one {@link GamePixels#onStage}; {@code stats} are the own hero's, for the tooltips.
     */
    public TradeWindow(GamePixels canvas, UiSkin skin, Controls controls, NpcWindowSystem npcs, TradeGoods goods,
                       ProgressViewComponent progress, InventoryComponent inventory, InventorySprites sprites,
                       Supplier<StatsComponent> stats) {
        super(skin, Color.CLEAR, Palette.OUTLINE);
        this.canvas = canvas;
        this.skin = skin;
        this.controls = controls;
        this.npcs = npcs;
        this.goods = goods;
        this.progress = progress;
        this.inventory = inventory;
        this.sprites = sprites;
        this.stats = stats;
        tooltip = new InventoryTooltip(canvas);
        window.pad(PAD + 1);
        window.defaults().space(GAP);
        window.add(text(() -> Palette.GOLD, () -> npcs.npc() == null ? null : Text.npc(npcs.npc()))).width(WIDTH).row();
        window.add(text(() -> Color.WHITE, () -> Text.get(Txt.TRADE_COINS, Numbers.compact(progress.coins)))).growX().row();
        window.add(shelf).spaceTop(PAD).row();
        window.add(text(this::noteColor, this::note)).growX().spaceTop(PAD).row();
        var buttons = new Table();
        buttons.defaults().size(BUTTON_WIDTH, BUTTON_HEIGHT).space(GAP);
        buttons.add(new PushButton(skin, Txt.TRADE_BUY, goods::canAsk, goods::buy));
        buttons.add(new PushButton(skin, Txt.TRADE_CLOSE, () -> true, npcs::close));
        window.add(buttons).spaceTop(PAD).row();
        window.add(text(() -> Palette.LOCKED,
            () -> Text.get(Txt.TRADE_HINT, controls.label(Action.DETAILS_MODIFIER)))).growX().spaceTop(PAD);
        addListener(new InputListener() {
            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                tooltip.scroll(amountY);
                return true;
            }
        });
    }

    /**
     * Fills the shelf again when the number of entries changed, as with another merchant; the cells ask for the rest.
     */
    @Override
    public void act(float delta) {
        if (cells.size() != goods.entries().size()) stack();
        super.act(delta);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        super.draw(batch, parentAlpha);
        hovered().ifPresentOrElse(this::explain, tooltip::clear);
    }

    private void stack() {
        cells.clear();
        shelf.clearChildren();
        shelf.defaults().width(COLUMN_WIDTH).spaceBottom(GAP);
        for (int i = 0; i < goods.entries().size(); i++) {
            int entry = i;
            var cell = new GoodsCell(canvas, sprites, goods, entry, () -> choose(entry));
            cells.add(cell);
            var column = new Table();
            column.add(cell).size(CELL).row();
            column.add(text(() -> priceColor(entry), () -> price(entry))).growX().spaceTop(GAP);
            shelf.add(column);
            if (i % COLUMNS == COLUMNS - 1) shelf.row();
        }
    }

    private void choose(int entry) {
        goods.choose(entry);
        if (goods.chosen() == entry) skin.play(Sounds.UI_ITEM);
    }

    private String price(int entry) {
        var good = goods.entries().get(entry);
        return good.sold() ? Text.get(Txt.TRADE_SOLD) : Numbers.compact(good.price());
    }

    private Color priceColor(int entry) {
        var good = goods.entries().get(entry);
        if (good.sold()) return Palette.LOCKED;
        return good.price() <= progress.coins ? Palette.GOLD : Palette.DENIED;
    }

    /**
     * Why the last purchase was refused, else the name of what is chosen, else what to do.
     */
    private String note() {
        if (npcs.refusal() != null) return Text.get(npcs.refusal());
        return chosen().map(good -> Text.item(good.item().def())).orElseGet(() -> Text.get(Txt.TRADE_PICK));
    }

    private Color noteColor() {
        if (npcs.refusal() != null) return Palette.DENIED;
        return chosen().map(good -> RarityLooks.color(good.item().def().rarity())).orElse(Palette.LOCKED);
    }

    private Optional<TradeGoods.Entry> chosen() {
        return goods.chosen() == TradeGoods.NONE ? Optional.empty()
            : Optional.of(goods.entries().get(goods.chosen()));
    }

    private Optional<GoodsCell> hovered() {
        return cells.stream().filter(GoodsCell::hovered)
            .filter(cell -> !goods.entries().get(cell.entry()).sold()).findFirst();
    }

    private void explain(GoodsCell cell) {
        boolean detailed = controls.down(Action.DETAILS_MODIFIER);
        var item = goods.entries().get(cell.entry()).item();
        tooltip.item(cell.entry(), detailed, item,
            ItemTooltip.of(item, inventory, stats.get(), progress.level, detailed));
    }

    /**
     * A centred text that goes on in lines under it when it is too wide.
     */
    private WindowText text(Supplier<Color> color, Supplier<String> words) {
        var text = new WindowText(skin, color, words);
        text.setWrap(true);
        text.setAlignment(Align.center);
        return text;
    }
}
