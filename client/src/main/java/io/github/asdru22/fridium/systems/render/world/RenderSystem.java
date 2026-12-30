package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.render.BeamLineComponent;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.DomeIndicatorComponent;
import io.github.asdru22.fridium.components.render.DrawDepthComponent;
import io.github.asdru22.fridium.components.render.GuardWallComponent;
import io.github.asdru22.fridium.components.render.HitFlashComponent;
import io.github.asdru22.fridium.components.render.HookLineComponent;
import io.github.asdru22.fridium.components.render.LightBeamComponent;
import io.github.asdru22.fridium.components.render.HoverBobComponent;
import io.github.asdru22.fridium.components.render.LinkLinesComponent;
import io.github.asdru22.fridium.components.render.RushLaneComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.SlamAreaComponent;
import io.github.asdru22.fridium.components.render.SwingPreviewComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.FloatShadows;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.systems.render.shader.SpriteShader;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draws every entity with a {@link VisualComponent}, back to front. The clip comes from the entity's {@link AnimatorComponent}, the
 * front or back animation and mirroring from its {@link FacingComponent}, turned with the {@link IsoView}; entities without them play their idle clip.
 * Visuals marked {@code outlined} get a black outline from the {@link SpriteShader}, which also blends entities with a
 * {@link HitFlashComponent} toward solid white; {@link DyingComponent} entities flash, flicker
 * and fade out; a {@link HiddenComponent} entity is drawn faint. Entities with {@link GroundDepthComponent} are points, like arrows: they sort by, and cast their shadow on, the
 * single tile below them; other entities sort among the blocks around them by {@link ActorDepth}. Leaves in front of a
 * hero or mob turn {@link SeeThrough see-through}. {@link ShadowComponent}s are drawn on the
 * ground under their entity, on top of {@link AreaIndicatorComponent} circles, which it also ages, and
 * {@link LinkLinesComponent} lines and {@link RushLaneComponent} lanes; {@link ShadowQueue} places them all. {@link DomeIndicatorComponent} domes, also aged here, are rasterized by {@link DomeRaster} in two halves
 * around what stands inside them, over a circle on the ground. A {@link GuardWallComponent} wall is drawn in two halves around its entity. Floating blocks cast {@link FloatShadows} on the blocks under them, sorted like raised shadows. Each
 * queued thing is a {@link WorldDrawable} that draws itself with the frame's {@link WorldPainter}.
 */
public final class RenderSystem implements GameSystem, Disposable {
    private static final Comparator<WorldDrawable> ORDER =
        Comparator.comparingInt(WorldDrawable::layer).thenComparingDouble(WorldDrawable::depth);
    /**
     * Opacity of an entity foes cannot see ({@link HiddenComponent}), shadow included: faint
     * enough to read as unseen, still plain to its player and allies.
     */
    private static final float HIDDEN_ALPHA = 0.35f;
    /**
     * Game pixels a scenery sprite may reach from where it is placed: anything further off screen is not drawn.
     */
    private static final float SCENERY_REACH = 24;

    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    private final Level level;
    private final SpriteBatch batch;
    private final Viewport viewport;
    private final List<WorldDrawable> queue = new ArrayList<>();
    /**
     * The level's blocks and decorations, drawn like entities but kept out of the {@link World}, so the hundreds of them do not slow
     * every query down. They never move or animate; only their depth changes, when the view turns. Those of a tile that
     * changes are replaced ({@link #levelChanged}).
     */
    private final List<Scenery> scenery = new ArrayList<>();
    private final Vector3 ground = new Vector3();
    private final Vector2 screen = new Vector2();
    private final SpriteShader shader;
    private final GroundTextures textures = new GroundTextures();
    private final WorldPainter painter;
    private final ShadowQueue flat;
    private final DomeRaster domes;
    private final ActorDepth actorDepth;
    private final LinePieces lines;
    private final BehindBlocks behind = new BehindBlocks();
    /**
     * Shadows floating blocks cast on the blocks under them; found again when a tile changes.
     */
    private FloatShadows floatShadows;
    private final FloatShadowMasks floatMasks = new FloatShadowMasks();
    /**
     * Shared clock for entities without an {@link AnimatorComponent}.
     */
    private float time;

    public RenderSystem(PixelKit kit, Viewport viewport, Level level, IsoView view) {
        this.view = view;
        this.level = level;
        this.batch = kit.batch();
        this.shader = new SpriteShader(batch);
        this.viewport = viewport;
        this.painter = new WorldPainter(batch, shader, view, textures, kit.pixel());
        this.flat = new ShadowQueue(level, view, queue);
        this.domes = new DomeRaster(level);
        this.actorDepth = new ActorDepth(level, view);
        this.lines = new LinePieces(level);
        this.floatShadows = floatShadows();
    }

    private FloatShadows floatShadows() {
        return FloatShadows.of(level.width(), level.height(), level::column);
    }

