package io.github.asdru22.fridium.text;

import com.badlogic.gdx.files.FileHandle;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads the game's bundle with the test items' texts ({@code test_strings.properties}) added, so tests of text can
 * use items of their own. The two files are joined in the build folder because {@link Text} reads one bundle.
 */
public final class TestText {
    private TestText() {
    }

    public static void load() {
        try {
            var dir = Path.of("build", "test-text");
            Files.createDirectories(dir);
            var merged = dir.resolve("strings.properties");
            var game = Files.readString(Path.of("..", "assets", "i18n", "strings.properties"));
            var test = Files.readString(Path.of("src", "test", "resources", "i18n", "test_strings.properties"));
            Files.writeString(merged, game + "\n" + test);
            Text.load(new FileHandle(new File(dir.resolve("strings").toString())));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
