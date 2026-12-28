package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.ecs.Component;

import java.util.function.Supplier;

/**
 * Client side, on the replica of a thing the button works on by holding rather than clicking, such as a door or a
 * grave: hovered in reach, it takes {@code cursor}, and holding the button on it sends it as
 * {@link io.github.asdru22.fridium.net.Protocol.Input#held}.
 *
 * @param cursor the cursor shown over it in reach, such as the door cursor or the revive cursor; asked each frame, as
 *               the thing may change, such as a door that locks
 */
public record HoldToUseComponent(Supplier<AtlasRegion> cursor) implements Component {
    /**
     * A thing whose cursor is always {@code cursor}.
     */
    public HoldToUseComponent(AtlasRegion cursor) {
        this(() -> cursor);
    }
}
