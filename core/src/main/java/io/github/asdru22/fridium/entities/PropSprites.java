package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

/**
 * Client side: things that stand in the world without being characters, items or blocks, such as chests, from the
 * {@link SpriteAtlas}.
 */
public final class PropSprites {
    private final SpriteAtlas atlas;
    private final AtlasRegion chest;

    public PropSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
        // Sprites.PROPS_CHEST once someone draws sprites/props/chest.png.
        chest = atlas.region(Sprites.PROPS_CHEST);
    }

    public AtlasRegion chest() {
        return chest;
    }

    /**
     * The still picture {@code ref} names, such as a totem's; the {@code missing} sprite if nobody drew it yet.
     */
    public AtlasRegion still(SpriteRef ref) {
        return atlas.region(ref);
    }
}
