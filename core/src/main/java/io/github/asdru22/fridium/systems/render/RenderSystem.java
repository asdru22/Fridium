package io.github.asdru22.fridium.systems.render;

import io.github.asdru22.fridium.render.RarityLooks;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.HitFlashComponent;
import io.github.asdru22.fridium.components.render.LightBeamComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.SwingPreviewComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.InventorySprites;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.level.FloatShadows;
import io.github.asdru22.fridium.physics.Collision;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draws every entity with a {@link VisualComponent}, back to front. The clip comes from the entity's {@link AnimatorComponent}, the
 * front or back animation and mirroring from its {@link FacingComponent}, turned with the {@link IsoView}; entities without them play their idle clip.
 * Visuals marked {@code outlined} get a black outline from the {@link SpriteShader}, which also blends entities with a
 * {@link HitFlashComponent} toward solid white; {@link DyingComponent} entities flash, flicker
 * and fade out. Entities with {@link GroundDepthComponent} are points, like arrows: they sort by, and cast their shadow on, the
 * single tile below them; other entities sort among the blocks around them by {@link ActorDepth}. {@link ShadowComponent}s are drawn on the
 * ground under their entity, on top of {@link AreaIndicatorComponent} circles, which it also ages. A shadow over tiles of
 * different heights splits into one piece per tile, each on that tile's top. Those on the floor are drawn
 * after the floor layer and before the rest; those on raised tiles sort with the actors, just before what stands there,
 * so the blocks of a hill in front of them still hide them. Floating blocks cast {@link FloatShadows} on the blocks
 * under them, sorted the same way.
 */
public final class RenderSystem implements GameSystem, Disposable {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    private static final Comparator<Drawable> ORDER =
        Comparator.comparingInt(Drawable::layer).thenComparingDouble(Drawable::depth);
    /**
     * {@link ShadowDraw} tile of a whole shadow, not split into pieces.
     */
    private static final int NO_TILE = Integer.MIN_VALUE;
    /**
     * Depth subtracted from a raised shadow, so it is drawn before an entity standing at the same spot.
     */
    private static final float SHADOW_BIAS = 0.001f;
    /**
     * Depth subtracted from a raised indicator, so it is drawn before shadows there.
     */
    private static final float INDICATOR_BIAS = 0.002f;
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
    /**
     * Depth subtracted from a loot beam, so it is drawn just before the item it rises from.
     */
    private static final float BEAM_BIAS = 0.003f;
    /**
     * A loot beam: width in game pixels, opacity at its foot, and how it breathes (pulses per second, share of
     * opacity lost).
     */
    private static final float BEAM_WIDTH = 4;
    private static final float BEAM_ALPHA = 0.55f;
    private static final float BEAM_PULSE = 0.8f;
    private static final float BEAM_PULSE_DEPTH = 0.25f;
    private static final Color INDICATOR = new Color(0.95f, 0.15f, 0.15f, 1f);
    /**
     * Seconds an {@link AreaIndicatorComponent} takes to fade in.
     */
    private static final float INDICATOR_FADE_IN = 0.12f;
    /**
     * Pulses per second of an {@link AreaIndicatorComponent}'s opacity.
     */
    private static final float INDICATOR_PULSE = 2.5f;

    private final SpriteBatch batch;
    private final Viewport viewport;
    private final Level level;
    private final List<Drawable> queue = new ArrayList<>();
    /**
     * The level's blocks and decorations, drawn like entities but kept out of the {@link World}, so the hundreds of them do not slow
     * every query down. They never move or animate; only their depth changes, when the view turns.
     */
    private final List<Scenery> scenery = new ArrayList<>();
    private final Vector2 screen = new Vector2();
    private final Vector3 ground = new Vector3();
    private final SpriteShader shader;
    private final List<ShadowDraw> shadows = new ArrayList<>();
    private final List<IndicatorDraw> indicators = new ArrayList<>();
    private final List<SwingPreviewComponent> previews = new ArrayList<>();
    private final GroundTextures textures = new GroundTextures();
    /**
     * The shared white pixel, for shadow pieces drawn one pixel at a time.
     */
    private final Texture pixel;
    private final Vector2 world = new Vector2();
    /**
     * One quad's four corners: x, y, colour, u, v each.
     */
    private final float[] beamVertices = new float[20];
    private final ActorDepth actorDepth;
    /**
     * Shadows floating blocks cast on the blocks under them; the level never changes, so found once.
     */
    private final FloatShadows floatShadows;
    private final FloatShadowMasks floatMasks = new FloatShadowMasks();
    /**
     * Shared clock for entities without an {@link AnimatorComponent}.
     */
    private float time;

