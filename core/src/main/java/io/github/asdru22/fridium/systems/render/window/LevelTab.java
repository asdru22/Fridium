package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.Numbers;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WheelPane;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.function.Supplier;

/**
 * Client side: the character window's level page. The hero's level, drawn large, an {@link XpBar} with its XP written
 * under it, then skill points per level and those left to spend, then every one-off {@link LevelRewards.Reward} with its
 * level, bright once reached. All as the server last reported them. Scrolls when it does not fit; sizes are in font
 * pixels.
 */
public final class LevelTab implements WindowTab {
    /**
     * How many times the font's size the level is drawn.
     */
    private static final int TITLE_SCALE = 2;
    /**
     * Between groups of lines, and between the bar and what stands above and below it.
     */
    private static final int SECTION_GAP = 8, BAR_GAP = 4;

    private final UiSkin skin;
    private final ProgressViewComponent progress;
    private final Actor page;

    public LevelTab(UiSkin skin, ProgressViewComponent progress, SkillsComponent skills) {
        this.skin = skin;
        this.progress = progress;
        var lines = new Table() {
            @Override
            public void act(float delta) {
                setVisible(progress.known);
                super.act(delta);
            }
        }.top();
        lines.defaults().growX();
        var level = text(() -> Palette.XP_FILL, () -> Text.get(Txt.WINDOW_LEVEL, Integer.toString(progress.level)));
        level.setFontScale(TITLE_SCALE);
        lines.add(level).row();
        lines.add(new XpBar(skin, progress)).fill(false, false).padTop(BAR_GAP).padBottom(BAR_GAP - 1).row();
        lines.add(text(() -> Palette.DETAIL, this::xp)).padBottom(SECTION_GAP).row();
        lines.add(text(() -> Palette.READY,
            () -> Text.get(Txt.WINDOW_POINTS_PER_LEVEL, Integer.toString(LevelRewards.skillPoints(1))))).row();
        lines.add(text(() -> Palette.GOLD, () -> Text.get(Txt.WINDOW_POINTS_UNSPENT, Integer.toString(skills.points()))))
            .padBottom(SECTION_GAP).row();
        for (var reward : LevelRewards.all())
            lines.add(text(() -> LevelRewards.reached(reward, progress.level) ? Palette.READY : Palette.LOCKED,
                () -> Text.get(Txt.WINDOW_LEVEL_REWARD, Integer.toString(reward.level), Text.levelReward(reward)))).row();
        page = new WheelPane(skin, lines);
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
}
