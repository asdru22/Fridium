package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Preferences;

/**
 * {@link SettingsStore} in libGDX {@link Preferences}: one entry per action's binding, one for the attack bar and one for the zoom.
 */
public final class PreferencesSettingsStore implements SettingsStore {
    /**
     * Name of the preferences file.
     */
    public static final String FILE = "fridium";
    private static final String BINDING = "bind.";
    private static final String ATTACK_BAR = "attackBar";
    private static final String ZOOM = "zoom";

    private final Preferences preferences;

    public PreferencesSettingsStore(Preferences preferences) {
        this.preferences = preferences;
    }

    @Override
    public Settings load() {
        var settings = new Settings();
        for (var action : Action.values()) {
            Binding.parse(preferences.getString(BINDING + action.name(), ""))
                .ifPresent(binding -> settings.bind(action, binding));
        }
        var bar = preferences.getString(ATTACK_BAR, "");
        for (var style : AttackBarStyle.values()) if (style.name().equals(bar)) settings.attackBar = style;
        settings.zoom = Math.max(0, preferences.getInteger(ZOOM, 0));
        return settings;
    }

    @Override
    public void save(Settings settings) {
        for (var action : Action.values()) preferences.putString(BINDING + action.name(), settings.binding(action).save());
        preferences.putString(ATTACK_BAR, settings.attackBar.name());
        preferences.putInteger(ZOOM, settings.zoom);
        preferences.flush();
    }
}
