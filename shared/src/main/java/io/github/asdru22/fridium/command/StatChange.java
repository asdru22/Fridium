package io.github.asdru22.fridium.command;

/**
 * What {@code /stats} does to one of a hero's base stats.
 */
public enum StatChange {
    ADD("add", true) {
        @Override
        public double apply(double original, double current, double amount) {
            return current + amount;
        }
    },
    SET("set", true) {
        @Override
        public double apply(double original, double current, double amount) {
            return amount;
        }
    },
    RESET("reset", false) {
        @Override
        public double apply(double original, double current, double amount) {
            return original;
        }
    };

    /**
     * The word typed for it.
     */
    public final String word;
    /**
     * Whether an amount must follow it; if not, none may.
     */
    public final boolean takesAmount;

    StatChange(String word, boolean takesAmount) {
        this.word = word;
        this.takesAmount = takesAmount;
    }

    /**
     * What a stat that is {@code current}, and {@code original} for its hero's class, becomes; may be out of the stat's
     * range. {@code amount} counts only if it {@link #takesAmount}.
     */
    public abstract double apply(double original, double current, double amount);
}
