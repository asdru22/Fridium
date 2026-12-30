package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.looks.DecoOffsets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gives {@link RenderSystem} the pictures of a {@link Level}, one sprite per block of every tile: the bottom block in
 * the floor layer, those above it among the actors, so a hill hides what stands behind it. A tile's decoration goes
 * among the actors too, drawn as a block on top of the stack would be, moved a little off the tile's center by
 * {@link DecoOffsets}. Hidden blocks, such as barriers, are left out: only creative mode draws them.
 */
public final class LevelScenery {
    private final ClientSprites sprites;
    private final Level level;
    private final RenderSystem render;
    /**
     * Blocks of a kind share their sprites: a big level has tens of thousands of blocks.
     */
    private final Map<BlockDef, List<Animation<AtlasSprite>>> looks = new HashMap<>();
    private final Vector2 offset = new Vector2();

    /**
     * Adds every tile of {@code level}, the one {@code render} draws on.
     */
    public LevelScenery(ClientSprites sprites, Level level, RenderSystem render) {
        this.sprites = sprites;
        this.level = level;
        this.render = render;
        for (int f = 0; f < level.width(); f++) for (int g = 0; g < level.height(); g++) add(f, g);
    }

    /**
     * Tile (f, g) of the level changed: it is drawn as it is now.
     */
    public void levelChanged(int f, int g) {
        render.levelChanged(f, g);
        add(f, g);
    }

    private void add(int f, int g) {
        float h = 0;
        for (var block : level.column(f, g)) {
            int layer = h == 0 ? VisualComponent.FLOOR : VisualComponent.ACTOR;
            if (!block.hidden()) render.addScenery(f, g, h, looks.computeIfAbsent(block, this::looks), layer,
                block.seeThrough());
            h += block.height();
        }
        var deco = level.deco(f, g);
        if (deco == null) return;
        DecoOffsets.of(f, g, offset);
        var sprite = new AtlasSprite(sprites.decos().sprite(deco));
        render.addScenery(f + offset.x, g + offset.y, h, List.of(still(sprite)), VisualComponent.ACTOR, false);
    }

    /**
     * One look of {@code block} per view quarter, so a path or a bridge keeps its direction in the world as the view
     * turns.
     */
    private List<Animation<AtlasSprite>> looks(BlockDef block) {
        var looks = new ArrayList<Animation<AtlasSprite>>(4);
        for (int q = 0; q < 4; q++) looks.add(still(new AtlasSprite(sprites.tiles().sprite(Blocks.inView(block, q)))));
        return looks;
    }

    private static Animation<AtlasSprite> still(AtlasSprite sprite) {
        return new Animation<>(1f, Array.with(sprite));
    }
}
