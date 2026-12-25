package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatGroup;
import io.github.asdru22.fridium.systems.render.HeroPortrait;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * A row of cards, one per {@link HeroClass}, for the room: the hero's idle animation, an info button, its name, the base stats of its
 * {@link io.github.asdru22.fridium.content.heroes.HeroDef} (those not 0, but for the {@link StatGroup#OTHER} ones, which do not tell heroes apart) and who plays it. Everything comes from the
 * hero's definition, so a new hero gets a card without changes here. Lays itself out in window pixels and says which
 * card is under the mouse.
 */
final class HeroCards {
    private static final HeroClass[] HEROES = HeroClass.values();
    /**
     * Window pixels between cards and from the window's sides, in font pixels.
     */
    private static final int GAP = 4;
    /**
     * Widest a card grows, in font pixels.
     */
    private static final int MAX_WIDTH = 80;
    /**
     * How many times larger than the text the hero is drawn.
     */
    private static final int SPRITE_SCALE = 2;
    /**
     * Side of the square info button, in font pixels.
     */
    private static final int INFO_SIZE = 9;
    /**
     * Fewest font pixels between a card's number and its hero's name.
     */
    private static final int NUMBER_GAP = 3;
    private static final Color FREE = new Color(0.75f, 0.76f, 0.85f, 1f);

    private final PixelKit kit;
    private final Map<HeroClass, HeroPortrait> portraits = new EnumMap<>(HeroClass.class);
    private final Map<HeroClass, List<String[]>> stats = new EnumMap<>(HeroClass.class);
    private final Rectangle[] cards = new Rectangle[HEROES.length];
    private final Rectangle[] info = new Rectangle[HEROES.length];
    /**
     * Font pixel size of the stat lines, the largest that fits the cards as last laid out.
     */
    private int statSize = 1;

    HeroCards(PixelKit kit, CharacterSprites characters) {
        this.kit = kit;
        for (int i = 0; i < HEROES.length; i++) {
            var def = Heroes.of(HEROES[i]);
            portraits.put(HEROES[i], new HeroPortrait(characters, def));
            var lines = new ArrayList<String[]>();
            for (var stat : Stat.values()) {
                var value = def.stats().get(stat);
                if (value != null && value != 0 && stat.group() != StatGroup.OTHER) lines.add(new String[]{Text.stat(stat), number(value)});
            }
            stats.put(HEROES[i], lines);
            cards[i] = new Rectangle();
            info[i] = new Rectangle();
        }
    }

    /**
     * The heroes, in the order of their cards and number keys.
     */
    static HeroClass[] heroes() {
        return HEROES;
    }

    /**
     * Places the cards side by side across a window {@code width} pixels wide, their tops at {@code top}, for text
     * {@code size} window pixels per font pixel. The stats shrink to keep the cards {@code room} pixels tall, if they
     * can. Returns the cards' bottom.
     */
    float layout(int width, float top, float room, int size) {
        int n = HEROES.length;
        float gap = GAP * size;
        float cardW = Math.min((width - gap * (n + 1)) / n, MAX_WIDTH * size);
        float left = (width - (cardW * n + gap * (n - 1))) / 2;
        statSize = Math.max(1, size - 1);
        while (statSize > 1 && (widestStat() * statSize > cardW - 2 * gap || height(size) > room)) statSize--;
        float height = height(size);
        for (int i = 0; i < n; i++) {
            cards[i].set(left + i * (cardW + gap), top - height, cardW, height);
            // Beside the hero, level with the top of its sprite.
            info[i].set(cards[i].x + cardW - gap - INFO_SIZE * size, top - 2 * gap - line(size) - INFO_SIZE * size,
                INFO_SIZE * size, INFO_SIZE * size);
        }
        return top - height;
    }

    /**
     * A card's height in window pixels at the current {@link #statSize}.
     */
    private float height(int size) {
        int lines = stats.values().stream().mapToInt(List::size).max().orElse(0);
        return 3 * line(size) + HeroPortrait.HEIGHT * SPRITE_SCALE * size + lines * line(statSize) + 2 * GAP * size;
    }

    /**
     * The hero whose card covers window pixel (x, y), y up, or null.
     */
    HeroClass at(float x, float y) {
        for (int i = 0; i < HEROES.length; i++) if (cards[i].contains(x, y)) return HEROES[i];
        return null;
    }

    /**
     * Where {@code hero}'s card was last laid out, in window pixels.
     */
    Rectangle bounds(HeroClass hero) {
        return cards[hero.ordinal()];
    }

    /**
     * Where {@code hero}'s info button was last laid out, in window pixels.
     */
    Rectangle infoBounds(HeroClass hero) {
        return info[hero.ordinal()];
    }

    /**
     * Draws every card as last laid out, the animations {@code time} seconds in. {@code owner} names who plays a hero,
     * null for none; {@code mine} is the hero of the player looking and {@code hovered} the one under the mouse, or null. The batch must be begun in window pixels.
     */
    void draw(float time, int size, Function<HeroClass, String> owner, HeroClass mine, HeroClass hovered) {
        var batch = kit.batch();
        float gap = GAP * size;
        for (int i = 0; i < HEROES.length; i++) {
            var hero = HEROES[i];
            var card = cards[i];
            var name = owner.apply(hero);
            var edge = hero == hovered ? Color.WHITE : hero == mine ? Palette.READY : name != null ? Palette.LOCKED : Palette.OUTLINE;
            kit.rect(edge, 1, card.x - size, card.y - size, card.width + 2 * size, card.height + 2 * size);
            kit.rect(Palette.PANEL, 1, card.x, card.y, card.width, card.height);

            float y = card.y + card.height - gap;
            var number = String.valueOf(i + 1);
            kit.text(number, card.x + gap, y - PixelFont.HEIGHT * size, size, FREE, 1);
            // Centred, but clear of the number.
            var title = Text.hero(hero);
            float titleX = Math.max(card.x + (card.width - kit.font().width(title) * size) / 2,
                card.x + gap + (kit.font().width(number) + NUMBER_GAP) * size);
            kit.text(title, titleX, y - PixelFont.HEIGHT * size, size, Palette.GOLD, 1);
            y -= line(size) + gap;

            float spriteW = HeroPortrait.WIDTH * SPRITE_SCALE * size, spriteH = HeroPortrait.HEIGHT * SPRITE_SCALE * size;
            y -= spriteH;
            portraits.get(hero).draw(batch, time, card.x + (card.width - spriteW) / 2, y, SPRITE_SCALE * size,
                name != null && hero != mine ? Palette.LOCKED : Color.WHITE);
            y -= line(statSize);

            for (var row : stats.get(hero)) {
                kit.text(row[0], card.x + gap, y, statSize, FREE, 1);
                kit.text(row[1], card.x + card.width - gap - kit.font().width(row[1]) * statSize, y, statSize, Color.WHITE, 1);
                y -= line(statSize);
            }

            var status = hero == mine ? Text.get(Txt.ROOM_YOU) : name != null ? name : Text.get(Txt.ROOM_FREE);
            centered(status, card, card.y + gap, size, hero == mine ? Palette.READY : name != null ? Palette.DENIED : FREE);
        }
        batch.setColor(Color.WHITE);
    }

    private void centered(String text, Rectangle card, float y, int size, Color color) {
        kit.text(text, card.x + (card.width - kit.font().width(text) * size) / 2, y, size, color, 1);
    }

    /**
     * Width in font pixels of the widest stat line, with a space between its label and value.
     */
    private int widestStat() {
        int widest = 0;
        for (var lines : stats.values())
            for (var row : lines) widest = Math.max(widest, kit.font().width(row[0] + " " + row[1]));
        return widest;
    }

    private static float line(int size) {
        return PixelFont.LINE * size;
    }

    /**
     * A whole number without decimals, any other with at most two.
     */
    private static String number(double value) {
        if (value == Math.rint(value)) return String.valueOf((long) value);
        var text = String.format(Locale.ROOT, "%.2f", value);
        return text.replaceAll("0+$", "");
    }
}
