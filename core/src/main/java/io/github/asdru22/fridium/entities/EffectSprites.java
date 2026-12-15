package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: the icon of every {@link EffectDef}, {@link #SIZE} pixels square, from the {@link SpriteAtlas}. Kept
 * apart from {@link EffectDef}, which the server uses too and so must not hold textures.
 */
public final class EffectSprites {
    /**
     * Icon size in pixels.
     */
    public static final int SIZE = 11;

    private final Map<EffectDef, AtlasRegion> icons = new HashMap<>();
    private final AtlasRegion missing;

    public EffectSprites(SpriteAtlas atlas) {
        missing = atlas.missing();
        for (var effect : Effects.all()) icons.put(effect, atlas.region(effect.sprite()));
    }

    /**
     * The icon of {@code effect}, or the missing texture if it has none.
     */
    public AtlasRegion icon(EffectDef effect) {
        return icons.getOrDefault(effect, missing);
    }
}
