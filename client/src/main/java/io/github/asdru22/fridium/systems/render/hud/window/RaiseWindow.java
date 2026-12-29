package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.systems.render.hud.NpcWindowSystem;
import io.github.asdru22.fridium.systems.render.hud.RaisePreview;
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
 * Client side: the window of a blacksmith: the player's coins, a row for each of their items below the depth being
 * played, what raising the chosen one changes ({@link RaisePreview}), and a button that does it, all as
 * {@link RaiseChoice} says. A click on a row only chooses it, and a click beside the window does nothing, as in
 * {@link EnchantWindow}. Hovering an item's picture shows its {@link ItemTooltip}. Rows and changes each scroll where
 * there are too many for their room, which they keep while there are none, so nothing moves under the mouse. Sizes are in
 * font pixels.
 */
public final class RaiseWindow extends Popup {
    private static final int PAD = 6, WIDTH = 200, GAP = 2;
    /**
     * Room for the rows, and for what raising the chosen one changes, and the least of each in a low window.
     */
    private static final int ROWS_HEIGHT = 98, ROWS_LEAST = 46, CHANGES_HEIGHT = 48, CHANGES_LEAST = 20;
    private static final int BUTTON_WIDTH = 60, BUTTON_HEIGHT = 14;

    private final GamePixels canvas;
    private final UiSkin skin;
    private final Controls controls;
    private final NpcWindowSystem npcs;
    private final RaiseChoice choice;
    private final ProgressViewComponent progress;
    private final InventoryComponent inventory;
    private final InventorySprites sprites;
    private final Supplier<StatsComponent> stats;
    private final InventoryTooltip tooltip;
    private final List<PickCell> cells = new ArrayList<>();
    private final Table rows = new Table(), changes = new Table();
    private final WheelPane changesPane;
    /**
     * What {@link #rows} were last filled with, and the depth then.
     */
    private List<RaiseChoice.Entry> shown;
    private int shownDepth;
    /**
     * What {@link #changes} was last filled for, null for nothing.
     */
    private RaiseChoice.Entry shownChange;

    /**
     * {@code canvas} is the one {@link GamePixels#onStage}; {@code stats} are the own hero's, for the descriptions.
     */
    public RaiseWindow(GamePixels canvas, UiSkin skin, Controls controls, NpcWindowSystem npcs, RaiseChoice choice,
                       ProgressViewComponent progress, InventoryComponent inventory, InventorySprites sprites,
                       Supplier<StatsComponent> stats) {
        super(skin, Color.CLEAR, Palette.OUTLINE);
        this.canvas = canvas;
        this.skin = skin;
        this.controls = controls;
        this.npcs = npcs;
        this.choice = choice;
        this.progress = progress;
        this.inventory = inventory;
        this.sprites = sprites;
        this.stats = stats;
        tooltip = new InventoryTooltip(canvas);
        window.pad(PAD + 1);
        var head = new Table();
        head.add(new WindowText(skin, Palette.GOLD, () -> npcs.npc() == null ? null : Text.npc(npcs.npc()))).left().expandX();
        head.add(new WindowText(skin, Color.WHITE, () -> Text.get(Txt.TRADE_COINS, Numbers.compact(progress.coins))));
        window.add(head).width(WIDTH).row();
        window.add(new WheelPane(skin, rows.top())).growX().minHeight(ROWS_LEAST).prefHeight(ROWS_HEIGHT)
            .maxHeight(ROWS_HEIGHT).padTop(PAD).row();
        window.add(text(this::noteColor, this::note)).growX().padTop(PAD).row();
        fillChanges();
        changesPane = new WheelPane(skin, changes.top());
        window.add(changesPane).growX().minHeight(CHANGES_LEAST).prefHeight(CHANGES_HEIGHT).maxHeight(CHANGES_HEIGHT)
            .padTop(GAP).row();
        var buttons = new Table();
        buttons.defaults().size(BUTTON_WIDTH, BUTTON_HEIGHT).space(GAP);
        buttons.add(new PushButton(skin, Txt.RAISE_DO, choice::canAsk, choice::raise));
        buttons.add(new PushButton(skin, Txt.TRADE_CLOSE, () -> true, npcs::close));
        window.add(buttons).padTop(PAD);
    }

    /**
     * Fills the rows again when an item came, went, moved or was raised, and the changes when another one is chosen.
     */
    @Override
    public void act(float delta) {
        var entries = choice.entries();
        if (!entries.equals(shown) || choice.depth() != shownDepth) {
            shown = entries;
            shownDepth = choice.depth();
            fillRows();
        }
        var now = choice.entry().orElse(null);
        if (!Objects.equals(now, shownChange)) {
            shownChange = now;
            fillChanges();
            changesPane.setScrollY(0);
        }
        super.act(delta);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        super.draw(batch, parentAlpha);
        cells.stream().filter(PickCell::hovered).findFirst().ifPresentOrElse(this::explain, tooltip::clear);
    }

    /**
     * A row for each item that can be raised, or a line saying why there is none.
     */
    private void fillRows() {
        rows.clearChildren();
        cells.clear();
        rows.defaults().growX().spaceBottom(GAP);
        if (shown.isEmpty()) rows.add(text(() -> Palette.LOCKED, () -> choice.depth() == 0
            ? Text.get(Txt.RAISE_NOWHERE) : Text.get(Txt.RAISE_NOTHING, choice.depth())));
        for (var entry : shown) {
            var row = new RaiseRow(canvas, skin, sprites, entry, () -> entry.price() <= progress.coins,
                () -> choice.cell() == entry.cell(), () -> choose(entry.cell()));
            cells.add(row.cell());
            rows.add(row).row();
        }
    }

    /**
     * What raising the chosen item changes, a line each, or a line warning that nothing does.
     */
    private void fillChanges() {
        changes.clearChildren();
        changes.defaults().growX().spaceBottom(GAP);
        if (shownChange == null) {
            changes.add(text(() -> Palette.LOCKED,
                () -> Text.get(Txt.TRADE_HINT, controls.label(Action.DETAILS_MODIFIER))));
            return;
        }
        var lines = RaisePreview.of(shownChange.item(), shownChange.to(), stats.get());
        if (lines.isEmpty()) changes.add(text(() -> Palette.DENIED, () -> Text.get(Txt.RAISE_SAME)));
        for (var line : lines) changes.add(text(line::color, line::text)).row();
    }

    private void choose(int cell) {
        choice.choose(cell);
        if (choice.cell() == cell) skin.play(Sounds.UI_ITEM);
    }

    /**
     * Why the last request was refused, else the name of the chosen item, else what to do, if there is anything.
     */
    private String note() {
        if (npcs.refusal() != null) return Text.get(npcs.refusal());
        return choice.entry().map(entry -> Text.item(entry.item().def()))
            .orElseGet(() -> choice.entries().isEmpty() ? null : Text.get(Txt.TRADE_PICK));
    }

    private Color noteColor() {
        if (npcs.refusal() != null) return Palette.DENIED;
        return choice.entry().map(entry -> RarityLooks.color(entry.item().def().rarity())).orElse(Palette.LOCKED);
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
