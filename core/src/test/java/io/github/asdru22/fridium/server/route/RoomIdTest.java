package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.random.Seeds;
import io.github.asdru22.fridium.server.save.GameSave;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class RoomIdTest {
    @Test
    void onlyTheSpineRoomHasIndexZeroAndTheBosssRoomFollowsItOnTheSpine() {
        assertTrue(RoomId.spine(3).spine());
        assertFalse(new RoomId(3, 1, 1).spine());
        assertEquals(new RoomId(3, 0, 1), RoomId.boss(3));
        assertTrue(RoomId.boss(3).spine() && RoomId.boss(3).boss());
        assertFalse(RoomId.spine(3).boss() || new RoomId(3, 1, 1).boss());
        assertThrows(IllegalArgumentException.class, () -> new RoomId(3, 0, 2), "the spine has two rooms at most");
        assertThrows(IllegalArgumentException.class, () -> new RoomId(3, 1, 0), "a branch starts at 1");
        assertThrows(IllegalArgumentException.class, () -> new RoomId(0, 0, 0), "the lobby is no room");
        assertThrows(IllegalArgumentException.class, () -> new RoomId(1, -1, 1));
    }

    /**
     * What is behind is forgotten, so it must be exactly the rooms no door leads back to.
     */
    @Test
    void behindIsEveryRoomOfAnEarlierDepthAndTheCampfireRoomFromTheBosss() {
        var campfire = RoomId.spine(4);
        var boss = RoomId.boss(4);
        assertTrue(campfire.behind(boss));
        assertFalse(boss.behind(campfire));
        assertFalse(boss.behind(boss) || campfire.behind(campfire));
        assertTrue(boss.behind(RoomId.spine(5)) && campfire.behind(RoomId.spine(5)));
        assertFalse(RoomId.spine(5).behind(boss));
        var side = new RoomId(2, 1, 1);
        assertFalse(side.behind(RoomId.spine(2)) || RoomId.spine(2).behind(side), "back and forth in a depth");
        assertTrue(side.behind(RoomId.spine(3)));
    }

    @Test
    void aRoomReadsBackFromItsSavedForm() {
        var room = new RoomId(4, 2, 3);
        assertEquals(room, RoomId.of(room.toSave()));
        assertEquals(RoomId.boss(4), RoomId.of(RoomId.boss(4).toSave()));
        var broken = new GameSave.SavedRoomId();
        assertThrows(IllegalArgumentException.class, () -> RoomId.of(broken));
        assertThrows(IllegalArgumentException.class, () -> RoomId.of(null));
    }

    @Test
    void eachRoomHasItsOwnSeedTheSameEveryTime() {
        assertEquals(new RoomId(2, 1, 1).seed(7), Seeds.of(7, 2, 1, 1));
        var seeds = new HashSet<Long>();
        for (int depth = 1; depth <= 4; depth++)
            for (int branch = 0; branch <= 3; branch++)
                for (int index = branch == 0 ? 0 : 1; index <= (branch == 0 ? 1 : 3); index++)
                    assertTrue(seeds.add(new RoomId(depth, branch, index).seed(7)));
        assertNotEquals(RoomId.spine(1).seed(7), RoomId.spine(1).seed(8), "another game, other rooms");
    }
}
