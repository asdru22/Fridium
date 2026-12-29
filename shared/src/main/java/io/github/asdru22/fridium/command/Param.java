package io.github.asdru22.fridium.command;


import io.github.asdru22.fridium.strings.Txt;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One word a command takes after its name, and the value it stands for.
 */
public interface Param<T> {
    /**
     * What usage lines call it.
     */
    String name();

    /**
     * Every word it can be, to suggest while typing; empty when there is no such list, as for a number.
     */
    List<String> options();

    /**
     * The value {@code word} stands for.
     *
     * @throws CommandException if it stands for none
     */
    T parse(String word) throws CommandException;

    /**
     * One of {@code values}, typed as its {@code id}. Asked for only when needed, as it may load the game's content.
     */
    record Choice<T>(String name, Supplier<? extends Collection<T>> values, Function<T, String> id)
        implements Param<T> {
        @Override
        public List<String> options() {
            return values.get().stream().map(id).toList();
        }

        @Override
        public T parse(String word) throws CommandException {
            for (var value : values.get()) if (id.apply(value).equals(word)) return value;
            throw new CommandException(Txt.COMMAND_BAD_VALUE, word, name);
        }
    }

    /**
     * A whole number from {@code min} to {@code max}, both included.
     */
    record Whole(String name, int min, int max) implements Param<Integer> {
        @Override
        public List<String> options() {
            return List.of();
        }

        @Override
        public Integer parse(String word) throws CommandException {
            long value;
            try {
                value = Long.parseLong(word);
            } catch (NumberFormatException e) {
                throw new CommandException(Txt.COMMAND_BAD_VALUE, word, name);
            }
            if (value < min || value > max)
                throw new CommandException(Txt.COMMAND_OUT_OF_RANGE, name, Integer.toString(min), Integer.toString(max));
            return (int) value;
        }
    }

    /**
     * A number from {@code min} to {@code max}, both included, that may have decimals.
     */
    record Decimal(String name, float min, float max) implements Param<Float> {
        @Override
        public List<String> options() {
            return List.of();
        }

        @Override
        public Float parse(String word) throws CommandException {
            float value;
            try {
                value = Float.parseFloat(word);
            } catch (NumberFormatException e) {
                throw new CommandException(Txt.COMMAND_BAD_VALUE, word, name);
            }
            // Written so that NaN is refused too.
            if (!(value >= min && value <= max))
                throw new CommandException(Txt.COMMAND_OUT_OF_RANGE, name, plain(min), plain(max));
            return value;
        }

        /**
         * {@code value} without a useless {@code .0}.
         */
        public static String plain(float value) {
            return value == (long) value ? Long.toString((long) value) : Float.toString(value);
        }
    }
}
