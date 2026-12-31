package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: sends the entity to clients, which draw it as {@code kind}. Entities without it stay on the server.
 *
 * @param look  name of the sprite clients draw within {@code kind}, such as {@code "orc"} or {@code "arrow"}; null
 *              for kinds without a sprite, such as {@link NetKind#AREA}
 * @param scale sprite and shadow size, 1 for normal
 * @param names for a prop: what this one names, such as the NPC it is; null if it names nothing, and for all else
 */
public record NetKindComponent(NetKind kind, String look, float scale, String names) implements Component {
    public NetKindComponent(NetKind kind, String look, float scale) {
        this(kind, look, scale, null);
    }

    public NetKindComponent(NetKind kind, String look) {
        this(kind, look, 1);
    }

    /**
     * A {@code prop} naming {@code names}; null for nothing.
     */
    public static NetKindComponent of(PropDef prop, String names) {
        return new NetKindComponent(NetKind.PROP, prop.id(), 1, names);
    }

    /**
     * Whether it is a prop that is sent only when something about it changes, and so is in no snapshot
     * ({@link PropDef#live}).
     */
    public boolean settled() {
        return kind == NetKind.PROP && !Props.get(look).live();
    }
}
