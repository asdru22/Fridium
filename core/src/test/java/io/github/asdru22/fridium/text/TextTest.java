package io.github.asdru22.fridium.text;

import com.badlogic.gdx.files.FileHandle;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class TextTest {
    private static final String BUNDLE = "../assets/i18n/strings";
    /**
     * Keys that name content by id, so they have no {@link Txt}.
     */
    private static final List<String> CONTENT = List.of("item.", "effect.", "skill.", "enchantment.");

    @BeforeAll
    static void load() {
        Text.load(new FileHandle(new File(BUNDLE)));
    }

    @Test
    void everyTxtHasAStringAndEveryOtherKeyHasATxt() throws IOException {
        var properties = new Properties();
        try (var reader = Files.newBufferedReader(Path.of(BUNDLE + ".properties"), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        var keys = properties.stringPropertyNames().stream()
            .filter(key -> CONTENT.stream().noneMatch(key::startsWith))
            .collect(Collectors.toSet());
        assertEquals(Arrays.stream(Txt.values()).map(Txt::key).collect(Collectors.toSet()), keys);
    }

    @Test
    void argumentsFillTheirPlaces() {
        assertEquals("Name: Asdru", Text.get(Txt.MENU_NAME, "Asdru"));
    }
}
