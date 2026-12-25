package io.github.asdru22.fridium.net;

import java.util.Locale;

/**
 * The code a host tells its friends, by which the matchmaker finds the game. Its characters are those that neither look
 * nor sound like another one here, so 0 and O, 1, I and L, 2 and Z, 5 and S, 8 and B are missing. The matchmaker makes
 * the codes, from the same characters ({@code matchmaker/src/codes.ts}).
 */
public final class RoomCode {
    public static final String ALPHABET = "34679ACDEFGHJKMNPQRTUVWXY";
    public static final int LENGTH = 6;
    /**
     * Characters shown together: a code is easier to read in two halves.
     */
    private static final int GROUP = 3;

    private RoomCode() {
    }

    /**
     * What {@code text}, typed or pasted, holds of a code: upper case, without the dash it is shown with or any other
     * character no code has, cut to {@link #LENGTH}. Empty if nothing is left; never null.
     */
    public static String clean(String text) {
        if (text == null) return "";
        var clean = text.toUpperCase(Locale.ROOT).replaceAll("[^" + ALPHABET + "]", "");
        return clean.length() > LENGTH ? clean.substring(0, LENGTH) : clean;
    }

    /**
     * Whether {@code code}, already {@link #clean}, is all there.
     */
    public static boolean complete(String code) {
        return code.length() == LENGTH;
    }

    /**
     * {@code code}, or the part typed so far, as players read it: {@code K7M-4QX}.
     */
    public static String shown(String code) {
        return code.length() <= GROUP ? code : code.substring(0, GROUP) + "-" + code.substring(GROUP);
    }
}
