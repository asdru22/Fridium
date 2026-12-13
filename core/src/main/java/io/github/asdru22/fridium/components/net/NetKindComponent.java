package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.NetKind;

/**
 * Server side: sends the entity to clients, which draw it as {@code kind}. Entities without it stay on the server.
 *
 * @param look  name of the sprite clients draw within {@code kind}, such as {@code "orc"} or {@code "arrow"}; null
 *              for kinds without a sprite, such as {@link NetKind#AREA}
 * @param scale sprite and shadow size, 1 for normal
 */
public record NetKindComponent(NetKind kind, String look, float scale) implements Component {
    public NetKindComponent(NetKind kind, String look) {
        this(kind, look, 1);
    }
}
