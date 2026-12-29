package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.audio.Volume;
import io.github.asdru22.fridium.text.Language;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * What the player chose, kept between runs by a {@link SettingsStore}. A new one holds the defaults.
 */
public final class Settings {
    private final Map<Action, Binding> bindings = new EnumMap<>(Action.class);
    public AttackBarStyle attackBar = AttackBarStyle.ON_CURSOR;
    public BarTextStyle barText = BarTextStyle.IN_BAR;
    /**
     * How far the player zoomed in: window pixels per game pixel added to the viewport's default, 0 for none.
     */
    public int zoom;
    /**
     * The name last played under, offered again in the menu.
     */
    public String name = "";
    public Language language = Language.ENGLISH;
    /**
     * Whether the game opens filling the screen, where it may ({@link GameWindow}).
     */
    public boolean fullscreen = true;
    /**
     * Whether the minimap shows, which {@link Action#MINIMAP} switches.
     */
    public boolean minimap = true;

    /**
     * How loud sound effects and music are.
     */
    public Volume effects = new Volume(100), music = new Volume(60);

    public Settings() {
        for (var action : Action.values()) bindings.put(action, action.defaultBinding());
    }

    public Binding binding(Action action) {
        return bindings.get(action);
    }

    /**
     * Sets the binding with no check for clashes: players rebind through {@link Controls#rebind}.
     */
    public void bind(Action action, Binding binding) {
        bindings.put(action, binding);
    }

    /**
     * Another action already on {@code binding} that {@code action} may not share it with.
     */
    Optional<Action> clash(Action action, Binding binding) {
        return Arrays.stream(Action.values())
            .filter(other -> other != action && !action.mayShareWith(other) && binding(other).equals(binding)).findFirst();
    }

    public Settings copy() {
        var copy = new Settings();
        copy.bindings.putAll(bindings);
        copy.attackBar = attackBar;
        copy.barText = barText;
        copy.zoom = zoom;
        copy.name = name;
        copy.language = language;
        copy.effects = effects;
        copy.music = music;
        copy.fullscreen = fullscreen;
        copy.minimap = minimap;
        return copy;
    }
}
