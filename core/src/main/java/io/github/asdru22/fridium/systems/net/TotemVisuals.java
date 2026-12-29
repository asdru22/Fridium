package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.audio.ActorSoundsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.DomeIndicatorComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.PropSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.TeamLooks;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * {@link NetKind#TOTEM}: a totem's sprite standing on the floor, a health bar in its team's colour, which drains as it
 * wears down, and how far it reaches, as its {@link io.github.asdru22.fridium.content.totems.TotemDef#area} shows it: a ring on the floor, a dome,
 * whichever the first state has a radius for.
 */
final class TotemVisuals implements ReplicaVisuals {
    private final PropSprites props;

    TotemVisuals(PropSprites props) {
        this.props = props;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var def = Totems.get(s.look);
        e.addComponent(HealthComponent.class, new HealthComponent(s.maxHealth))
            .addComponent(ActorSoundsComponent.class, new ActorSoundsComponent(ActorSounds.OBJECT))
            .addComponent(OverheadBarComponent.class, new OverheadBarComponent(TeamLooks.health(s.team)))
            .addComponent(ShadowComponent.class, new ShadowComponent(8, Iso.FEET))
            .addComponent(VisualComponent.class, VisualComponent.of(
                new Animation<>(1f, Array.with(new AtlasSprite(props.still(def.sprite())))), VisualComponent.ACTOR));
        if (s.radius > 0) e.addComponent(AreaIndicatorComponent.class, new AreaIndicatorComponent());
        if (s.domeRadius > 0) e.addComponent(DomeIndicatorComponent.class, new DomeIndicatorComponent());
    }

    @Override
    public SoundRef arrival() {
        return Sounds.ABILITY_TOTEM;
    }
}