    public RenderSystem(PixelKit kit, Viewport viewport, Level level, IsoView view) {
        this.view = view;
        this.batch = kit.batch();
        this.shader = new SpriteShader(batch);
        this.viewport = viewport;
        this.level = level;
        this.pixel = kit.pixel();
        this.actorDepth = new ActorDepth(level, view);
        this.floatShadows = FloatShadows.of(level.width(), level.height(), level::column);
    }

    /**
     * Depth of a flat thing on the ground at height h, a little behind whatever stands at the same spot.
     */
    private float raisedDepth(float f, float g, float h, float bias) {
        return view.depth(new Vector3(f, g, h)) - bias;
    }

    /**
     * Depth of a piece lying on top of tile (tf, tg): just after the tile's top block, so an actor in front of a raised
     * tile still covers the piece there. Like {@link #raisedDepth}, a bigger {@code bias} draws earlier. A full top
     * block sits a block under the top; a half one only half a block, so it is the next whole height up.
     */
    private float pieceDepth(int tf, int tg, float top, float bias) {
        return view.depth(new Vector3(tf, tg, (float) Math.ceil(top - 1))) + PIECE_OFFSET - bias;
    }

    /**
     * Radius in tiles of the circle on the ground that an ellipse {@code width} pixels wide shows: see drawIndicator.
     */
    private static float radius(int width) {
        return width / (4 * (float) Math.sqrt(2) * Iso.UNIT);
    }

    /**
     * Adds a level block or decoration at (f, g), in tiles, {@code h} blocks up, drawn with the first frame of one of
     * {@code looks}: the one for the view's {@link IsoView#quarters}, so a block with a direction, like a bridge, keeps
     * pointing the same way in the world as the view turns. One look serves every quarter. A block stands on whole
     * (f, g); a decoration may stand a little off its tile's center.
     */
    public void addScenery(float f, float g, float h, List<Animation<AtlasSprite>> looks, int layer) {
        if (looks.size() != 1 && looks.size() != 4)
            throw new IllegalArgumentException("Scenery needs 1 look or 4, got " + looks.size());
        var t = new TransformComponent(f, g, h);
        scenery.add(new Scenery(t, looks, layer));
    }

