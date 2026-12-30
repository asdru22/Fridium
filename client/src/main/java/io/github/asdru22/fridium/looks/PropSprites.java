package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.entities.DoorLook;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client side: things that stand in the world without being characters, items or blocks, such as chests and doors, from the
 * {@link SpriteAtlas}.
 */
public final class PropSprites {
    /**
     * Width in pixels of one frame of the coin's strip.
     */
    static final int COIN_FRAME_W = 11;
    /**
     * The same for the burning campfire's.
     */
    static final int CAMPFIRE_FRAME_W = 16;

    private final SpriteAtlas atlas;
    private final AtlasRegion chest, grave, ashes;
    private final Map<DoorLook.Sides, AtlasRegion[]> doors = new HashMap<>();
    private final Array<AtlasRegion> coin, campfire;

    public PropSprites(SpriteAtlas atlas) {
        this.atlas = atlas;
        // Sprites.PROPS_CHEST once someone draws sprites/props/chest.png.
        chest = atlas.region(Sprites.PROPS_CHEST);
        grave = atlas.region(Sprites.PROPS_GRAVE);
        ashes = atlas.region(Sprites.PROPS_CAMPFIRE_ASHES);
        campfire = atlas.strip(Sprites.PROPS_CAMPFIRE, CAMPFIRE_FRAME_W);
        coin = atlas.strip(Sprites.PROPS_COIN, COIN_FRAME_W);
        for (var look : DoorLook.ALL)
            for (var sides : List.of(look.open(), look.shut()))
                doors.put(sides, new AtlasRegion[]{drawn(sides.right()), drawn(sides.left())});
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
     * The frames of a burning campfire, one full flicker.
     */
    public Array<AtlasRegion> campfire() {
        return campfire;
    }

    /**
     * A campfire that burnt out.
     */
    public AtlasRegion ashes() {
        return ashes;
    }

    private AtlasRegion drawn(SpriteRef ref) {
        return atlas.find(ref).orElseThrow(() -> new IllegalStateException("No sprite " + ref.name() + " for a door look"));
    }

    /**
     * A door against its wall, drawn as {@code sides} says (one state of a {@link DoorLook}), looking {@code right} (down-right, leaning on its tile's upper left
     * edge) or down-left (leaning on its upper right edge). Each is its own drawing, never mirrored, so the handle
     * stays on its side.
     */
    public AtlasRegion door(DoorLook.Sides sides, boolean right) {
        return doors.get(sides)[right ? 0 : 1];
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
