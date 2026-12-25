package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.client.Session;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.entities.CharacterSprites;
import io.github.asdru22.fridium.launch.GameEnd;
import io.github.asdru22.fridium.net.AwardKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.HeroPortrait;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.Numbers;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The end of a game, as the server's {@link Protocol.GameSummary} tells it: an award card per {@link AwardKind}
 * (the leader's portrait, name and score), then the game's totals, each split by player in a {@link SplitBar} of their
 * colours under one shared legend, then the depth reached and how long the game lasted. Shows only what it was sent. ENTER, ESC or the button leaves
 * through the game's {@link GameEnd}. Holds the game's {@link Session} until then, so a host's server stays up while
 * its guests read theirs.
 */
public final class SummaryScreen extends MenuStage {
    /**
     * Widest an award card grows, and widest a name in the legend is shown, in font pixels.
     */
    private static final int CARD_WIDTH = 80, NAME_WIDTH = 48;
    /**
     * Font pixels between award cards and from the window's sides, between a card's edge and what is in it, and between
     * the players of the legend.
     */
    private static final int CARD_GAP = 4, CARD_PAD = 2, LEGEND_GAP = 6;
    /**
     * Font pixels between the parts of the page, and between the lines of one part.
     */
    private static final int GAP = 8, LINE_GAP = 1;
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

    private final CharacterSprites characters;
    private final Protocol.GameSummary summary;
    private Session session;

    public SummaryScreen(UiSkin skin, CharacterSprites characters, Session session, Protocol.GameSummary summary,
                         GameEnd end) {
        super(skin, Txt.SUMMARY_TITLE, true);
        this.characters = characters;
        this.session = session;
        this.summary = summary;
        Runnable leave = () -> end.leave(null);
        var page = page(null);
        page.add(awards()).row();
        page.add(totals()).row();
        page.add(legend()).row();
        page.add(length()).row();
        page.add(button(Txt.SUMMARY_BACK, leave)).expandY().bottom();
        enter(leave);
        key(Keys.ESCAPE, leave);
    }

    /**
     * The award cards side by side.
     */
    private Table awards() {
        var row = new Table();
        row.pad(0, CARD_GAP, 0, CARD_GAP);
        row.defaults().space(CARD_GAP).uniformX().fill().prefWidth(CARD_WIDTH).minWidth(0);
        for (var award : summary.awards) row.add(card(award));
        return row;
    }

    private Table card(Protocol.Award award) {
        var card = new Table();
        card.setBackground(skin.box(Palette.OUTLINE, Palette.PANEL));
        card.pad(CARD_PAD);
        card.defaults().growX().minWidth(0);
        // Takes what the others leave, so every card's portraits are on one height however many lines its title has.
        card.add(text(Text.get(TITLES.get(award.kind)), skin.title)).expandY().top().row();
        if (award.winners.length == 0) {
            card.add(text(Text.get(Txt.SUMMARY_NOBODY), skin.dim)).expandY();
            return card;
        }
        var winners = IntStream.of(award.winners).mapToObj(winner -> summary.players[winner]).toList();
        card.add(new Portraits(winners.stream()
            .map(winner -> new HeroPortrait(characters, Heroes.of(winner.hero))).toList())).row();
        var names = new Label(winners.stream().map(winner -> winner.name)
            .reduce((some, next) -> Text.get(Txt.SUMMARY_TIE, some, next)).orElseThrow(), skin.plain);
        names.setAlignment(Align.center);
        names.setEllipsis(Text.get(Txt.SUMMARY_CUT, ""));
        card.add(names).row();
        card.add(text(Text.get(Txt.SUMMARY_VALUE, Numbers.compact(Math.round(award.value))), skin.title));
        return card;
    }

    /**
     * A line and a split bar per total.
     */
    private Table totals() {
        var table = new Table();
        table.pad(0, GAP, 0, GAP);
        table.defaults().space(LINE_GAP);
        total(table, Txt.SUMMARY_KILLS, player -> player.kills);
        total(table, Txt.SUMMARY_COINS, player -> player.coins);
        total(table, Txt.SUMMARY_XP, player -> player.xp);
        total(table, Txt.SUMMARY_ABILITIES, player -> player.abilities);
        total(table, Txt.SUMMARY_MANA, player -> Math.round(player.manaSpent));
        return table;
    }

    private void total(Table table, Txt label, ToIntFunction<Protocol.PlayerSummary> value) {
        var parts = Stream.of(summary.players).mapToInt(value).toArray();
        table.add(new Label(Text.get(label, Numbers.compact(IntStream.of(parts).sum())), skin.plain)).row();
        table.add(new SplitBar(skin, parts)).row();
    }

    /**
     * Each player's colour, name and level on one line.
     */
    private Table legend() {
        var row = new Table();
        for (int i = 0; i < summary.players.length; i++) {
            var player = summary.players[i];
            row.add(new Image(skin.box(Palette.OUTLINE, Palette.player(i)))).size(PixelFont.HEIGHT + 2)
                .padLeft(i > 0 ? LEGEND_GAP : 0).padRight(CARD_PAD);
            row.add(new Label(Text.get(Txt.SUMMARY_PLAYER, cut(player.name), player.level), skin.plain));
        }
        return row;
    }

    /**
     * The depth reached and how long the game lasted.
     */
    private Table length() {
        var lines = new Table();
        // Depth 0 is a game that never left the level it started on, such as a playtested map.
        if (summary.depth > 0) lines.add(new Label(Text.get(Txt.SUMMARY_DEPTH, summary.depth), skin.title)).row();
        lines.add(new Label(Text.get(Txt.SUMMARY_DURATION, clock(summary.seconds)), skin.dim));
        return lines;
    }

    /**
     * {@code seconds} as minutes and seconds, such as 4:07.
     */
    private static String clock(float seconds) {
        int whole = Math.round(seconds);
        return String.format("%d:%02d", whole / 60, whole % 60);
    }

    /**
     * {@code name}, cut with an ellipsis to {@link #NAME_WIDTH}.
     */
    private String cut(String name) {
        var font = skin.kit().font();
        if (font.width(name) <= NAME_WIDTH) return name;
        int n = name.length() - 1;
        while (n > 0 && font.width(Text.get(Txt.SUMMARY_CUT, name.substring(0, n))) > NAME_WIDTH) n--;
        return Text.get(Txt.SUMMARY_CUT, name.substring(0, n));
    }

    @Override
    public void dispose() {
        super.dispose();
        if (session != null) session.dispose();
        session = null;
    }
}
