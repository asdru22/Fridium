package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.SpriteDrawable;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.combat.DerivedStats;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.content.heroes.HeroBaseStats;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.looks.CharacterSprites;
import io.github.asdru22.fridium.looks.EffectSprites;
import io.github.asdru22.fridium.looks.InventorySprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.HeroPortrait;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.systems.render.hud.WindowTab;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;

/**
 * Client side: the character window's first tab. The hero idles on the left, its equipment slots stand in a grid of
 * {@link #SLOT_COLUMNS} columns beside it, in {@link EquipSlot} order left to right and top to bottom (weapon, helmet,
 * chestplate, boots, artefact 1, artefact 2), and the bag's {@link InventoryComponent#ROWS} by {@link InventoryComponent#COLUMNS} cells on the right.
 * The hero's level shows under the portrait, their coins under it. Below the row, on the left, DPS and true HP, worked out from the
 * hero's base stats, its unlocked skills and worn items as the server last reported them, less a worn item being held
 * ({@link Hero#stats}), so timed effects do not count; on the right, the own hero's {@link EffectsColumn}.
 * <p>
 * A left click picks an item up and a second one puts it down, swapping with whatever is there ({@link HeldItem}); a right click equips a
 * bag item or puts an equipped one back in the bag, and with {@link Action#SELL_MODIFIER} held sells a bag item at once
 * ({@link Protocol.SellItem}); the sell cursor shows over an item such a click would sell. {@link Action#DROP_ITEM} over a bag item throws it on the ground for teammates
 * ({@link Protocol.DropItem}). Each move is sent as {@link Protocol.MoveItem}; the server checks it and answers with
 * the new {@link Protocol.InventoryState}, so nothing moves on screen until it agrees. A held item is only let go in a
 * cell it fits; clicked elsewhere in the page, it stays held. Hovering a slot the hero's level has not opened yet
 * ({@link EquipSlot#unlock}) names the level it opens at. Hovering an item shows its {@link ItemTooltip}, detailed while
 * {@link Action#DETAILS_MODIFIER} is held; one taller than the window scrolls with the mouse wheel. Sizes are in font
 * pixels.
 */
public final class InventoryTab implements WindowTab {
    /**
     * Side of a cell with its border, and the same when the page is too narrow for it.
     */
    private static final int BIG_CELL = 17, SMALL_CELL = InventorySprites.SIZE + 4;
    /**
     * Columns of the equipment slot grid.
     */
    private static final int SLOT_COLUMNS = 2;
    /**
     * Between the portrait, the equipment slots and the bag, and between the row of them and the summary.
     */
    private static final int GROUP_GAP = 6, SECTION_GAP = 9;
    /**
     * How many times its size in the world the hero is drawn, and the same when the page is too narrow.
     */
    private static final int BIG_PORTRAIT = 3, SMALL_PORTRAIT = 2;
    private static final int SUMMARY_WIDTH = 90;
    /**
     * Between the coin icon and its count.
     */
    private static final int COIN_GAP = 1;

    private final GamePixels canvas;
    private final UiSkin skin;
    private final Controls controls;
    private final GameClient client;
    private final InventoryComponent inventory;
    private final ProgressViewComponent progress;
    private final HeroBaseStats baseStats;
    private final SkillsComponent skills;
    private final InventorySprites sprites;
    private final HeroDef hero;
    private final HeroPortrait portrait;
    private final AtlasRegion coin, sellCursor;
    private final HeldItem held;
    private final EffectsColumn effects;
    private final InventoryTooltip tooltip;
    private final List<CellActor> cells = new ArrayList<>();
    private final Page page = new Page();

    /**
     * {@code canvas} is the one {@link GamePixels#onStage}; {@code effects} are the own hero's, if it has any.
     */
    public InventoryTab(GamePixels canvas, UiSkin skin, Controls controls, GameClient client,
                        InventoryComponent inventory, ProgressViewComponent progress, HeroBaseStats baseStats,
                        SkillsComponent skills, InventorySprites sprites, CharacterSprites characters,
                        EffectSprites effectSprites,
                        AtlasRegion coin, AtlasRegion sellCursor, Supplier<Optional<EffectIconsComponent>> effects) {
        this.canvas = canvas;
        this.skin = skin;
        this.controls = controls;
        this.client = client;
        this.inventory = inventory;
        this.progress = progress;
        this.baseStats = baseStats;
        this.skills = skills;
        this.sprites = sprites;
        this.coin = coin;
        this.sellCursor = sellCursor;
        hero = Heroes.of(inventory.hero());
        portrait = new HeroPortrait(characters, hero);
        held = new HeldItem(inventory, () -> progress.level);
        this.effects = new EffectsColumn(canvas, effectSprites, effects);
        tooltip = new InventoryTooltip(canvas);
        for (int i = 0; i < InventoryComponent.CELLS; i++)
            cells.add(new CellActor(canvas, sprites, inventory, progress, held, i, this::clicked));
    }

