package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.RushLaneComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.SlamAreaComponent;
import io.github.asdru22.fridium.components.render.SwingPreviewComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What lies flat on top of a wall one tile thick, where it is split into a piece per tile: no block of the wall drawn
 * after a piece may hide any of it, and no piece may be missing, or a gap shows between the tiles.
 */
class GroundPieceSeamTest {
    private static final int SIZE = 7, ROW = 3;
    /**
     * Height of the wall's top and of the ground beside it, in blocks.
     */
    private static final float TOP = 2, GROUND = 1;
    private static final float RING_RADIUS = 1;
    /**
     * How far toward each side of the wall the hero stands, in tiles: off its middle, where the shadow reaches past it.
     */
    private static final float[] SIDES = {-0.25f, 0.25f};
    /**
     * Points looked at along each side of a part of a pixel.
     */
    private static final int SAMPLES = 4;
    /**
     * Tiles from an edge at which a point is on neither side for sure: far less than a pixel, more than rounding.
     */
    private static final float EDGE = 0.001f;

    private static BufferedImage wall;
    private final Level level = level();

    @BeforeAll
    static void loadWall() throws IOException {
        wall = ImageIO.read(new File("../sprites/blocks/wall.png"));
    }

    @Test
    void noBlockHidesAShadowsPieces() {
        for (int turns = 0; turns < 4; turns++) {
            var view = view(turns);
            for (float side : SIDES) {
                for (float f = 2; f <= 4; f += 0.05f) {
                    var raised = new ArrayList<WorldDrawable>();
                    new ShadowQueue(level, view, raised)
                        .shadow(new TransformComponent(f, ROW + side, TOP), Hitbox.ACTOR,
                            new ShadowComponent(9, Iso.FEET), 1, false);
                    assertFalse(raised.isEmpty());
                    var drawn = new HashSet<Integer>();
                    for (var d : raised) {
                        var s = (ShadowDraw) d;
                        if (s.h() == TOP) drawn.add(s.tileF());
                        assertNotEquals(ShadowQueue.NO_TILE, s.tileF(), "split");
                        if (s.h() == TOP)
                            assertUncovered(view, f, s.g(), s.width(), s.h(), s.tileF(), s.tileG(), s.depth());
                    }
                    assertTrue(drawn.containsAll(shownOn(view, f, ROW + side, 9)), "a piece is missing at f " + f);
                }
            }
        }
    }

    @Test
    void noBlockHidesARingsPieces() {
        int width = Math.round(RING_RADIUS * 4 * (float) Math.sqrt(2) * Iso.UNIT);
        for (int turns = 0; turns < 4; turns++) {
            var view = view(turns);
            for (float f = 2; f <= 4; f += 0.05f) {
                var drawn = new HashSet<Integer>();
                for (var piece : ring(view, f)) {
                    if (piece.h() == TOP) drawn.add(piece.tileF());
                    assertNotEquals(ShadowQueue.NO_TILE, piece.tileF(), "split");
                    // Blocks do hide the ring on the ground behind the wall.
                    if (piece.h() == TOP)
                        assertUncovered(view, f, ROW, width, piece.h(), piece.tileF(), piece.tileG(), piece.depth());
                }
                assertTrue(drawn.containsAll(shownOn(view, f, ROW, width)), "a piece is missing at f " + f);
            }
        }
    }

    @Test
    void aSwingPreviewHasNoGaps() {
        for (int turns = 0; turns < 4; turns++) {
            var view = view(turns);
            for (float f = 2; f <= 4; f += 0.05f) {
                // Wider than half a circle, so not convex.
                var fan = new float[2 * 14];
                fan[0] = f;
                fan[1] = ROW;
                for (int i = 0; i <= 12; i++) {
                    fan[2 * i + 2] = f + 1.3f * MathUtils.cosDeg(i * 20);
                    fan[2 * i + 3] = ROW + 1.3f * MathUtils.sinDeg(i * 20);
                }
                var raised = new ArrayList<WorldDrawable>();
                new ShadowQueue(level, view, raised).preview(new SwingPreviewComponent(fan, TOP, 1));
                assertNoGaps(view, raised, fan, 1);
            }
        }
    }

    @Test
    void aRushsLaneHasNoGaps() {
        for (int turns = 0; turns < 4; turns++) {
            var view = view(turns);
            for (float f = 1; f <= 2; f += 0.05f) {
                var lane = new RushLaneComponent();
                lane.end.set(f + 3, ROW, TOP);
                lane.halfWidth = 0.6f;
                lane.charge = 0.4f;
                var raised = new ArrayList<WorldDrawable>();
                new ShadowQueue(level, view, raised).lane(new Vector3(f, ROW, TOP), lane);
                float end = f + 3 + lane.halfWidth, low = ROW - lane.halfWidth, high = ROW + lane.halfWidth;
                assertNoGaps(view, raised, new float[]{f, low, end, low, end, high, f, high}, 1);
            }
        }
    }

