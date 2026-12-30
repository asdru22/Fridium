package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BindingTest {
    @BeforeAll
    static void loadText() {
        Text.load(new FileHandle("../assets/i18n/strings"));
    }

    /**
     * What draws a label measures it, so a key without one would end the game, and again each time it is started.
     */
    @Test
    void everyKeyHasALabel() {
        for (int code = 0; code <= Keys.MAX_KEYCODE; code++) {
            var label = Binding.key(code).label();
            assertTrue(label != null && !label.isEmpty(), "key " + code);
        }
        assertEquals("Key " + Keys.WORLD_1, Binding.key(Keys.WORLD_1).label());
        assertEquals("Q", Binding.key(Keys.Q).label());
    }

    @Test
    void aCodeThatIsNoKeyHasALabelToo() {
        for (int code : new int[]{-1, Keys.MAX_KEYCODE + 1, 100000}) {
            var stored = Binding.parse(Binding.key(code).save()).orElseThrow();
            assertNotNull(stored.label(), "key " + code);
        }
    }
}
