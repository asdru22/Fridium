package io.github.asdru22.fridium.launch;

import java.util.function.UnaryOperator;

/**
 * Switches read from JVM properties that work with every {@link LaunchMode}. Each is off unless its property is given,
 * with any value, even none, but {@code false}.
 *
 * @param commands   whether the command console opens ({@value #COMMANDS})
 * @param skipSplash whether the menu opens without the splash screen ({@value #SKIP_SPLASH})
 * @param fullscreen whether the game opens filling the screen, unless the player chose a window
 *                   ({@value #FULLSCREEN}); the packaged game is always given it
 */
public record LaunchOptions(boolean commands, boolean skipSplash, boolean fullscreen) {
    public static final String COMMANDS = "fridium.commands";
    public static final String SKIP_SPLASH = "fridium.skipSplash";
    public static final String FULLSCREEN = "fridium.fullscreen";

    /**
     * The switches the running JVM's properties set.
     */
    public static LaunchOptions fromSystemProperties() {
        return parse(System::getProperty);
    }

    /**
     * The switches set by {@code properties}, which gives a property's value by its name, null when it is not given.
     */
    static LaunchOptions parse(UnaryOperator<String> properties) {
        return new LaunchOptions(on(properties.apply(COMMANDS)), on(properties.apply(SKIP_SPLASH)),
            on(properties.apply(FULLSCREEN)));
    }

    private static boolean on(String value) {
        return value != null && !value.trim().equalsIgnoreCase("false");
    }
}
