package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.sprites.Sprites;

/**
 * Client side: the small icons the HUD and windows draw beside text, from the {@link SpriteAtlas}.
 */
public final class UiSprites {
    private final AtlasRegion skillPoint;

    public UiSprites(SpriteAtlas atlas) {
        skillPoint = atlas.region(Sprites.UI_SKILL_POINT);
    }

    /**
     * The icon of a skill point, shown before every point count.
     */
    public AtlasRegion skillPoint() {
        return skillPoint;
    }
}
