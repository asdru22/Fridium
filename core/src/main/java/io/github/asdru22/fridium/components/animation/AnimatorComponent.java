package io.github.asdru22.fridium.components.animation;

import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Which animation an entity is playing and for how long. {@link io.github.asdru22.fridium.systems.animation.AnimationSystem}
 * switches between idle and walk; other systems start one-shot actions such as an attack with {@link #play}.
 */
public final class AnimatorComponent implements Component {
    /**
     * Seconds a one-shot action lasts on an entity without a {@link VisualComponent}, as on the server: the attack clip's
     * 2 frames of 0.12 s.
     */
    public static final float ACTION_TIME = 0.24f;
    private Action action = Action.IDLE;
    private float time;
    private boolean oneShot;
    private int seq;

    public Action action() {
        return action;
    }

    /**
     * Seconds since the current action started.
     */
    public float time() {
        return time;
    }

    /**
     * True while an action started with {@link #play} runs; looping actions do not interrupt it.
     */
    public boolean oneShot() {
        return oneShot;
    }

    /**
     * Counts actions started with {@link #play}, so clients can tell a new attack from one still playing.
     */
    public int seq() {
        return seq;
    }

    /**
     * Plays the action once, from the start, even if it is already playing.
     */
    public void play(Action a) {
        action = a;
        time = 0;
        oneShot = true;
        seq++;
    }

    /**
     * Switches to a looping action. Keeps the current time if that action is already looping.
     */
    public void loop(Action a) {
        if (action == a && !oneShot) return;
        action = a;
        time = 0;
        oneShot = false;
    }

    public void advance(float delta) {
        time += delta;
    }

    public enum Action {IDLE, WALK, ATTACK, HIT}
}
