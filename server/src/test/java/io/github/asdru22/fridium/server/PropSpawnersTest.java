package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.server.route.Exit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What stands on a map gets its entities, in a whole {@link Match}.
 */
class PropSpawnersTest {
    private static final RoomId ROOM = RoomId.spine(2);
    private static final Map<Ref, String> NAMED = Map.of(Ref.TABLE, LootTables.CHEST_ID, Ref.EXIT, "main",
        Ref.NPC, Npcs.MERCHANT.id());
    /**
     * One of every prop maps may place, in a row, each naming the first thing it may.
     */
    private static final List<PlacedProp> PROPS = Props.placeable().stream().map(prop -> new PlacedProp(prop,
        2 * Props.placeable().indexOf(prop) + 1, 1, NAMED.get(prop.placing().ref()), 1)).toList();

    private static Match match(boolean leading) {
        int width = 2 * PROPS.size() + 1;
        var b = Level.builder(width, 3);
        for (int f = 0; f < width; f++) for (int g = 0; g < 3; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        for (var prop : PROPS) b.place(prop);
        var level = b.build();
        var doors = new LinkedHashMap<PlacedProp, Exit>();
        if (leading) for (var door : level.props(Props.DOOR)) doors.put(door, new Exit(Exit.Way.MAIN, RoomId.spine(3)));
        return new Match(new Place(ROOM, level, doors, null, LevelRules.RUN), new LevelState(7), PartySize.SOLO,
            new RecordingOutbox(1), new SplittableRandom(1), new GameRecord());
    }

    @Test
    void everyPropAMapPlacesIsSpawnedWhereItSaysWithItsMarkOfTheMap() {
        var world = match(true).world();
        for (var prop : PROPS) {
            var spawned = new ArrayList<Entity>();
            world.eachEntity(PlacedComponent.class, TransformComponent.class, (e, from, t) -> {
                if (!from.as().equals(prop)) return;
                assertEquals(prop.f(), t.pos.x, prop.id());
                assertEquals(prop.g(), t.pos.y, prop.id());
                spawned.add(e);
            });
            assertFalse(spawned.isEmpty(), prop.id());
            for (var e : spawned) {
                assertEquals(prop.id(), e.getComponent(NetKindComponent.class).orElseThrow().look());
                assertEquals(prop.facing(), e.getComponent(FacingComponent.class).map(f -> f.direction).orElse(null), prop.id());
            }
        }
    }

    @Test
    void aDoorThatLeadsNowhereIsNotThere() {
        assertTrue(match(false).world().first(DoorComponent.class).isEmpty());
    }
}
