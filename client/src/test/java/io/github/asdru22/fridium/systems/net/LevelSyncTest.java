package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LevelSyncTest {
    private final Level newest = Level.parse("P13");
    private final Level drawn = newest.copy();
    private final World world = new World();
    private final List<Integer> shown = new ArrayList<>();
    private final LevelSync sync = new LevelSync(newest, drawn).follow((w, change) -> {
        assertFalse(drawn.differs(change), "told once it is made");
        shown.add(change.f());
    });

    private void changed(int tick, int f) {
        sync.received(new TileChange(f, 0, Blocks.stack(Blocks.GRASS), null).toMessage(tick));
    }

    @Test
    void predictionHasItAtOnceAndTheScreenAtItsTick() {
        changed(10, 1);
        changed(12, 2);
        assertEquals(1, newest.top(1, 0));
        assertEquals(1, newest.top(2, 0));
        sync.show(world, 9.9f);
        assertEquals(2, drawn.top(1, 0));
        sync.show(world, 10);
        assertEquals(1, drawn.top(1, 0));
        assertEquals(4, drawn.top(2, 0));
        sync.show(world, 30);
        sync.show(world, 31);
        assertEquals(1, drawn.top(2, 0));
        assertEquals(List.of(1, 2), shown, "each once, in order");
    }

    @Test
    void followersAreToldInTheOrderTheyWereAdded() {
        var told = new ArrayList<String>();
        sync.follow((w, change) -> told.add("first")).follow((w, change) -> told.add("second"));
        changed(10, 1);
        sync.show(world, 10);
        assertEquals(List.of("first", "second"), told);
    }

    @Test
    void oneLevelCannotBeBoth() {
        assertThrows(IllegalArgumentException.class, () -> new LevelSync(newest, newest));
    }
}
