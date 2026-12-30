package io.github.asdru22.fridium.systems.net;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.components.level.DoorStateComponent;

/**
 * Client side: a door's two pictures, open and shut, as an animation whose frame is what its
 * {@link DoorStateComponent} says now, not how much time went by.
 */
final class DoorFrames<T> extends Animation<T> {
    private final DoorStateComponent state;

    /**
     * {@code openAndShut} holds the open picture and then the shut one, in an array of their own type, which
     * {@link #getKeyFrames} gives back as it is.
     */
    DoorFrames(DoorStateComponent state, Array<T> openAndShut) {
        super(1f, openAndShut);
        this.state = state;
    }

    @Override
    public int getKeyFrameIndex(float stateTime) {
        return state.locked() ? 1 : 0;
    }
}
