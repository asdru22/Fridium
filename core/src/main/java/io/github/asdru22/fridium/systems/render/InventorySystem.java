package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.render.RarityLooks;
import io.github.asdru22.fridium.render.Palette;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.net.Protocol;

import java.util.function.BooleanSupplier;

/**
 * Client side: the inventory screen. I opens and closes it; while it is open it takes the mouse ({@link #isOpen}).
 * The hero idles on the left, its equipment slots stand in a column beside it, the bag's
 * {@link InventoryComponent#ROWS} by {@link InventoryComponent#COLUMNS} cells on the right, and its {@link StatsPanel}
 * runs below. The stats are worked out here from the hero, its unlocked skills and worn items as the server last
 * reported them ({@link Hero#stats}), so timed effects do not show. A left click picks an item up and a second one puts
 * it down, swapping with whatever is there; a right click equips a bag item or puts an equipped one back in the bag, and
 * with Shift held sells a bag item at once ({@link Protocol.SellItem}). Each move is
 * sent as {@link Protocol.MoveItem}; the server checks it and answers with the new {@link Protocol.InventoryState}, so
 * nothing moves on screen until it agrees. A held item is only let go in a cell it fits; clicked elsewhere, it stays
 * held; equip slots it cannot go in, for its type or the hero's level, are dimmed. Hovering an item shows its {@link ItemTooltip}, detailed while Ctrl is held; one taller than the window scrolls
 * with the mouse wheel, which only an {@link InputProcessor} hears ({@link #input}). Sizes are in game pixels, drawn as
 * whole screen pixels like {@link SkillTreeSystem}. Add it before the skill tree, which closes it while open.
 */
public final class InventorySystem implements GameSystem {
    private static final int CELL = 11, GAP = 2;
    /**
     * Game pixels between the equipment column and the bag.
     */
    private static final int GROUP_GAP = 10;
    private static final int PAD = 6, MARGIN = 8;
    /**
     * How many times its size in the world the hero is drawn, and its frame in game pixels.
     */
    private static final int PORTRAIT_SCALE = 2;
    private static final int PORTRAIT_W = HeroPortrait.WIDTH * PORTRAIT_SCALE;
    private static final int PORTRAIT_H = HeroPortrait.HEIGHT * PORTRAIT_SCALE;
    /**
     * Game pixels from one text line's top to the next's.
     */
    private static final int LINE = PixelFont.HEIGHT + 3;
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
    /**
     * The tooltip's outline colour, refilled each frame.
     */
    private final Color tooltipOutline = new Color();
    private final PixelKit kit;
    private final Viewport viewport;
    private final GameClient client;
    private final InventoryComponent inventory;
    private final ProgressViewComponent progress;
    private final InventorySprites sprites;
    private final SkillsComponent skills;
    private final HeroDef hero;
    private final HeroPortrait portrait;
    private final StatsPanel stats;
    /**
     * Whether another screen, such as the skill tree, is open: this one then closes and ignores I.
     */
    private final BooleanSupplier blocked;
    private final Protocol.MoveItem move = new Protocol.MoveItem();
    private final Protocol.SellItem sell = new Protocol.SellItem();

    private boolean open;
    /**
     * Cell of the item picked up, or -1.
     */
    private int held = -1;

    /**
     * Per frame: the whole-number scale, the mouse in game pixels with the origin at the window's bottom-left corner,
     * and the panel's bottom-left corner.
     */
    private int size;
    private float mouseX, mouseY;
    private int panelX, panelY;
    /**
     * Top of the row of portrait, slots and bag, in game pixels.
     */
    private int rowTop;
    /**
     * Seconds the portrait has idled.
     */
    private float time;

