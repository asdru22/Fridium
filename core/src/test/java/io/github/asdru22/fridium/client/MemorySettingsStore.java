package io.github.asdru22.fridium.client;

/**
 * {@link SettingsStore} that keeps what was saved in memory, a copy so later changes do not reach it.
 */
public final class MemorySettingsStore implements SettingsStore {
    private Settings saved = new Settings();

    @Override
    public Settings load() {
        return saved.copy();
    }

    @Override
    public void save(Settings settings) {
        saved = settings.copy();
    }
}
