package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.looks.ClientSprites;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * The creative mode's workings, fed input by {@link io.github.asdru22.fridium.screens.CreativeScreen}: moves, zooms
 * and turns the camera, finds what is under the cursor, and puts down or takes away with the chosen {@link Tool}.
 * Holding a mouse button paints: when the click was on a tile's top face, the stroke goes on over every tile whose top
 * is at the height of the first one, so a drag lays or clears one layer. It finds those tiles on that height's plane, not by what is in front, so a block
 * the stroke just placed never turns it toward its neighbours. Zoom keeps a whole number of window pixels per game pixel, so blocks stay crisp.
 */
public final class Editor implements Disposable {
    /**
     * Window pixels per second the camera moves with the keys.
     */
    private static final float PAN_SPEED = 600;
    private static final int MIN_PIXEL = 1, MAX_PIXEL = 8;
    /**
     * Longest map name, in characters.
     */
    private static final int MAX_NAME = 24;
    /**
     * Window height per HUD font pixel: about 2 in the default window.
     */
    private static final int HUD_DIVISOR = 300;

    private final EditorSession session;
    private final IsoView rotation;
    private final BlockPicker picker = new BlockPicker();
    private final EditorRenderer renderer;
    private final EditorHud hud;
    /**
     * World point the camera looks at, on the floor.
     */
    private final Vector2 focus;
    private final Vector2 view = new Vector2();
    private final Vector2 against = new Vector2();
    /**
     * Window pixels per game pixel; 0 until the first {@link #resize}.
     */
    private int pixel;
    private BlockPicker.Hit hover;
    private Tool.Target target;
    /**
     * The name being typed to save as, or null when not saving.
     */
    private StringBuilder prompt;
    /**
     * The mouse button painting, or null; the stroke goes on over tiles whose top is at {@link #strokeTop}.
     */
    private Boolean strokeApplies;
    private float strokeTop;
    /**
     * How many blocks the first tile had. Taking away goes on only over tiles with as many, so that clearing bushes
     * digs no holes beside them.
     */
    private int strokeBlocks;
    /**
     * Whether the stroke goes on past its first tile: only when it began on a tile's top face.
     */
    private boolean strokeLayer;
    private final Set<Long> stroked = new HashSet<>();

    /**
     * Edits {@code map}, saved before as {@code name}, or a new map when {@code name} is null.
     */
    public Editor(PixelKit kit, ClientSprites sprites, EditorMap map, String name) {
        var looks = new PlacedLooks(new MarkerLooks(sprites), new PropLooks(sprites.props()));
        var tools = new ArrayList<Tool>();
        for (var block : Blocks.all()) tools.add(new BlockTool(block, sprites.tiles()));
        for (var kind : MarkerKind.values()) tools.add(new MarkerTool(kind, looks));
        for (var prop : Props.placeable()) tools.add(new PropTool(prop, looks));
        session = new EditorSession(map, tools, name);
        rotation = new IsoView((map.width() - 1) / 2f, (map.height() - 1) / 2f);
        focus = new Vector2((map.width() - 1) / 2f, (map.height() - 1) / 2f);
        renderer = new EditorRenderer(kit.batch(), sprites.tiles(), looks);
        hud = new EditorHud(kit);
    }

    /**
     * Whether the player may leave now; false after warning of unsaved changes, for it to ask again.
     */
    public boolean leave() {
        return session.leave();
    }

    public void say(String message) {
        session.say(message);
    }

    /**
     * The map as it is now, as a level to play, or null after saying why it cannot be played (a marker over a hole, say).
     */
    public Level playable() {
        try {
            return session.map.toLevel();
        } catch (IllegalArgumentException e) {
            session.say(Text.get(Txt.EDITOR_CANNOT_PLAY, e.getMessage()));
            return null;
        }
    }

    /**
     * Closes the save prompt; false if it was not open, so ESC goes on to leave.
     */
    public boolean back() {
        if (prompt == null) return false;
        prompt = null;
        return true;
    }

    public boolean prompting() {
        return prompt != null;
    }