    /**
     * The cell whose tooltip is shown, or -1, and whether it is detailed: either changing scrolls back to the top.
     */
    private int tooltipCell = -1;
    private boolean tooltipDetailed;
    /**
     * Game pixels the tooltip is scrolled up by, and whether it is taller than the window, so the wheel scrolls it.
     */
    private int tooltipScroll;
    private boolean tooltipScrolls;
    /**
     * Wheel clicks heard since the last frame, down positive.
     */
    private float wheel;
    private final InputProcessor input = new InputAdapter() {
        @Override
        public boolean scrolled(float amountX, float amountY) {
            if (!tooltipScrolls) return false;
            wheel += amountY;
            return true;
        }
    };

    public InventorySystem(PixelKit kit, Viewport viewport, GameClient client, InventoryComponent inventory,
                           ProgressViewComponent progress, SkillsComponent skills, InventorySprites sprites, CharacterSprites characters,
                           BooleanSupplier blocked) {
        this.kit = kit;
        this.viewport = viewport;
        this.client = client;
        this.inventory = inventory;
        this.progress = progress;
        this.sprites = sprites;
        this.skills = skills;
        this.hero = Heroes.of(inventory.hero());
        this.portrait = new HeroPortrait(characters, hero);
        this.stats = new StatsPanel(kit);
        this.blocked = blocked;
    }

    /**
     * Hears the mouse wheel; the screen adds it to its input processors.
     */
    public InputProcessor input() {
        return input;
    }

    public boolean isOpen() {
        return open;
    }

    /**
     * Goes back one step: drops the held item if there is one, else closes the screen. Returns false if neither applied.
     */
    public boolean back() {
        if (held >= 0) {
            held = -1;
            return true;
        }
        if (open) {
            open = false;
            return true;
        }
        return false;
    }

    @Override
    public void update(World world, float delta) {
        tooltipScrolls = false;
        time += delta;
        if (blocked.getAsBoolean()) {
            open = false;
            held = -1;
            return;
        }
        if (Gdx.input.isKeyJustPressed(Keys.I)) {
            open = !open;
            held = -1;
        }
        size = Math.max(1, Math.round(Iso.scale(viewport)));
        int width = Gdx.graphics.getWidth() / size, height = Gdx.graphics.getHeight() / size;
        mouseX = Gdx.input.getX() / (float) size;
        mouseY = (Gdx.graphics.getHeight() - Gdx.input.getY()) / (float) size;
        // The held item may be gone once the server answers, for instance after a respawn.
        if (inventory.get(held) == null) held = -1;

        kit.beginScreen();
        if (open) drawScreen(width, height);
        else drawHint(width, height);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
        // Heard while no tooltip took it, the wheel scrolls nothing later.
        wheel = 0;
    }

    private void drawHint(int width, int height) {
        var text = "I: INVENTORY";
        // Under the skill tree's points line, at the top-right corner.
        text(text, width - MARGIN - kit.font().width(text), height - MARGIN - PixelFont.HEIGHT - LINE, TEXT);
    }

    private void drawScreen(int width, int height) {
        int bagWidth = InventoryComponent.COLUMNS * (CELL + GAP) - GAP;
        int columnHeight = EquipSlot.values().length * (CELL + GAP) - GAP;
        int rowHeight = Math.max(columnHeight, PORTRAIT_H);
        stats.set(Hero.stats(hero, skills, inventory));
        int inner = Math.max(PORTRAIT_W + GROUP_GAP + CELL + GROUP_GAP + bagWidth, stats.width());
        int pw = PAD + inner + PAD;
        int ph = PAD + StatsPanel.height() + PAD + rowHeight + PAD + PixelFont.HEIGHT + PAD;
        panelX = (width - pw) / 2;
        panelY = (height - ph) / 2;
        rowTop = panelY + ph - PAD - PixelFont.HEIGHT - PAD;
        framed(panelX, panelY, pw, ph, Palette.PANEL, Palette.OUTLINE);
        text("INVENTORY", panelX + PAD, panelY + ph - PAD - PixelFont.HEIGHT, Palette.GOLD);
        var name = inventory.hero().name();
        text(name, panelX + pw - PAD - kit.font().width(name), panelY + ph - PAD - PixelFont.HEIGHT, Palette.GOLD);

        drawPortrait(panelX + PAD, rowTop - (rowHeight + PORTRAIT_H) / 2);
        stats.draw(panelX + PAD, rowTop - rowHeight - PAD, size);

        int hovered = -1;
        for (int i = 0; i < InventoryComponent.CELLS; i++) {
            if (drawCell(i)) hovered = i;
        }
        handleClicks(hovered, pw, ph);

        if (held >= 0) drawIcon(inventory.get(held).def(), Math.round(mouseX) - CELL / 2, Math.round(mouseY) - CELL / 2);
        else if (hovered >= 0 && inventory.get(hovered) != null) drawTooltip(hovered, width, height);
        else tooltipCell = -1;
    }

