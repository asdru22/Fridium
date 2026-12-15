package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.decos.Decos;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: the sprite of each {@link DecoDef} in {@link Decos}, from the {@link SpriteAtlas}.
 */
public final class DecoSprites {
    private final Map<DecoDef, AtlasRegion> sprites = new HashMap<>();

    public DecoSprites(SpriteAtlas atlas) {
        for (var deco : Decos.all()) sprites.put(deco, atlas.region(deco.sprite()));
    }

    /**
     * The sprite of {@code deco}.
     *
     * @throws IllegalArgumentException if {@code deco} is not one of {@link Decos}
     */
    public AtlasRegion sprite(DecoDef deco) {
        var sprite = sprites.get(deco);
        if (sprite == null) throw new IllegalArgumentException("No deco sprite for " + deco.id());
        return sprite;
    }
}