    /**
     * Opens the prompt for the name to save as, filled with the map's name.
     */
    public void prompt() {
        var name = session.name();
        prompt = new StringBuilder(name == null || name.equals(MapFiles.TESTROOM) ? "" : name);
    }

    /**
     * Adds a typed character to the save prompt; false when it is not open.
     */
    public boolean type(char c) {
        if (prompt == null) return false;
        if (c == ' ') c = '_';
        if (prompt.length() < MAX_NAME && !MapFiles.clean(String.valueOf(c)).isEmpty()) prompt.append(c);
        return true;
    }

    /**
     * Deletes the last character of the save prompt.
     */
    public void erase() {
        if (prompt != null && !prompt.isEmpty()) prompt.setLength(prompt.length() - 1);
    }

    /**
     * Saves as the name in the prompt and closes it; it stays open for a name that would replace another map, until
     * confirmed again.
     */
    public void confirm() {
        if (prompt != null && session.save(prompt.toString())) prompt = null;
    }

    /**
     * Turns what is put down from now on one quarter turn further.
     */
    public void turnPlacing() {
        session.turnPlacing();
    }

    /**
     * Turns the view by {@code quarters} quarter turns around the point looked at.
     */
    public void turn(int quarters) {
        rotation.turn(quarters);
    }

    /**
     * Takes back the last change; ignored mid-stroke.
     */
    public void undo() {
        if (strokeApplies != null) return;
        session.say(session.undo() ? Text.get(Txt.EDITOR_UNDONE) : Text.get(Txt.EDITOR_NOTHING_TO_UNDO));
    }

    /**
     * Chooses the tool for what is under the cursor, like a pick block.
     */
    public void pick() {
        if (hover != null) session.pick(hover);
    }

    public void cycle(int step) {
        session.cycle(step);
    }

    public void select(int index) {
        session.select(index);
    }

    /**
     * Opens or closes the grid of every tool at the side.
     */
    public void toggleGrid() {
        hud.toggleGrid();
    }

    /**
     * Scrolls the tool grid when window point (x, y), y up, is on it, else zooms out by {@code notches}.
     */
    public void scroll(float notches, int x, int y) {
        if (!hud.scroll(x, y, notches)) zoom(notches > 0 ? -1 : 1);
    }

    /**
     * Zooms in by {@code step} window pixels per game pixel; negative zooms out.
     */
    public void zoom(int step) {
        pixel = MathUtils.clamp(pixel + step, MIN_PIXEL, MAX_PIXEL);
    }

    /**
     * Moves the camera along screen direction {@code dir}, whose length is the seconds the keys were held.
     */
    public void pan(Vector2 dir) {
        panPixels(dir.x * PAN_SPEED / pixel, dir.y * PAN_SPEED / pixel);
    }

    /**
     * Picks the zoom that shows the default area when first shown.
     */
    public void resize(Viewport viewport) {
        if (pixel == 0) pixel = MathUtils.clamp(Math.round(Iso.viewportScale(viewport)), MIN_PIXEL, MAX_PIXEL);
    }

    /**
     * Steps the view and acts on the mouse: (gameX, gameY) is the cursor in game pixels, (windowX, windowY) in window
     * pixels with y up, (dragX, dragY) how far it moved since the last frame, y down.
     */
    public void update(float delta, Viewport viewport, float gameX, float gameY, int windowX, int windowY,
                       int dragX, int dragY, Buttons buttons) {
        session.update(delta);
        rotation.update(delta);
        if (buttons.middle()) panPixels(-dragX / (float) pixel, dragY / (float) pixel);
        placeCamera(viewport);

        boolean onHud = hud.covers(windowX, windowY);
        hover = onHud || prompt != null || rotation.turning() ? null : picker.pick(session.map, rotation, gameX, gameY);
        target = hover == null ? null : target(hover);
        if (prompt != null) return;
        if ((buttons.leftPressed() || buttons.rightPressed()) && hud.click(session, windowX, windowY)) return;
        if (!buttons.left() && !buttons.right()) strokeApplies = null;
        if (target == null) return;
        if (buttons.leftPressed()) startStroke(true);
        else if (buttons.rightPressed()) startStroke(false);
        else if (strokeApplies != null) stroke(gameX, gameY);
    }

