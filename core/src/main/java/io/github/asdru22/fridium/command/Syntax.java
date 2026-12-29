package io.github.asdru22.fridium.command;


import io.github.asdru22.fridium.strings.Txt;

import java.util.HashMap;
import java.util.List;

/**
 * How one command is written: the words that name it, then its parameters. What it does is the server's to say.
 *
 * @param path     the words it starts with, such as {@code effect give}
 * @param required how many of {@code params}, from the first, cannot be left out
 */
public record Syntax(List<String> path, int required, List<Param<?>> params) {
    public Syntax {
        path = List.copyOf(path);
        params = List.copyOf(params);
    }

    static Syntax of(String path, int required, Param<?>... params) {
        return new Syntax(List.of(path.split(" ")), required, List.of(params));
    }

    /**
     * How to write it, optional parameters in square brackets: {@code /summon <mob> [count]}.
     */
    public String usage() {
        var usage = new StringBuilder("/").append(String.join(" ", path));
        for (int i = 0; i < params.size(); i++) {
            var name = params.get(i).name();
            usage.append(i < required ? " <" + name + ">" : " [" + name + "]");
        }
        return usage.toString();
    }

    /**
     * Whether {@code words} starts with its whole path.
     */
    boolean names(List<String> words) {
        return words.size() >= path.size() && words.subList(0, path.size()).equals(path);
    }

    /**
     * Whether {@code words} could still become this command: they agree with its path as far as both go.
     */
    boolean mayFollow(List<String> words) {
        int shared = Math.min(words.size(), path.size());
        return words.subList(0, shared).equals(path.subList(0, shared));
    }

    /**
     * The words that can stand at {@code index}, counted from the command's first; empty for a number or past its end.
     */
    List<String> options(int index) {
        if (index < path.size()) return List.of(path.get(index));
        int param = index - path.size();
        return param < params.size() ? params.get(param).options() : List.of();
    }

    /**
     * The values of {@code words}, which it {@link #names}.
     *
     * @throws CommandException if there are too few or too many, or one is no value of its parameter
     */
    Arguments parse(List<String> words) throws CommandException {
        var given = words.subList(path.size(), words.size());
        if (given.size() < required || given.size() > params.size())
            throw new CommandException(Txt.COMMAND_USAGE, usage());
        var values = new HashMap<Param<?>, Object>();
        for (int i = 0; i < given.size(); i++) values.put(params.get(i), params.get(i).parse(given.get(i)));
        return new Arguments(values);
    }
}
