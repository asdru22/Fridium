package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.strings.Txt;

import java.util.Optional;

/**
 * Client side: one tab of the {@link io.github.asdru22.fridium.systems.render.hud.CharacterWindow}. The window owns the
 * frame, the tab bar and the close button; a tab, only its page. A new tab is a new class and one entry in the window's
 * list.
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
     * Its page, always the same one, which fills the window under the tab bar. It is on the stage only while it shows.
     */
    Actor actor();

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
     * Called for a left click anywhere but on the page while it shows.
     */
    default void clickedBeside() {
    }

    /**
     * The cursor for what a click under the mouse would do now, if it has one of its own; asked each frame while the
     * page shows.
     */
    default Optional<AtlasRegion> cursor() {
        return Optional.empty();
    }
}
