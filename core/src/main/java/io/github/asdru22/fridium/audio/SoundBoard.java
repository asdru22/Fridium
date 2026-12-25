package io.github.asdru22.fridium.audio;

import io.github.asdru22.fridium.sounds.SoundRef;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;
import java.util.random.RandomGenerator;

/**
 * Client side: plays sound effects. Each time it picks one of the sound's files and shifts its pitch at random
 * ({@link PitchSpread}), and it leaves out a sound that just played a few times, so a blow that hits ten foes is not ten
 * times as loud. One lives in {@link io.github.asdru22.fridium.Main}, so a sound outlasts the screen that played it.
 * Sounds with a place in the world go through {@link io.github.asdru22.fridium.entities.WorldSound} instead.
 */
public final class SoundBoard {
    /**
     * Most times one sound starts within {@link #WINDOW} milliseconds.
     */
    static final int MAX_AT_ONCE = 2;
    static final long WINDOW = 60;

    private final Speaker speaker;
    private final RandomGenerator rng;
    /**
     * Milliseconds since some moment, never going back: a computer clock set back would silence every sound till it caught up.
     */
    private final LongSupplier clock;
    /**
     * How loud all sounds are now, 0 to 1: as the player set, and 0 while they should not be heard.
     */
    private final DoubleSupplier loudness;
    /**
     * When each sound started, oldest first, within the last window it played in.
     */
    private final Map<SoundRef, Deque<Long>> started = new HashMap<>();

    public SoundBoard(Speaker speaker, RandomGenerator rng, LongSupplier clock, DoubleSupplier loudness) {
        this.speaker = speaker;
        this.rng = rng;
        this.clock = clock;
        this.loudness = loudness;
    }

    /**
     * Plays {@code sound} at full volume in the middle, as for the interface.
     */
    public void play(SoundRef sound) {
        play(sound, 1, 0);
    }

    /**
     * Plays {@code sound} at {@code volume}, from 0 to 1, and {@code pan}, from -1 for left to 1 for right.
     */
    public void play(SoundRef sound, float volume, float pan) {
        float loud = volume * (float) loudness.getAsDouble();
        if (loud <= 0 || !mayStart(sound)) return;
        var file = sound.files().get(rng.nextInt(sound.files().size()));
        float pitch = 1 + PitchSpread.of(sound) * (rng.nextFloat() * 2 - 1);
        speaker.play(file, loud, pitch, pan);
    }

    /**
     * Whether {@code sound} has not started too often just now; counts this start if so.
     */
    private boolean mayStart(SoundRef sound) {
        long now = clock.getAsLong();
        var recent = started.computeIfAbsent(sound, s -> new ArrayDeque<>());
        while (!recent.isEmpty() && now - recent.peekFirst() >= WINDOW) recent.removeFirst();
        if (recent.size() >= MAX_AT_ONCE) return false;
        recent.addLast(now);
        return true;
    }
}
