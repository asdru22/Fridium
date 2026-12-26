package io.github.asdru22.fridium.systems.level;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.UnkillableComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.KeeperComponent;
import io.github.asdru22.fridium.components.level.SpawnMarkerComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.Marker;

import java.util.HashMap;

/**
 * Server side: a door is {@link DoorComponent#shut} while a mob from one of its {@link DoorComponent#keepers} lives,
 * and marks that mob a {@link KeeperComponent}. A dying mob lives no longer: the door opens in the tick the last one
 * starts dying, not when its death animation ends. A mob nothing can kill keeps no door. Derived from the mobs in the
 * world alone, so nothing of it is saved. Add it after {@link io.github.asdru22.fridium.systems.combat.DeathSystem} and
 * before {@link io.github.asdru22.fridium.systems.hold.HoldSystem}.
 */
public final class DoorLockSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        var living = new HashMap<Marker, Entity>();
        world.eachEntity(SpawnMarkerComponent.class, HealthComponent.class, (mob, from, health) -> {
            if (!health.isDead() && !mob.hasComponent(DyingComponent.class)
                && !mob.hasComponent(UnkillableComponent.class)) living.put(from.marker(), mob);
        });
        world.each(DoorComponent.class, door -> {
            door.shut = false;
            for (var marker : door.keepers) {
                var mob = living.get(marker);
                if (mob == null) continue;
                door.shut = true;
                mob.getOrAdd(KeeperComponent.class, KeeperComponent::new);
            }
        });
    }
}