    public void draw(Viewport viewport) {
        var ghost = target != null && strokeApplies != Boolean.FALSE ? session.tool().ghost(session.map, target) : null;
        renderer.draw(session.map, rotation, viewport, pixel, hover, ghost);
        hud.draw(session, hover, prompt == null ? null : prompt.toString(),
            Math.max(1, Math.min(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()) / HUD_DIVISOR));
    }

    private Tool.Target target(BlockPicker.Hit hit) {
        hit.against(rotation, against);
        return new Tool.Target(hit, (int) against.x, (int) against.y, session.chosen(), session.turn(),
            rotation.quarters());
    }

    /**
     * Keeps the focus centered, through the turn, at a whole number of window pixels per game pixel.
     */
    private void placeCamera(Viewport viewport) {
        var camera = (OrthographicCamera) viewport.getCamera();
        // viewportScale, not scale: scale divides by the zoom set here, so each frame would undo the last one's.
        camera.zoom = Iso.viewportScale(viewport) / pixel;
        rotation.toView(focus.x, focus.y, view);
        float x = Iso.screenX(view.x, view.y) + Iso.SPRITE_CENTER, y = Iso.screenY(view.x, view.y, Level.FLOOR_H) + Iso.UNIT;
        camera.position.set(Iso.snap(x, pixel), Iso.snap(y, pixel), 0);
        camera.update();
    }

    /**
     * Moves the focus by (dx, dy) game pixels on screen, kept over the canvas.
     */
    private void panPixels(float dx, float dy) {
        Iso.screenToWorldDir(dx, dy, view);
        rotation.dirFromView(view.x, view.y, view);
        focus.add(view);
        focus.x = MathUtils.clamp(focus.x, 0, session.map.width() - 1);
        focus.y = MathUtils.clamp(focus.y, 0, session.map.height() - 1);
    }

    private void startStroke(boolean applies) {
        strokeApplies = applies;
        session.checkpoint();
        stroked.clear();
        strokeTop = session.map.top(tileF(target), tileG(target));
        strokeBlocks = session.map.stack(tileF(target), tileG(target)).size();
        // Only a click on a tile's top face lies on the plane the stroke paints along; from a side face or a block
        // under the top, that plane passes under the cursor at another tile, which would change too.
        strokeLayer = Tool.onTop(session.map, target.hit()) && target.f() == target.hit().f()
            && target.g() == target.hit().g();
        act(target);
    }

    /**
     * Goes on with the stroke on the tile at its height under game point (x, y).
     */
    private void stroke(float x, float y) {
        if (!strokeLayer) return;
        var hit = picker.onPlane(session.map, rotation, x, y, strokeTop);
        if (hit == null) return;
        var on = new Tool.Target(hit, hit.f(), hit.g(), session.chosen(), session.turn(), rotation.quarters());
        if (stroked.contains(key(hit.f(), hit.g())) || session.map.top(hit.f(), hit.g()) != strokeTop) return;
        if (strokeApplies || session.map.stack(hit.f(), hit.g()).size() == strokeBlocks) act(on);
    }

    private void act(Tool.Target on) {
        stroked.add(key(tileF(on), tileG(on)));
        var tool = session.tool();
        if (strokeApplies ? tool.apply(session.map, on) : tool.erase(session.map, on)) session.changed();
    }

    /**
     * The tile the stroke acts on: where a thing goes when putting down, the tile clicked when taking away.
     */
    private int tileF(Tool.Target on) {
        return strokeApplies ? on.f() : on.hit().f();
    }

    private int tileG(Tool.Target on) {
        return strokeApplies ? on.g() : on.hit().g();
    }

    private static long key(int f, int g) {
        return ((long) f << 32) | (g & 0xffffffffL);
    }

    @Override
    public void dispose() {
        renderer.dispose();
    }

    /**
     * The mouse buttons this frame: held, and pressed since the last one.
     */
    public record Buttons(boolean left, boolean leftPressed, boolean right, boolean rightPressed, boolean middle) {
    }
}
