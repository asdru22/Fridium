package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

import java.util.function.IntSupplier;

/**
 * A {@link Stage} on the shared batch whose unit is one font pixel, {@code size} whole window pixels wide, so text stays
 * sharp and sizes are written in font pixels. It is its own input processor. Its owner calls {@link #resize} and
 * {@link #render}; disposing it leaves the batch alone.
 */
public final class UiStage extends Stage {
    private final IntSupplier size;
    private final ScreenViewport viewport;
    private final Table table = new Table();
    private final Vector2 mouse = new Vector2();
    private Runnable after;
    private int pixels = 1;

    public UiStage(UiSkin skin, IntSupplier size) {
        this(new ScreenViewport(), skin.kit().batch(), size);
    }

    /**
     * For tests, whose {@code viewport} needs no window.
     */
    UiStage(ScreenViewport viewport, Batch batch, IntSupplier size) {
        super(viewport, batch);
        this.size = size;
        this.viewport = viewport;
        addActor(table);
    }

    /**
     * The table filling the stage. Its size is rounded down to whole font pixels, which {@code setFillParent} does not
     * do: in a window of an odd size, what it centres would land between two pixels.
     */
    public Table table() {
        return table;
    }

    /**
     * Fits a window of {@code width} by {@code height} pixels, asking for the size again.
     */
    public void resize(int width, int height) {
        pixels = size.getAsInt();
        viewport.setUnitsPerPixel(1f / pixels);
        viewport.update(width, height, true);
        for (var actor : getActors()) {
            actor.setSize(width / pixels, height / pixels);
            invalidate(actor);
        }
    }

    /**
     * Has everything measure itself again: what draws at a size of its own depends on {@link #pixels}.
     */
    private static void invalidate(Actor actor) {
        if (actor instanceof Layout layout) layout.invalidate();
        if (actor instanceof Group group) for (var child : group.getChildren()) invalidate(child);
    }

    /**
     * Window pixels per font pixel as last {@link #resize}d.
     */
    public int pixels() {
        return pixels;
    }

    /**
     * Shows {@code cover} over everything else, filling the stage as {@link #table} does, until it is removed.
     */
    public void cover(Actor cover) {
        addActor(cover);
        cover.setSize(table.getWidth(), table.getHeight());
    }

    /**
     * Starts hearing input, all of it.
     */
    public void listen() {
        Gdx.input.setInputProcessor(this);
        findMouse();
    }

    /**
     * Tells the stage where the mouse is without an event, so a button under a mouse at rest looks hovered, but no list
     * moves its highlight: a drag of nothing does that. Call it when the stage starts hearing input.
     */
    public void findMouse() {
        touchDragged(Gdx.input.getX(), Gdx.input.getY(), 0);
    }

    /**
     * Stops hearing input, unless someone else does already.
     */
    public void ignore() {
        if (Gdx.input.getInputProcessor() == this) Gdx.input.setInputProcessor(null);
    }

    /**
     * Runs {@code action} once the frame is drawn: the only way out of a listener, as listeners run while the stage hands
     * out events and must not switch screens, which disposes the stage. One action runs a frame, the first asked for:
     * the others were aimed at what it may have replaced.
     */
    public void later(Runnable action) {
        if (after == null) after = action;
    }

    /**
     * Has the stage {@code actor} is on run {@code action} {@link #later(Runnable)}. For the listeners of widgets, which
     * are only ever on a stage of this class.
     */
    static void later(Actor actor, Runnable action) {
        ((UiStage) actor.getStage()).later(action);
    }

    /**
     * Acts and draws, then runs what {@link #later} got. Call it last in the frame: it may dispose this stage.
     */
    public void render(float delta) {
        viewport.apply();
        act(delta);
        draw();
        getBatch().setColor(Color.WHITE);
        var action = after;
        after = null;
        if (action != null) action.run();
    }

    /**
     * Whether the mouse is over an actor right now, so a click is for the stage and not for what lies under it.
     */
    public boolean takesMouse() {
        return underMouse() != null;
    }

    private Actor underMouse() {
        screenToStageCoordinates(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        return hit(mouse.x, mouse.y, true);
    }

    /**
     * Gives the wheel to what is under the mouse, and to what has the scroll focus if that has no use for it: a list gets
     * the focus from any press on it, and must not keep the wheel from another the mouse moved to. Returns false if
     * nothing used it.
     */
    @Override
    public boolean scrolled(float amountX, float amountY) {
        var focus = getScrollFocus();
        var under = underMouse();
        if (under == null) return super.scrolled(amountX, amountY);
        setScrollFocus(under);
        boolean used = super.scrolled(amountX, amountY);
        if (getScrollFocus() == under) setScrollFocus(focus);
        return used || focus != null && super.scrolled(amountX, amountY);
    }
}
