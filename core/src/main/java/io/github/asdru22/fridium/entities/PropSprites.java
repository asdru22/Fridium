package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.sprites.Sprites;

/**
 * Client side: things that stand in the world without being characters, items or blocks, such as chests, from the
 * {@link SpriteAtlas}.
 */
public final class PropSprites {
    private final AtlasRegion chest;

    public PropSprites(SpriteAtlas atlas) {
        // Sprites.PROPS_CHEST once someone draws sprites/props/chest.png.
        chest = atlas.region(Sprites.PROPS_CHEST);
    }

    public AtlasRegion chest() {
        return chest;
    }
}
