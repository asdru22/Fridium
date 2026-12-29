package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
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
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.render.Palette;

import java.util.ArrayList;
import java.util.List;

/**
 * Places what lies flat on the ground for {@link RenderSystem}: entity shadows, {@link AreaIndicatorComponent} rings,
 * lines between linked mobs, lanes of rushing mobs, areas of slamming ones, electric fields and swing previews. A shadow, ring, line or preview over tiles of different heights splits into one piece per tile, each on that
 * tile's top. Those on the floor wait here, drawn in one go after the floor layer and before the rest; those on raised
 * tiles go to the system's sorted queue, to sort with the actors just before what stands there, so the blocks of a hill
 * in front of them still hide them. Shadows, rings and previews are cut off where the map ends
 * ({@link Level#highestDrawn}): there is no ground to lie on.
 */
final class ShadowQueue {
    /**
     * Tile of a whole shadow or ring, not split into pieces.
     */
    static final int NO_TILE = Integer.MIN_VALUE;
    /**
     * Depth subtracted from a raised shadow, so it is drawn before an entity standing at the same spot.
     */
    static final float SHADOW_BIAS = 0.001f;
    /**
     * Depth subtracted from a raised indicator, so it is drawn before shadows there.
     */
    private static final float INDICATOR_BIAS = 0.002f;
    /**
     * Depth subtracted from a raised preview, so it is drawn before indicators there.
     */
    private static final float PREVIEW_BIAS = 0.003f;
    /**
     * Opacity of a rush's lane, and of the part of it the mob is wound up for.
     */
    private static final float LANE_ALPHA = 0.25f, LANE_CHARGED = 0.55f;
    /**
     * Opacity of the ground inside an electric field.
     */
    private static final float FIELD_ALPHA = 0.22f;
    /**
     * Tiles from its end where a rushing mob's lane is gone.
     */
    private static final float LANE_OVER = 0.05f;
    /**
     * Blocks over the higher end of a lane, past a step, a ledge on it may rise: what mobs hop.
     */
    private static final float LANE_CLIMB = 0.5f;
    /**
     * Rays a slam's area is made of: each ends at the first cover, so what a pillar hides stays free.
     */
    private static final int SLAM_RAYS = 96;
    /**
     * Depth subtracted from a raised line, so it is drawn after indicators and before shadows there.
     */
    private static final float LINK_BIAS = 0.0015f;
    /**
     * Depth added to a piece over its tile's top block, more than any bias, so the piece is drawn after the block.
     */
    private static final float PIECE_OFFSET = 0.01f;
    /**
     * Shadow opacity on the floor.
     */
    private static final float SHADOW_ALPHA = 0.35f;
    /**
     * Height above the floor, in tiles, at which a shadow reaches its smallest and faintest.
     */
    private static final float SHADOW_FADE_HEIGHT = 3;
    private static final float SHADOW_MIN_SCALE = 0.4f;

    private final Level level;
    private final IsoView view;
    /**
     * Where raised pieces go: the system's queue, sorted with everything else.
     */
    private final List<WorldDrawable> raised;
    /**
     * What lies on the floor, in drawing order: previews and lanes, then indicators, then lines, then shadows.
     */
    private final List<WorldDrawable> floor = new ArrayList<>();

    ShadowQueue(Level level, IsoView view, List<WorldDrawable> raised) {
        this.level = level;
        this.view = view;
        this.raised = raised;
    }

    /**
     * Forgets last frame's floor. Queue previews and lanes, then indicators, then lines, then shadows, so they are
     * drawn in that order.
     */
    void clear() {
        floor.clear();
    }

    /**
     * Queues a weapon's swing preview on the ground around the hero.
     */
    void preview(SwingPreviewComponent preview) {
        var poly = preview.polygon();
        float h = preview.h();
        float f0 = poly[0], f1 = f0, g0 = poly[1], g1 = g0;
        for (int i = 2; i < poly.length; i += 2) {
            f0 = Math.min(f0, poly[i]);
            f1 = Math.max(f1, poly[i]);
            g0 = Math.min(g0, poly[i + 1]);
            g1 = Math.max(g1, poly[i + 1]);
        }
        if (h == Level.FLOOR_H && flat(f0, g0, f1, g1, h)) {
            floor.add(new PreviewDraw(poly, h, Color.WHITE, preview.alpha(), 0));
            return;
        }
        eachTile(f0, g0, f1, g1, h, (tf, tg, top) -> {
            float depth = pieceDepth(tf, tg, top, PREVIEW_BIAS);
            // Triangle by triangle, as a sweep wider than half a circle is not convex.
            for (int i = 2; i + 3 < poly.length; i += 2) {
                var part = TileCut.cut(new float[]{poly[0], poly[1], poly[i], poly[i + 1], poly[i + 2], poly[i + 3]}, tf, tg);
                if (part.length > 0)
                    (top > Level.FLOOR_H ? raised : floor).add(new PreviewDraw(part, top, Color.WHITE, preview.alpha(), depth));
            }
        });
    }

