package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: a projectile's own sprite, turned to point along its velocity as it flies.
 *
 * @param look the projectile's look name, such as {@code "arrow"}, to pick its frames from
 *             {@link io.github.asdru22.fridium.entities.ProjectileSprites}
 */
public record ProjectileVisualComponent(AtlasSprite sprite, String look) implements Component {
}
