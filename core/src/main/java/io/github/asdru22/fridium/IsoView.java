package io.github.asdru22.fridium;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;

/**
 * Client side: how one player sees the world, {@link Iso}'s projection after turning the world around a center in
 * quarter turns, as if the camera walked around it. Logic stays in world space; everything that converts between
 * world and screen on the client goes through here, so a turn moves all of it together. The server has no view: it
 * never turns. A turn takes {@link #TURN_SECONDS}, during which tiles are drawn between their places.
 */
public final class IsoView {
    private static final float TURN_SECONDS = 0.3f;

    private final float centerF;
    private final float centerG;
    /**
     * Degrees, counterclockwise seen from above; whole quarter turns once settled.
     */
    private float from, to, angle;
    private float elapsed = TURN_SECONDS;
    private float cos = 1, sin = 0;
    private final Vector2 view = new Vector2();

    /**
     * Turns around (centerF, centerG), in tiles.
     */
    public IsoView(float centerF, float centerG) {
        this.centerF = centerF;
        this.centerG = centerG;
    }

    /**
     * Turns around the middle of {@code level}.
     */
    public static IsoView of(Level level) {
        return new IsoView((level.width() - 1) / 2f, (level.height() - 1) / 2f);
    }

    /**
     * Starts turning by {@code quarters} quarter turns from where the current turn ends.
     */
    public void turn(int quarters) {
        from = angle;
        to += quarters * 90;
        elapsed = 0;
    }

    public void update(float delta) {
        elapsed = Math.min(TURN_SECONDS, elapsed + delta);
        angle = MathUtils.lerp(from, to, Interpolation.smooth.apply(elapsed / TURN_SECONDS));
        cos = MathUtils.cosDeg(angle);
        sin = MathUtils.sinDeg(angle);
        if (!turning()) {
            // Exact quarter turns, so settled tiles land on whole positions.
            cos = Math.round(cos);
            sin = Math.round(sin);
        }
    }

    /**
     * Whether a turn is under way: tiles are between their places.
     */
    public boolean turning() {
        return elapsed < TURN_SECONDS;
    }

    /**
     * The view's position of world point (f, g).
     */
    public Vector2 toView(float f, float g, Vector2 out) {
        float df = f - centerF, dg = g - centerG;
        return out.set(cos * df - sin * dg + centerF, sin * df + cos * dg + centerG);
    }

    /**
     * The world point at the view's position (f, g).
     */
    public Vector2 fromView(float f, float g, Vector2 out) {
        float df = f - centerF, dg = g - centerG;
        return out.set(cos * df + sin * dg + centerF, -sin * df + cos * dg + centerG);
    }

    /**
     * The view's direction of world direction (df, dg).
     */
    public Vector2 dirToView(float df, float dg, Vector2 out) {
        return out.set(cos * df - sin * dg, sin * df + cos * dg);
    }

    /**
     * The world direction of the view's direction (df, dg).
     */
    public Vector2 dirFromView(float df, float dg, Vector2 out) {
        return out.set(cos * df + sin * dg, -sin * df + cos * dg);
    }

    /**
     * Where world point {@code pos} is drawn, in game pixels, as {@link Iso#toScreen}.
     */
    public Vector2 toScreen(Vector3 pos, Vector2 out) {
        toView(pos.x, pos.y, view);
        return out.set(Iso.screenX(view.x, view.y), Iso.screenY(view.x, view.y, pos.z));
    }

    /**
     * How world vector (f, g, h) looks on screen, in pixels.
     */
    public Vector2 screenDir(float f, float g, float h, Vector2 out) {
        dirToView(f, g, view);
        return out.set(Iso.screenX(view.x, view.y), Iso.screenY(view.x, view.y, h));
    }

    /**
     * Higher means closer to the camera, so drawn later.
     */
    public float depth(Vector3 pos) {
        return depth(pos.x, pos.y, pos.z);
    }

    public float depth(float f, float g, float h) {
        toView(f, g, view);
        return Iso.depth(view.x, view.y, h);
    }

    /**
     * The world point at height {@code h} drawn at screen point (x, y), as {@link Iso#screenToWorld}.
     */
    public Vector2 screenToWorld(float x, float y, float h, Vector2 out) {
        Iso.screenToWorld(x, y, h, out);
        return fromView(out.x, out.y, out);
    }

    /**
     * The world direction on the floor of screen vector (dx, dy), as {@link Iso#screenToWorldDir}.
     */
    public Vector2 screenToWorldDir(float dx, float dy, Vector2 out) {
        Iso.screenToWorldDir(dx, dy, out);
        return dirFromView(out.x, out.y, out);
    }

    /**
     * Quarter turns counterclockwise from the unturned view, 0 to 3: the nearest one while a turn is under way, so
     * sprites that show a direction switch halfway through it.
     */
    public int quarters() {
        return Math.floorMod(Math.round(angle / 90), 4);
    }

    /**
     * How an entity facing {@code facing}, a direction in the unturned view as the server keeps it, looks in this
     * view: the facing of its world direction turned by the nearest quarter turn.
     */
    public Direction facing(Direction facing) {
        int quarters = quarters();
        float f = facing.worldF, g = facing.worldG;
        for (int i = 0; i < quarters; i++) {
            float turned = -g;
            g = f;
            f = turned;
        }
        return facing.towardWorld(f, g);
    }
}
