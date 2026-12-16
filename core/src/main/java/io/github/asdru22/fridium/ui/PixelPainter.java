package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.function.IntSupplier;

/**
 * The look of every widget, in pixel art. {@code unit} is the window pixels per unit of the widgets' rectangles (1 for
 * menus, the HUD scale for windows in game pixels); {@code textSize} the window pixels per font pixel.
 */
public final class PixelPainter implements Ui.Painter {
    private static final Color PRESSED = new Color(0.3f, 0.65f, 0.38f, 1f);
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);

    private final PixelKit kit;
    private final IntSupplier unit, textSize;

    public PixelPainter(PixelKit kit, IntSupplier unit, IntSupplier textSize) {
        this.kit = kit;
        this.unit = unit;
        this.textSize = textSize;
    }

    @Override
    public void button(Rectangle r, Txt label, Ui.State state) {
        int u = unit.getAsInt(), t = textSize.getAsInt();
        boolean hover = state == Ui.State.HOVERED || state == Ui.State.PRESSED;
        var fill = state == Ui.State.DISABLED ? Palette.LOCKED : state == Ui.State.PRESSED ? PRESSED : Palette.READY;
        kit.rect(hover ? Color.WHITE : Palette.OUTLINE, 1, r.x * u - t, r.y * u - t, r.width * u + 2 * t,
            r.height * u + 2 * t);
        kit.rect(fill, 1, r.x * u, r.y * u, r.width * u, r.height * u);
        var text = Text.get(label);
        kit.text(text, centerX(r, text, u, t), baseline(r, u, t), t,
            state == Ui.State.DISABLED ? DIM : Color.WHITE, 1);
    }

    @Override
    public void row(Rectangle r, String label, Ui.State state) {
        int u = unit.getAsInt(), t = textSize.getAsInt();
        boolean highlighted = state != Ui.State.IDLE;
        var text = highlighted ? "> " + label + " <" : label;
        kit.batch().setColor(highlighted ? Palette.GOLD : Color.WHITE);
        kit.font().draw(kit.batch(), text, centerX(r, text, u, t), baseline(r, u, t), t);
    }

    private float centerX(Rectangle r, String text, int u, int t) {
        return Math.round((r.x + r.width / 2) * u - kit.font().width(text) * t / 2f);
    }

    /**
     * Where the text's baseline goes to sit in the middle of {@code r}, on a whole font pixel.
     */
    private static float baseline(Rectangle r, int u, int t) {
        return r.y * u + (float) Math.floor((r.height * u - PixelFont.HEIGHT * t) / (2 * t)) * t;
    }
}
