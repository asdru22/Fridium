package io.github.asdru22.fridium.command;

/**
 * What a command does to a number a player has, such as its coins.
 */
public enum Change {
    ADD("add") {
        @Override
        public long apply(long current, long amount) {
            return current + amount;
        }
    },
    SET("set") {
        @Override
        public long apply(long current, long amount) {
            return amount;
        }
    },
    REMOVE("remove") {
        @Override
        public long apply(long current, long amount) {
            return current - amount;
        }
    };

    /**
     * The word typed for it.
     */
    public final String word;

    Change(String word) {
        this.word = word;
    }

    /**
     * {@code current} once changed by {@code amount}; may be out of the number's range, which the caller knows.
     */
    public abstract long apply(long current, long amount);
}
