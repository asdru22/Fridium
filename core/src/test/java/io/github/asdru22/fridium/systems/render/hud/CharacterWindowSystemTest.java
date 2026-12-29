package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.window.WindowTab;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CharacterWindowSystemTest {
    /**
     * A tab with one step to go {@link #back} while {@link #busy}.
     */
    private static final class FakeTab implements WindowTab {
        private final Action key;
        private boolean busy;
        private AtlasRegion cursor;

        FakeTab(Action key) {
            this.key = key;
        }

        @Override
        public Txt title() {
            return Txt.WINDOW_SKILLS;
        }

        @Override
        public Action key() {
            return key;
        }

        @Override
        public Actor actor() {
            return null;
        }

        @Override
        public boolean back() {
            boolean was = busy;
            busy = false;
            return was;
        }

        @Override
        public void reset() {
            busy = false;
        }

        @Override
        public Optional<AtlasRegion> cursor() {
            return Optional.ofNullable(cursor);
        }
    }

    /**
     * A region needs a texture with a size, and a real one needs a window.
     */
    private static final class NoGlTexture extends Texture {
        @Override
        public int getWidth() {
            return 1;
        }

        @Override
        public int getHeight() {
            return 1;
        }
    }

    private final ScriptedRawInput raw = new ScriptedRawInput();
    private final FakeTab first = new FakeTab(Action.INVENTORY), keyless = new FakeTab(null),
        last = new FakeTab(Action.SKILLS);
    private boolean covered;
    private final List<SoundRef> heard = new ArrayList<>();
    private final CharacterWindowSystem window =
        new CharacterWindowSystem(new Controls(new Settings(), raw), () -> covered, List.of(first, keyless, last), heard::add);
    private final World world = new World().addSystem(window);

    private void press(int key) {
        raw.press(key);
        world.update(0.01f);
        raw.release(key);
        raw.nextFrame();
    }

    @Test
    void aTabsKeyOpensItAndClosesItAgain() {
        press(Keys.K);
        assertTrue(window.isOpen());
        assertSame(last, window.current());
        press(Keys.I);
        assertTrue(window.isOpen());
        assertSame(first, window.current());
        press(Keys.I);
        assertFalse(window.isOpen());
    }

    @Test
    void theNextTabKeyGoesRoundOnlyWhileOpen() {
        press(Keys.TAB);
        assertFalse(window.isOpen());
        press(Keys.I);
        press(Keys.TAB);
        assertSame(keyless, window.current());
        press(Keys.TAB);
        press(Keys.TAB);
        assertSame(first, window.current());
    }

    @Test
    void backUndoesInTheTabBeforeItCloses() {
        assertFalse(window.back());
        press(Keys.K);
        last.busy = true;
        assertTrue(window.back());
        assertTrue(window.isOpen());
        assertTrue(window.back());
        assertFalse(window.isOpen());
    }

    @Test
    void aTabLeftForgetsWhatWasHalfDone() {
        press(Keys.K);
        last.busy = true;
        window.show(first);
        assertFalse(last.busy);
    }

    @Test
    void openingTurningAndClosingAreHeard() {
        window.close();
        assertEquals(List.of(), heard, "it was closed already");
        press(Keys.I);
        window.show(first);
        assertEquals(List.of(Sounds.UI_OPEN), heard, "the tab shown already");
        press(Keys.K);
        press(Keys.K);
        assertEquals(List.of(Sounds.UI_OPEN, Sounds.UI_TAB, Sounds.UI_CLOSE), heard);
    }

    @Test
    void theCursorIsWhatTheTabShownAsksFor() {
        first.cursor = new AtlasRegion(new NoGlTexture(), 0, 0, 1, 1);
        assertEquals(Optional.empty(), window.cursor(), "closed");
        press(Keys.I);
        assertSame(first.cursor, window.cursor().orElseThrow());
        covered = true;
        assertEquals(Optional.empty(), window.cursor(), "the options are over it");
        covered = false;
        press(Keys.K);
        assertEquals(Optional.empty(), window.cursor(), "another tab");
    }

    @Test
    void keysAreIgnoredUnderTheOptions() {
        covered = true;
        press(Keys.I);
        assertFalse(window.isOpen());
    }
}
