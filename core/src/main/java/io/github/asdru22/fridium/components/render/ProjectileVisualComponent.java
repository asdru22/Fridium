package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: a projectile's own sprite, turned to point along its velocity as it flies by
 * {@link io.github.asdru22.fridium.systems.render.world.ProjectilePointingSystem}.
 *
 * @param style the projectile's style, to pick its frames from
 *              {@link io.github.asdru22.fridium.looks.ProjectileSprites}
 * @param along the world direction it points, its last velocity that was not zero, so one stuck in the floor keeps
 *              pointing the way it fell
 */
public record ProjectileVisualComponent(AtlasSprite sprite, ProjectileStyle style, Vector3 along) implements Component {
}
