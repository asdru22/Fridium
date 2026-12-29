package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.render.ProjectileVisualComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.ProjectileSprites;
import io.github.asdru22.fridium.net.Protocol;

import java.util.random.RandomGenerator;

/**
 * {@link NetKind#PROJECTILE}: a sprite of its {@link ProjectileStyle} pointing along its flight, which plays its look's
 * launch effect where it appears.
 */
final class ProjectileVisuals implements ReplicaVisuals {
    private final ProjectileSprites projectiles;
    private final RandomGenerator rng;
    private final Vector2 dir = new Vector2();

    ProjectileVisuals(ProjectileSprites projectiles, RandomGenerator rng) {
        this.projectiles = projectiles;
        this.rng = rng;
    }

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        var style = ProjectileStyle.valueOf(s.look);
        // Pointed by ProjectilePointingSystem before it is first drawn.
        var sprite = new AtlasSprite(projectiles.pointing(style, 1, 0));
        if (!dir.set(s.vf, s.vg).isZero())
            projectiles.look(style).launched(world, new Vector3(s.f, s.g, s.h), dir.nor(), rng);
        var visual = VisualComponent.of(new Animation<>(1f, Array.with(sprite)), VisualComponent.ACTOR);
        // Not on the sprite: the renderer reads the size from here.
        visual.size = s.scale;
        e.addComponent(ProjectileVisualComponent.class,
                new ProjectileVisualComponent(sprite, style, new Vector3(s.vf, s.vg, s.vh)))
            .addComponent(GroundDepthComponent.class, new GroundDepthComponent())
            .addComponent(ShadowComponent.class, new ShadowComponent(3.6f * s.scale, Iso.FEET))
            .addComponent(VisualComponent.class, visual);
    }
}
