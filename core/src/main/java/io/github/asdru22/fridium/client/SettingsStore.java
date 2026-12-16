package io.github.asdru22.fridium.client;

/**
 * Where {@link Settings} are kept between runs.
 */
public interface SettingsStore {
    /**
     * The saved settings, with the default for anything never saved or unreadable.
     */
    Settings load();

    void save(Settings settings);
}
