package io.github.asdru22.fridium.audio;

import com.badlogic.gdx.audio.Music;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MusicPlayerTest {
    /**
     * A track that only remembers what it was told.
     */
    private static final class FakeTrack implements Music {
        private boolean playing, looping, disposed;
        private float volume = 1;
        private int starts;

        @Override
        public void play() {
            playing = true;
            starts++;
        }

        @Override
        public void pause() {
            playing = false;
        }

        @Override
        public void stop() {
            playing = false;
        }

        @Override
        public boolean isPlaying() {
            return playing;
        }

        @Override
        public void setLooping(boolean isLooping) {
            looping = isLooping;
        }

        @Override
        public boolean isLooping() {
            return looping;
        }

        @Override
        public void setVolume(float volume) {
            this.volume = volume;
        }

        @Override
        public float getVolume() {
            return volume;
        }

        @Override
        public void setPan(float pan, float volume) {
        }

        @Override
        public void setPosition(float position) {
        }

        @Override
        public float getPosition() {
            return 0;
        }

        @Override
        public void dispose() {
            disposed = true;
        }

        @Override
        public void setOnCompletionListener(OnCompletionListener listener) {
        }
    }

    private static final float FRAME = 1 / 60f;
    private final FakeTrack track = new FakeTrack();
    private float loudness = 1;
    private final MusicPlayer music = new MusicPlayer(track, () -> loudness);

    private void frames(float seconds) {
        for (float t = 0; t < seconds; t += FRAME) music.update(FRAME);
    }

    @Test
    void risesFromSilenceAndLoops() {
        music.update(FRAME);
        assertTrue(track.playing && track.looping);
        assertTrue(track.volume < 0.02f, "starts silent");
        frames(MusicPlayer.FADE);
        assertEquals(Mood.CALM.gain * MusicPlayer.LEVEL, track.volume, 1e-4);
        assertEquals(1, track.starts);
    }

    @Test
    void fadesBetweenMoodsWithoutAJump() {
        frames(MusicPlayer.FADE);
        for (var mood : new Mood[]{Mood.FIGHT, Mood.CALM}) {
            music.mood(mood);
            for (float t = 0; t < MusicPlayer.FADE; t += FRAME) {
                float before = track.volume;
                music.update(FRAME);
                assertEquals(before, track.volume, 2 * FRAME / MusicPlayer.FADE);
            }
            assertEquals(mood.gain * MusicPlayer.LEVEL, track.volume, 1e-4);
        }
        assertEquals(1, track.starts, "the same track goes on");
    }

    @Test
    void followsThePlayersVolumeAtOnce() {
        frames(MusicPlayer.FADE);
        loudness = 0.5f;
        music.update(FRAME);
        assertEquals(0.5f * Mood.CALM.gain * MusicPlayer.LEVEL, track.volume, 1e-4);
    }

    @Test
    void pausesWhileItCannotBeHeard() {
        frames(1);
        loudness = 0;
        music.update(0);
        assertFalse(track.playing);
        frames(1);
        assertFalse(track.playing);
        loudness = 1;
        music.update(FRAME);
        assertTrue(track.playing);
    }

    @Test
    void disposesOfItsTrack() {
        music.dispose();
        assertTrue(track.disposed);
    }
}
