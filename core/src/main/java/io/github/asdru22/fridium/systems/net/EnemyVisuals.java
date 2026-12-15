package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.Protocol;

/**
 * {@link NetKind#ACTOR}: an enemy, drawn with its def's strip, a health bar and effect icons.
 */
final class EnemyVisuals implements ReplicaVisuals {
    private final ActorVisuals actors;

    EnemyVisuals(ActorVisuals actors) {
        this.actors = actors;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        actors.add(e, s, Enemies.byId(s.look).look())
            .addComponent(HealthBarComponent.class, new HealthBarComponent())
            .addComponent(EffectIconsComponent.class, new EffectIconsComponent());
    }
}
