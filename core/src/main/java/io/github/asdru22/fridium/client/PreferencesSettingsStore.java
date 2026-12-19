package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Preferences;
import io.github.asdru22.fridium.text.Language;

/**
 * {@link SettingsStore} in libGDX {@link Preferences}: one entry per action's binding, one for the attack bar, one for the bar text, one for the zoom, one for the name and one for the language.
 */
public final class PreferencesSettingsStore implements SettingsStore {
    /**
     * Name of the preferences file.
     */
    public static final String FILE = "fridium";
    private static final String BINDING = "bind.";
    private static final String ATTACK_BAR = "attackBar";
    private static final String BAR_TEXT = "barText";
    private static final String ZOOM = "zoom";
    private static final String NAME = "name";
    private static final String LANGUAGE = "language";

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
        var text = preferences.getString(BAR_TEXT, "");
        for (var style : BarTextStyle.values()) if (style.name().equals(text)) settings.barText = style;
        settings.zoom = Math.max(0, preferences.getInteger(ZOOM, 0));
        settings.name = preferences.getString(NAME, "");
        var language = preferences.getString(LANGUAGE, "");
        for (var each : Language.values()) if (each.name().equals(language)) settings.language = each;
        return settings;
    }

    @Override
    public void save(Settings settings) {
        for (var action : Action.values()) preferences.putString(BINDING + action.name(), settings.binding(action).save());
        preferences.putString(ATTACK_BAR, settings.attackBar.name());
        preferences.putString(BAR_TEXT, settings.barText.name());
        preferences.putInteger(ZOOM, settings.zoom);
        preferences.putString(NAME, settings.name);
        preferences.putString(LANGUAGE, settings.language.name());
        preferences.flush();
    }
}
