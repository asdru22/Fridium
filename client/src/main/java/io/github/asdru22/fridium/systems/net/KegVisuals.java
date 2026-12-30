package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.PropSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.sprites.Sprites;

/**
 * {@link NetKind#KEG}: a keg of powder standing on the floor. Its blast is not seen here: it is an area and an impact of
 * their own, and a keg may also go without one.
 */
final class KegVisuals implements ReplicaVisuals {
    private final PropSprites props;

    KegVisuals(PropSprites props) {
        this.props = props;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        e.addComponent(ShadowComponent.class, new ShadowComponent(8, Iso.FEET))
            .addComponent(VisualComponent.class, VisualComponent.of(
                new Animation<>(1f, Array.with(new AtlasSprite(props.still(Sprites.PROPS_KEG)))), VisualComponent.ACTOR));
    }

    @Override
    public SoundRef arrival() {
        return Sounds.ABILITY_TOTEM;
    }
}