    /**
     * Tile (f, g) of the level changed: forgets the scenery on it, for its new one to be {@link #addScenery added}, and
     * what was worked out from the level.
     */
    public void levelChanged(int f, int g) {
        // A decoration stands off its tile's center, but never off the tile (DecoOffsets).
        scenery.removeIf(s -> Ground.tile(s.transform.pos.x) == f && Ground.tile(s.transform.pos.y) == g);
        floatShadows = floatShadows();
        domes.levelChanged(level);
    }

    /**
     * Adds a level block or decoration at (f, g), in tiles, {@code h} blocks up, drawn with the first frame of one of
     * {@code looks}: the one for the view's {@link IsoView#quarters}, so a block with a direction, like a bridge, keeps
     * pointing the same way in the world as the view turns. One look serves every quarter. A block stands on whole
     * (f, g); a decoration may stand a little off its tile's center. One that is {@code seeThrough} fades while a hero
     * or mob is behind it.
     */
    public void addScenery(float f, float g, float h, List<Animation<AtlasSprite>> looks, int layer,
                           boolean seeThrough) {
        if (looks.size() != 1 && looks.size() != 4)
            throw new IllegalArgumentException("Scenery needs 1 look or 4, got " + looks.size());
        var t = new TransformComponent(f, g, h);
        scenery.add(new Scenery(t, looks, layer, seeThrough ? new SeeThrough() : null));
    }

    @Override
    public void update(World world, float delta) {
        time += delta;
        queue.clear();
        flat.clear();
        // Actors first: how much shows of the level's blocks depends on who is behind them.
        arrangeActors(world);
        queueLevel(delta);
        world.each(SwingPreviewComponent.class, flat::preview);
        world.each(RushLaneComponent.class, TransformComponent.class, (lane, t) -> flat.lane(t.pos, lane));
        world.each(SlamAreaComponent.class, TransformComponent.class, (area, t) -> flat.slam(t.pos, area));
        world.each(AreaIndicatorComponent.class, a -> a.area.age += delta);
        world.each(AreaIndicatorComponent.class, TransformComponent.class, flat::indicator);
        world.each(DomeIndicatorComponent.class, d -> d.area.age += delta);
        world.each(DomeIndicatorComponent.class, TransformComponent.class, (d, t) -> flat.indicator(d.floor, t));
        world.each(LinkLinesComponent.class, TransformComponent.class,
            (lines, t) -> lines.ends.forEach(end -> flat.link(t.pos, end)));
        domes.begin();
        world.each(DomeIndicatorComponent.class, TransformComponent.class, (d, t) -> domes.queue(d, t.pos.x, t.pos.y,
            flat.surface(t.pos.x, t.pos.y, t.pos.z + Collision.STEP_UP), view, queue));
        lines.queue(actorDepth, queue);
        world.eachEntity(TransformComponent.class, VisualComponent.class, this::queueEntity);
        queue.sort(ORDER);
        draw();
    }

    /**
     * Puts the frame's actors in order among each other and the blocks around them, with the lines held by them.
     */
    private void arrangeActors(World world) {
        actorDepth.clear();
        world.eachEntity(TransformComponent.class, VisualComponent.class, (e, t, v) -> {
            if (!e.hasComponent(GroundDepthComponent.class)) actorDepth.add(t.pos);
        });
        lines.clear();
        world.each(HookLineComponent.class, TransformComponent.class, (hook, t) ->
            lines.add(over(t.pos, HookComponent.HEIGHT), hook.head, HookComponent.HEIGHT, HookDraw::new, actorDepth));
        world.each(BeamLineComponent.class, TransformComponent.class, this::addBeam);
        actorDepth.arrange();
        behind.clear();
        world.each(HealthComponent.class, VisualComponent.class, TransformComponent.class, (health, v, t) -> {
            view.toScreen(t.pos, screen);
            behind.add(screen.x, screen.y, actorDepth.of(t.pos));
        });
    }

    private void addBeam(BeamLineComponent beam, TransformComponent t) {
        var dir = new Vector2(beam.end.x - t.pos.x, beam.end.y - t.pos.y).nor();
        lines.add(Launch.start(t.pos, dir), beam.end, Launch.HEIGHT, (from, to, start, end, depth) ->
            new HeldBeamDraw(from, to, start, end, beam.strength, depth), actorDepth);
    }

    /**
     * The point {@code height} blocks over {@code pos}.
     */
    private static Vector3 over(Vector3 pos, float height) {
        return new Vector3(pos.x, pos.y, pos.z + height);
    }

