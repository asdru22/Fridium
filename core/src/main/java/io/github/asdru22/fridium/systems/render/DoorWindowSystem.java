package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.Ui;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/**
 * Client side, host only: clicking a door that waits for away players opens a window listing them, each with a button
 * to leave that player's hero behind, which asks once more before it sends {@link Protocol.LeaveBehind}. The window
 * closes with its close button, {@link #back}, or once the door waits for nobody. Sizes are in game pixels. Add it
 * after the HUD.
 */
public final class DoorWindowSystem implements GameSystem {
    private static final int PAD = 6, ROW = 14, BUTTON_W = 78, WIDTH = 226;
    /**
     * Game pixels from a row's bottom to its text's baseline, level with the text of a button in it.
     */
    private static final int BASELINE = (ROW - 2 - PixelFont.HEIGHT) / 2;

    private final GamePixels canvas;
    private final Controls controls;
    private final Ui ui;
    private final GameClient client;
    /**
     * Network id of the thing under the cursor, or -1.
     */
    private final IntSupplier hovered;
    /**
     * Whether something else over the game takes the mouse.
     */
    private final BooleanSupplier covered;
    private final Rectangle bounds = new Rectangle();
    /**
     * The door shown, or null while closed.
     */
    private Entity door;
    /**
     * The player waiting for confirmation to be left behind, or null.
     */
    private String leaving;
    /**
     * Index of {@link #leaving} in the door's list.
     */
    private int leavingIndex;

    public DoorWindowSystem(GamePixels canvas, Controls controls, Ui ui, GameClient client, IntSupplier hovered,
                            BooleanSupplier covered) {
        this.canvas = canvas;
        this.controls = controls;
        this.ui = ui;
        this.client = client;
        this.hovered = hovered;
        this.covered = covered;
    }

    public boolean isOpen() {
        return door != null;
    }

    /**
     * Goes back one step: out of the confirmation, else closes the window. False if it was closed already.
     */
    public boolean back() {
        if (door == null) return false;
        if (leaving != null) leaving = null;
        else door = null;
        return true;
    }

    @Override
    public void update(World world, float delta) {
        if (door == null) {
            if (!covered.getAsBoolean() && controls.justPressed(Action.ATTACK)) door = lockedDoor(world);
            // Drawn from the next frame on: the click that opens the window must not also press a button in it.
            if (door != null) ui.modal();
            return;
        }
        var state = door.getComponent(DoorStateComponent.class).orElse(null);
        if (!world.contains(door) || state == null || state.open()) {
            door = null;
            leaving = null;
            return;
        }
        ui.modal();
        var kit = canvas.kit();
        kit.beginScreen();
        if (leaving != null) confirm();
        else list(state.waiting);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    /**
     * The door under the cursor if it waits for someone, or null.
     */
    private Entity lockedDoor(World world) {
        int id = hovered.getAsInt();
        if (id < 0) return null;
        return world.find(ReplicaComponent.class, DoorStateComponent.class, (e, r, d) -> r.id == id && !d.open())
            .orElse(null);
    }

    private void list(List<String> waiting) {
        int h = PAD * 3 + ROW * (waiting.size() + 2);
        int x = (canvas.width() - WIDTH) / 2, y = (canvas.height() - h) / 2;
        canvas.framed(x, y, WIDTH, h, Palette.PANEL, Palette.OUTLINE);
        int top = y + h - PAD - ROW;
        canvas.text(Text.get(Txt.DOOR_TITLE), x + PAD, top + BASELINE, Palette.GOLD);
        for (int i = 0; i < waiting.size(); i++) {
            int rowY = top - ROW * (i + 1);
            canvas.text(waiting.get(i), x + PAD, rowY + BASELINE, Color.WHITE);
            if (ui.button(place(x + WIDTH - PAD - BUTTON_W, rowY), Txt.DOOR_LEAVE_BEHIND, true)) {
                leaving = waiting.get(i);
                leavingIndex = i;
            }
        }
        if (ui.button(place(x + (WIDTH - BUTTON_W) / 2, y + PAD), Txt.DOOR_CLOSE, true)) door = null;
    }

    private void confirm() {
        int h = PAD * 3 + ROW * 3;
        int x = (canvas.width() - WIDTH) / 2, y = (canvas.height() - h) / 2;
        canvas.framed(x, y, WIDTH, h, Palette.PANEL, Palette.OUTLINE);
        canvas.center(Text.get(Txt.DOOR_LEAVE_CONFIRM, leaving), x + WIDTH / 2, y + h - PAD - ROW + BASELINE, Color.WHITE);
        canvas.center(Text.get(Txt.DOOR_LEAVE_WARNING), x + WIDTH / 2, y + h - PAD - 2 * ROW + BASELINE, Palette.GOLD);
        int gap = 4, left = x + WIDTH / 2 - gap / 2 - BUTTON_W;
        if (ui.button(place(left, y + PAD), Txt.DOOR_LEAVE_BEHIND, true)) {
            var message = new Protocol.LeaveBehind();
            message.index = leavingIndex;
            message.name = leaving;
            client.send(message);
            leaving = null;
        } else if (ui.button(place(left + BUTTON_W + gap, y + PAD), Txt.HOST_CANCEL, true)) leaving = null;
    }

    private Rectangle place(int x, int y) {
        return bounds.set(x, y, BUTTON_W, ROW - 2);
    }
}