    /**
     * Queues the lane on the ground from the mob at {@code from} to where its rush stops, as wide as it hits, and that
     * much longer: strong as far as the mob is wound up, faint over the rest. Walls and what rises too high for it to
     * get up get no piece.
     */
    void lane(Vector3 from, RushLaneComponent lane) {
        var along = new Vector2(lane.end.x - from.x, lane.end.y - from.y);
        float length = along.len() + lane.halfWidth;
        // Where it stops there is no way left to show.
        if (along.len() < LANE_OVER) return;
        along.nor();
        float h = Math.max(from.z, lane.end.z) + Collision.STEP_UP;
        lanePart(from, along, 0, length * lane.charge, lane.halfWidth, h, LANE_CHARGED);
        lanePart(from, along, length * lane.charge, length, lane.halfWidth, h, LANE_ALPHA);
    }

    /**
     * Queues the part of a lane from {@code start} to {@code stop} tiles along it, tile by tile.
     */
    private void lanePart(Vector3 from, Vector2 along, float start, float stop, float halfWidth, float h, float alpha) {
        if (stop <= start) return;
        float sideF = -along.y * halfWidth, sideG = along.x * halfWidth;
        float f0 = from.x + along.x * start, g0 = from.y + along.y * start;
        float f1 = from.x + along.x * stop, g1 = from.y + along.y * stop;
        float[] corners = {f0 + sideF, g0 + sideG, f1 + sideF, g1 + sideG, f1 - sideF, g1 - sideG, f0 - sideF, g0 - sideG};
        eachTile(Math.min(f0, f1) - halfWidth, Math.min(g0, g1) - halfWidth, Math.max(f0, f1) + halfWidth,
            Math.max(g0, g1) + halfWidth, h, (tf, tg, top) -> {
                if (level.solid(tf, tg) || top > h + LANE_CLIMB) return;
                var part = TileCut.cut(corners, tf, tg);
                if (part.length > 0) (top > Level.FLOOR_H ? raised : floor).add(
                    new PreviewDraw(part, top, Palette.RUSH_LANE, alpha, pieceDepth(tf, tg, top, PREVIEW_BIAS)));
            });
    }

    /**
     * Queues the area around the mob at {@code from} its slam hits, less what has cover: strong as far out as the mob is
     * wound up, faint over the rest.
     */
    void slam(Vector3 from, SlamAreaComponent area) {
        var reach = new float[SLAM_RAYS + 1];
        for (int i = 0; i <= SLAM_RAYS; i++) {
            float angle = MathUtils.PI2 * i / SLAM_RAYS;
            reach[i] = Reach.clearFor(level, from, MathUtils.cos(angle), MathUtils.sin(angle), area.radius);
        }
        slamPart(from, reach, area.radius, LANE_ALPHA);
        slamPart(from, reach, area.radius * area.charge, LANE_CHARGED - LANE_ALPHA);
    }

    /**
     * Queues what {@code reach}, the length of each ray, leaves of the circle of {@code radius} tiles around
     * {@code from}: whole where the floor is flat, else tile by tile.
     */
    private void slamPart(Vector3 from, float[] reach, float radius, float alpha) {
        if (radius <= 0) return;
        var fan = new float[2 * (reach.length + 1)];
        fan[0] = from.x;
        fan[1] = from.y;
        for (int i = 0; i < reach.length; i++) {
            float angle = MathUtils.PI2 * i / SLAM_RAYS, length = Math.min(reach[i], radius);
            fan[2 * i + 2] = from.x + MathUtils.cos(angle) * length;
            fan[2 * i + 3] = from.y + MathUtils.sin(angle) * length;
        }
        float h = from.z + Collision.STEP_UP;
        if (onFloor(from, radius, h)) {
            floor.add(new PreviewDraw(fan, Level.FLOOR_H, Palette.RUSH_LANE, alpha, 0));
            return;
        }
        eachTile(from.x - radius, from.y - radius, from.x + radius, from.y + radius, h, (tf, tg, top) -> {
            if (level.solid(tf, tg) || top > h) return;
            float depth = pieceDepth(tf, tg, top, PREVIEW_BIAS);
            for (int i = 2; i + 3 < fan.length; i += 2) {
                if (Math.min(from.x, Math.min(fan[i], fan[i + 2])) > tf + 0.5f
                    || Math.max(from.x, Math.max(fan[i], fan[i + 2])) < tf - 0.5f
                    || Math.min(from.y, Math.min(fan[i + 1], fan[i + 3])) > tg + 0.5f
                    || Math.max(from.y, Math.max(fan[i + 1], fan[i + 3])) < tg - 0.5f) continue;
                var part = TileCut.cut(new float[]{fan[0], fan[1], fan[i], fan[i + 1], fan[i + 2], fan[i + 3]}, tf, tg);
                if (part.length > 0) (top > Level.FLOOR_H ? raised : floor)
                    .add(new PreviewDraw(part, top, Palette.RUSH_LANE, alpha, depth));
            }
        });
    }

