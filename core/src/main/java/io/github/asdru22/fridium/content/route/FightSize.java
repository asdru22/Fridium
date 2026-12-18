package io.github.asdru22.fridium.content.route;

/**
 * How many mobs a fight has: {@code min} to {@code max} at depth 1, one more every {@code depthsPerMob} depths, never
 * more than {@code most}.
 */
public record FightSize(int min, int max, int depthsPerMob, int most) {
    public FightSize {
        if (min < 1 || max < min || most < max || depthsPerMob < 1)
            throw new IllegalArgumentException("fight of " + min + ".." + max + ", most " + most + ", one more per "
                + depthsPerMob + " depths");
    }
}
