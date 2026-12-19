package io.github.asdru22.fridium.combat;

import java.util.Arrays;
import java.util.List;

/**
 * The strikes one melee attack makes, held on the weapon ({@code ItemDef#combo}). The first lands with the swing, each
 * next one {@code interval} seconds after the last, on the targets the first hit. Only the first grants invulnerability
 * frames; the rest ignore them, so they land through those of the first.
 *
 * @param interval seconds between strikes, so each shows its own flash and damage number; 0 for a single strike
 * @param percents for each strike in order, the percent of the attack's damage it deals (100 = all of it)
 */
public record Combo(float interval, List<Double> percents) {
    /**
     * One strike at full damage: what most weapons do.
     */
    public static final Combo SINGLE = new Combo(0, List.of(100.0));

    public Combo {
        percents = List.copyOf(percents);
        if (percents.isEmpty()) throw new IllegalArgumentException("a combo needs a strike");
        if (percents.stream().anyMatch(p -> p <= 0)) throw new IllegalArgumentException("a strike must deal damage");
        if (interval < 0) throw new IllegalArgumentException("negative interval");
        if (percents.size() > 1 && interval == 0)
            throw new IllegalArgumentException("strikes of a combo need time between them");
    }

    /**
     * Strikes {@code interval} seconds apart, each dealing its percent of the attack's damage.
     */
    public static Combo of(float interval, double... percents) {
        return new Combo(interval, Arrays.stream(percents).boxed().toList());
    }

    public int strikes() {
        return percents.size();
    }

    /**
     * The share of the attack's damage strike {@code i} deals: 1 = all of it.
     */
    public double share(int i) {
        return percents.get(i) / 100;
    }
}
