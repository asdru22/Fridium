package io.github.asdru22.fridium.random;

import java.util.SplittableRandom;

/**
 * Smooth noise over the plane, Perlin's gradient noise: nearby points get nearby values, points more than about 1
 * apart unrelated ones. Divide coordinates by a size in tiles to make features of about that size. The same seed
 * always gives the same noise. Pure.
 */
public final class Noise {
    private static final int SIZE = 256;
    /**
     * Brings one octave, whose values stay within sqrt(1/2), to about -1 to 1.
     */
    private static final double RANGE = Math.sqrt(2);

    /**
     * A shuffled 0 to 255, twice over, that gives each whole point its gradient.
     */
    private final int[] shuffled = new int[SIZE * 2];
    private final double[] gradientX = new double[SIZE], gradientY = new double[SIZE];
    /**
     * Moves every sample, as the noise is 0 at every whole point.
     */
    private final double offsetX, offsetY;

    public Noise(long seed) {
        var rng = new SplittableRandom(seed);
        for (int i = 0; i < SIZE; i++) shuffled[i] = i;
        for (int i = SIZE - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1), t = shuffled[i];
            shuffled[i] = shuffled[j];
            shuffled[j] = t;
        }
        System.arraycopy(shuffled, 0, shuffled, SIZE, SIZE);
        for (int i = 0; i < SIZE; i++) {
            double angle = rng.nextDouble() * 2 * Math.PI;
            gradientX[i] = Math.cos(angle);
            gradientY[i] = Math.sin(angle);
        }
        offsetX = rng.nextDouble() * SIZE;
        offsetY = rng.nextDouble() * SIZE;
    }

    /**
     * The noise at (x, y), about -1 to 1: {@code octaves} layers, each half the size and half the strength of the one
     * before, so more of them make rougher shapes.
     */
    public double at(double x, double y, int octaves) {
        double sum = 0, strength = 1, total = 0, scale = 1;
        for (int i = 0; i < octaves; i++) {
            sum += strength * octave(x * scale + offsetX, y * scale + offsetY);
            total += strength;
            strength /= 2;
            scale *= 2;
        }
        return sum / total;
    }

    private double octave(double x, double y) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double dx = x - x0, dy = y - y0;
        double u = fade(dx), v = fade(dy);
        double low = lerp(u, corner(x0, y0, dx, dy), corner(x0 + 1, y0, dx - 1, dy));
        double high = lerp(u, corner(x0, y0 + 1, dx, dy - 1), corner(x0 + 1, y0 + 1, dx - 1, dy - 1));
        return lerp(v, low, high) * RANGE;
    }

    /**
     * What the gradient of whole point (x, y) adds at (dx, dy) from it.
     */
    private double corner(int x, int y, double dx, double dy) {
        int i = shuffled[shuffled[x & SIZE - 1] + (y & SIZE - 1)];
        return gradientX[i] * dx + gradientY[i] * dy;
    }

    private static double fade(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }
}
