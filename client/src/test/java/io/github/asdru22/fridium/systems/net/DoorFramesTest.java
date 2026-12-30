package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.sprites.Sprites;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DoorFramesTest {
    @Test
    void showsTheShutPictureOnlyWhileTheDoorIsLocked() {
        var state = new DoorStateComponent();
        var frames = new DoorFrames<>(state, Array.with("open", "shut"));
        assertEquals("open", frames.getKeyFrames()[frames.getKeyFrameIndex(5)]);
        state.shut = true;
        assertEquals("shut", frames.getKeyFrames()[frames.getKeyFrameIndex(0)]);
        state.shut = false;
        assertEquals("open", frames.getKeyFrames()[frames.getKeyFrameIndex(0)]);
        state.waiting = List.of("bob");
        assertEquals("shut", frames.getKeyFrames()[frames.getKeyFrameIndex(0)]);
    }

    @Test
    void theDoorOnwardIsClosedUntilUnlockedAndTheOthersAreBarred() {
        assertEquals(Sprites.PROPS_WOODEN_DOOR, DoorLook.WOODEN.shut().left());
        assertEquals(Sprites.PROPS_WOODEN_DOOR_RIGHT, DoorLook.WOODEN.shut().right());
        assertEquals(Sprites.PROPS_WOODEN_DOOR_OPEN, DoorLook.WOODEN.open().left());
        assertEquals(Sprites.PROPS_WOODEN_DOOR_OPEN_RIGHT, DoorLook.WOODEN.open().right());
        assertEquals(DoorLook.GATE.open(), DoorLook.GATE.shut(), "an entrance never opens");
        assertEquals(DoorLook.GATE.shut(), DoorLook.TUNNEL.shut());
    }

    @Test
    void lockedWhileShutOrWaitingForAPlayer() {
        var state = new DoorStateComponent();
        assertFalse(state.locked());
        state.shut = true;
        assertTrue(state.locked());
        state.shut = false;
        state.waiting = List.of("bob");
        assertTrue(state.locked());
    }
}
