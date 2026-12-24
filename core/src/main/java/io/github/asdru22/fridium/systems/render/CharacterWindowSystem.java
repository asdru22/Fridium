package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.window.WindowTab;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Ui;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Client side: the character window, one window over most of the screen with a {@link WindowTab} per page (inventory,
 * stats, skills). It owns the frame, the tab bar and the close button; each tab draws its own area. A tab's
 * {@link WindowTab#key} opens the window on that tab, and closes it while that tab shows; {@link Action#NEXT_TAB} or a
 * click on a tab's title switches tabs. The tab shown is remembered only while the window is open. While open it takes
 * the mouse ({@link Ui#modal}) and the cursor turns to the grab cursor. Sizes are in game pixels. Add it after the HUD,
 * so it is on top.
 */
public final class CharacterWindowSystem implements GameSystem {
    /**
     * Game pixels from the screen's edge to the window, and from the window's edge to what is in it.
     */
    private static final int MARGIN = 4, PAD = 6;
    /**
     * Height of the tab bar's titles and the close button.
     */
    private static final int TAB_H = 11;
    private static final Color TAB_SHOWN = new Color(0.18f, 0.18f, 0.27f, 1f);

    private final PixelKit kit;
    private final GamePixels canvas;
    private final Controls controls;
    private final Ui ui;
    private final List<WindowTab> tabs;
    /**
     * Whether something over the window, the options, has the keys.
     */
    private final BooleanSupplier covered;
    private final Rectangle bounds = new Rectangle();

    private boolean open;
    /**
     * Index of the tab shown.
     */
    private int current;

    /**
     * {@code tabs} in the order the bar shows them; the first is the one a key-less opening would show.
     */
    public CharacterWindowSystem(GamePixels canvas, Controls controls, Ui ui, BooleanSupplier covered,
                                 List<WindowTab> tabs) {
        this.covered = covered;
        if (tabs.isEmpty()) throw new IllegalArgumentException("a window needs a tab");
        this.kit = canvas.kit();
        this.canvas = canvas;
        this.controls = controls;
        this.ui = ui;
        this.tabs = List.copyOf(tabs);
    }

    public boolean isOpen() {
        return open;
    }

    /**
     * Goes back one step: inside the tab shown if it has something to undo, else closes the window. Returns false if it
     * was closed already.
     */
    public boolean back() {
        if (!open) return false;
        if (!tabs.get(current).back()) close();
        return true;
    }

    @Override
    public void update(World world, float delta) {
        if (covered.getAsBoolean()) return;
        for (int i = 0; i < tabs.size(); i++) {
            var key = tabs.get(i).key();
            if (key == null || !controls.justPressed(key)) continue;
            if (open && current == i) close();
            else show(i);
        }
        if (open && controls.justPressed(Action.NEXT_TAB)) show((current + 1) % tabs.size());
        if (!open) return;

        ui.modal();
        kit.beginScreen();
        draw(world, delta);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    private void show(int tab) {
        if (open && tab != current) tabs.get(current).reset();
        current = tab;
        open = true;
    }

    private void close() {
        tabs.get(current).reset();
        open = false;
    }

    private void draw(World world, float delta) {
        int x = MARGIN, y = MARGIN, w = canvas.width() - 2 * MARGIN, h = canvas.height() - 2 * MARGIN;
        canvas.framed(x, y, w, h, Palette.PANEL, Palette.OUTLINE);
        int barY = y + h - PAD - TAB_H;

        int chosen = -1;
        int tabX = x + PAD, closeX = x + w - PAD - TAB_H;
        var bar = TabBar.fit(tabs.stream().map(tab -> Text.get(tab.title())).toList(), kit.font()::width,
            closeX - TabBar.GAP - tabX);
        for (int i = 0; i < tabs.size(); i++) {
            var title = bar.titles().get(i);
            int tabW = kit.font().width(title) + 2 * bar.pad();
            bounds.set(tabX, barY, tabW, TAB_H);
            boolean hover = ui.hovering(bounds);
            if (ui.area(bounds)) chosen = i;
            boolean shown = i == current;
            canvas.framed(tabX, barY, tabW, TAB_H, shown ? TAB_SHOWN : Palette.PANEL, hover ? Color.WHITE : Palette.OUTLINE);
            canvas.text(title, tabX + bar.pad(), barY + (TAB_H - PixelFont.HEIGHT) / 2,
                shown ? Palette.GOLD : hover ? Color.WHITE : Palette.DETAIL);
            tabX += tabW + TabBar.GAP;
        }
        bounds.set(closeX, barY, TAB_H, TAB_H);
        if (ui.button(bounds, Txt.WINDOW_CLOSE, true)) {
            close();
            return;
        }
        if (chosen >= 0) show(chosen);
        // A rule under the tab bar.
        canvas.fill(Palette.OUTLINE, x, barY - PAD / 2 - 1, w, 1);

        int top = barY - PAD;
        tabs.get(current).draw(world, delta, new WindowTab.Area(x + PAD, y + PAD, w - 2 * PAD, top - y - PAD));
    }
}
