package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Preferences;
import io.github.asdru22.fridium.audio.Volume;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PreferencesSettingsStoreTest {
    private final Map<Object, Object> kept = new HashMap<>();
    /**
     * Preferences in a map: get and put of any type, and a flush that does nothing.
     */
    private final Preferences preferences = (Preferences) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[]{Preferences.class}, (proxy, method, args) -> {
            if (method.getName().startsWith("get")) return kept.getOrDefault(args[0], args[1]);
            if (method.getName().startsWith("put")) kept.put(args[0], args[1]);
            return method.getReturnType() == Preferences.class ? proxy : null;
        });

    @Test
    void keepsTheVolumes() {
        var settings = new Settings();
        settings.effects = new Volume(30);
        settings.music = new Volume(0);
        new PreferencesSettingsStore(preferences).save(settings);

        var loaded = new PreferencesSettingsStore(preferences).load();
        assertEquals(new Volume(30), loaded.effects);
        assertEquals(new Volume(0), loaded.music);
    }

    @Test
    void volumesNeverSavedAreTheDefaults() {
        var loaded = new PreferencesSettingsStore(preferences).load();
        assertEquals(new Settings().effects, loaded.effects);
        assertEquals(new Settings().music, loaded.music);
    }
}