    /**
     * The hero's idle animation, bottom-left corner at {@code x}, {@code y}, on a cell-coloured backdrop.
     */
    private void drawPortrait(int x, int y) {
        framed(x, y, PORTRAIT_W, PORTRAIT_H, CELL_BACK, Palette.OUTLINE);
        portrait.draw(kit.batch(), time, x * size, y * size, PORTRAIT_SCALE * size, Color.WHITE);
    }

    private void handleClicks(int hovered, int pw, int ph) {
        boolean left = Gdx.input.isButtonJustPressed(Buttons.LEFT);
        boolean right = !left && Gdx.input.isButtonJustPressed(Buttons.RIGHT);
        if (left) {
            if (hovered < 0) {
                // A click outside the panel puts the item back; inside it, between cells, keeps holding it.
                if (!over(panelX, panelY, pw, ph)) held = -1;
            } else if (held < 0) {
                if (inventory.get(hovered) != null) held = hovered;
            } else if (hovered == held) {
                held = -1;
            } else if (canMove(held, hovered)) {
                send(held, hovered);
                held = -1;
            }
        } else if (right && held < 0 && hovered >= 0) {
            var item = inventory.get(hovered);
            if (item == null) return;
            if (shift()) {
                if (InventoryComponent.slotOf(hovered) != null) return;
                sell.cell = hovered;
                client.send(sell);
                return;
            }
            int to = InventoryComponent.slotOf(hovered) == null
                ? InventoryComponent.slotCell(item.def().type().slot)
                : inventory.firstFree();
            if (to >= 0) send(hovered, to);
        }
    }

    private static boolean shift() {
        return Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT);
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
     * Bottom-left corner of cell {@code index}: slots in a column from the top, the bag in rows from the top.
     */
    private int cellX(int index) {
        var slot = InventoryComponent.slotOf(index);
        int column = panelX + PAD + PORTRAIT_W + GROUP_GAP;
        if (slot != null) return column;
        return column + CELL + GROUP_GAP + (index % InventoryComponent.COLUMNS) * (CELL + GAP);
    }

    private int cellY(int index) {
        int top = rowTop;
        var slot = InventoryComponent.slotOf(index);
        int row = slot != null ? slot.ordinal() : index / InventoryComponent.COLUMNS;
        return top - row * (CELL + GAP) - CELL;
    }

    /**
     * Draws the cell and its item; returns whether the mouse is over it.
     */
    private boolean drawCell(int index) {
        int x = cellX(index), y = cellY(index);
        boolean hover = over(x, y, CELL, CELL);
        framed(x, y, CELL, CELL, CELL_BACK, hover ? TEXT : Palette.OUTLINE);

        // The held item follows the mouse, so its cell already looks empty.
        var item = index == held ? null : inventory.get(index);
        var slot = InventoryComponent.slotOf(index);
        if (item != null) drawIcon(item.def(), x, y);
        else if (slot != null) sprite(sprites.emptySlot(slot, inventory.hero()), x, y);
        if (slot != null && held >= 0 && index != held && !canMove(held, index))
            kit.rect(Color.BLACK, DIM, x * size, y * size, CELL * size, CELL * size);
        return hover;
    }

