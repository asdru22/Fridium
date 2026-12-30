package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.content.props.PropPicture;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.sprites.Sprites;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client side: the {@link io.github.asdru22.fridium.content.props.PropDef props} that stand in the world, as their
 * {@link PropPicture}s say, and coins, from the {@link SpriteAtlas}.
 */
public final class PropSprites {
    /**
     * Width in pixels of one frame of the coin's strip.
     */
    static final int COIN_FRAME_W = 11;

    private final SpriteAtlas atlas;
    private final CharacterSprites characters;
    private final Map<DoorLook.Sides, AtlasRegion[]> doors = new HashMap<>();
    private final Array<AtlasRegion> coin;

    public PropSprites(SpriteAtlas atlas, CharacterSprites characters) {
        this.atlas = atlas;
        this.characters = characters;
        coin = atlas.strip(Sprites.PROPS_COIN, COIN_FRAME_W);
        for (var look : DoorLook.ALL)
            for (var sides : List.of(look.open(), look.shut()))
                doors.put(sides, new AtlasRegion[]{drawn(sides.right()), drawn(sides.left())});
    }

    /**
     * {@code picture} as a prop shows it, looping; the {@code missing} sprite if nobody drew it yet.
     */
    public Animation<AtlasSprite> animation(PropPicture picture) {
        if (picture.character()) return characters.idle(picture.sprite());
        var frames = frames(picture);
        // Typed backing array: Animation.getKeyFrames returns it as AtlasSprite[].
        var sprites = new AtlasSprite[frames.size];
        for (int i = 0; i < frames.size; i++) sprites[i] = new AtlasSprite(frames.get(i));
        // A still picture has no frame time, which an animation divides by.
        return new Animation<>(picture.frameWidth() == 0 ? 1 : picture.frameTime(), new Array<>(sprites),
            Animation.PlayMode.LOOP);
    }

    /**
     * The first frame of {@code picture}, as a still picture of it.
     */
    public AtlasRegion still(PropPicture picture) {
        return picture.character() ? characters.still(picture.sprite()) : frames(picture).first();
    }

    private Array<AtlasRegion> frames(PropPicture picture) {
        return picture.frameWidth() == 0 ? Array.with(atlas.region(picture.sprite()))
            : atlas.strip(picture.sprite(), picture.frameWidth());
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
}
