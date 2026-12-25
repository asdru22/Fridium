package io.github.asdru22.fridium.audio;

/**
 * Client side: what {@link SoundBoard} plays files through, so its rules run in tests, where there is no audio.
 */
@FunctionalInterface
public interface Speaker {
    /**
     * Plays a file of a {@link io.github.asdru22.fridium.sounds.SoundRef} once, over whatever is playing.
     *
     * @param volume 0 for silent to 1 for as loud as the file
     * @param pitch  speed it plays at, 1 for as recorded; libGDX takes 0.5 to 2
     * @param pan    -1 for left to 1 for right
     */
    void play(String file, float volume, float pitch, float pan);
}
