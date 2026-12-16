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
    WINDOW_EFFECT_TIME,
    MENU_OPTIONS,
    OPTIONS_TITLE,
    OPTIONS_BINDING,
    OPTIONS_PRESS,
    OPTIONS_CLASH,
    OPTIONS_ATTACK_BAR,
    OPTIONS_BAR_ON_CURSOR,
    OPTIONS_BAR_UNDER_HERO,
    OPTIONS_BAR_HIDDEN,
    OPTIONS_RESET,
    OPTIONS_BACK,
    OPTIONS_RESUME,
    OPTIONS_LEAVE,
    OPTIONS_MOVE_UP,
    OPTIONS_MOVE_DOWN,
    OPTIONS_MOVE_LEFT,
    OPTIONS_MOVE_RIGHT,
    OPTIONS_JUMP,
    OPTIONS_ATTACK,
    OPTIONS_COMBO,
    OPTIONS_INVENTORY,
    OPTIONS_SKILLS,
    OPTIONS_NEXT_TAB,
    OPTIONS_TURN_LEFT,
    OPTIONS_TURN_RIGHT,
    OPTIONS_ARTEFACT,
    OPTIONS_SELL_MODIFIER,
    OPTIONS_DETAILS_MODIFIER,
    OPTIONS_BACK_KEY,
    SUMMARY_TITLE,
    SUMMARY_MOST_DAMAGE_DEALT,
    SUMMARY_MOST_DAMAGE_TAKEN,
    SUMMARY_MOST_DEATHS,
    SUMMARY_MOST_HEALING,
    SUMMARY_NOBODY,
    SUMMARY_TIE,
    SUMMARY_CUT,
    SUMMARY_VALUE,
    SUMMARY_KILLS,
    SUMMARY_COINS,
    SUMMARY_XP,
    SUMMARY_PLAYER,
    SUMMARY_ABILITIES,
    SUMMARY_MANA,
    SUMMARY_DURATION,
    SUMMARY_BACK;

    private final String key = name().toLowerCase(Locale.ROOT).replaceFirst("_", ".");

    /**
     * Its key in the bundle.
     */
    public String key() {
        return key;
    }
}
