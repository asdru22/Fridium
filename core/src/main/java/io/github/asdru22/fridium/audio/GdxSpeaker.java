package io.github.asdru22.fridium.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: plays sounds with libGDX. Loads every file of {@link Sounds} when made, so none stutters the first time
 * it plays. On a computer without a sound device libGDX plays nothing and this still works.
 */
public final class GdxSpeaker implements Speaker, Disposable {
    private final Map<String, Sound> loaded = new HashMap<>();

    public GdxSpeaker() {
        for (var ref : Sounds.ALL)
            for (var file : ref.files())
                loaded.put(file, Gdx.audio.newSound(Gdx.files.internal("sounds/" + file + ".ogg")));
    }

    @Override
    public void play(String file, float volume, float pitch, float pan) {
        loaded.get(file).play(volume, pitch, pan);
    }

    @Override
    public void dispose() {
        for (var sound : loaded.values()) sound.dispose();
        loaded.clear();
    }
}
