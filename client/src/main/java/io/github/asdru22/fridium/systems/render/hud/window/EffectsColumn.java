package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.looks.EffectSprites;
import io.github.asdru22.fridium.render.HudLayout;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.RadialSlot;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;
import io.github.asdru22.fridium.systems.render.hud.TextWrap;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.EffectText;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Client side: the own hero's active effects as rows under a heading, each with its icon, name and seconds left, as many
 * as fit. What one does is for a tooltip ({@link #hovered}). Sizes are in font pixels.
 */
final class EffectsColumn extends Widget {
    private static final int WIDTH = 120;
    /**
     * An effect row: a {@link RadialSlot} as tall as a HUD slot, then the gap before its text and the next row.
     */
    private static final int ROW = HudLayout.SLOT, ROW_GAP = 2, TEXT_GAP = 3;
    /**
     * From the top of the heading to that of the first row.
     */
    private static final int HEADING = PixelFont.LINE + 1;
    /**
     * Widest the description in an effect's tooltip runs before it wraps.
     */
    private static final int DESCRIPTION_WIDTH = 120;

    private final GamePixels canvas;
    private final EffectSprites sprites;
    private final Supplier<Optional<EffectIconsComponent>> effects;
    /**
     * The tooltip of the effect under the mouse as last drawn, or null.
     */
    private List<ItemTooltip.Line> hovered;

    EffectsColumn(GamePixels canvas, EffectSprites sprites, Supplier<Optional<EffectIconsComponent>> effects) {
        this.canvas = canvas;
        this.sprites = sprites;
        this.effects = effects;
    }

    /**
     * The tooltip of the effect under the mouse: its name, what it does and each stat it changes. Empty for none.
     */
    Optional<List<ItemTooltip.Line>> hovered() {
        return Optional.ofNullable(hovered);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        hovered = null;
        int x = (int) getX(), top = (int) getTop();
        canvas.text(Text.get(Txt.WINDOW_EFFECTS), x, top - PixelFont.HEIGHT, Palette.GOLD);
        top -= HEADING;
        var shown = effects.get().filter(icons -> icons.size() > 0);
        if (shown.isEmpty()) {
            canvas.text(Text.get(Txt.WINDOW_NO_EFFECTS), x, top - PixelFont.HEIGHT, Palette.LOCKED);
            return;
        }
        var icons = shown.get();
        for (int i = 0; i < icons.size() && top - ROW >= getY(); i++) {
            row(icons, i, x, top - ROW);
            top -= ROW + ROW_GAP;
        }
    }

    private void row(EffectIconsComponent icons, int i, int x, int y) {
        var effect = icons.effect(i);
        boolean over = canvas.over(x, y, (int) getWidth(), ROW);
        if (over) hovered = lines(effect, icons.power(i));
        RadialSlot.draw(canvas.kit(), sprites.icon(effect), x + 1, y + 1, 1, icons.progress(i), 1);
        if (effect.counted()) RadialSlot.count(canvas.kit(), Math.round(icons.power(i)), x + 1, y + 1, 1, 1);
        canvas.text(EffectText.named(effect, icons.secondsLeft(i), Txt.WINDOW_EFFECT_TIME), x + ROW + TEXT_GAP,
            y + (ROW - PixelFont.HEIGHT) / 2, over ? Palette.GOLD : Color.WHITE);
    }

    private List<ItemTooltip.Line> lines(EffectDef effect, float power) {
        var lines = new ArrayList<ItemTooltip.Line>();
        lines.add(new ItemTooltip.Line(Text.effect(effect), Palette.GOLD));
        for (var line : TextWrap.lines(canvas.kit().font(), EffectText.description(effect, power), DESCRIPTION_WIDTH))
            lines.add(new ItemTooltip.Line(line, Palette.DETAIL));
        var modifiers = effect.stats(power).modifiers();
        if (!modifiers.isEmpty()) lines.add(new ItemTooltip.Line("", Palette.LOCKED));
        for (var m : modifiers) lines.add(new ItemTooltip.Line(ItemTooltip.describe(m), Palette.READY));
        return lines;
    }

    @Override
    public float getPrefWidth() {
        return WIDTH;
    }

    /**
     * Room for one effect; it shows more where it gets more.
     */
    @Override
    public float getPrefHeight() {
        return HEADING + ROW;
    }
}
