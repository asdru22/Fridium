package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.audio.ActorSoundsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.content.ActorSounds;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.TeamLooks;

/**
 * {@link Props#TOTEM}: a health bar in its team's colour, which drains as it wears down.
 */
final class TotemPart implements PropPart {
    @Override
    public void add(Entity e, PropDef def, Protocol.EntityState s) {
        e.addComponent(HealthComponent.class, new HealthComponent(s.maxHealth))
            .addComponent(ActorSoundsComponent.class, new ActorSoundsComponent(ActorSounds.OBJECT))
            .addComponent(OverheadBarComponent.class, new OverheadBarComponent(TeamLooks.health(s.team)));
    }
}