    @Test
    void aSlamsAreaHasNoGaps() {
        for (int turns = 0; turns < 4; turns++) {
            var view = view(turns);
            for (float f = 2; f <= 4; f += 0.1f) {
                var area = new SlamAreaComponent();
                area.radius = 1.5f;
                area.charge = 1;
                var raised = new ArrayList<WorldDrawable>();
                new ShadowQueue(level, view, raised).slam(new Vector3(f, ROW, TOP), new Vector3(f, ROW, TOP + 0.5f), area);
                // Within the circle, and short of the map's end behind the wall, where the area stops. Wound up, the
                // faint and the strong part both cover all of it.
                float low = ROW - 0.3f, high = ROW + 0.3f;
                assertNoGaps(view, raised, new float[]{f - 1, low, f + 1, low, f + 1, high, f - 1, high}, 2);
            }
        }
    }

    /**
     * Drawing the pieces later would close the gap too, but paint them over whoever stands in front of the wall.
     */
    @Test
    void aMobInFrontOfTheWallIsDrawnOverThePiecesOnIt() {
        var view = view(0);
        var actors = new ActorDepth(level, view);
        for (float f = 2.5f; f <= 3.5f; f += 0.25f) {
            var mob = new Vector3(f, ROW - 0.86f, GROUND);
            actors.clear();
            actors.add(mob, Hitbox.ACTOR);
            actors.arrange();
            for (var piece : ring(view, 3))
                if (piece.h() == TOP && piece.tileF() == 3)
                    assertTrue(piece.depth() < actors.of(mob), "mob at " + f);
        }
    }

    /**
     * Fails unless every point of {@code fan}, a triangle fan from its first corner, that shows over the wall's top is
     * in {@code times} parts of the pieces there, each drawn after all blocks of the wall that cover the point.
     */
    private static void assertNoGaps(IsoView view, List<WorldDrawable> raised, float[] fan, int times) {
        var random = new SplittableRandom(1);
        var top = raised.stream().map(d -> (PreviewDraw) d).filter(d -> d.h() == TOP).toList();
        int looked = 0;
        for (int n = 0; n < 400; n++) {
            int i = 2 + 2 * random.nextInt(fan.length / 2 - 2);
            float a = random.nextFloat(), b = random.nextFloat();
            if (a + b > 1) {
                a = 1 - a;
                b = 1 - b;
            }
            float f = fan[0] + a * (fan[i] - fan[0]) + b * (fan[i + 2] - fan[0]);
            float g = fan[1] + a * (fan[i + 1] - fan[1]) + b * (fan[i + 3] - fan[1]);
            var at = view.toScreen(new Vector3(f, g, TOP), new Vector2());
            float x = at.x + Iso.SPRITE_CENTER, y = at.y + Iso.FEET;
            if (!onTop(view, x, y)) continue;
            // On the edge between two parts there is no telling which of them has the point.
            if (top.stream().flatMap(piece -> piece.parts().stream())
                .anyMatch(part -> contains(part, f, g, -EDGE) && !contains(part, f, g, EDGE))) continue;
            looked++;
            int parts = 0;
            for (var piece : top) {
                for (var part : piece.parts()) {
                    if (!contains(part, f, g, EDGE)) continue;
                    parts++;
                    assertFalse(covered(view, x, y, piece.depth()), "hidden at " + f + ", " + g);
                }
            }
            assertEquals(times, parts, "parts at " + f + ", " + g);
        }
        assertTrue(looked > 50, "points on the wall: " + looked);
    }

    /**
     * Whether the game pixel at (x, y) on screen shows the top of the wall.
     */
    private static boolean onTop(IsoView view, float x, float y) {
        var world = view.screenToWorld((float) Math.floor(x) + 0.5f - Iso.SPRITE_CENTER,
            (float) Math.floor(y) + 0.5f - TileTop.MIDDLE, TOP, new Vector2());
        return Ground.tile(world.y) == ROW && Ground.tile(world.x) >= 0 && Ground.tile(world.x) < SIZE;
    }

