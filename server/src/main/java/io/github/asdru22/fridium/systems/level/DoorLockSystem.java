package io.github.asdru22.fridium.systems.level;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.UnkillableComponent;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.KeeperComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Server side: a door is {@link DoorComponent#shut} while a mob from one of its {@link DoorComponent#keepers} lives, and
 * so are a chest ({@link ChestComponent#keepers}) and an NPC ({@link NpcComponent#keepers}); it marks that mob a {@link KeeperComponent}. A dying mob lives no
 * longer: the door opens in the tick the last one starts dying, not when its death animation ends. A mob nothing can
 * kill keeps neither. Derived from the mobs in the world alone, so nothing of it is saved. Add it after {@link io.github.asdru22.fridium.systems.combat.DeathSystem} and
 * before {@link io.github.asdru22.fridium.systems.hold.HoldSystem}.
 */
public final class DoorLockSystem implements GameSystem {
    @Override
    public void update(World world, float delta) {
        var living = new HashMap<Placed, Entity>();
        world.eachEntity(PlacedComponent.class, HealthComponent.class, (mob, from, health) -> {
            if (!health.isDead() && !mob.hasComponent(DyingComponent.class)
                && !mob.hasComponent(UnkillableComponent.class)) living.put(from.as(), mob);
        });
        world.each(DoorComponent.class, door -> door.shut = kept(door.keepers, living));
        world.each(ChestComponent.class, chest -> chest.shut = kept(chest.keepers, living));
        world.each(NpcComponent.class, npc -> npc.shut = kept(npc.keepers, living));
    }

    /**
     * Whether a mob of {@code living} comes from one of {@code keepers}; marks each that does.
     */
    private static boolean kept(Set<Marker> keepers, Map<Placed, Entity> living) {
        boolean kept = false;
        for (var marker : keepers) {
            var mob = living.get(marker);
            if (mob == null) continue;
            kept = true;
            mob.getOrAdd(KeeperComponent.class, KeeperComponent::new);
        }
        return kept;
    }
}
