package io.github.asdru22.fridium.net;

/**
 * What a player may be called: letters, digits and {@code _}, at most {@link #MAX} characters. The menu cleans what is
 * typed with it as the player types, and the server cleans the name in {@link Protocol.Join} again, so a name from an
 * older or altered client still fits.
 */
public final class PlayerNames {
    public static final int MAX = 12;

    private PlayerNames() {
    }

    /**
     * {@code name} with spaces turned to {@code _}, every other character but letters and digits dropped, cut to
     * {@link #MAX}. Empty if nothing is left; never null.
     */
    public static String clean(String name) {
        if (name == null) return "";
        var clean = name.replace(' ', '_').replaceAll("[^A-Za-z0-9_]", "");
        return clean.length() > MAX ? clean.substring(0, MAX) : clean;
    }
}
