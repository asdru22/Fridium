package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.content.props.DoorLook;

import java.util.List;
import java.util.Set;

/**
 * Server side, on a door: holding it takes the whole party to room {@link #to}, once nobody is
 * {@link #waiting awaited} and no mob keeps it {@link #shut}.
 */
public final class DoorComponent implements Component {
    /**
     * The room of the run it leads to.
     */
    public final RoomId to;
    /**
     * How it looks, as its exit's way says; sent as the replica's look ({@code EntityState.look}).
     */
    public final DoorLook look;
    /**
     * Names of the players the door waits for, in the order the game lists them; empty when it is open.
     */
    public List<String> waiting = List.of();
    /**
     * The mob markers whose mobs keep it shut while they live, as its exit's way says
     * ({@link io.github.asdru22.fridium.server.lock.DoorLock}); empty for a door no fight shuts.
     */
    public Set<Marker> keepers = Set.of();
    /**
     * Whether a mob of {@link #keepers} lives, as {@link io.github.asdru22.fridium.systems.level.DoorLockSystem} saw it
     * this tick. A shut door can still be held, so the hero is told why nothing happens.
     */
    public boolean shut;
    /**
     * Whether holding it ever takes the party through: false for an entrance, which only marks where heroes arrive.
     */
    public final boolean opens;

    public DoorComponent(RoomId to, DoorLook look, boolean opens) {
        this.to = to;
        this.look = look;
        this.opens = opens;
    }

    public DoorComponent(RoomId to, DoorLook look) {
        this(to, look, true);
    }

    public boolean open() {
        return opens && waiting.isEmpty();
    }
}
