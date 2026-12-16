package io.github.asdru22.fridium.systems.render.window;

import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.text.Txt;

/**
 * Client side: one tab of the {@link io.github.asdru22.fridium.systems.render.CharacterWindowSystem}. The window owns
 * the frame, the tab bar and the close button; a tab draws and handles only its own area. A new tab is a new class and
 * one entry in the window's list.
 */
public interface WindowTab {
    /**
     * Its name on the tab bar.
     */
    Txt title();

    /**
     * The action that opens the window on this tab, and closes it while this tab shows; null for a tab reached only by
     * the tab bar or {@link Action#NEXT_TAB}.
     */
    Action key();

    /**
     * Draws the tab inside {@code area} and acts on its clicks, immediate mode. Called only while it shows, between
     * the batch's begin and end.
     */
    void draw(World world, float delta, Area area);

    /**
     * Goes back one step inside the tab, such as dropping a held item. Returns false if there was nothing to undo, so
     * the window closes instead.
     */
    default boolean back() {
        return false;
    }

    /**
     * Forgets what was half done, as the tab stops showing.
     */
    default void reset() {
    }

    /**
     * A rectangle in game pixels, bottom-left corner at {@code x}, {@code y}.
     */
    record Area(int x, int y, int w, int h) {
        public int top() {
            return y + h;
        }

        public int right() {
            return x + w;
        }
    }
}
