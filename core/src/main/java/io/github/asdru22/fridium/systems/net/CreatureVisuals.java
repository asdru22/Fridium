package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.audio.ActorSoundsComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.render.TauntMarkComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.components.render.MapMarkComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.render.TeamLooks;

/**
 * {@link NetKind#ACTOR}: a creature that is not a hero, an enemy or a pet, drawn with the strip its
 * {@link Protocol.EntityState#look} names, a health bar in its team's colour, effect icons, the ">:(" it shows when
 * taunted and a dot on the minimap.
 */
final class CreatureVisuals implements ReplicaVisuals {
    private final ActorVisuals actors;

    CreatureVisuals(ActorVisuals actors) {
        this.actors = actors;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        actors.add(e, s, new SpriteRef(s.look))
            .addComponent(ActorSoundsComponent.class, new ActorSoundsComponent(CreatureSounds.of(s.look)))
            .addComponent(OverheadBarComponent.class, new OverheadBarComponent(TeamLooks.health(s.team)))
            .addComponent(EffectIconsComponent.class, new EffectIconsComponent())
            .addComponent(TauntMarkComponent.class, new TauntMarkComponent())
            .addComponent(MapMarkComponent.class, new MapMarkComponent(TeamLooks.mark(s.team)));
    }
}
