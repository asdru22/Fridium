package io.github.asdru22.fridium.text;

import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class TextTest {
    private static final String BUNDLE = "../assets/i18n/strings";

    @BeforeAll
    static void load() {
        Text.load(new FileHandle(new File(BUNDLE)));
    }

    @Test
    void argumentsFillTheirPlaces() {
        assertEquals("Name: Asdru", Text.get(Txt.MENU_NAME, "Asdru"));
    }
}