    /**
     * Queues the level's blocks and decorations on screen and floating blocks' shadows, for this frame's view. Most of
     * a big level is off screen, and sorting all of it each frame would take longer than drawing the rest.
     */
    private void queueLevel(float delta) {
        var camera = viewport.getCamera();
        float zoom = camera instanceof OrthographicCamera o ? o.zoom : 1;
        float halfW = viewport.getWorldWidth() * zoom / 2 + SCENERY_REACH;
        float halfH = viewport.getWorldHeight() * zoom / 2 + SCENERY_REACH;
        for (var b : scenery) {
            view.toScreen(b.transform.pos, screen);
            if (Math.abs(screen.x - camera.position.x) > halfW || Math.abs(screen.y - camera.position.y) > halfH) continue;
            float depth = view.depth(b.transform.pos);
            float alpha = b.seeThrough == null ? 1
                : b.seeThrough.update(behind.hidden(screen.x, screen.y, depth), delta);
            queue.add(new SpriteDraw(b.transform, b.looks.get(view.quarters() % b.looks.size()), 0, false, 0, b.layer,
                depth, 0, alpha, false, 1, 1, 0));
        }
        for (var s : floatShadows.all()) {
            queue.add(new FloatShadowDraw(s.f(), s.g(), s.surface(), floatMasks.mask(floatShadows, s, view),
                floatMasks.alpha(s), flat.pieceDepth(s.f(), s.g(), s.surface(), ShadowQueue.SHADOW_BIAS)));
        }
    }

    /**
     * Queues an entity's sprite, its shadow, its light beam and its guard's wall, unless it is dying and flickered out this frame.
     */
    private void queueEntity(Entity e, TransformComponent t, VisualComponent v) {
        // The server's facing is for the unturned view; things without one always show their front.
        var direction = e.getComponent(FacingComponent.class).map(f -> view.facing(f.direction))
            .orElse(FacingComponent.Direction.DOWN_RIGHT);
        var animator = e.getComponent(AnimatorComponent.class);
        var clip = v.clip(animator.map(AnimatorComponent::action).orElse(Action.IDLE));
        // Hidden from this side, as a door behind its wall.
        if (clip.facing(direction) == null) return;
        float clipTime = animator.map(AnimatorComponent::time).orElse(time);
        float flash = e.getComponent(HitFlashComponent.class).map(HitFlashComponent::intensity).orElse(0f);
        var dying = e.getComponent(DyingComponent.class);
        if (dying.isPresent() && !dying.get().visible()) return;
        flash = Math.max(flash, dying.map(DyingComponent::flash).orElse(0f));
        float alpha = dying.map(DyingComponent::alpha).orElse(1f)
            * (e.hasComponent(HiddenComponent.class) ? HIDDEN_ALPHA : 1f);
        var onGround = e.getComponent(GroundDepthComponent.class);
        boolean point = onGround.isPresent();
        e.getComponent(ShadowComponent.class).ifPresent(s -> flat.shadow(t, s, alpha, point));
        float depth = point
            // A tile back on each view axis is 2 less depth.
            ? view.depth(ground.set(t.pos.x, t.pos.y, flat.surface(t.pos.x, t.pos.y, t.pos.z))) - 2 * onGround.get().back()
            : actorDepth.of(t.pos);
        e.getOrAdd(DrawDepthComponent.class, DrawDepthComponent::new).depth = depth;
        e.getComponent(LightBeamComponent.class)
            .ifPresent(b -> queue.add(new BeamDraw(t, b, depth - BeamDraw.BIAS)));
        e.getComponent(GuardWallComponent.class).ifPresent(wall -> {
            // Only the own hero has an aim here, ahead of the server's.
            var dir = e.getComponent(AimComponent.class).map(aim -> aim.dir).orElse(wall.dir);
            queue.add(new GuardWallDraw(t, dir, wall.arc, false, alpha, depth - GuardWallDraw.BIAS));
            queue.add(new GuardWallDraw(t, dir, wall.arc, true, alpha, depth + GuardWallDraw.BIAS));
        });
        queue.add(new SpriteDraw(t, clip.facing(direction), clip.bob(), clip.mirrors(direction), clipTime,
            v.layer(), depth, flash, alpha, v.outlined(), v.scaleX * v.size, v.scaleY * v.size,
            // Position as phase, so a pile of coins does not bob in lockstep.
            e.getComponent(HoverBobComponent.class).map(b -> b.lift(time, t.pos.x + t.pos.y)).orElse(0f)));
    }

    /**
     * Draws the sorted queue, with what lies on the floor right after the floor layer.
     */
    private void draw() {
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        painter.scale = Iso.scale(viewport);
        painter.time = time;
        shader.begin();
        batch.begin();
        boolean floorDrawn = false;
        for (var d : queue) {
            if (!floorDrawn && d.layer() > VisualComponent.FLOOR) {
                flat.drawFloor(painter);
                floorDrawn = true;
            }
            d.draw(painter);
        }
        if (!floorDrawn) flat.drawFloor(painter);
        batch.end();
        shader.end();
    }

    @Override
    public void dispose() {
        shader.dispose();
        domes.dispose();
        textures.dispose();
        floatMasks.dispose();
    }

    /**
     * A level block or decoration: a sprite that never moves, with one look per view quarter or one for all.
     * {@code seeThrough} is null for one that is always opaque.
     */
    private record Scenery(TransformComponent transform, List<Animation<AtlasSprite>> looks, int layer,
                           SeeThrough seeThrough) {
    }
}
