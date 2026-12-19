package io.github.asdru22.fridium.text;

import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

class TextTest {
    private static final String BUNDLE = "../assets/i18n/strings";
    private static final Path ENGLISH = Path.of("../assets/i18n/strings.properties");
    private static final Path ITALIAN = Path.of("../assets/i18n/strings_it.properties");

    @BeforeEach
    void load() {
        Text.load(new FileHandle(new File(BUNDLE)));
    }

    @AfterEach
    void backToEnglish() {
        Text.use(Language.ENGLISH);
    }

    @Test
    void argumentsFillTheirPlaces() {
        assertEquals("Name: Asdru", Text.get(Txt.MENU_NAME, "Asdru"));
    }

    @Test
    void italianIsReadOnceChosen() {
        Text.use(Language.ITALIAN);
        assertEquals("Nome: Asdru", Text.get(Txt.MENU_NAME, "Asdru"));
        assertEquals("Barra d'attacco: X", Text.get(Txt.OPTIONS_ATTACK_BAR, "X"));
        assertEquals("Velocità d'attacco", Text.template("stat.attack_speed"));
    }

    @Test
    void italianHasEveryKeyAndNoOther() throws IOException {
        var english = new TreeSet<>(read(ENGLISH).stringPropertyNames());
        var italian = new TreeSet<>(read(ITALIAN).stringPropertyNames());
        var missing = new TreeSet<>(english);
        missing.removeAll(italian);
        var extra = new TreeSet<>(italian);
        extra.removeAll(english);
        assertTrue(missing.isEmpty(), "Not in strings_it.properties: " + missing);
        assertTrue(extra.isEmpty(), "Only in strings_it.properties: " + extra);
    }

    /**
     * {@code PixelFont} draws a character with no glyph in {@code font.png} as a question mark.
     */
    @Test
    void everyCharacterHasAGlyph() throws IOException {
        var font = ImageIO.read(new File("../assets/font.png"));
        for (var file : new Path[]{ENGLISH, ITALIAN}) {
            var bundle = read(file);
            for (var key : bundle.stringPropertyNames()) {
                for (char c : bundle.getProperty(key).toCharArray())
                    assertTrue(c == ' ' || hasGlyph(font, c), file.getFileName() + " " + key + ": no glyph for '" + c + "'");
            }
        }
    }

    private static boolean hasGlyph(BufferedImage font, char c) {
        if (c > 0xff) return false;
        int cx = (c % 16) * 8, cy = (c / 16) * 8;
        for (int x = 0; x < 8; x++)
            for (int y = 0; y < 8; y++)
                if ((font.getRGB(cx + x, cy + y) >>> 24) != 0) return true;
        return false;
    }

    private static Properties read(Path file) throws IOException {
        var properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }
}