    /**
     * Queues the ground inside an electric field, whose first three {@code corners} are those of a triangle.
     */
    void field(List<Vector3> corners) {
        Vector3 a = corners.get(0), b = corners.get(1), c = corners.get(2);
        float h = Math.max(a.z, Math.max(b.z, c.z)) + Collision.STEP_UP;
        float[] inside = {a.x, a.y, b.x, b.y, c.x, c.y};
        eachTile(Math.min(a.x, Math.min(b.x, c.x)), Math.min(a.y, Math.min(b.y, c.y)),
            Math.max(a.x, Math.max(b.x, c.x)), Math.max(a.y, Math.max(b.y, c.y)), h, (tf, tg, top) -> {
                if (level.solid(tf, tg) || top > h) return;
                var part = TileCut.cut(inside, tf, tg);
                if (part.length > 0) (top > Level.FLOOR_H ? raised : floor).add(
                    new PreviewDraw(part, top, Palette.WIRE_GLOW, FIELD_ALPHA, pieceDepth(tf, tg, top, PREVIEW_BIAS)));
            });
    }

    /**
     * Whether every tile within {@code radius} of {@code from} that is no wall is plain floor.
     */
    private boolean onFloor(Vector3 from, float radius, float h) {
        for (int tf = Ground.tile(from.x - radius); tf <= Ground.tile(from.x + radius); tf++)
            for (int tg = Ground.tile(from.y - radius); tg <= Ground.tile(from.y + radius); tg++)
                if (!level.solid(tf, tg) && (level.highestDrawn(tf, tg) == null || tileSurface(tf, tg, h) != Level.FLOOR_H))
                    return false;
        return true;
    }

    /**
     * Queues an indicator's ring on the ground under {@code t}.
     */
    void indicator(AreaIndicatorComponent a, TransformComponent t) {
        float f = t.pos.x, g = t.pos.y, h = surface(f, g, t.pos.z + Collision.STEP_UP);
        boolean split = split(f, g, a.area.radius, h, (tf, tg, top) ->
            queue(new IndicatorDraw(f, g, top, a, pieceDepth(tf, tg, top, INDICATOR_BIAS), tf, tg)));
        if (!split) queue(new IndicatorDraw(f, g, h, a, raisedDepth(f, g, h, INDICATOR_BIAS), NO_TILE, NO_TILE));
    }

    /**
     * Queues a line on the ground between {@code from} and {@code to}. Tiles too high to step on from the higher end,
     * such as a wall between them, get no piece.
     */
    void link(Vector3 from, Vector3 to) {
        float h = Math.max(from.z, to.z) + Collision.STEP_UP;
        var pieces = TileLine.split(from.x, from.y, to.x, to.y);
        if (pieces.stream().allMatch(p -> level.inside(p.tileF(), p.tileG())
            && tileSurface(p.tileF(), p.tileG(), h) == Level.FLOOR_H)) {
            floor.add(new LinkDraw(from.x, from.y, to.x, to.y, Level.FLOOR_H, 0));
            return;
        }
        for (var p : pieces) {
            if (!level.inside(p.tileF(), p.tileG())) continue;
            float top = tileSurface(p.tileF(), p.tileG(), h);
            if (top > h) continue;
            (top > Level.FLOOR_H ? raised : floor).add(new LinkDraw(p.f0(), p.g0(), p.f1(), p.g1(), top,
                pieceDepth(p.tileF(), p.tileG(), top, LINK_BIAS)));
        }
    }

