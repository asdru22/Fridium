package io.github.asdru22.fridium.launch;

import java.util.function.UnaryOperator;

/**
 * Switches read from JVM properties that work with every {@link LaunchMode}. Each is on when its property is given with
 * any value, even none, but {@code false}.
 *
 * @param commands   whether the command console opens; off unless {@value #COMMANDS} is given
 * @param skipSplash whether the menu opens without the splash screen; on unless {@value #SKIP_SPLASH} is {@code false}
 */
public record LaunchOptions(boolean commands, boolean skipSplash) {
    public static final String COMMANDS = "fridium.commands";
    public static final String SKIP_SPLASH = "fridium.skipSplash";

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
        return new LaunchOptions(on(properties.apply(COMMANDS), false), on(properties.apply(SKIP_SPLASH), true));
    }

    private static boolean on(String value, boolean byDefault) {
        return value == null ? byDefault : !value.trim().equalsIgnoreCase("false");
    }
}
