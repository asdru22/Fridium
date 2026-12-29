package io.github.asdru22.fridium.net;


import io.github.asdru22.fridium.strings.Txt;

import java.io.IOException;

/**
 * A game could not be joined, for a reason worth telling the player.
 */
public final class JoinFailure extends IOException {
    private final transient Txt reason;

    public JoinFailure(Txt reason, Throwable cause) {
        super(reason.key(), cause);
        this.reason = reason;
    }

    public Txt reason() {
        return reason;
    }
}
