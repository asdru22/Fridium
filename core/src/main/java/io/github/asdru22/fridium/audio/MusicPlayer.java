package io.github.asdru22.fridium.audio;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Disposable;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.DoubleSupplier;
import java.util.function.Function;

/**
 * Client side: plays the {@link Tune} of the {@link Mood} over and over, as loud as the mood asks, fading from one mood
 * to the next. Another tune starts from its beginning, once the one before has faded out: two at once would clash. The
 * music pauses while it cannot be heard and goes on from there. One lives in {@link io.github.asdru22.fridium.Main}, so
 * the music does not start over with every screen.
 */
public final class MusicPlayer implements Disposable {
    /**
     * Gain of the loudest mood at full volume: the tracks are mastered louder than the sound effects.
     */
    static final float LEVEL = 0.8f;
    /**
     * Seconds from silence to the loudest mood.
     */
    static final float FADE = 3;
    private final Map<Tune, Music> tracks = new EnumMap<>(Tune.class);
    /**
     * How loud music is now, 0 to 1: as the player set, and 0 while it should not be heard.
     */
    private final DoubleSupplier loudness;
    private Mood mood = Mood.MENU;
    /**
     * The tune heard now, which is another than the mood's while it fades out.
     */
    private Tune tune = mood.tune;
    /**
     * Gain of the mood as far as it has faded, starting from silence.
     */
    private float gain;

    /**
     * Plays the tracks {@code load} gives, one per tune, which it disposes of in the end, from the first
     * {@link #update}.
     */
    public MusicPlayer(Function<Tune, Music> load, DoubleSupplier loudness) {
        this.loudness = loudness;
        for (var each : Tune.values()) {
            var track = load.apply(each);
            track.setLooping(true);
            tracks.put(each, track);
        }
    }

    /**
     * Fades to {@code mood} from now on.
     */
    public void mood(Mood mood) {
        this.mood = mood;
    }

    /**
     * Call it every frame, with the seconds since the last one, and as soon as the loudness drops to 0 if no frame may
     * follow.
     */
    public void update(float delta) {
        float step = delta / FADE;
        gain = Math.clamp(tune == mood.tune ? mood.gain : 0, gain - step, gain + step);
        if (gain <= 0 && tune != mood.tune) {
            tracks.get(tune).stop();
            tune = mood.tune;
        }
        var track = tracks.get(tune);
        float loud = (float) loudness.getAsDouble() * LEVEL;
        if (loud <= 0) {
            if (track.isPlaying()) track.pause();
            return;
        }
        track.setVolume(gain * loud);
        if (!track.isPlaying()) track.play();
    }

    @Override
    public void dispose() {
        tracks.values().forEach(Music::dispose);
    }
}
