package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

/**
 * Client side: things that stand in the world without being characters, items or blocks, such as chests and doors, from the
 * {@link SpriteAtlas}.
 */
public final class PropSprites {
    /**
     * Width in pixels of one frame of the coin's strip.
     */
    static final int COIN_FRAME_W = 11;

    private final SpriteAtlas atlas;
    private final AtlasRegion chest, grave;
    private final AtlasRegion doorRight, doorLeft;
    private final Array<AtlasRegion> coin;

    public PropSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
        // Sprites.PROPS_CHEST once someone draws sprites/props/chest.png.
        chest = atlas.region(Sprites.PROPS_CHEST);
        grave = atlas.region(Sprites.PROPS_GRAVE);
        coin = atlas.strip(Sprites.PROPS_COIN, COIN_FRAME_W);
        // Sprites.PROPS_DOOR_RIGHT once someone draws sprites/props/door_right.png.
        doorRight = atlas.region(Sprites.PROPS_WOODEN_DOOR_RIGHT);
        doorLeft = atlas.region(Sprites.PROPS_WOODEN_DOOR);
    }

    public AtlasRegion chest() {
        return chest;
    }

    /**
     * A dead hero's grave.
     */
    public AtlasRegion grave() {
        return grave;
    }

    /**
     * A door against its wall, looking {@code right} (down-right, leaning on its tile's upper left edge: door_right.png)
     * or down-left (leaning on its upper right edge: door.png). Each is its own drawing, never mirrored, so the handle
     * stays on its side.
     */
    public AtlasRegion door(boolean right) {
        return right ? doorRight : doorLeft;
    }

    /**
     * The frames of a coin spinning on the floor, one full turn.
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
