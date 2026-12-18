package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.launch.GameEnd;
import io.github.asdru22.fridium.net.AwardKind;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.HeroPortrait;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.Ui;
import io.github.asdru22.fridium.ui.Numbers;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * The end of a game, as the server's {@link Protocol.GameSummary} tells it: an award card per {@link AwardKind}
 * (the leader's portrait, name and score), then the game's totals, each split by player in a bar of their colours
 * under one shared legend, then the depth reached and how long the game lasted. Draws only what it was sent. ENTER, ESC or the button leaves
 * through the game's {@link GameEnd}. Holds the game's {@link Session} until then, so a host's server stays up while
 * its guests read theirs.
 */
public final class SummaryScreen extends ScreenAdapter {
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    /**
     * Screen pixels per font pixel at the default 720x630 window, as in the menu.
     */
    private static final int MIN_SIZE = 2;
    /**
     * Widest an award card grows, and widest a name in the legend or the time list is shown, in font pixels.
     */
    private static final int CARD_WIDTH = 80, NAME_WIDTH = 48;
    /**
     * Height of a split bar, in font pixels.
     */
    private static final int BAR_HEIGHT = 3;
    /**
     * Sprite pixels per font pixel of the award portraits.
     */
    private static final int PORTRAIT_SCALE = 2;
    /**
     * Font pixels between award cards.
     */
    private static final int CARD_GAP = 4;
    /**
     * Totals shown as split bars, as {@link #totals} draws them.
     */
    private static final int TOTALS = 5;
    /**
     * The title of each award's card.
     */
    private static final Map<AwardKind, Txt> TITLES = new EnumMap<>(Map.of(
        AwardKind.MOST_DAMAGE_DEALT, Txt.SUMMARY_MOST_DAMAGE_DEALT,
        AwardKind.MOST_DAMAGE_TAKEN, Txt.SUMMARY_MOST_DAMAGE_TAKEN,
        AwardKind.MOST_DEATHS, Txt.SUMMARY_MOST_DEATHS,
        AwardKind.MOST_HEALING, Txt.SUMMARY_MOST_HEALING));

    static {
        for (var kind : AwardKind.values())
            if (!TITLES.containsKey(kind)) throw new IllegalStateException("No summary title for " + kind);
    }

    private final PixelKit kit;
    private final Protocol.GameSummary summary;
    private final GameEnd end;
    private final Map<HeroClass, HeroPortrait> portraits = new EnumMap<>(HeroClass.class);
    private final Ui ui;
    private final Rectangle back = new Rectangle();
    private final Rectangle card = new Rectangle();
    private Session session;
    private int size = MIN_SIZE;
    private float time;

    public SummaryScreen(PixelKit kit, CharacterSprites characters, Session session, Protocol.GameSummary summary,
                         GameEnd end) {
        this.kit = kit;
        this.session = session;
        this.summary = summary;
        this.end = end;
        for (var hero : HeroClass.values()) portraits.put(hero, new HeroPortrait(characters, Heroes.of(hero)));
        ui = new Ui(new GdxRawInput(), Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
    }

    @Override
    public void render(float delta) {
        time += delta;
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        var titles = fitSize(w, h);
        int line = (PixelFont.HEIGHT + 4) * size;

        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        kit.beginScreen();
        ui.begin();
        float y = h - line * 2;
        centered(Text.get(Txt.SUMMARY_TITLE), y, size * 2, Palette.GOLD, w);
        y -= line * 2;
        y = awards(titles, y, w, line) - line;
        y = totals(y, w, line);
        y = legend(y, w) - line * 2;
        // Depth 0 is a game that never left the level it started on, such as a playtested map.
        if (summary.depth > 0) {
            centered(Text.get(Txt.SUMMARY_DEPTH, summary.depth), y, size, Palette.GOLD, w);
            y -= line;
        }
        centered(Text.get(Txt.SUMMARY_DURATION, clock(summary.seconds)), y, size, DIM, w);

        float buttonW = kit.font().width(Text.get(Txt.SUMMARY_BACK)) * size + 4 * size;
        back.set((w - buttonW) / 2, line - 2 * size, buttonW, PixelFont.HEIGHT * size + 4 * size);
        boolean leave = ui.button(back, Txt.SUMMARY_BACK, true)
            || Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.NUMPAD_ENTER)
            || Gdx.input.isKeyJustPressed(Keys.ESCAPE);
        ui.end();
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
        // Last, as leaving disposes this screen.
        if (leave) end.leave(null);
    }

    /**
     * Picks the largest text size, up to the menu's, at which everything fits a {@code w} by {@code h} window, and
     * returns each award card's title wrapped to its width at that size.
     */
    private List<List<String>> fitSize(int w, int h) {
        int most = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        List<List<String>> titles = null;
        for (size = most; size >= 1; size--) {
            titles = new ArrayList<>();
            int titleLines = 1;
            for (var award : summary.awards) {
                var lines = wrap(Text.get(TITLES.get(award.kind)), cardWidth(w) - 4 * size);
                titles.add(lines);
                titleLines = Math.max(titleLines, lines.size());
            }
            if (height(titleLines) <= h) break;
        }
        size = Math.max(size, 1);
        return titles;
    }

    /**
     * Window pixels the whole summary takes at the current size with award titles {@code titleLines} lines tall: the
     * title, the cards, the totals, the legend, the depth, the game's length and the button, with their gaps.
     */
    private float height(int titleLines) {
        int line = (PixelFont.HEIGHT + 4) * size;
        int totals = TOTALS * (line + (BAR_HEIGHT + 2) * size);
        return 4 * line + cardHeight(titleLines, line) + line + totals + 2 * line + 2 * line + 2 * line;
    }

    private float cardHeight(int titleLines, int line) {
        return titleLines * line + HeroPortrait.HEIGHT * PORTRAIT_SCALE * size + 2 * line + 4 * size;
    }

    private float cardWidth(int w) {
        int n = summary.awards.length;
        return Math.min(CARD_WIDTH * size, (w - (n + 1) * CARD_GAP * size) / (float) n);
    }

    /**
     * {@code text} broken between words into lines at most {@code width} window pixels wide at the current size; a
     * single word too wide is cut.
     */
    private List<String> wrap(String text, float width) {
        var lines = new ArrayList<String>();
        var current = new StringBuilder();
        for (var word : text.split(" ")) {
            var tried = current.isEmpty() ? word : current + " " + word;
            if (kit.font().width(tried) * size <= width || current.isEmpty()) {
                current.setLength(0);
                current.append(tried);
            } else {
                lines.add(fit(current.toString(), width));
                current.setLength(0);
                current.append(word);
            }
        }
        lines.add(fit(current.toString(), width));
        return lines;
    }

    /**
     * The award cards side by side, their tops at {@code top}, each with its wrapped title; returns their bottom.
     */
    private float awards(List<List<String>> titles, float top, int w, int line) {
        int n = summary.awards.length;
        float gap = CARD_GAP * size;
        float cardW = cardWidth(w);
        int titleLines = 1;
        for (var title : titles) titleLines = Math.max(titleLines, title.size());
        float cardH = cardHeight(titleLines, line);
        float x = (w - n * cardW - (n - 1) * gap) / 2;
        for (int i = 0; i < n; i++) {
            card.set(Math.round(x), Math.round(top - cardH), Math.round(cardW), Math.round(cardH));
            drawCard(summary.awards[i], titles.get(i), titleLines, line);
            x += cardW + gap;
        }
        return top - cardH;
    }

    private void drawCard(Protocol.Award award, List<String> title, int titleLines, int line) {
        kit.rect(Palette.OUTLINE, 1, card.x - size, card.y - size, card.width + 2 * size, card.height + 2 * size);
        kit.rect(Palette.PANEL, 1, card.x, card.y, card.width, card.height);
        float inner = card.width - 4 * size;
        float y = card.y + card.height - line + 2 * size;
        for (var titleLine : title) {
            centeredIn(titleLine, y, Palette.GOLD);
            y -= line;
        }
        float portraitH = HeroPortrait.HEIGHT * PORTRAIT_SCALE * size;
        // Every card's portraits on one height, however many lines its own title took.
        float portraitY = card.y + card.height - titleLines * line - 2 * size - portraitH;
        if (award.winners.length == 0) {
            centeredIn(Text.get(Txt.SUMMARY_NOBODY), portraitY + portraitH / 2, DIM);
            return;
        }
        float portraitW = HeroPortrait.WIDTH * PORTRAIT_SCALE * size;
        float rowW = award.winners.length * portraitW + (award.winners.length - 1) * size;
        // Several winners shrink to fit the card.
        float shrink = Math.min(1, inner / rowW);
        float px = Math.round(card.x + (card.width - rowW * shrink) / 2);
        String names = null;
        for (int winner : award.winners) {
            var player = summary.players[winner];
            portraits.get(player.hero).draw(kit.batch(), time, px, portraitY, PORTRAIT_SCALE * size * shrink,
                Color.WHITE);
            px += (portraitW + size) * shrink;
            names = names == null ? player.name : Text.get(Txt.SUMMARY_TIE, names, player.name);
        }
        y = portraitY - line + size;
        centeredIn(fit(names, inner), y, Color.WHITE);
        centeredIn(Text.get(Txt.SUMMARY_VALUE, Numbers.compact(Math.round(award.value))), y - line, Palette.GOLD);
    }

    /**
     * One line and split bar per total, from {@code top} down; returns where the next thing goes.
     */
    private float totals(float top, int w, int line) {
        float y = top;
        y = total(Txt.SUMMARY_KILLS, p -> p.kills, y, w, line);
        y = total(Txt.SUMMARY_COINS, p -> p.coins, y, w, line);
        y = total(Txt.SUMMARY_XP, p -> p.xp, y, w, line);
        y = total(Txt.SUMMARY_ABILITIES, p -> p.abilities, y, w, line);
        return total(Txt.SUMMARY_MANA, p -> Math.round(p.manaSpent), y, w, line);
    }

    private float total(Txt label, ToIntFunction<Protocol.PlayerSummary> value, float y, int w, int line) {
        int sum = 0;
        for (var player : summary.players) sum += value.applyAsInt(player);
        centered(Text.get(label, Numbers.compact(sum)), y, size, Color.WHITE, w);
        float barW = Math.min(w - 16 * size, CARD_WIDTH * 3 * size);
        float barH = BAR_HEIGHT * size;
        float x = Math.round((w - barW) / 2);
        float barY = y - 2 * size - barH;
        kit.rect(Palette.OUTLINE, 1, x - size, barY - size, barW + 2 * size, barH + 2 * size);
        kit.rect(Palette.BAR_BACK, 1, x, barY, barW, barH);
        if (sum > 0) {
            int before = 0;
            for (int i = 0; i < summary.players.length; i++) {
                int part = value.applyAsInt(summary.players[i]);
                // Edges rounded from running totals, so the parts always fill the bar exactly.
                float from = Math.round(barW * before / sum), to = Math.round(barW * (before + part) / sum);
                kit.rect(Palette.player(i), 1, x + from, barY, to - from, barH);
                before += part;
            }
        }
        return barY - line;
    }

    /**
     * Each player's colour, name and level on one line at {@code y}; returns {@code y}.
     */
    private float legend(float y, int w) {
        int count = summary.players.length;
        var labels = new String[count];
        float swatch = PixelFont.HEIGHT * size;
        float gap = 6 * size;
        float width = 0;
        for (int i = 0; i < count; i++) {
            var player = summary.players[i];
            labels[i] = Text.get(Txt.SUMMARY_PLAYER, fit(player.name, NAME_WIDTH * size), player.level);
            width += swatch + 2 * size + kit.font().width(labels[i]) * size + (i > 0 ? gap : 0);
        }
        float x = Math.round((w - width) / 2);
        for (int i = 0; i < count; i++) {
            kit.rect(Palette.OUTLINE, 1, x - size, y - size, swatch + 2 * size, swatch + 2 * size);
            kit.rect(Palette.player(i), 1, x, y, swatch, swatch);
            x += swatch + 2 * size;
            kit.text(labels[i], x, y, size, Color.WHITE, 1);
            x += kit.font().width(labels[i]) * size + gap;
        }
        return y;
    }

    /**
     * {@code seconds} as minutes and seconds, such as 4:07.
     */
    private static String clock(float seconds) {
        int whole = Math.round(seconds);
        return String.format("%d:%02d", whole / 60, whole % 60);
    }

    /**
     * {@code text}, cut with an ellipsis to fit {@code width} window pixels at the current size.
     */
    private String fit(String text, float width) {
        if (kit.font().width(text) * size <= width) return text;
        for (int n = text.length() - 1; n > 0; n--) {
            var cut = Text.get(Txt.SUMMARY_CUT, text.substring(0, n));
            if (kit.font().width(cut) * size <= width) return cut;
        }
        return Text.get(Txt.SUMMARY_CUT, "");
    }

    /**
     * {@code text} centred across the current {@link #card}, its baseline at {@code y}.
     */
    private void centeredIn(String text, float y, Color color) {
        kit.text(text, Math.round(card.x + (card.width - kit.font().width(text) * size) / 2), Math.round(y), size,
            color, 1);
    }

    private void centered(String text, float y, int size, Color color, int w) {
        kit.text(text, Math.round((w - kit.font().width(text) * size) / 2f), y, size, color, 1);
    }

    @Override
    public void dispose() {
        if (session != null) session.dispose();
        session = null;
    }
}
