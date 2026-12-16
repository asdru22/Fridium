package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

/**
 * Client side: things that stand in the world without being characters, items or blocks, such as chests, from the
 * {@link SpriteAtlas}.
 */
public final class PropSprites {
    private final SpriteAtlas atlas;
    private final AtlasRegion chest;
    private final Array<AtlasRegion> coin;

    public PropSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
        // Sprites.PROPS_CHEST once someone draws sprites/props/chest.png.
        chest = atlas.region(Sprites.PROPS_CHEST);
        // Sprites.FX_COIN once someone draws sprites/fx/coin_N.png.
        coin = atlas.frames(Sprites.MISSING_ENTITY);
    }

    public AtlasRegion chest() {
        return chest;
    }

    /**
     * The frames of a pile of coins lying on the floor.
     */
    public Array<AtlasRegion> coin() {
        return coin;
    }

    /**
     * The still picture {@code ref} names, such as a totem's; the {@code missing} sprite if nobody drew it yet.
     */
    public AtlasRegion still(SpriteRef ref) {
        return atlas.region(ref);
    }
}
