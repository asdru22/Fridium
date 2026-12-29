package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.render.LevelRoad;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.WindowTab;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WheelPane;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.function.Supplier;

/**
 * Client side: the character window's level page. The hero's level, drawn large, an {@link XpBar} with its XP written
 * under it, then the road of all levels from the top down: a {@link LevelNodeActor} each, with what the level gives
 * beside it. All as the server last reported it. Only the road scrolls, and it starts at the next level every time the
 * page shows. Sizes are in font pixels.
 */
public final class LevelTab implements WindowTab {
    /**
     * How many times the font's size the level is drawn.
     */
    private static final int TITLE_SCALE = 2;
    /**
     * Between the bar and what stands above and below it, between that and the road, and from a node to its texts.
     */
    private static final int BAR_GAP = 4, SECTION_GAP = 4, TEXT_GAP = 6;

    private final UiSkin skin;
    private final ProgressViewComponent progress;
    private final WheelPane pane;
    private final Table page;
    /**
     * Whether the road was moved to the next level since the page last came up.
     */
    private boolean placed;

    public LevelTab(UiSkin skin, ProgressViewComponent progress) {
        this.skin = skin;
        this.progress = progress;
        pane = new WheelPane(skin, road(), LevelNodeActor.HEIGHT);
        page = new Table() {
            @Override
            public void act(float delta) {
                setVisible(progress.known);
                super.act(delta);
            }

            @Override
            public void draw(Batch batch, float parentAlpha) {
                // Only here is the room for the road known.
                place();
                super.draw(batch, parentAlpha);
            }
        };
        page.top();
        var level = text(() -> Palette.XP_FILL, () -> Text.get(Txt.WINDOW_LEVEL, Integer.toString(progress.level)));
        level.setFontScale(TITLE_SCALE);
        page.add(level).growX().row();
        page.add(new XpBar(skin, progress)).padTop(BAR_GAP).padBottom(BAR_GAP - 1).row();
        page.add(text(() -> Palette.DETAIL, this::xp)).growX().padBottom(SECTION_GAP).row();
        page.add(pane).grow().minSize(0);
    }

    private Table road() {
        var road = new Table().top();
        for (int node = 0; node <= LevelCurve.MAX_LEVEL; node++) {
            road.add(new LevelNodeActor(skin.kit(), this::progressed, node));
            road.add(gains(node)).left().padLeft(TEXT_GAP).row();
        }
        return road;
    }

    /**
     * What reaching {@code level} gives, a line each; nothing for level 0, which every hero starts at.
     */
    private Table gains(int level) {
        var lines = new Table();
        if (level == 0) return lines;
        // The skill points, then the one-off rewards.
        int count = 1 + LevelRewards.between(level - 1, level).size();
        for (int i = 0; i < count; i++) {
            int line = i;
            lines.add(new WindowText(skin, () -> progressed().state(level).text,
                () -> Text.levelGains(level - 1, level).get(line))).left().row();
        }
        return lines;
    }

    private LevelRoad progressed() {
        return new LevelRoad(progress.level, progress.fraction());
    }

    private void place() {
        if (placed) return;
        placed = true;
        page.validate();
        pane.validate();
        int middle = progressed().focus() * LevelNodeActor.HEIGHT + LevelNodeActor.HEIGHT / 2;
        pane.setScrollY(middle - (int) pane.getHeight() / 2);
        pane.updateVisualScroll();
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

    private String xp() {
        return progress.xpToNext <= 0 ? Text.get(Txt.WINDOW_MAX_LEVEL)
            : Text.get(Txt.WINDOW_XP, Numbers.compact(progress.xp), Numbers.compact(progress.xpToNext));
    }

    @Override
    public Txt title() {
        return Txt.WINDOW_LEVEL_TAB;
    }

    @Override
    public Action key() {
        return null;
    }

    @Override
    public Actor actor() {
        return page;
    }

    @Override
    public void reset() {
        placed = false;
    }
}
