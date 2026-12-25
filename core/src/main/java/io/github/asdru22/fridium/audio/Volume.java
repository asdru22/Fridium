package io.github.asdru22.fridium.audio;

/**
 * How loud the player set one kind of audio.
 *
 * @param percent 0 for silent to 100 for as loud as it gets
 */
public record Volume(int percent) {
    /**
     * Percent one press in the options changes.
     */
    public static final int STEP = 10;
    private static final int MAX = 100;

    public Volume {
        percent = Math.clamp(percent, 0, MAX);
    }

    /**
     * This, {@code steps} steps louder, or quieter when negative, as far as it goes.
     */
    public Volume louder(int steps) {
        return new Volume(percent + steps * STEP);
    }

    /**
     * One step louder, silent after the loudest: for a click, which only goes one way.
     */
    public Volume next() {
        return percent == MAX ? new Volume(0) : louder(1);
    }

    /**
     * What to multiply a sound's samples by. Squared, as the ear hears half the samples as much more than half as loud:
     * so every step sounds about as big.
     */
    public float gain() {
        float share = percent / (float) MAX;
        return share * share;
    }
}
