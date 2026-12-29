package io.github.asdru22.fridium.systems.render.hud.window;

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
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.systems.render.hud.NpcWindowSystem;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.stage.Popup;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WheelPane;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Client side: the window of an enchanter: the player's coins, their worn items and bag, under them the offers of the
 * chosen item, and a button that buys the chosen one, all as {@link EnchantChoice} says. A click on an item or an offer
 * only chooses it, and a click beside the window does nothing, as in {@link TradeWindow}. Hovering an item shows its
 * {@link ItemTooltip}. The offers scroll where the window is too low for them, and keep their room while there are none,
 * so nothing moves under the mouse. Sizes are in font pixels.
 */
public final class EnchantWindow extends Popup {
    private static final int PAD = 6, WIDTH = 200, GAP = 2, CELL = InventorySprites.SIZE + 4;
    private static final int SLOT_COLUMNS = 2;
    /**
     * Room for the offers: three with a line about each, and the least of it in a low window.
     */
    private static final int OFFERS_HEIGHT = 79, OFFERS_LEAST = 30;
    private static final int BUTTON_WIDTH = 60, BUTTON_HEIGHT = 14;

    private final UiSkin skin;
    private final Controls controls;
    private final NpcWindowSystem npcs;
    private final EnchantChoice choice;
    private final ProgressViewComponent progress;
    private final InventoryComponent inventory;
    private final Supplier<StatsComponent> stats;
    private final InventoryTooltip tooltip;
    private final List<PickCell> cells = new ArrayList<>();
    private final Table offers = new Table();
    private final WheelPane pane;
    /**
     * The item {@link #offers} was last filled for, null for none.
     */
    private ItemInstance shown;

    /**
     * {@code canvas} is the one {@link GamePixels#onStage}; {@code stats} are the own hero's, for the descriptions.
     */
    public EnchantWindow(GamePixels canvas, UiSkin skin, Controls controls, NpcWindowSystem npcs, EnchantChoice choice,
                         ProgressViewComponent progress, InventoryComponent inventory, InventorySprites sprites,
                         Supplier<StatsComponent> stats) {
        super(skin, Color.CLEAR, Palette.OUTLINE);
        this.skin = skin;
        this.controls = controls;
        this.npcs = npcs;
        this.choice = choice;
        this.progress = progress;
        this.inventory = inventory;
        this.stats = stats;
        tooltip = new InventoryTooltip(canvas);
        for (int i = 0; i < InventoryComponent.CELLS; i++) cells.add(cell(canvas, sprites, i));
        window.pad(PAD + 1);
        var head = new Table();
        head.add(new WindowText(skin, Palette.GOLD, () -> npcs.npc() == null ? null : Text.npc(npcs.npc()))).left().expandX();
        head.add(new WindowText(skin, Color.WHITE, () -> Text.get(Txt.TRADE_COINS, Numbers.compact(progress.coins))));
        window.add(head).width(WIDTH).row();
        var items = new Table();
        items.add(grid(InventoryComponent.BAG, InventoryComponent.CELLS, SLOT_COLUMNS)).top().spaceRight(PAD);
        items.add(grid(0, InventoryComponent.BAG, InventoryComponent.COLUMNS));
        window.add(items).padTop(PAD).row();
        window.add(text(this::noteColor, this::note)).growX().padTop(PAD).row();
        fill();
        pane = new WheelPane(skin, offers.top());
        window.add(pane).growX().minHeight(OFFERS_LEAST).prefHeight(OFFERS_HEIGHT).maxHeight(OFFERS_HEIGHT)
            .padTop(GAP).row();
        var buttons = new Table();
        buttons.defaults().size(BUTTON_WIDTH, BUTTON_HEIGHT).space(GAP);
        buttons.add(new PushButton(skin, Txt.ENCHANT_BUY, choice::canAsk, choice::buy));
        buttons.add(new PushButton(skin, Txt.TRADE_CLOSE, () -> true, npcs::close));
        window.add(buttons).padTop(PAD);
        addListener(new InputListener() {
            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                tooltip.scroll(amountY);
                return true;
            }
        });
    }

    private PickCell cell(GamePixels canvas, InventorySprites sprites, int index) {
        var empty = InventoryComponent.slotOf(index).map(slot -> sprites.emptySlot(slot, inventory.hero())).orElse(null);
        return new PickCell(canvas, sprites, index, empty, () -> inventory.get(index).orElse(null),
            () -> choice.cell() == index, () -> choose(index));
    }

    /**
     * The cells from {@code first} up to {@code end} in rows of {@code columns}.
     */
    private Table grid(int first, int end, int columns) {
        var grid = new Table();
        grid.defaults().size(CELL);
        for (int i = first; i < end; i++) {
            grid.add(cells.get(i));
            if ((i - first) % columns == columns - 1) grid.row();
        }
        return grid;
    }

    /**
     * Fills the offers again when another item is chosen, or it was enchanted.
     */
    @Override
    public void act(float delta) {
        var now = choice.item().orElse(null);
        if (!Objects.equals(now, shown)) {
            shown = now;
            fill();
            pane.setScrollY(0);
        }
        super.act(delta);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        super.draw(batch, parentAlpha);
        cells.stream().filter(PickCell::hovered).findFirst().ifPresentOrElse(this::explain, tooltip::clear);
    }

    /**
     * The offers of the item {@link #shown}, a row each, or a line saying why there are none.
     */
    private void fill() {
        offers.clearChildren();
        offers.defaults().growX().spaceBottom(GAP);
        if (shown == null) offers.add(text(() -> Palette.LOCKED,
            () -> Text.get(Txt.TRADE_HINT, controls.label(Action.DETAILS_MODIFIER))));
        else if (choice.offers().isEmpty())
            offers.add(text(() -> Palette.LOCKED, () -> Text.get(Txt.ENCHANT_NOTHING)));
        for (int i = 0; i < choice.offers().size(); i++) {
            int index = i;
            var offer = choice.offers().get(i);
            offers.add(new OfferRow(skin, shown, offer, stats, () -> offer.price() <= progress.coins,
                () -> choice.offer() == index, () -> chooseOffer(index))).row();
        }
    }

    private void choose(int cell) {
        choice.choose(cell);
        if (choice.cell() == cell) skin.play(Sounds.UI_ITEM);
    }

    private void chooseOffer(int index) {
        choice.chooseOffer(index);
        if (choice.offer() == index) skin.play(Sounds.UI_ITEM);
    }

    /**
     * Why the last purchase was refused, else the name of the chosen item, else what to do.
     */
    private String note() {
        if (npcs.refusal() != null) return Text.get(npcs.refusal());
        return choice.item().map(item -> Text.item(item.def())).orElseGet(() -> Text.get(Txt.TRADE_PICK));
    }

    private Color noteColor() {
        if (npcs.refusal() != null) return Palette.DENIED;
        return choice.item().map(item -> RarityLooks.color(item.def().rarity())).orElse(Palette.LOCKED);
    }

    private void explain(PickCell cell) {
        boolean detailed = controls.down(Action.DETAILS_MODIFIER);
        tooltip.item(cell.index(), detailed, cell.item(),
            ItemTooltip.of(cell.item(), inventory, stats.get(), detailed));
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
