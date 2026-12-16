package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.components.inventory.DoorStateComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.Arrays;
import java.util.List;

/**
 * Who a door waits for before it opens: {@link DoorComponent#waiting} into the replica's {@link DoorStateComponent},
 * and its hover name, which lists them.
 */
final class DoorField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(DoorComponent.class).ifPresent(door -> s.waiting = door.waiting.toArray(String[]::new));
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.waiting == null) return;
        var door = e.getComponent(DoorStateComponent.class).orElse(null);
        if (door == null || Arrays.equals(door.waiting.toArray(), b.waiting)) return;
        door.waiting = List.of(b.waiting);
        var name = door.open() ? Text.get(Txt.DOOR_NAME) : Text.get(Txt.DOOR_WAITING, String.join(", ", door.waiting));
        e.addComponent(ItemLabelComponent.class, new ItemLabelComponent(name, Door.REACH));
    }
}