    /**
     * The item's sprite.
     */
    private void drawIcon(ItemDef itemDef, int x, int y) {
        sprite(sprites.item(itemDef), x, y);
    }

    /**
     * A cell-sized sprite with its bottom-left corner at {@code x}, {@code y} in game pixels.
     */
    private void sprite(TextureRegion region, int x, int y) {
        kit.batch().setColor(Color.WHITE);
        kit.batch().draw(region, x * size, y * size, CELL * size, CELL * size);
    }

    /**
     * The tooltip of the item in {@code cell}, beside the mouse, flipped to its left when it would leave the window and
     * moved to stay inside it. One taller than the window starts at its top and scrolls with the wheel.
     */
    private void drawTooltip(int cell, int width, int height) {
        boolean detailed = Gdx.input.isKeyPressed(Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Keys.CONTROL_RIGHT);
        if (cell != tooltipCell || detailed != tooltipDetailed) {
            tooltipCell = cell;
            tooltipDetailed = detailed;
            tooltipScroll = 0;
            wheel = 0;
        }
        var lines = ItemTooltip.of(inventory.get(cell), inventory, progress.level, detailed);
        int w = 0;
        int h = 0;
        for (var line : lines) {
            w = Math.max(w, Math.round(kit.font().width(line.text()) * line.scale()));
            h += lineHeight(line);
        }
        w += 2 * PAD;
        h += -(LINE - PixelFont.HEIGHT) + 2 * PAD;
        int x = Math.round(mouseX) + 8, y = Math.round(mouseY) - h - 4;
        if (x + w > width) x = Math.round(mouseX) - 8 - w;
        x = Math.max(1, x);
        // A one game pixel border stays inside the window on every side.
        int overflow = h - (height - 2);
        if (overflow > 0) {
            tooltipScrolls = true;
            tooltipScroll = Math.clamp(tooltipScroll + Math.round(wheel * LINE), 0, overflow);
            y = height - 1 - h + tooltipScroll;
        } else {
            tooltipScroll = 0;
            y = Math.clamp(y, 1, height - 1 - h);
        }
        var rarity = RarityLooks.color(inventory.get(cell).def().rarity());
        tooltipOutline.set(rarity.r * TOOLTIP_OUTLINE_SHADE, rarity.g * TOOLTIP_OUTLINE_SHADE,
            rarity.b * TOOLTIP_OUTLINE_SHADE, rarity.a);
        framed(x, y, w, h, Palette.PANEL, tooltipOutline);
        int top = y + h - PAD;
        for (var line : lines) {
            kit.text(line.text(), (x + PAD) * size, (top - textHeight(line)) * size, size * line.scale(), line.color(), 1);
            top -= lineHeight(line);
        }
    }

    /**
     * Game pixels {@code line} takes in a tooltip, the gap below it included: taller for a scaled line.
     */
    private static int lineHeight(ItemTooltip.Line line) {
        return textHeight(line) + (LINE - PixelFont.HEIGHT);
    }

    /**
     * Height of {@code line}'s letters in whole game pixels.
     */
    private static int textHeight(ItemTooltip.Line line) {
        return Math.round(PixelFont.HEIGHT * line.scale());
    }

    private boolean over(int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /**
     * A rectangle in game pixels, origin at the window's bottom-left corner.
     */
    private void fill(Color c, int x, int y, int w, int h) {
        kit.rect(c, 1, x * size, y * size, w * size, h * size);
    }

    /**
     * {@code inside} with a one game pixel border of {@code border} around it.
     */
    private void framed(int x, int y, int w, int h, Color inside, Color border) {
        fill(border, x - 1, y - 1, w + 2, h + 2);
        fill(inside, x, y, w, h);
    }

    private void text(String text, int x, int baseline, Color color) {
        kit.text(text, x * size, baseline * size, size, color, 1);
    }

    private void center(String text, int centerX, int baseline, Color color) {
        text(text, centerX - kit.font().width(text) / 2, baseline, color);
    }
}
