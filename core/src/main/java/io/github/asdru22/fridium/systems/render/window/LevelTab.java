package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Numbers;

/**
 * Client side: the character window's level page. The hero's level, drawn large, a wide XP bar towards the next level
 * with its XP written under it, then skill points per level and those left to spend, then every one-off
 * {@link LevelRewards.Reward} with its level, bright once reached. All as the server last reported them. Centred at the top of its area; sizes are in game pixels.
 */
public final class LevelTab implements WindowTab {
    /**
     * How many times the font's size the level is drawn.
     */
    private static final int TITLE_SCALE = 2;
    /**
     * Widest the XP bar gets, and its inside height.
     */
    private static final int BAR_WIDTH = 160, BAR_HEIGHT = 4;
    /**
     * Game pixels from one text line's top to the next's, and between groups of lines.
     */
    private static final int LINE = PixelFont.HEIGHT + 4, SECTION_GAP = 8;
    /**
     * Game pixels between the tab bar and the level.
     */
    private static final int TOP_GAP = 4;

    private final GamePixels canvas;
    private final ProgressViewComponent progress;
    private final SkillsComponent skills;

    public LevelTab(GamePixels canvas, ProgressViewComponent progress, SkillsComponent skills) {
        this.canvas = canvas;
        this.progress = progress;
        this.skills = skills;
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
    public void draw(World world, float delta, Area area) {
        if (!progress.known) return;
        var kit = canvas.kit();
        int size = canvas.scale();
        int center = area.x() + area.w() / 2;
        int top = area.top() - TOP_GAP;

        var level = Text.get(Txt.WINDOW_LEVEL, Integer.toString(progress.level));
        int titleHeight = PixelFont.HEIGHT * TITLE_SCALE;
        int titleWidth = kit.font().width(level) * TITLE_SCALE;
        int titleX = center - titleWidth / 2;
        kit.text(level, titleX * size, (top - titleHeight) * size, TITLE_SCALE * size,
            Palette.XP_FILL, 1);
        top -= titleHeight + SECTION_GAP;

        int barWidth = Math.min(BAR_WIDTH, area.w() - 2);
        int barX = center - barWidth / 2;
        int barY = top - BAR_HEIGHT;
        canvas.framed(barX, barY, barWidth, BAR_HEIGHT, Palette.XP_EMPTY, Palette.OUTLINE);
        canvas.fill(Palette.XP_FILL, barX, barY, Math.round(barWidth * progress.fraction()), BAR_HEIGHT);
        top = barY - 4;
        var xp = progress.xpToNext <= 0
            ? Text.get(Txt.WINDOW_MAX_LEVEL)
            : Text.get(Txt.WINDOW_XP, Numbers.compact(progress.xp), Numbers.compact(progress.xpToNext));
        canvas.center(xp, center, top - PixelFont.HEIGHT, Palette.DETAIL);
        top -= LINE + SECTION_GAP;

        line(Text.get(Txt.WINDOW_POINTS_PER_LEVEL, Integer.toString(LevelRewards.skillPoints(1))),
            center, top, Palette.READY);
        top -= LINE;
        line(Text.get(Txt.WINDOW_POINTS_UNSPENT, Integer.toString(skills.points())), center, top, Palette.GOLD);
        top -= LINE + SECTION_GAP;

        for (var reward : LevelRewards.all()) {
            var text = Text.get(Txt.WINDOW_LEVEL_REWARD, Integer.toString(reward.level), Text.levelReward(reward));
            line(text, center, top, LevelRewards.reached(reward, progress.level) ? Palette.READY : Palette.LOCKED);
            top -= LINE;
        }
    }

    private void line(String text, int center, int top, Color color) {
        canvas.center(text, center, top - PixelFont.HEIGHT, color);
    }
}
