package io.github.asdru22.fridium.text;

import io.github.asdru22.fridium.strings.Txt;

import java.util.Locale;

/**
 * A language the game can be read in, as the player chose in the options. Each one but English has its own bundle
 * file ({@code strings_<locale>.properties}); a key missing there falls back to the English {@code strings.properties}.
 */
public enum Language {
    ENGLISH(Locale.ROOT, Txt.LANGUAGE_ENGLISH),
    ITALIAN(Locale.ITALIAN, Txt.LANGUAGE_ITALIAN);

    private final Locale locale;
    private final Txt title;

    Language(Locale locale, Txt title) {
        this.locale = locale;
        this.title = title;
    }

    /**
     * Picks the bundle file and how numbers in its strings are written.
     */
    public Locale locale() {
        return locale;
    }

    /**
     * Its name on the options screen, written in the language itself.
     */
    public Txt title() {
        return title;
    }
}
