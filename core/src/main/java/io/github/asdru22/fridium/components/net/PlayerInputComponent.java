package io.github.asdru22.fridium.components.net;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Server side, on a hero: the latest input of the client playing it, gathered from its
 * {@link Protocol.Input} messages. {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem} acts on it every tick.
 */
public final class PlayerInputComponent implements Component {
    /**
     * Movement direction on the f and g axes, unit length or zero.
     */
    public final Vector2 move = new Vector2();
    /**
     * The floor point aimed at, on the f and g axes.
     */
    public final Vector2 aim = new Vector2();
    /**
     * Finished click combos not yet acted on.
     */
    public final Array<String> combos = new Array<>();
    /**
     * Combo results waiting to be sent to the client.
     */
    public final Array<Protocol.CastResult> results = new Array<>();
    /**
     * The {@link Protocol.Input#seq} of the latest message added: snapshots echo it to the client.
     */
    public int seq;
    /**
     * Presses not yet acted on.
     */
    public int jumps, attacks;
    /**
     * Artefact slots pressed and not yet acted on, as a mask like {@link Protocol.Input#artefacts};
     * {@link io.github.asdru22.fridium.systems.ability.ArtefactSystem} acts on them.
     */
    public int artefacts;
    /**
     * Network id of the thing the player holds the button on, as its latest message says, or -1;
     * {@link io.github.asdru22.fridium.systems.inventory.DoorSystem} counts how long for a door,
     * {@link io.github.asdru22.fridium.systems.level.ReviveSystem} for a grave.
     */
    public int held = -1;

    /**
     * Adds one message: movement and aim are replaced, presses and combos pile up until the next tick.
     */
    public void add(Protocol.Input in) {
        seq = in.seq;
        move.set(in.moveF, in.moveG);
        aim.set(in.aimF, in.aimG);
        jumps += in.jumps;
        attacks += in.attacks;
        artefacts |= in.artefacts;
        held = in.held;
        if (in.combo != null) combos.add(in.combo);
    }

    /**
     * Queues the result of a cast or an artefact use for the player, who words it.
     *
     * @param id       the ability's id, or the artefact item's
     * @param artefact whether {@code id} names an artefact
     */
    public void report(String id, boolean artefact, Protocol.CastResult.Outcome outcome) {
        var r = new Protocol.CastResult();
        r.ability = id;
        r.artefact = artefact;
        r.outcome = outcome;
        results.add(r);
    }
}
