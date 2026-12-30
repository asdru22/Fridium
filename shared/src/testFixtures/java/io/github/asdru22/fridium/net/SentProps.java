package io.github.asdru22.fridium.net;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.content.props.PropDef;

/**
 * Finds props among what a server sent, for tests that look at snapshots.
 */
public final class SentProps {
    private SentProps() {
    }

    /**
     * Whether {@code e} is a {@code prop}.
     */
    public static boolean is(Protocol.EntityState e, PropDef prop) {
        return e.kind == NetKind.PROP && prop.id().equals(e.look);
    }
}
