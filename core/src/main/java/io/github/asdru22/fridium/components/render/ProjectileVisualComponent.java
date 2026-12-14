package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import io.github.asdru22.fridium.content.projectiles.ProjectileStyle;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: a projectile's own sprite, turned to point along its velocity as it flies.
 *
 * @param style the projectile's style, to pick its frames from
 *             {@link io.github.asdru22.fridium.entities.ProjectileSprites}
 */
public record ProjectileVisualComponent(AtlasSprite sprite, ProjectileStyle style) implements Component {
}
