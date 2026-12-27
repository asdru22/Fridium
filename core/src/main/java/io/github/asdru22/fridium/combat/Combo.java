package io.github.asdru22.fridium.combat;

import java.util.Arrays;
import java.util.List;

/**
 * The strikes one melee attack makes, held on the weapon ({@code ItemDef#combo}). The first lands with the swing, each
 * next one {@code interval} seconds after the last, on the targets the first hit. Only the first grants invulnerability
 * frames; the rest ignore them, so they land through those of the first.
 *
 * @param interval seconds between strikes, so each shows its own flash and damage number; 0 for a single strike
 * @param percents for each strike of one round in order, the percent of the attack's damage it deals (100 = all of it)
 * @param rounds   times all of them are made: 1 for a weapon, more for an attack made again ({@link #repeated})
 * @param lastCrits whether the last strike of each round always crits; the others do as the attacker's chance says
 */
public record Combo(float interval, List<Double> percents, int rounds, boolean lastCrits) {
    /**
     * One strike at full damage: what most weapons do.
     */
    public static final Combo SINGLE = new Combo(0, List.of(100.0), 1, false);
    /**
     * Seconds between the strikes of an attack that would strike once, when it is made again.
     */
    private static final float REPEAT = 0.12f;

    public Combo {
        percents = List.copyOf(percents);
        if (percents.isEmpty()) throw new IllegalArgumentException("a combo needs a strike");
        if (percents.stream().anyMatch(p -> p <= 0)) throw new IllegalArgumentException("a strike must deal damage");
        if (interval < 0) throw new IllegalArgumentException("negative interval");
        if (rounds < 1) throw new IllegalArgumentException("a combo needs a round");
        if (percents.size() * rounds > 1 && interval == 0)
            throw new IllegalArgumentException("strikes of a combo need time between them");
    }

    /**
     * Strikes {@code interval} seconds apart, each dealing its percent of the attack's damage.
     */
    public static Combo of(float interval, double... percents) {
        return new Combo(interval, Arrays.stream(percents).boxed().toList(), 1, false);
    }

    /**
     * These strikes, the last of which always crits, each time they are made.
     */
    public Combo lastCritting() {
        return new Combo(interval, percents, rounds, true);
    }

    /**
     * Whether strike {@code i} crits whatever the attacker's chance.
     */
    public boolean crits(int i) {
        return lastCrits && endsRound(i);
    }

    /**
     * These strikes, then {@code times} more rounds of them at the same pace; a single strike gets {@link #REPEAT} between
     * rounds.
     */
    public Combo repeated(int times) {
        if (times == 0) return this;
        return new Combo(strikes() > 1 ? interval : REPEAT, percents, rounds + times, lastCrits);
    }

    public int strikes() {
        return percents.size() * rounds;
    }

    /**
     * Whether strike {@code i} is the last of its round, as the last strike of the weapon is.
     */
    public boolean endsRound(int i) {
        return i % percents.size() == percents.size() - 1;
    }

    /**
     * The share of the attack's damage strike {@code i} deals: 1 = all of it.
     */
    public double share(int i) {
        return percents.get(i % percents.size()) / 100;
    }
}
