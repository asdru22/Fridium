package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Campfire;
import io.github.asdru22.fridium.entities.Chest;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.level.BossMarkers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How a {@link Match} spawns each prop maps may place. A new one needs a line here; the constructor refuses to finish
 * without one per {@link Props#placeable}.
 */
final class PropSpawners {
    private final Map<PropDef, PropSpawner> spawners = new HashMap<>();

    /**
     * Spawns into {@code world} what stands at {@code place}, as {@code recorder} says it was left, players being told
     * apart by {@code ids}.
     */
    PropSpawners(World world, Place place, LevelRecorder recorder, PlayerIds ids) {
        // Where there is a boss, its chests and NPCs come only once it is dead.
        var bosses = BossMarkers.of(place.level());
        spawners.put(Props.CHEST, at -> List.of(Chest.spawn(world, LootTables.get(at.ref()), bosses, at.f(), at.g())));
        spawners.put(Props.CAMPFIRE, at -> Campfire.spawn(world, recorder.warmedAt(at), ids, at.f(), at.g()));
        spawners.put(Props.DOOR, at -> {
            var exit = place.doors().get(at);
            return exit == null ? List.of() : List.of(Door.spawn(world, exit.to(), exit.way().look, exit.way().opens,
                at.f(), at.g(), at.facing()));
        });
        // What an NPC sells or did is kept in the room's state, which a level that counts for nothing does not save.
        boolean npcs = place.rules().recorded();
        spawners.put(Props.NPC, at -> npcs ? List.of(Npc.spawn(world, Npcs.get(at.ref()), bosses, at.f(), at.g()))
            : List.of());
        for (var prop : Props.placeable())
            if (!spawners.containsKey(prop)) throw new IllegalStateException("No spawner for prop " + prop);
    }

    /**
     * Spawns {@code at} as its kind's {@link PropSpawner} does.
     */
    List<Entity> spawn(PlacedProp at) {
        return spawners.get(at.prop()).spawn(at);
    }
}
