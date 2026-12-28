package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DoorFramesTest {
    @Test
    void showsTheShutPictureOnlyWhileTheDoorIsShut() {
        var state = new DoorStateComponent();
        var frames = new DoorFrames<>(state, Array.with("open", "shut"));
        assertEquals("open", frames.getKeyFrames()[frames.getKeyFrameIndex(5)]);
        state.shut = true;
        assertEquals("shut", frames.getKeyFrames()[frames.getKeyFrameIndex(0)]);
        state.shut = false;
        assertEquals("open", frames.getKeyFrames()[frames.getKeyFrameIndex(0)]);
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
