package io.github.asdru22.fridium.command;

import io.github.asdru22.fridium.strings.Txt;


/**
 * Why a command line does nothing, in words the client reads: it is no command, or the server cannot do it now.
 */
public final class CommandException extends Exception {
    private final Txt reason;
    private final String[] args;

    public CommandException(Txt reason, String... args) {
        super(reason + " " + String.join(", ", args), null, false, false);
        this.reason = reason;
        this.args = args;
    }

    public Txt reason() {
        return reason;
    }

    /**
     * What fills the placeholders of {@link #reason}.
     */
    public String[] args() {
        return args;
    }
}
