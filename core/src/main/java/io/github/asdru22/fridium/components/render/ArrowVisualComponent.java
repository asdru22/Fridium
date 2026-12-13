package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: an arrow's own sprite, turned to point along its velocity as it flies.
 */
public record ArrowVisualComponent(AtlasSprite sprite) implements Component {
}
