package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.ability.LifetimeComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;

/**
 * {@link NetKind#TOTEM}: a totem's sprite standing on the floor, a bar of the time it has left on hover, and a ring on
 * the floor as wide as it reaches, as its {@link io.github.asdru22.fridium.content.totems.TotemDef#area} looks.
 */
final class TotemVisuals implements ReplicaVisuals {
    private final PropSprites props;

    TotemVisuals(PropSprites props) {
        this.props = props;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var def = Totems.get(s.look);
        e.addComponent(LifetimeComponent.class, new LifetimeComponent(s.lifetime))
            .addComponent(OverheadBarComponent.class, new OverheadBarComponent(Palette.LIFETIME))
            .addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(8, Iso.FEET))
            .addComponent(VisualComponent.class, VisualComponent.of(
                new Animation<>(1f, Array.with(new AtlasSprite(props.still(def.sprite())))), VisualComponent.ACTOR));
    }
}
