package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on a hero's replica: how far its player's hold on a door or a grave is, from 0 to 1 when the door
 * opens or the grave's hero comes back, as the drawn snapshots say. The cursor shows it in place of the attack bar
 * while it runs.
 */
public final class HoldStateComponent implements Component {
    public float fraction;
}
