package io.github.asdru22.fridium.client;

import com.badlogic.gdx.Input.Keys;

import java.util.Optional;

/**
 * Binding an {@link Action} to the next key or button the player presses. Its owner starts it once the frame of the press
 * that asked for it is over, else that press is what gets bound, and calls {@link #update} every frame. Escape gives up,
 * except for {@link Action#BACK}, which it binds.
 */
public final class Rebind {
    /**
     * Why a rebind was refused: {@code owner} holds {@code binding} already.
     */
    public record Clash(Binding binding, Action owner) {
    }

    private final Controls controls;
    private final Runnable bound;
    /**
     * The action waiting for its new key, or null.
     */
    private Action action;
    /**
     * Why the last one was refused, or null.
     */
    private Clash clash;

    /**
     * {@code bound} runs after each change to {@code controls}.
     */
    public Rebind(Controls controls, Runnable bound) {
        this.controls = controls;
        this.bound = bound;
    }

    public void start(Action action) {
        this.action = action;
        clash = null;
    }

    /**
     * Gives up and forgets the last clash.
     */
    public void reset() {
        start(null);
    }

    public boolean waiting() {
        return action != null;
    }

    public boolean waitsFor(Action action) {
        return this.action == action;
    }

    /**
     * Why the last rebind was refused, until the next one starts.
     */
    public Optional<Clash> clash() {
        return Optional.ofNullable(clash);
    }

    /**
     * Binds what was pressed this frame, if it waits for something and anything was.
     */
    public void update() {
        if (waiting()) controls.pressed().ifPresent(this::take);
    }

    private void take(Binding binding) {
        var rebound = action;
        action = null;
        if (rebound != Action.BACK && binding.equals(Binding.key(Keys.ESCAPE))) return;
        controls.rebind(rebound, binding).ifPresentOrElse(owner -> clash = new Clash(binding, owner), bound);
    }
}
