package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.looks.DecoOffsets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

/**
 * Gives {@link RenderSystem} the pictures of a {@link Level}, one sprite per block of every tile: the bottom block in
 * the floor layer, those above it among the actors, so a hill hides what stands behind it. What is
 * {@link io.github.asdru22.fridium.content.blocks.BlockDef#scattered scattered}, such as a bush, is moved a little off
 * the tile's center by {@link DecoOffsets}. Hidden blocks, such as barriers, are left out: only creative mode draws them.
 */
public final class LevelScenery {
    private final ClientSprites sprites;
    private final Level level;
    private final RenderSystem render;
    private final IntSupplier tick;
    /**
     * Blocks in the same state share their sprites: a big level has tens of thousands of blocks.
     */
    private final Map<BlockState, SceneryLook> looks = new HashMap<>();
    private final Vector2 offset = new Vector2();

    /**
     * Adds every tile of {@code level}, the one {@code render} draws on. {@code tick} is the server tick it draws.
     */
    public LevelScenery(ClientSprites sprites, Level level, RenderSystem render, IntSupplier tick) {
        this.sprites = sprites;
        this.level = level;
        this.render = render;
        this.tick = tick;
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
        for (var state : level.column(f, g)) {
            var block = state.block();
            int layer = h == 0 ? VisualComponent.FLOOR : VisualComponent.ACTOR;
            offset.setZero();
            if (block.scattered()) DecoOffsets.of(f, g, offset);
            if (!block.hidden()) render.addScenery(f + offset.x, g + offset.y, h,
                looks.computeIfAbsent(state, this::looks), layer, block.seeThrough());
            h += block.height();
        }
    }

    /**
     * {@code block} as it is turned to each view quarter, so a path or a bridge keeps its direction in the world as the
     * view turns, and in the picture it shows at the tick being drawn.
     */
    private SceneryLook looks(BlockState block) {
        var quarters = new ArrayList<List<Animation<AtlasSprite>>>(4);
        for (int q = 0; q < 4; q++)
            quarters.add(sprites.tiles().pictures(block.turned(q)).stream().map(s -> still(new AtlasSprite(s))).toList());
        return quarter -> quarters.get(quarter).get(block.look().shown(tick.getAsInt()));
    }

    private static Animation<AtlasSprite> still(AtlasSprite sprite) {
        return new Animation<>(1f, Array.with(sprite));
    }
}
