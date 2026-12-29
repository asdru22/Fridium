package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.systems.render.hud.window.WindowTab;

import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Client side: when the character window is open and which {@link WindowTab} it shows (inventory, stats, level, skills);
 * {@link CharacterWindow} shows it. A tab's {@link WindowTab#key} opens the window on that tab, and closes it while that
 * tab shows; {@link Action#NEXT_TAB} goes to the next. The tab shown is remembered only while the window is open. Add it
 * before {@link StageSystem}.
 */
public final class CharacterWindowSystem implements GameSystem {
    private final Controls controls;
    private final List<WindowTab> tabs;
    /**
     * Whether something over the window, the options, has the keys.
     */
    private final BooleanSupplier covered;
    private final Consumer<SoundRef> speaker;
    private boolean open;
    private WindowTab current;

    /**
     * {@code tabs} in the order the bar shows them; {@code speaker} plays the window opening, turning and closing.
     */
    public CharacterWindowSystem(Controls controls, BooleanSupplier covered, List<WindowTab> tabs,
                                 Consumer<SoundRef> speaker) {
        if (tabs.isEmpty()) throw new IllegalArgumentException("a window needs a tab");
        this.controls = controls;
        this.covered = covered;
        this.tabs = List.copyOf(tabs);
        this.speaker = speaker;
        current = this.tabs.getFirst();
    }

    public boolean isOpen() {
        return open;
    }

    public List<WindowTab> tabs() {
        return tabs;
    }

    /**
     * The tab shown while the window is open.
     */
    public WindowTab current() {
        return current;
    }

    /**
     * The cursor the tab shown asks for ({@link WindowTab#cursor}); empty while the window is closed or covered.
     */
    public Optional<AtlasRegion> cursor() {
        return open && !covered.getAsBoolean() ? current.cursor() : Optional.empty();
    }

    /**
     * Goes back one step: inside the tab shown if it has something to undo, else closes the window. Returns false if it
     * was closed already.
     */
    public boolean back() {
        if (!open) return false;
        if (!current.back()) close();
        return true;
    }

    /**
     * Opens the window on {@code tab}, or goes to it.
     */
    public void show(WindowTab tab) {
        if (!open) speaker.accept(Sounds.UI_OPEN);
        else if (tab != current) {
            current.reset();
            speaker.accept(Sounds.UI_TAB);
        }
        current = tab;
        open = true;
    }

    public void close() {
        if (open) speaker.accept(Sounds.UI_CLOSE);
        current.reset();
        open = false;
    }

    @Override
    public void update(World world, float delta) {
        if (covered.getAsBoolean()) return;
        for (var tab : tabs) {
            if (tab.key() == null || !controls.justPressed(tab.key())) continue;
            if (open && current == tab) close();
            else show(tab);
        }
        if (open && controls.justPressed(Action.NEXT_TAB)) show(tabs.get((tabs.indexOf(current) + 1) % tabs.size()));
    }
}
