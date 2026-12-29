package io.github.asdru22.fridium.net;

import io.github.asdru22.fridium.strings.Txt;


/**
 * How friends may join a hosted game now: with {@code code}, or, when that is null, not yet or not at all, as
 * {@code problem} tells the host.
 */
public record Invite(String code, Txt problem) {
    public static Invite with(String code) {
        return new Invite(code, null);
    }

    public static Invite none(Txt problem) {
        return new Invite(null, problem);
    }
}
