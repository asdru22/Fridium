package io.github.asdru22.fridium.content.level;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Blocks without height, such as a bush: in nobody's way.
 */
class FlatBlocksTest {
    private static final List<BlockDef> FLAT = Blocks.all().stream().filter(BlockDef::flat).toList();

    /**
     * A step up in the middle of a floor 5 by 5, with {@code flat} all over it, or nothing for null.
     */
    private static Level grown(BlockDef flat) {
        var b = Level.builder(5, 5);
        for (int f = 0; f < 5; f++)
            for (int g = 0; g < 5; g++) {
                boolean step = f == 2 && g == 2;
                if (flat == null) b.column(f, g, step ? Blocks.stack(Blocks.GRASS, Blocks.HALF_GRASS) : Blocks.stack(Blocks.GRASS));
                else b.column(f, g, step ? Blocks.stack(Blocks.GRASS, Blocks.HALF_GRASS, flat) : Blocks.stack(Blocks.GRASS, flat));
            }
        return b.build();
    }

    @Test
    void nobodyAndNothingBumpsIntoThem() {
        assertEquals(List.of(Blocks.TALL_GRASS, Blocks.SHRUB, Blocks.BUSH, Blocks.SPIKES), FLAT);
        var bare = grown(null);
        var paths = NavGrid.of(bare, Hitbox.ACTOR);
        for (var flat : FLAT) {
            var level = grown(flat);
            assertEquals(bare.maxBlocks(), level.maxBlocks());
            var over = NavGrid.of(level, Hitbox.ACTOR);
            for (float f = 0; f <= 4; f += 0.5f)
                for (float g = 0; g <= 4; g += 0.5f) {
                    int tf = Math.round(f), tg = Math.round(g);
                    assertEquals(bare.top(tf, tg), level.top(tf, tg));
                    assertEquals(bare.closed(tf, tg), level.closed(tf, tg));
                    assertEquals(bare.highestDrawn(tf, tg), level.highestDrawn(tf, tg));
                    assertEquals(paths.height(f, g), over.height(f, g));
                    for (float h = 0.25f; h < 3; h += 0.25f) {
                        assertEquals(bare.floor(tf, tg, f, g, Hitbox.ACTOR.radius(), h), level.floor(tf, tg, f, g, Hitbox.ACTOR.radius(), h));
                        assertEquals(bare.ceiling(tf, tg, f, g, Hitbox.ACTOR.radius(), h), level.ceiling(tf, tg, f, g, Hitbox.ACTOR.radius(), h));
                        assertEquals(bare.blockTopAt(f, g, h), level.blockTopAt(f, g, h), "what projectiles hit");
                        assertEquals(bare.aimedTopAt(f, g, h), level.aimedTopAt(f, g, h));
                    }
                }
            var pos = new Vector3(0, 2, Level.FLOOR_H);
            assertEquals(0, Collision.slide(level, Hitbox.ACTOR, pos, 0.5f, 0));
        }
    }

    @Test
    void theyTopAStackAndLieOnABlock() {
        for (var flat : FLAT) {
            for (var good : List.of(Blocks.stack(Blocks.GRASS, flat), Blocks.stack(Blocks.HALF_GRASS, flat),
                Blocks.stack(Blocks.GRASS, flat, Blocks.BARRIER)))
                assertEquals(good, new TileStack(good).blocks());
            for (var bad : List.of(Blocks.stack(flat), Blocks.stack(Blocks.GRASS, flat, Blocks.DIRT),
                Blocks.stack(Blocks.GRASS, flat, flat), Blocks.stack(Blocks.GRASS, Blocks.AIR, flat),
                Blocks.stack(Blocks.GRASS, flat, Blocks.AIR, Blocks.DIRT)))
                assertThrows(IllegalArgumentException.class, () -> new TileStack(bad), bad.toString());
        }
    }
}
