package io.github.asdru22.fridium.audio;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.utils.Disposable;

import java.util.function.DoubleSupplier;

/**
 * Client side: plays one track over and over, as loud as the {@link Mood} asks, fading from one mood to the next. It
 * pauses while it cannot be heard and goes on from there. One lives in {@link io.github.asdru22.fridium.Main}, so the
 * music does not start over with every screen.
 */
public final class MusicPlayer implements Disposable {
    /**
     * Gain of the loudest mood at full volume: the track is mastered louder than the sound effects.
     */
    static final float LEVEL = 0.8f;
    /**
     * Seconds from silence to the loudest mood.
     */
    static final float FADE = 3;
    private final Music track;
    /**
     * How loud music is now, 0 to 1: as the player set, and 0 while it should not be heard.
     */
    private final DoubleSupplier loudness;
    private Mood mood = Mood.CALM;
    /**
     * Gain of the mood as far as it has faded, starting from silence.
     */
    private float gain;

    /**
     * Plays {@code track}, which it disposes of in the end, from the first {@link #update}.
     */
    public MusicPlayer(Music track, DoubleSupplier loudness) {
        this.track = track;
        this.loudness = loudness;
        track.setLooping(true);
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
        gain = Math.clamp(mood.gain, gain - step, gain + step);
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
        track.dispose();
    }
}
