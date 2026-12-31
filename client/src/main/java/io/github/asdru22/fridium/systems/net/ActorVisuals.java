package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.animation.SquishComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.looks.CharacterSprites;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * Client side: what every character replica has, hero or enemy: its animated strip, facing, health, level, shadow and
 * hitbox, as large as the state says, and landing squish.
 */
final class ActorVisuals {
    private final CharacterSprites sprites;

    ActorVisuals(CharacterSprites sprites) {
        this.sprites = sprites;
    }

    Entity add(Entity e, Protocol.EntityState s, SpriteRef look) {
        if (s.level > 0) e.addComponent(LevelComponent.class, new LevelComponent(s.level));
        var visual = sprites.visual(look);
        visual.size = s.scale;
        return e.addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.of(s.facing)))
            .addComponent(HealthComponent.class, new HealthComponent(s.maxHealth))
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.ACTOR.scaled(s.scale)))
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(9 * s.scale, 3))
            .addComponent(SquishComponent.class, new SquishComponent())
            .addComponent(VisualComponent.class, visual);
    }
}