    @Override
    public Txt title() {
        return Txt.WINDOW_INVENTORY;
    }

    @Override
    public Action key() {
        return Action.INVENTORY;
    }

    @Override
    public Actor actor() {
        return page;
    }

    /**
     * Drops the held item, if there is one.
     */
    @Override
    public boolean back() {
        boolean dropped = held.drop();
        if (dropped) skin.play(Sounds.UI_ITEM);
        return dropped;
    }

    @Override
    public void reset() {
        held.drop();
        tooltip.clear();
    }

    /**
     * Puts the held item back.
     */
    @Override
    public void clickedBeside() {
        back();
    }

    @Override
    public Optional<AtlasRegion> cursor() {
        int cell = hovered().map(CellActor::index).orElse(-1);
        boolean sells = controls.down(Action.SELL_MODIFIER) && held.cell() < 0 && !inventory.isEmpty(cell)
            && !InventoryComponent.isSlot(cell);
        return sells ? Optional.of(sellCursor) : Optional.empty();
    }

    private void clicked(int cell, int button) {
        if (button == Buttons.LEFT) hold(cell);
        else if (button == Buttons.RIGHT && held.cell() < 0 && !inventory.isEmpty(cell)) {
            if (controls.down(Action.SELL_MODIFIER)) sell(cell);
            else wear(cell);
        }
    }

    /**
     * Picks up what is in {@code cell}, or puts the held item there.
     */
    private void hold(int cell) {
        int before = held.cell();
        var move = held.click(cell);
        if (move.isPresent()) send(move.get().from(), move.get().to());
        else if (held.cell() != before) skin.play(Sounds.UI_ITEM);
        else if (before >= 0) skin.play(Sounds.UI_REFUSED);
    }

    /**
     * Equips a bag item, or puts an equipped one back in the bag.
     */
    private void wear(int cell) {
        int to = InventoryComponent.isSlot(cell) ? inventory.firstFree() : inventory.wearCell(cell, progress.level);
        if (to >= 0 && held.canMove(cell, to)) send(cell, to);
        else skin.play(Sounds.UI_REFUSED);
    }

    private void send(int from, int to) {
        boolean worn = InventoryComponent.isSlot(from) || InventoryComponent.isSlot(to);
        skin.play(worn ? Sounds.UI_EQUIP : Sounds.UI_ITEM);
        var move = new Protocol.MoveItem();
        move.from = from;
        move.to = to;
        client.send(move);
    }

    private void sell(int cell) {
        var item = inventory.get(cell);
        if (InventoryComponent.isSlot(cell) || item.isEmpty()) {
            skin.play(Sounds.UI_REFUSED);
            return;
        }
        skin.play(Sounds.UI_SELL);
        var sell = new Protocol.SellItem();
        sell.cell = cell;
        sell.seen = item.get().stamp();
        client.send(sell);
    }

    /**
     * Throws the bag item under the mouse on the ground.
     */
    private void throwAway() {
        int cell = hovered().map(CellActor::index).orElse(-1);
        if (held.cell() >= 0 || inventory.isEmpty(cell) || InventoryComponent.isSlot(cell)) return;
        var drop = new Protocol.DropItem();
        drop.cell = cell;
        drop.seen = inventory.get(cell).orElseThrow().stamp();
        client.send(drop);
    }

    private Optional<CellActor> hovered() {
        return cells.stream().filter(CellActor::hovered).findFirst();
    }

    /**
     * What follows the mouse: the held item, else what is under it explained.
     */
    private void drawAtMouse() {
        var item = held.item();
        if (item.isPresent()) {
            tooltip.clear();
            ItemSprite.draw(canvas, sprites.item(item.get().def()), (int) cells.getFirst().getWidth() - 2,
                canvas.mouseX(), canvas.mouseY());
            return;
        }
        var cell = hovered();
        int index = cell.map(CellActor::index).orElse(-1);
        var locked = cell.flatMap(CellActor::locked);
        if (!inventory.isEmpty(index)) drawTooltip(index);
        else if (locked.isPresent()) tooltip.locked(locked.get());
        else effects.hovered().ifPresentOrElse(tooltip::effect, tooltip::clear);
    }

