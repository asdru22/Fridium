package io.github.asdru22.fridium.launch;

import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.server.HeroPreset;

import java.util.Locale;
import java.util.Map;

/**
 * Reads the {@link LaunchMode} from JVM properties:
 * <ul>
 *     <li>none: {@link MultiplayerLaunch};</li>
 *     <li>{@value #CREATIVE}: {@link CreativeLaunch};</li>
 *     <li>{@value #ROOM}{@code =<map id>}: {@link PlaytestLaunch} of that map, as the hero named by {@value #HERO}
 *     (a {@link HeroClass}, any case), the first hero when it is missing.</li>
 * </ul>
 * {@value #PRESET} (any case) names the one of {@link Presets} every hero starts from, in a playtest or in a game
 * hosted from the multiplayer menu; without it they start basic.
 */
public final class LaunchModes {
    public static final String CREATIVE = "fridium.creative";
    public static final String ROOM = "fridium.room";
    public static final String HERO = "fridium.hero";
    public static final String PRESET = "fridium.preset";

    private LaunchModes() {
    }

    /**
     * The mode the running JVM's properties ask for.
     *
     * @throws IllegalArgumentException as {@link #parse}
     */
    public static LaunchMode fromSystemProperties() {
        // A bare -Dfridium.creative is set, but empty.
        var creative = System.getProperty(CREATIVE);
        return parse(Map.of(
            CREATIVE, creative == null ? "" : creative.isEmpty() ? "true" : creative,
            ROOM, System.getProperty(ROOM, ""),
            HERO, System.getProperty(HERO, ""),
            PRESET, System.getProperty(PRESET, "")));
    }

    /**
     * The mode {@code properties} ask for; a property missing or blank counts as not given. {@value #CREATIVE} is on
     * when given with any value but {@code false}.
     *
     * @throws IllegalArgumentException if they ask for two modes, a hero without a map, a preset in creative mode, or
     *                                  a hero or preset that does not exist
     */
    public static LaunchMode parse(Map<String, String> properties) {
        var creative = given(properties, CREATIVE);
        var room = given(properties, ROOM);
        var hero = given(properties, HERO);
        var preset = given(properties, PRESET);
        boolean creativeOn = creative != null && !creative.equalsIgnoreCase("false");
        if (creativeOn && room != null)
            throw new IllegalArgumentException("Pick one of -D" + CREATIVE + " and -D" + ROOM);
        if (room != null)
            return new PlaytestLaunch(room, hero == null ? HeroClass.values()[0] : hero(hero), preset(preset));
        if (hero != null) throw new IllegalArgumentException("-D" + HERO + " needs -D" + ROOM + "=<map id>");
        if (!creativeOn) return new MultiplayerLaunch(preset(preset));
        if (preset != null) throw new IllegalArgumentException("-D" + PRESET + " does not work in creative mode");
        return new CreativeLaunch();
    }

    private static HeroClass hero(String name) {
        try {
            return HeroClass.valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("No hero " + name + " for -D" + HERO, e);
        }
    }

    private static HeroPreset preset(String name) {
        return name == null ? null : Presets.get(name.toLowerCase(Locale.ROOT));
    }

    private static String given(Map<String, String> properties, String key) {
        var value = properties.get(key);
        return value == null || value.isBlank() ? null : value.trim();
    }
}