    /**
     * Queues a shadow on the ground under the entity at {@code t}, faded by {@code alpha}. An actor's ground is the
     * highest tile under its footprint, where it stands; a {@code point}, like an arrow, has no footprint, so its ground
     * is the one tile under it, even right beside a raised tile.
     */
    void shadow(TransformComponent t, ShadowComponent s, float alpha, boolean point) {
        float h = point ? surface(t.pos.x, t.pos.y, t.pos.z) : Collision.ground(level, t.pos.x, t.pos.y, t.pos.z);
        float rise = Math.max(0, t.pos.z - h);
        float shrink = Math.max(SHADOW_MIN_SCALE, 1 - rise / SHADOW_FADE_HEIGHT);
        int width = Math.max(1, Math.round(s.width() * shrink));
        float opacity = SHADOW_ALPHA * shrink * alpha;
        float f = t.pos.x, g = t.pos.y;
        // Tiles higher than the ground get no piece: the shadow would climb onto their top instead of stopping at the wall.
        boolean split = split(f, g, radius(width), h, (tf, tg, top) -> {
            if (top > h) return;
            queue(new ShadowDraw(f, g, top, s.lift(), s.shift(), width, opacity, pieceDepth(tf, tg, top, SHADOW_BIAS),
                tf, tg));
        });
        if (!split) queue(new ShadowDraw(f, g, h, s.lift(), s.shift(), width, opacity,
            raisedDepth(f, g, h, SHADOW_BIAS), NO_TILE, NO_TILE));
    }

    /**
     * Draws what lies on the floor. Call between the batch's begin and end.
     */
    void drawFloor(WorldPainter painter) {
        for (var d : floor) d.draw(painter);
    }

    /**
     * Height of the floor under the point (f, g) at height {@code h}: the top of the highest block there no higher than
     * {@code h}, so not a block floating overhead.
     */
    float surface(float f, float g, float h) {
        return tileSurface(Ground.tile(f), Ground.tile(g), h);
    }

    /**
     * Depth of a piece lying on top of tile (tf, tg): just after the tile's top block, so an actor in front of a raised
     * tile still covers the piece there. Like {@link #raisedDepth}, a bigger {@code bias} draws earlier. A full top
     * block sits a block under the top; a half one only half a block, so it is the next whole height up.
     */
    float pieceDepth(int tf, int tg, float top, float bias) {
        return view.depth(new Vector3(tf, tg, (float) Math.ceil(top - 1))) + PIECE_OFFSET - bias;
    }

    /**
     * Depth of a flat thing on the ground at height h, a little behind whatever stands at the same spot.
     */
    private float raisedDepth(float f, float g, float h, float bias) {
        return view.depth(new Vector3(f, g, h)) - bias;
    }

    private void queue(ShadowDraw draw) {
        (draw.h() > Level.FLOOR_H ? raised : floor).add(draw);
    }

    private void queue(IndicatorDraw draw) {
        (draw.h() > Level.FLOOR_H ? raised : floor).add(draw);
    }

    /**
     * Radius in tiles of the circle on the ground that an ellipse {@code width} pixels wide shows: see
     * {@link IndicatorDraw}.
     */
    private static float radius(int width) {
        return width / (4 * (float) Math.sqrt(2) * Iso.UNIT);
    }

    /**
     * {@link #surface} of tile (tf, tg); its top where nothing is that low, as in a wall's side.
     */
    private float tileSurface(int tf, int tg, float h) {
        float floor = level.floor(tf, tg, h + Collision.EPSILON);
        return Float.isNaN(floor) ? level.top(tf, tg) : floor;
    }

    /**
     * For a circle of {@code radius} tiles on the ground around (f, g): returns false when every tile it covers has
     * ground at {@code h}, so it can be drawn whole. Otherwise calls {@code piece} with each tile with ground it covers
     * and that tile's top, and returns true.
     */
    private boolean split(float f, float g, float radius, float h, Piece piece) {
        if (flat(f - radius, g - radius, f + radius, g + radius, h)) return false;
        eachTile(f - radius, g - radius, f + radius, g + radius, h, piece);
        return true;
    }

    /**
     * Whether every tile between (f0, g0) and (f1, g1) has ground, its top at {@code h}.
     */
    private boolean flat(float f0, float g0, float f1, float g1, float h) {
        for (int tf = Ground.tile(f0); tf <= Ground.tile(f1); tf++) {
            for (int tg = Ground.tile(g0); tg <= Ground.tile(g1); tg++) {
                if (level.highestDrawn(tf, tg) == null || tileSurface(tf, tg, h) != h) return false;
            }
        }
        return true;
    }

    /**
     * Calls {@code piece} with each tile with ground between (f0, g0) and (f1, g1) and its {@link #tileSurface}.
     */
    private void eachTile(float f0, float g0, float f1, float g1, float h, Piece piece) {
        for (int tf = Ground.tile(f0); tf <= Ground.tile(f1); tf++) {
            for (int tg = Ground.tile(g0); tg <= Ground.tile(g1); tg++) {
                if (level.highestDrawn(tf, tg) != null) piece.at(tf, tg, tileSurface(tf, tg, h));
            }
        }
    }

    /**
     * One piece of what is split: tile (tf, tg) and the height of its top.
     */
    private interface Piece {
        void at(int tf, int tg, float top);
    }
}
