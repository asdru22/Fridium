package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.client.RawInput;
import io.github.asdru22.fridium.combat.DerivedStats;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.entities.EffectSprites;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.render.HudLayout;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.RadialSlot;
import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.systems.render.HeroPortrait;
import io.github.asdru22.fridium.systems.render.ItemTooltip;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.systems.render.TextWrap;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Ui;
import io.github.asdru22.fridium.ui.Numbers;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: the character window's first tab. The hero idles on the left, its equipment slots stand in a grid of
 * {@link #SLOT_COLUMNS} columns beside it, in {@link EquipSlot} order left to right and top to bottom (weapon, helmet,
 * chestplate, boots, artefact 1, artefact 2), and the bag's {@link InventoryComponent#ROWS} by {@link InventoryComponent#COLUMNS} cells on the right.
 * The hero's level shows under the portrait, their coins under it. Below the row, on the left, DPS and true HP, worked out from the
 * hero, its unlocked skills and worn items as the server last reported them, less a worn item being held
 * ({@link Hero#stats}), so timed effects do not count; on the right, the own hero's active effects, each with its icon, name and seconds left, its description
 * and bonuses in a tooltip on hover.
 * <p>
 * A left click picks an item up and a second one puts it down, swapping with whatever is there; a right click equips a
 * bag item or puts an equipped one back in the bag, and with {@link Action#SELL_MODIFIER} held sells a bag item at once
 * ({@link Protocol.SellItem}). {@link Action#DROP_ITEM} over a bag item throws it on the ground for teammates
 * ({@link Protocol.DropItem}). Each move is sent as {@link Protocol.MoveItem}; the server checks it and answers with
 * the new {@link Protocol.InventoryState}, so nothing moves on screen until it agrees. A held item is only let go in a
 * cell it fits; clicked elsewhere in the window, it stays held; equip slots it cannot go in, for its type or the
 * hero's level, are dimmed. A slot the hero's level has not opened yet ({@link EquipSlot#unlock}) is always dimmed,
 * and hovering it names the level it opens at. Hovering an item shows its {@link ItemTooltip}, detailed while
 * {@link Action#DETAILS_MODIFIER} is held; one taller than the window scrolls with the mouse wheel. Sizes are in game
 * pixels.
 */
public final class InventoryTab implements WindowTab {
    /**
     * A cell, its size when the window is too narrow for it, and the gap between cells. An item's sprite is scaled by
     * whole screen pixels to nearly fill the cell, keeping about a one pixel margin.
     */
    private static final int BIG_CELL = 15, SMALL_CELL = InventorySprites.SIZE + 2, GAP = 2;
    /**
     * Columns of the equipment slot grid.
     */
    private static final int SLOT_COLUMNS = 2;
    /**
     * Game pixels between the portrait, the equipment column and the bag, and between the row of them and the summary.
     */
    private static final int GROUP_GAP = 8, SECTION_GAP = 10;
    /**
     * How many times its size in the world the hero is drawn, and the same when the window is too narrow.
     */
    private static final int BIG_PORTRAIT = 3, SMALL_PORTRAIT = 2;
    /**
     * Game pixels from one text line's top to the next's.
     */
    private static final int LINE = PixelFont.LINE;
    /**
     * Width of the summary and of the effects column.
     */
    private static final int SUMMARY_W = 90, EFFECTS_W = 120;
    /**
     * Game pixels between the portrait and the level under it.
     */
    private static final int LEVEL_GAP = 4;
    /**
     * Game pixels between the level and the coins under it, and between the coin icon and its count.
     */
    private static final int COINS_GAP = 2, COIN_ICON_GAP = 1;
    /**
     * An effect row: a {@link RadialSlot} as tall as a HUD slot, then the gap before its text and the next row.
     */
    private static final int EFFECT_ROW = HudLayout.SLOT, EFFECT_GAP = 2, EFFECT_TEXT_GAP = 3;
    /**
     * Widest the description in an effect's tooltip runs before it wraps.
     */
    private static final int DESCRIPTION_WIDTH = 120;
    private static final Color TEXT = Color.WHITE;
    private static final Color CELL_BACK = new Color(0.16f, 0.16f, 0.24f, 1f);
    /**
     * How bright a tooltip's outline is next to its item's rarity colour: 40% darker.
     */
    private static final float TOOLTIP_OUTLINE_SHADE = 0.6f;
    /**
     * Opacity of the black over an equip slot the held item cannot go in.
     */
    private static final float DIM = 0.6f;

    private final Color tooltipOutline = new Color();
    private final PixelKit kit;
    private final GamePixels canvas;
    private final Controls controls;
    private final Ui ui;
    private final RawInput raw;
    private final GameClient client;
    private final InventoryComponent inventory;
    private final ProgressViewComponent progress;
    private final SkillsComponent skills;
    private final InventorySprites sprites;
    private final EffectSprites effectSprites;
    private final HeroDef hero;
    private final HeroPortrait portrait;
    private final AtlasRegion coin;
    private final TooltipBox tooltip;
    private final Protocol.MoveItem move = new Protocol.MoveItem();
    private final Protocol.SellItem sell = new Protocol.SellItem();
    private final Protocol.DropItem drop = new Protocol.DropItem();
    private final Rectangle bounds = new Rectangle();

    /**
     * Cell of the item picked up, or -1.
     */
    private int held = -1;
    /**
     * Per frame: the area drawn in, and the left edge and top of the row of portrait, slots and bag.
     */
    private Area area;
    private int left, rowTop;
    /**
     * Per frame: a cell's side, and how many times its size the portrait is drawn, big unless the area is too narrow.
     */
    private int cell, portraitScale;
    private float time;

    /**
     * The cell whose tooltip is shown, or -1, and whether it is detailed: either changing scrolls back to the top.
     */
    private int tooltipCell = -1;
    private boolean tooltipDetailed;
    /**
     * Game pixels the tooltip is scrolled up by.
     */
    private int tooltipScroll;

    public InventoryTab(GamePixels canvas, Controls controls, Ui ui, RawInput raw, GameClient client,
                        InventoryComponent inventory, ProgressViewComponent progress, SkillsComponent skills,
                        InventorySprites sprites, CharacterSprites characters, EffectSprites effectSprites,
                        AtlasRegion coin) {
        this.coin = coin;
        this.kit = canvas.kit();
        this.canvas = canvas;
        this.controls = controls;
        this.ui = ui;
        this.raw = raw;
        this.client = client;
        this.inventory = inventory;
        this.progress = progress;
        this.skills = skills;
        this.sprites = sprites;
        this.effectSprites = effectSprites;
        this.hero = Heroes.of(inventory.hero());
        this.portrait = new HeroPortrait(characters, hero);
        this.tooltip = new TooltipBox(canvas);
    }

    @Override
    public Txt title() {
        return Txt.WINDOW_INVENTORY;
    }

    @Override
    public Action key() {
        return Action.INVENTORY;
    }

    /**
     * Drops the held item, if there is one.
     */
    @Override
    public boolean back() {
        if (held < 0) return false;
        held = -1;
        return true;
    }

    @Override
    public void reset() {
        held = -1;
        tooltipCell = -1;
    }

    @Override
    public void draw(World world, float delta, Area area) {
        this.area = area;
        time += delta;
        // The held item may be gone once the server answers, for instance after a respawn.
        if (inventory.isEmpty(held)) held = -1;

        cell = BIG_CELL;
        portraitScale = BIG_PORTRAIT;
        if (rowWidth() > area.w()) {
            cell = SMALL_CELL;
            portraitScale = SMALL_PORTRAIT;
        }
        int rowWidth = rowWidth();
        int columnHeight = slotRows() * (cell + GAP) - GAP;
        int portraitH = portraitH() + LEVEL_GAP + PixelFont.HEIGHT + COINS_GAP + coin.originalHeight;
        int rowHeight = Math.max(columnHeight, portraitH);
        left = area.x() + Math.max(0, (area.w() - rowWidth) / 2);
        rowTop = area.top();

        drawPortrait(left, rowTop - (rowHeight - portraitH) / 2 - portraitH());
        int sectionTop = rowTop - rowHeight - SECTION_GAP;
        drawSummary(left, sectionTop);
        int hintTop = drawHint();
        var hoveredEffect = drawEffects(world, left + rowWidth - EFFECTS_W, sectionTop, hintTop);

        int hovered = -1;
        for (int i = 0; i < InventoryComponent.CELLS; i++) {
            if (drawCell(i)) hovered = i;
        }
        handleClicks(hovered);
        handleDrop(hovered);

        if (held >= 0) {
            drawIcon(inventory.get(held).orElseThrow().def(), canvas.mouseX(), canvas.mouseY());
        } else if (hovered >= 0 && !inventory.isEmpty(hovered)) {
            drawItemTooltip(hovered);
        } else if (locked(hovered)) {
            tooltipCell = -1;
            var slot = InventoryComponent.slotOf(hovered).orElseThrow();
            tooltip.draw(List.of(new ItemTooltip.Line(Text.get(Txt.WINDOW_SLOT_LOCKED,
                Integer.toString(LevelRewards.levelOf(slot.unlock))), Palette.LOCKED)), Palette.OUTLINE, 0);
        } else {
            tooltipCell = -1;
            if (hoveredEffect != null) tooltip.draw(hoveredEffect, Palette.OUTLINE, 0);
        }
    }

    /**
     * The keys that act on an item, along the area's bottom in as many lines as it takes; returns their top.
     */
    private int drawHint() {
        var hint = Text.get(Txt.WINDOW_INVENTORY_HINT, controls.label(Action.DETAILS_MODIFIER),
            controls.label(Action.SELL_MODIFIER), controls.label(Action.DROP_ITEM));
        int y = area.y();
        for (var line : TextWrap.lines(kit.font(), hint, area.w()).reversed()) {
            canvas.center(line, area.x() + area.w() / 2, y, Palette.LOCKED);
            y += LINE;
        }
        return y;
    }

    /**
     * Width of the row of portrait, equipment grid and bag at this frame's sizes.
     */
    private int rowWidth() {
        int bagWidth = InventoryComponent.COLUMNS * (cell + GAP) - GAP;
        return portraitW() + GROUP_GAP + slotsWidth() + GROUP_GAP + bagWidth;
    }

    private int slotsWidth() {
        return SLOT_COLUMNS * (cell + GAP) - GAP;
    }

    private static int slotRows() {
        return (EquipSlot.values().length + SLOT_COLUMNS - 1) / SLOT_COLUMNS;
    }

    /**
     * Whether cell {@code index} is an equip slot the hero's level has not opened yet.
     */
    private boolean locked(int index) {
        return progress.known && InventoryComponent.slotOf(index).filter(slot -> !slot.open(progress.level)).isPresent();
    }

    private int portraitW() {
        return HeroPortrait.WIDTH * portraitScale;
    }

    private int portraitH() {
        return HeroPortrait.HEIGHT * portraitScale;
    }

    /**
     * The hero's idle animation, bottom-left corner at {@code x}, {@code y}, on a cell-coloured backdrop, with the
     * hero's level and coins centred under it.
     */
    private void drawPortrait(int x, int y) {
        int size = canvas.scale();
        canvas.framed(x, y, portraitW(), portraitH(), CELL_BACK, Palette.OUTLINE);
        portrait.draw(kit.batch(), time, x * size, y * size, portraitScale * size, Color.WHITE);
        if (!progress.known) return;
        int levelBaseline = y - LEVEL_GAP - PixelFont.HEIGHT;
        canvas.center(Text.get(Txt.WINDOW_LEVEL, Integer.toString(progress.level)), x + portraitW() / 2,
            levelBaseline, Palette.XP_FILL);
        drawCoins(x + portraitW() / 2, levelBaseline - COINS_GAP - coin.originalHeight);
    }

    /**
     * The coin icon with the coin count after it, centred on {@code centerX}, the icon's frame starting at {@code y}.
     */
    private void drawCoins(int centerX, int y) {
        var text = Numbers.compact(progress.coins);
        int textWidth = kit.font().width(text);
        int x = centerX - (textWidth + COIN_ICON_GAP + coin.originalWidth) / 2;
        canvas.text(text, x + coin.originalWidth + COIN_ICON_GAP, y + (coin.originalHeight - PixelFont.HEIGHT) / 2,
            Palette.GOLD);
        // The packer trims empty pixels: the offsets put what is left back in its place within the frame.
        canvas.draw(coin, x + coin.offsetX, y + coin.offsetY,
            coin.getRegionWidth(), coin.getRegionHeight());
    }

    /**
     * DPS and true HP, top-left corner at {@code x}, {@code top}.
     */
    private void drawSummary(int x, int top) {
        // A worn item picked up already looks gone from its slot, so it stops counting at once.
        var stats = Hero.stats(hero, skills, inventory, held);
        figure(Text.get(Txt.WINDOW_DPS), DerivedStats.damagePerSecond(stats), x, top);
        figure(Text.get(Txt.WINDOW_TRUE_HP), DerivedStats.effectiveHealth(stats), x, top - LINE);
    }

    /**
     * {@code label} on the left of the summary and {@code value} on its right, the line's top at {@code top}.
     */
    private void figure(String label, double value, int x, int top) {
        var text = Numbers.compact(value);
        canvas.text(label, x, top - PixelFont.HEIGHT, Palette.GOLD);
        canvas.text(text, x + SUMMARY_W - kit.font().width(text), top - PixelFont.HEIGHT, TEXT);
    }

    /**
     * The own hero's effects as rows under a heading, top-left corner at {@code x}, {@code top}: as many as fit above
     * {@code bottom}. Returns the tooltip of the effect under the mouse, or null.
     */
    private List<ItemTooltip.Line> drawEffects(World world, int x, int top, int bottom) {
        canvas.text(Text.get(Txt.WINDOW_EFFECTS), x, top - PixelFont.HEIGHT, Palette.GOLD);
        top -= LINE + 1;
        var shown = world.firstWith(PlayerComponent.class, EffectIconsComponent.class).filter(i -> i.size() > 0);
        if (shown.isEmpty()) {
            canvas.text(Text.get(Txt.WINDOW_NO_EFFECTS), x, top - PixelFont.HEIGHT, Palette.LOCKED);
            return null;
        }
        var icons = shown.get();
        int size = canvas.scale();
        List<ItemTooltip.Line> hovered = null;
        for (int i = 0; i < icons.size(); i++) {
            int y = top - EFFECT_ROW;
            if (y < bottom) break;
            var effect = icons.effect(i);
            bounds.set(x, y, EFFECTS_W, EFFECT_ROW);
            boolean over = ui.hovering(bounds);
            if (over) hovered = effectLines(effect, icons.power(i));
            RadialSlot.draw(kit, effectSprites.icon(effect), (x + 1) * size, (y + 1) * size, size, icons.progress(i), 1);
            var seconds = Integer.toString((int) Math.ceil(icons.secondsLeft(i)));
            canvas.text(Text.get(Txt.WINDOW_EFFECT_TIME, Text.effect(effect), seconds), x + EFFECT_ROW + EFFECT_TEXT_GAP,
                y + (EFFECT_ROW - PixelFont.HEIGHT) / 2, over ? Palette.GOLD : TEXT);
            top = y - EFFECT_GAP;
        }
        return hovered;
    }

    /**
     * An effect's tooltip: its name, what it does and each stat it changes at {@code power}.
     */
    private List<ItemTooltip.Line> effectLines(EffectDef effect, float power) {
        var lines = new ArrayList<ItemTooltip.Line>();
        lines.add(new ItemTooltip.Line(Text.effect(effect), Palette.GOLD));
        for (var line : TextWrap.lines(kit.font(), Text.effectDescription(effect), DESCRIPTION_WIDTH))
            lines.add(new ItemTooltip.Line(line, Palette.DETAIL));
        var modifiers = effect.stats(power).modifiers();
        if (!modifiers.isEmpty()) lines.add(new ItemTooltip.Line("", Palette.LOCKED));
        for (var m : modifiers) lines.add(new ItemTooltip.Line(ItemTooltip.describe(m), Palette.READY));
        return lines;
    }

    private void handleClicks(int hovered) {
        boolean leftClick = Gdx.input.isButtonJustPressed(Buttons.LEFT);
        boolean right = !leftClick && Gdx.input.isButtonJustPressed(Buttons.RIGHT);
        if (leftClick) {
            if (hovered < 0) {
                // A click outside the window puts the item back; inside it, between cells, keeps holding it.
                if (!canvas.over(area.x(), area.y(), area.w(), area.h())) held = -1;
            } else if (held < 0) {
                if (!inventory.isEmpty(hovered)) held = hovered;
            } else if (hovered == held) {
                held = -1;
            } else if (canMove(held, hovered)) {
                send(held, hovered);
                held = -1;
            }
        } else if (right && held < 0 && hovered >= 0) {
            if (inventory.isEmpty(hovered)) return;
            if (controls.down(Action.SELL_MODIFIER)) {
                if (InventoryComponent.isSlot(hovered)) return;
                sell.cell = hovered;
                client.send(sell);
                return;
            }
            int to = InventoryComponent.isSlot(hovered)
                ? inventory.firstFree()
                : inventory.wearCell(hovered, progress.level);
            if (to >= 0) send(hovered, to);
        }
    }

    private void handleDrop(int hovered) {
        if (held >= 0 || !controls.justPressed(Action.DROP_ITEM)) return;
        if (inventory.isEmpty(hovered) || InventoryComponent.isSlot(hovered)) return;
        drop.cell = hovered;
        client.send(drop);
    }

    private void send(int from, int to) {
        if (!canMove(from, to)) return;
        move.from = from;
        move.to = to;
        client.send(move);
    }

    /**
     * Whether the server will accept this move: the items fit and the hero's level allows wearing them.
     */
    private boolean canMove(int from, int to) {
        return inventory.canMove(from, to) && inventory.levelAllows(from, to, progress.level);
    }

    /**
     * Bottom-left corner of cell {@code index}: slots in a grid from the top left, the bag in rows from the top.
     */
    private int cellX(int index) {
        int slots = left + portraitW() + GROUP_GAP;
        return InventoryComponent.slotOf(index)
            .map(slot -> slots + (slot.ordinal() % SLOT_COLUMNS) * (cell + GAP))
            .orElse(slots + slotsWidth() + GROUP_GAP + (index % InventoryComponent.COLUMNS) * (cell + GAP));
    }

    private int cellY(int index) {
        int row = InventoryComponent.slotOf(index).map(slot -> slot.ordinal() / SLOT_COLUMNS)
            .orElse(index / InventoryComponent.COLUMNS);
        return rowTop - row * (cell + GAP) - cell;
    }

    /**
     * Draws the cell and its item; returns whether the mouse is over it.
     */
    private boolean drawCell(int index) {
        int x = cellX(index), y = cellY(index);
        boolean hover = canvas.over(x, y, cell, cell);
        canvas.framed(x, y, cell, cell, CELL_BACK, hover ? TEXT : Palette.OUTLINE);

        // The held item follows the mouse, so its cell already looks empty.
        var item = inventory.get(index).filter(i -> index != held);
        var slot = InventoryComponent.slotOf(index);
        if (item.isPresent()) drawIcon(item.get().def(), x + cell / 2f, y + cell / 2f);
        else slot.ifPresent(s -> sprite(sprites.emptySlot(s, inventory.hero()), x + cell / 2f, y + cell / 2f));
        if (locked(index) || slot.isPresent() && held >= 0 && index != held && !canMove(held, index)) {
            int size = canvas.scale();
            kit.rect(Color.BLACK, DIM, x * size, y * size, cell * size, cell * size);
        }
        return hover;
    }

    private void drawIcon(ItemDef itemDef, float centerX, float centerY) {
        sprite(sprites.item(itemDef), centerX, centerY);
    }

    /**
     * An item-sized sprite centred on {@code centerX}, {@code centerY} in game pixels, each of its pixels a whole
     * number of screen pixels, as many as fill the cell short of a one pixel margin.
     */
    private void sprite(TextureRegion region, float centerX, float centerY) {
        int size = canvas.scale();
        int pixel = Math.max(1, Math.round((cell - 2) * size / (float) InventorySprites.SIZE));
        int side = InventorySprites.SIZE * pixel;
        kit.batch().setColor(Color.WHITE);
        kit.batch().draw(region, Math.round(centerX * size - side / 2f), Math.round(centerY * size - side / 2f),
            side, side);
    }

    /**
     * The tooltip of the item in {@code cell}, outlined in a shade of its rarity's colour. One taller than the window
     * scrolls with the wheel.
     */
    private void drawItemTooltip(int cell) {
        boolean detailed = controls.down(Action.DETAILS_MODIFIER);
        if (cell != tooltipCell || detailed != tooltipDetailed) {
            tooltipCell = cell;
            tooltipDetailed = detailed;
            tooltipScroll = 0;
        }
        var item = inventory.get(cell).orElseThrow();
        var lines = ItemTooltip.of(item, inventory, Hero.stats(hero, skills, inventory), progress.level, detailed);
        var rarity = RarityLooks.color(item.def().rarity());
        tooltipOutline.set(rarity.r * TOOLTIP_OUTLINE_SHADE, rarity.g * TOOLTIP_OUTLINE_SHADE,
            rarity.b * TOOLTIP_OUTLINE_SHADE, rarity.a);
        tooltipScroll += Math.round(raw.scrolled() * TooltipBox.LINE);
        int overflow = tooltip.draw(lines, tooltipOutline, tooltipScroll);
        tooltipScroll = Math.clamp(tooltipScroll, 0, overflow);
    }
}