    @Override
    public void update(World world, float delta) {
        time += delta;
        queue.clear();
        for (var b : scenery)
            queue.add(new SpriteDraw(b.transform, b.looks.get(view.quarters() % b.looks.size()), 0, false, 0, b.layer, view.depth(b.transform.pos), 0, 1, false));
        for (var s : floatShadows.all()) {
            queue.add(new FloatShadowDraw(s.f(), s.g(), s.surface(), floatMasks.mask(floatShadows, s, view),
                floatMasks.alpha(s), pieceDepth(s.f(), s.g(), s.surface(), SHADOW_BIAS)));
        }
        shadows.clear();
        indicators.clear();
        previews.clear();
        world.each(SwingPreviewComponent.class, previews::add);
        world.each(AreaIndicatorComponent.class, a -> a.age += delta);
        world.each(AreaIndicatorComponent.class, TransformComponent.class, (a, t) -> {
            float f = t.pos.x, g = t.pos.y, h = surface(f, g, t.pos.z + Collision.STEP_UP);
            boolean split = split(f, g, a.radius, h, (tf, tg, top) ->
                queueIndicator(new IndicatorDraw(f, g, top, a, pieceDepth(tf, tg, top, INDICATOR_BIAS), tf, tg)));
            if (!split)
                queueIndicator(new IndicatorDraw(f, g, h, a, raisedDepth(f, g, h, INDICATOR_BIAS), NO_TILE, NO_TILE));
        });
        world.eachEntity(TransformComponent.class, VisualComponent.class, (e, t, v) -> {
            // The server's facing is for the unturned view; things without one always show their front.
            var direction = e.getComponent(FacingComponent.class).map(f -> view.facing(f.direction))
                .orElse(FacingComponent.Direction.DOWN_RIGHT);
            var animator = e.getComponent(AnimatorComponent.class);
            var clip = v.clip(animator.map(AnimatorComponent::action).orElse(Action.IDLE));
            float clipTime = animator.map(AnimatorComponent::time).orElse(time);
            float flash = e.getComponent(HitFlashComponent.class).map(HitFlashComponent::intensity).orElse(0f);
            var dying = e.getComponent(DyingComponent.class);
            if (dying.isPresent() && !dying.get().visible()) return;
            flash = Math.max(flash, dying.map(DyingComponent::flash).orElse(0f));
            float alpha = dying.map(DyingComponent::alpha).orElse(1f);
            boolean point = e.hasComponent(GroundDepthComponent.class);
            e.getComponent(ShadowComponent.class).ifPresent(s -> queueShadow(t, s, alpha, point));
            float depth = point
                ? view.depth(ground.set(t.pos.x, t.pos.y, surface(t.pos.x, t.pos.y, t.pos.z)))
                : actorDepth.of(t.pos);
            e.getComponent(LightBeamComponent.class)
                .ifPresent(b -> queue.add(new BeamDraw(t, b.rarity(), depth - BEAM_BIAS)));
            queue.add(new SpriteDraw(t, clip.facing(direction), clip.bob(), direction.flip(), clipTime,
                v.layer(), depth, flash, alpha, v.outlined()));
        });
        queue.sort(ORDER);

        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        float scale = Iso.scale(viewport);
        shader.begin();
        batch.begin();
        boolean shadowsDrawn = false;
        for (var d : queue) {
            if (!shadowsDrawn && d.layer() > VisualComponent.FLOOR) {
                drawShadows(scale);
                shadowsDrawn = true;
            }
            switch (d) {
                case SpriteDraw s -> drawSprite(s, scale);
                case ShadowDraw s -> {
                    plain();
                    drawShadow(s, scale);
                }
                case IndicatorDraw i -> {
                    plain();
                    drawIndicator(i, scale);
                }
                case BeamDraw b -> {
                    plain();
                    drawBeam(b, scale);
                }
                case FloatShadowDraw s -> {
                    plain();
                    view.toScreen(ground.set(s.f, s.g, s.surface), screen);
                    batch.setColor(0, 0, 0, s.alpha);
                    batch.draw(s.mask, Iso.snap(screen.x, scale), Iso.snap(screen.y, scale));
                    batch.setColor(Color.WHITE);
                }
            }
        }
        if (!shadowsDrawn) drawShadows(scale);
        batch.end();
        shader.end();
    }

    /**
     * No flash and no outline, for what is not an entity's sprite.
     */
    private void plain() {
        shader.flash(0);
        shader.outline(null);
    }

    private void drawSprite(SpriteDraw d, float scale) {
        // Looping is decided by each animation's PlayMode: one-shot clips use NORMAL and hold their last frame.
        int frame = d.animation.getKeyFrameIndex(d.time);
        var sprite = d.animation.getKeyFrames()[frame];
        shader.flash(d.flash);
        shader.outline(d.outlined ? sprite.getTexture() : null);
        sprite.setFlip(d.flip, false);
        view.toScreen(d.transformComponent.pos, screen);
        float bob = frame % 2 == 1 ? d.bob : 0;
        sprite.setPosition(Iso.snap(screen.x, scale), Iso.snap(screen.y + bob, scale));
        // Sprites are shared between entities, so set the alpha on every draw.
        sprite.setAlpha(d.alpha);
        sprite.draw(batch);
    }

