package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;

/**
 * What a block of the level is drawn as in this frame, asked for each one it is on screen in.
 */
@FunctionalInterface
interface SceneryLook {
    /**
     * Its first frame is drawn. {@code quarter} is how far the view is turned
     * ({@link io.github.asdru22.fridium.IsoView#quarters}), from 0 to 3.
     */
    Animation<AtlasSprite> at(int quarter);
}
