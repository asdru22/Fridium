package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/**
 * Client side, host only: when the window of a door that waits for away players is open, and what it does. Clicking such
 * a door opens it; leaving a player's hero behind is asked once more before {@link Protocol.LeaveBehind} is sent. It
 * closes with {@link #close}, {@link #back}, or once the door waits for nobody. {@link DoorWindow} shows it. Add it before
 * {@link StageSystem}.
 */
public final class DoorWindowSystem implements GameSystem {
    private final Controls controls;
    private final Consumer<Protocol.LeaveBehind> send;
    /**
     * Network id of the thing under the cursor, or -1.
     */
    private final IntSupplier hovered;
    /**
     * Whether something else over the game takes the mouse.
     */
    private final BooleanSupplier covered;
    private final Consumer<SoundRef> speaker;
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

    public DoorWindowSystem(Controls controls, Consumer<Protocol.LeaveBehind> send, IntSupplier hovered,
                            BooleanSupplier covered, Consumer<SoundRef> speaker) {
        this.controls = controls;
        this.send = send;
        this.hovered = hovered;
        this.covered = covered;
        this.speaker = speaker;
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
        else close();
        return true;
    }

    public void close() {
        if (door != null) speaker.accept(Sounds.UI_CLOSE);
        door = null;
        leaving = null;
    }

    /**
     * The players the door waits for; none while closed.
     */
    public List<String> waiting() {
        if (door == null) return List.of();
        return door.getComponent(DoorStateComponent.class).map(state -> state.waiting).orElse(List.of());
    }

    /**
     * The player waiting for confirmation to be left behind, or null.
     */
    public String leaving() {
        return leaving;
    }

    /**
     * Asks whether to leave the hero of the player at {@code index} of {@link #waiting} behind, if there still is one.
     */
    public void ask(int index) {
        var waiting = waiting();
        if (index >= waiting.size()) return;
        leaving = waiting.get(index);
        leavingIndex = index;
    }

    /**
     * Leaves the hero of the player {@link #ask asked} about behind.
     */
    public void confirm() {
        if (leaving == null) return;
        var message = new Protocol.LeaveBehind();
        message.index = leavingIndex;
        message.name = leaving;
        send.accept(message);
        leaving = null;
    }

    @Override
    public void update(World world, float delta) {
        if (door == null) {
            if (!covered.getAsBoolean() && controls.justPressed(Action.ATTACK)) door = lockedDoor(world);
            if (door != null) speaker.accept(Sounds.UI_OPEN);
            return;
        }
        var state = door.getComponent(DoorStateComponent.class).orElse(null);
        if (!world.contains(door) || state == null || state.open()) close();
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
}