    /**
     * Queues a shadow on the ground under the entity. An actor's ground is the highest tile under its footprint, where
     * it stands; a {@code point}, like an arrow, has no footprint, so its ground is the one tile under it, even right
     * beside a raised tile.
     */
    private void queueShadow(TransformComponent t, ShadowComponent s, float alpha, boolean point) {
        float h = point ? surface(t.pos.x, t.pos.y, t.pos.z) : Collision.ground(level, t.pos.x, t.pos.y, t.pos.z);
        float rise = Math.max(0, t.pos.z - h);
        float shrink = Math.max(SHADOW_MIN_SCALE, 1 - rise / SHADOW_FADE_HEIGHT);
        int width = Math.max(1, Math.round(s.width() * shrink));
        float opacity = SHADOW_ALPHA * shrink * alpha;
        float f = t.pos.x, g = t.pos.y;
        // Tiles higher than the ground get no piece: the shadow would climb onto their top instead of stopping at the wall.
        boolean split = split(f, g, radius(width), h, (tf, tg, top) -> {
            if (top > h) return;
            queueShadow(new ShadowDraw(f, g, top, s.lift(), s.shift(), width, opacity, pieceDepth(tf, tg, top, SHADOW_BIAS), tf, tg));
        });
        if (!split)
            queueShadow(new ShadowDraw(f, g, h, s.lift(), s.shift(), width, opacity, raisedDepth(f, g, h, SHADOW_BIAS), NO_TILE, NO_TILE));
    }

    private void queueShadow(ShadowDraw draw) {
        if (draw.h > Level.FLOOR_H) queue.add(draw);
        else shadows.add(draw);
    }

    private void queueIndicator(IndicatorDraw draw) {
        if (draw.h > Level.FLOOR_H) queue.add(draw);
        else indicators.add(draw);
    }

    /**
     * Height of the floor under the point (f, g) at height {@code h}: the top of the highest block there no higher than
     * {@code h}, so not a block floating overhead.
     */
    private float surface(float f, float g, float h) {
        return tileSurface(Level.tile(f), Level.tile(g), h);
    }

    /**
     * {@link #surface} of tile (tf, tg); its top where nothing is that low, as in a wall's side.
     */
    private float tileSurface(int tf, int tg, float h) {
        float floor = level.floor(tf, tg, h + Collision.EPSILON);
        return Float.isNaN(floor) ? level.top(tf, tg) : floor;
    }

