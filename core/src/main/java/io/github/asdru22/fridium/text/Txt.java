package io.github.asdru22.fridium.text;

import java.util.Locale;

/**
 * Every UI string in {@code assets/i18n/strings.properties}, one constant per key, so a misspelt one fails to compile.
 * A constant's key is its name in lower case with the first {@code _} turned into a dot: the part before it is the
 * screen the string belongs to. Content names have no constant: {@link Text} finds them by content id.
 */
public enum Txt {
    MENU_TITLE,
    MENU_NAME,
    MENU_HOST_GAME,
    MENU_JOIN_GAME,
    MENU_HINT,
    MENU_NAME_REQUIRED,
    HUD_XP_GAINED,
    CREATIVE_NEW_MAP,
    CREATIVE_HINT,
    ROOM_START,
    SKILLS_CONFIRM,
    SKILLS_CANCEL,
    WINDOW_INVENTORY,
    WINDOW_STATS,
    WINDOW_SKILLS,
    WINDOW_CLOSE,
    WINDOW_LEVEL,
    WINDOW_LEVEL_TAB,
    WINDOW_XP,
    WINDOW_MAX_LEVEL,
    WINDOW_POINTS_PER_LEVEL,
    WINDOW_POINTS_UNSPENT,
    WINDOW_DPS,
    WINDOW_TRUE_HP,
    WINDOW_EFFECTS,
    WINDOW_NO_EFFECTS,
    WINDOW_EFFECT_TIME;

    private final String key = name().toLowerCase(Locale.ROOT).replaceFirst("_", ".");

    /**
     * Its key in the bundle.
     */
    public String key() {
        return key;
    }
}