    private void drawTooltip(int cell) {
        boolean detailed = controls.down(Action.DETAILS_MODIFIER);
        var item = inventory.get(cell).orElseThrow();
        tooltip.item(cell, detailed, item,
            ItemTooltip.of(item, inventory, Hero.stats(baseStats.current(), skills, inventory), detailed));
    }

    /**
     * Lays everything out again when its width changes, in large or small cells.
     */
    private final class Page extends Table {
        Page() {
            top();
            // Else a click between two cells would count as one beside the page.
            setTouchable(Touchable.enabled);
            addListener(new InputListener() {
                @Override
                public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                    tooltip.scroll(amountY);
                    return true;
                }
            });
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            if (controls.justPressed(Action.DROP_ITEM)) throwAway();
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            super.draw(batch, parentAlpha);
            drawAtMouse();
        }

        @Override
        protected void sizeChanged() {
            super.sizeChanged();
            clearChildren();
            var row = row(BIG_CELL, BIG_PORTRAIT);
            if (row.getPrefWidth() > getWidth()) row = row(SMALL_CELL, SMALL_PORTRAIT);
            add(row).row();
            var below = new Table();
            below.add(summary()).width(SUMMARY_WIDTH).top();
            below.add(effects).growY().expandX().right();
            add(below).fill().expandY().padTop(SECTION_GAP).row();
            var hint = new WindowText(skin, Palette.LOCKED, () -> Text.get(Txt.WINDOW_INVENTORY_HINT,
                controls.label(Action.DETAILS_MODIFIER), controls.label(Action.SELL_MODIFIER),
                controls.label(Action.DROP_ITEM)));
            hint.setWrap(true);
            hint.setAlignment(Align.center);
            add(hint).fillX();
        }

        /**
         * The portrait, the equipment slots and the bag.
         */
        private Table row(int cell, int portraitScale) {
            var row = new Table();
            row.defaults().spaceRight(GROUP_GAP);
            row.add(hero(portraitScale));
            row.add(grid(InventoryComponent.BAG, InventoryComponent.CELLS, SLOT_COLUMNS, cell)).top();
            row.add(grid(0, InventoryComponent.BAG, InventoryComponent.COLUMNS, cell)).top();
            return row;
        }

        /**
         * The cells from {@code first} up to {@code end} in rows of {@code columns}.
         */
        private Table grid(int first, int end, int columns, int size) {
            var grid = new Table();
            grid.defaults().size(size);
            for (int i = first; i < end; i++) {
                grid.add(cells.get(i));
                if ((i - first) % columns == columns - 1) grid.row();
            }
            return grid;
        }

        /**
         * The portrait with the hero's level and coins under it, once the server told them.
         */
        private Table hero(int scale) {
            var image = new PortraitActor(canvas, portrait, scale);
            var level = new WindowText(skin, Palette.XP_FILL,
                () -> Text.get(Txt.WINDOW_LEVEL, Integer.toString(progress.level)));
            level.setAlignment(Align.center);
            var coins = new Table();
            // As a sprite, which puts back the empty pixels the packer trimmed.
            coins.add(new Image(new SpriteDrawable(new AtlasSprite(coin)))).spaceRight(COIN_GAP);
            coins.add(new WindowText(skin, Palette.GOLD, () -> Numbers.compact(progress.coins)));
            var column = new Table() {
                @Override
                public void act(float delta) {
                    level.setVisible(progress.known);
                    coins.setVisible(progress.known);
                    super.act(delta);
                }
            };
            column.add(image).row();
            // No wider than the portrait, so a long level does not push the slots away.
            column.add(level).width(image.getPrefWidth()).row();
            column.add(coins);
            return column;
        }

        private Table summary() {
            var summary = new Table();
            figure(summary, Txt.WINDOW_DPS, DerivedStats::damagePerSecond);
            figure(summary, Txt.WINDOW_TRUE_HP, DerivedStats::effectiveHealth);
            return summary;
        }

        private void figure(Table summary, Txt label, ToDoubleFunction<StatsComponent> value) {
            summary.add(new WindowText(skin, Palette.GOLD, () -> Text.get(label))).left().expandX();
            // A worn item picked up already looks gone from its slot, so it stops counting at once.
            summary.add(new WindowText(skin, Color.WHITE,
                () -> Numbers.compact(value.applyAsDouble(Hero.stats(baseStats.current(), skills, inventory, held.cell()))))).right().row();
        }
    }
}
