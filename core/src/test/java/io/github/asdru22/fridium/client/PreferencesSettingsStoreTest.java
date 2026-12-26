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
    void anActionAddedSinceTheLastSaveLeavesAKeyThePlayerUsesAlone() {
        var settings = new Settings();
        settings.bind(Action.JUMP, Action.MINIMAP.defaultBinding());
        var store = new PreferencesSettingsStore(preferences);
        store.save(settings);
        kept.remove("bind." + Action.MINIMAP.name());

        var loaded = store.load();
        assertEquals(Action.MINIMAP.defaultBinding(), loaded.binding(Action.JUMP));
        assertEquals(Binding.none(), loaded.binding(Action.MINIMAP));
        store.save(loaded);
        assertEquals(Binding.none(), store.load().binding(Action.MINIMAP), "until the player gives it a key");

        settings.bind(Action.JUMP, Action.JUMP.defaultBinding());
        store.save(settings);
        kept.remove("bind." + Action.MINIMAP.name());
        assertEquals(Action.MINIMAP.defaultBinding(), store.load().binding(Action.MINIMAP), "a free key is taken");
    }

    @Test
    void volumesNeverSavedAreTheDefaults() {
        var loaded = new PreferencesSettingsStore(preferences).load();
        assertEquals(new Settings().effects, loaded.effects);
        assertEquals(new Settings().music, loaded.music);
    }
}
