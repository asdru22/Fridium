package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.inventory.DoorComponent;
import io.github.asdru22.fridium.components.inventory.DoorStateComponent;
import io.github.asdru22.fridium.components.render.ItemLabelComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.server.route.Content;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.List;

/**
 * Who a door waits for before it opens: {@link DoorComponent#waiting} into the replica's {@link DoorStateComponent},
 * and its hover name, which lists them, or for a door into a branch says what the branch's first room holds.
 */
final class DoorField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(DoorComponent.class).ifPresent(door -> {
            s.waiting = door.waiting.toArray(String[]::new);
            s.holds = door.holds == null ? null : door.holds.held().stream().map(Content::id).toArray(String[]::new);
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.waiting == null) return;
        var door = e.getComponent(DoorStateComponent.class).orElse(null);
        if (door == null) return;
        door.waiting = List.of(b.waiting);
        door.holds = b.holds == null ? null : List.of(b.holds);
        var name = name(door);
        if (name.equals(door.label)) return;
        door.label = name;
        e.addComponent(ItemLabelComponent.class, new ItemLabelComponent(name, Door.REACH));
    }

    /**
     * Who the door waits for if anyone, else what a door into a branch leads to, else just that it is a door.
     */
    private static String name(DoorStateComponent door) {
        if (!door.open()) return Text.get(Txt.DOOR_WAITING, String.join(", ", door.waiting));
        if (door.holds == null) return Text.get(Txt.DOOR_NAME);
        var held = door.holds.stream().map(id -> Text.get(Content.named(id).label())).toList();
        return Text.get(Txt.DOOR_BRANCH, held.isEmpty() ? Text.get(Txt.DOOR_HOLDS_NONE) : String.join(", ", held));
    }
}