    /**
     * For a circle of {@code radius} tiles on the ground around (f, g): returns false when every tile it covers has its
     * top at {@code h}, so it can be drawn whole. Otherwise calls {@code piece} with each tile in the grid it covers and
     * that tile's top, and returns true.
     */
    private boolean split(float f, float g, float radius, float h, Piece piece) {
        int f0 = Level.tile(f - radius), f1 = Level.tile(f + radius);
        int g0 = Level.tile(g - radius), g1 = Level.tile(g + radius);
        boolean flat = true;
        for (int tf = f0; tf <= f1 && flat; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                if (level.inside(tf, tg) && tileSurface(tf, tg, h) != h) flat = false;
            }
        }
        if (flat) return false;
        for (int tf = f0; tf <= f1; tf++) {
            for (int tg = g0; tg <= g1; tg++) {
                if (level.inside(tf, tg)) piece.at(tf, tg, tileSurface(tf, tg, h));
            }
        }
        return true;
    }

    /**
     * Draws the queued indicators and shadows flat on the floor, with no flash or outline. Call between begin and end.
     */
    private void drawShadows(float scale) {
        if (shadows.isEmpty() && indicators.isEmpty() && previews.isEmpty()) return;
        plain();
        for (var p : previews) drawPreview(p);
        for (var i : indicators) drawIndicator(i, scale);
        for (var s : shadows) drawShadow(s, scale);
    }

    /**
     * A weapon's area flat on the floor: a triangle fan from its first corner, in white.
     */
    private void drawPreview(SwingPreviewComponent p) {
        var poly = p.polygon();
        int n = poly.length / 2;
        float color = Color.toFloatBits(1f, 1f, 1f, p.alpha());
        var v = beamVertices;
        view.toScreen(ground.set(poly[0], poly[1], p.h()), screen);
        float ax = screen.x + Iso.SPRITE_CENTER, ay = screen.y + Iso.FEET;
        for (int i = 2; i < n; i++) {
            view.toScreen(ground.set(poly[2 * i - 2], poly[2 * i - 1], p.h()), screen);
            float bx = screen.x + Iso.SPRITE_CENTER, by = screen.y + Iso.FEET;
            view.toScreen(ground.set(poly[2 * i], poly[2 * i + 1], p.h()), screen);
            float cx = screen.x + Iso.SPRITE_CENTER, cy = screen.y + Iso.FEET;
            fill(v, 0, ax, ay, color);
            fill(v, 5, bx, by, color);
            fill(v, 10, cx, cy, color);
            fill(v, 15, cx, cy, color); // a triangle as a quad: the last corner repeats
            batch.draw(pixel, v, 0, v.length);
        }
    }

    private void drawShadow(ShadowDraw s, float scale) {
        var texture = textures.ellipse(s.width);
        view.toScreen(ground.set(s.f, s.g, s.h), screen);
        float x = screen.x + Iso.SPRITE_CENTER + s.shift - texture.getWidth() / 2f;
        float y = screen.y + s.lift - texture.getHeight() / 2f;
        if (s.tileF == NO_TILE) {
            batch.setColor(0, 0, 0, s.alpha);
            batch.draw(texture, Iso.snap(x, scale), Iso.snap(y, scale));
        } else {
            drawPiece(x, y, texture.getWidth(), texture.getHeight(), s.lift, s.shift, s.h, s.tileF, s.tileG, Color.BLACK, s.alpha,
                GroundTextures::ellipseAlpha, scale);
        }
        batch.setColor(Color.WHITE);
    }

    /**
     * The pixels of a flat texture, placed at (x, y) like the whole one, whose ground point at height {@code h} is on
     * tile ({@code tileF}, {@code tileG}). {@code mask} gives each pixel's opacity as the texture has it, so the pieces
     * on each tile add up to the whole texture. {@code lift} and {@code shift} are the y and x offsets the texture was
     * placed with from the sprite anchor.
     */
    private void drawPiece(float x, float y, int width, int height, float lift, float shift, float h, int tileF, int tileG,
                           Color color, float alpha, GroundTextures.PixelMask mask, float scale) {
        float rx = width / 2f, ry = height / 2f;
        for (int px = 0; px < width; px++) {
            for (int py = 0; py < height; py++) {
                float opacity = mask.alpha(px, py, rx, ry);
                if (opacity <= 0) continue;
                // Undo the sprite anchor and the lift before projecting back.
                view.screenToWorld(x + px + 0.5f - Iso.SPRITE_CENTER - shift, y + py + 0.5f - lift, h, world);
                if (Level.tile(world.x) != tileF || Level.tile(world.y) != tileG) continue;
                batch.setColor(color.r, color.g, color.b, alpha * opacity);
                batch.draw(pixel, Iso.snap(x + px, scale), Iso.snap(y + py, scale), 1, 1);
            }
        }
    }

    /**
     * A vertical gradient from the item's bottom up, added to what is behind it: brightest at the foot, clear at the top.
     * Drawn just before the item, so the icon covers it.
     */
    private void drawBeam(BeamDraw b, float scale) {
        view.toScreen(b.transform.pos, screen);
        var color = RarityLooks.color(b.rarity);
        float pulse = 1 - BEAM_PULSE_DEPTH * (0.5f + 0.5f * MathUtils.sin(time * BEAM_PULSE * MathUtils.PI2));
        float foot = Color.toFloatBits(color.r, color.g, color.b, BEAM_ALPHA * pulse);
        float top = Color.toFloatBits(color.r, color.g, color.b, 0f);
        float x0 = Iso.snap(screen.x + InventorySprites.SIZE / 2f - BEAM_WIDTH / 2, scale), x1 = x0 + BEAM_WIDTH;
        float y0 = Iso.snap(screen.y, scale), y1 = y0 + RarityLooks.beamHeight(b.rarity);
        var v = beamVertices;
        fill(v, 0, x0, y0, foot);
        fill(v, 5, x0, y1, top);
        fill(v, 10, x1, y1, top);
        fill(v, 15, x1, y0, foot);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.draw(pixel, v, 0, v.length);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private static void fill(float[] v, int at, float x, float y, float color) {
        v[at] = x;
        v[at + 1] = y;
        v[at + 2] = color;
        v[at + 3] = 0;
        v[at + 4] = 0;
    }

    private void drawIndicator(IndicatorDraw i, float scale) {
        // A circle of radius r on the floor spans r * 2 * sqrt(2) tiles across the screen, each 8 pixels wide.
        int width = Math.max(3, Math.round(i.indicator.radius * 2 * (float) Math.sqrt(2) * 2 * Iso.UNIT));
        var texture = textures.ring(width);
        view.toScreen(ground.set(i.f, i.g, i.h), screen);
        float x = screen.x + Iso.SPRITE_CENTER - texture.getWidth() / 2f;
        float y = screen.y + Iso.FEET - texture.getHeight() / 2f;
        float age = i.indicator.age;
        float fade = Math.min(1, age / INDICATOR_FADE_IN);
        float pulse = 0.8f + 0.2f * MathUtils.sin(age * INDICATOR_PULSE * MathUtils.PI2);
        if (i.tileF == NO_TILE) {
            batch.setColor(INDICATOR.r, INDICATOR.g, INDICATOR.b, fade * pulse);
            batch.draw(texture, Iso.snap(x, scale), Iso.snap(y, scale));
        } else {
            drawPiece(x, y, texture.getWidth(), texture.getHeight(), Iso.FEET, 0, i.h, i.tileF, i.tileG, INDICATOR,
                fade * pulse, GroundTextures::ringAlpha, scale);
        }
        batch.setColor(Color.WHITE);
    }

    @Override
    public void dispose() {
        shader.dispose();
        textures.dispose();
        floatMasks.dispose();
    }

    /**
     * One piece of a split circle: tile (tf, tg) and the height of its top.
     */
    private interface Piece {
        void at(int tf, int tg, float top);
    }

    /**
     * Something to draw, sorted by layer, then by depth.
     */
    private sealed interface Drawable permits SpriteDraw, ShadowDraw, IndicatorDraw, BeamDraw, FloatShadowDraw {
        int layer();

        float depth();
    }

    /**
     * The light beam over an item, rising from where its {@code transform} puts it.
     */
    private record BeamDraw(TransformComponent transform, Rarity rarity, float depth) implements Drawable {
        @Override
        public int layer() {
            return VisualComponent.ACTOR;
        }
    }

    /**
     * {@code h} is the height of the ground it lies on. Depth only matters when it is raised. A piece of a circle split
     * over tiles of different heights is drawn only on tile ({@code tileF}, {@code tileG}); a whole one has
     * {@link #NO_TILE} there.
     */
    private record IndicatorDraw(float f, float g, float h, AreaIndicatorComponent indicator, float depth,
                                 int tileF, int tileG) implements Drawable {
        @Override
        public int layer() {
            return VisualComponent.ACTOR;
        }
    }

    /**
     * {@code h} is the height of the ground it lies on. Depth only matters when it is raised. A piece of a shadow split
     * over tiles of different heights is drawn only on tile ({@code tileF}, {@code tileG}); a whole one has
     * {@link #NO_TILE} there.
     */
    private record ShadowDraw(float f, float g, float h, float lift, float shift, int width, float alpha, float depth,
                              int tileF, int tileG) implements Drawable {
        @Override
        public int layer() {
            return VisualComponent.ACTOR;
        }
    }

    /**
     * A floating block's shadow, {@code mask} tinted black on the top of tile (f, g) at height {@code surface}.
     */
    private record FloatShadowDraw(int f, int g, float surface, Texture mask, float alpha, float depth)
        implements Drawable {
        @Override
        public int layer() {
            return VisualComponent.ACTOR;
        }
    }

    /**
     * A level block or decoration: a sprite that never moves, with one look per view quarter or one for all.
     */
    private record Scenery(TransformComponent transform, List<Animation<AtlasSprite>> looks, int layer) {
    }

    private record SpriteDraw(TransformComponent transformComponent, Animation<AtlasSprite> animation, float bob,
                              boolean flip,
                              float time, int layer, float depth, float flash, float alpha,
                              boolean outlined) implements Drawable {
    }
}