    /**
     * Whether (f, g) is in the {@code convex} polygon, at least {@code margin} tiles from its edges, or for a margin
     * below 0 at most that far outside of them. Edges too short to have a direction do not count; what they leave open
     * ends where the polygon does. A cut through a corner leaves a part without an area, which has no point in it.
     */
    private static boolean contains(float[] convex, float f, float g, float margin) {
        float twice = 0, f0 = convex[0], f1 = f0, g0 = convex[1], g1 = g0;
        for (int i = 0; i < convex.length; i += 2) {
            int j = (i + 2) % convex.length;
            f0 = Math.min(f0, convex[i]);
            f1 = Math.max(f1, convex[i]);
            g0 = Math.min(g0, convex[i + 1]);
            g1 = Math.max(g1, convex[i + 1]);
            twice += (convex[i] - convex[0]) * (convex[j + 1] - convex[1])
                - (convex[j] - convex[0]) * (convex[i + 1] - convex[1]);
        }
        if (Math.abs(twice) < 1e-6f) return false;
        if (f < f0 + margin || f > f1 - margin || g < g0 + margin || g > g1 - margin) return false;
        for (int i = 0; i < convex.length; i += 2) {
            int j = (i + 2) % convex.length;
            float df = convex[j] - convex[i], dg = convex[j + 1] - convex[i + 1];
            float length = (float) Math.sqrt(df * df + dg * dg);
            if (length < EDGE) continue;
            float inside = (df * (g - convex[i + 1]) - dg * (f - convex[i])) / length * Math.signum(twice);
            if (inside < margin) return false;
        }
        return true;
    }

    /**
     * Tiles of the wall a shadow or ring {@code width} pixels wide, centred on (f, g), shows on.
     */
    private static Set<Integer> shownOn(IsoView view, float f, float g, int width) {
        int height = Math.round(width / 2f);
        var at = view.toScreen(new Vector3(f, g, TOP), new Vector2());
        float x = at.x + Iso.SPRITE_CENTER - width / 2f, y = at.y + Iso.FEET - height / 2f;
        var tiles = new HashSet<Integer>();
        for (int tile = 0; tile < SIZE; tile++) {
            int on = tile;
            new TilePixels(view).each(x, y, width, height, TOP, tile, ROW, (px, py, x0, y0, x1, y1) -> {
                if (GroundTextures.ellipseAlpha(px, py, width / 2f, height / 2f) > 0) tiles.add(on);
            });
        }
        return tiles;
    }

    private List<IndicatorDraw> ring(IsoView view, float f) {
        var raised = new ArrayList<WorldDrawable>();
        var ring = new AreaIndicatorComponent();
        ring.area.radius = RING_RADIUS;
        new ShadowQueue(level, view, raised).indicator(ring, new TransformComponent(f, ROW, TOP));
        assertFalse(raised.isEmpty());
        return raised.stream().map(d -> (IndicatorDraw) d).toList();
    }

    /**
     * Fails when the sprite of a wall block drawn after the piece at {@code depth} covers any of its pixels. The texture
     * is {@code width} pixels wide, centred on (f, g).
     */
    private static void assertUncovered(IsoView view, float f, float g, int width, float h, int tileF, int tileG,
                                        float depth) {
        int height = Math.round(width / 2f);
        var at = view.toScreen(new Vector3(f, g, h), new Vector2());
        float x = at.x + Iso.SPRITE_CENTER - width / 2f, y = at.y + Iso.FEET - height / 2f;
        new TilePixels(view).each(x, y, width, height, h, tileF, tileG, (px, py, x0, y0, x1, y1) -> {
            for (int i = 0; i < SAMPLES * SAMPLES; i++) {
                float sx = x0 + (x1 - x0) * (i % SAMPLES + 0.5f) / SAMPLES;
                float sy = y0 + (y1 - y0) * (i / SAMPLES + 0.5f) / SAMPLES;
                assertFalse(covered(view, sx, sy, depth),
                    "a block over the piece on " + tileF + ", " + tileG + " at f " + f);
            }
        });
    }

    /**
     * Whether a block of the wall drawn after {@code depth} covers point (x, y) on screen.
     */
    private static boolean covered(IsoView view, float x, float y, float depth) {
        for (int block = 0; block < SIZE; block++) {
            var pos = new Vector3(block, ROW, TOP - 1);
            if (view.depth(pos) <= depth) continue;
            var corner = view.toScreen(pos, new Vector2());
            if (opaque((int) Math.floor(x - corner.x), (int) Math.floor(y - corner.y))) return true;
        }
        return false;
    }

    /**
     * Whether the wall's sprite has a pixel at (x, y), from its bottom-left corner.
     */
    private static boolean opaque(int x, int y) {
        return x >= 0 && y >= 0 && x < wall.getWidth() && y < wall.getHeight()
            && wall.getRGB(x, wall.getHeight() - 1 - y) >>> 24 != 0;
    }

    private IsoView view(int turns) {
        var view = IsoView.of(level);
        view.turn(turns);
        view.update(1);
        return view;
    }

    /**
     * A wall along f on the row {@link #ROW}, lower ground on one side and none on the other.
     */
    private static Level level() {
        var b = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) {
            for (int g = 0; g < ROW; g++) b.column(f, g, Blocks.stack(Blocks.DIRT));
            b.column(f, ROW, Blocks.stack(Blocks.DIRT, Blocks.WALL));
        }
        return b.build();
    }
}
