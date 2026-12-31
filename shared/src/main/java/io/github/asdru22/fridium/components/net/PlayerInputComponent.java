package io.github.asdru22.fridium.components.net;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.Ground;

/**
 * Server side, on a hero: the latest input of the client playing it, gathered from its
 * {@link Protocol.Input} messages. {@link io.github.asdru22.fridium.systems.input.PlayerInputSystem} acts on it every tick.
 */
public final class PlayerInputComponent implements Component {
    /**
     * Tiles from the origin past which an aim is brought back: far over any level's edge, yet safe to count tiles at.
     */
    private static final float FARTHEST_AIM = 1000;

    /**
     * The {@link Protocol.Welcome#body} its client was told this hero is.
     */
    public int body;
    /**
     * Movement direction on the f and g axes, unit length or zero.
     */
    public final Vector2 move = new Vector2();
    /**
     * The point aimed at.
     */
    public final Vector3 aim = new Vector3(0, 0, Ground.FLOOR_H);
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
     * The {@link Protocol.Input#seq} of the latest message with an attack press.
     */
    public int attackSeq;
    /**
     * Artefact slots pressed and not yet acted on, as a mask like {@link Protocol.Input#artefacts};
     * {@link io.github.asdru22.fridium.systems.ability.ArtefactSystem} acts on them.
     */
    public int artefacts;
    /**
     * Network id of the thing the player holds the button on, as its latest message says, or -1;
     * {@link io.github.asdru22.fridium.systems.hold.HoldSystem} counts how long.
     */
    public int held = -1;

    /**
     * Adds one message: movement and aim are replaced, presses and combos pile up until the next tick. A client may
     * send any numbers, so a movement faster than walking is slowed to it, an aim far off is brought closer, and what
     * is no number changes nothing. One meant for another {@link #body} is ignored, its {@link Protocol.Input#seq} too:
     * after a door they still come from the screen of the last level, which counted its own.
     */
    public void add(Protocol.Input in) {
        if (in.body != body) return;
        seq = in.seq;
        if (Float.isFinite(in.moveF) && Float.isFinite(in.moveG)) move.set(in.moveF, in.moveG).limit(1);
        if (Float.isFinite(in.aimF) && Float.isFinite(in.aimG) && Float.isFinite(in.aimH))
            aim.set(near(in.aimF), near(in.aimG), near(in.aimH));
        jumps += in.jumps;
        attacks += in.attacks;
        if (in.attacks > 0) attackSeq = in.seq;
        artefacts |= in.artefacts;
        held = in.held;
        if (in.combo != null) combos.add(in.combo);
    }

    private static float near(float aim) {
        return Math.clamp(aim, -FARTHEST_AIM, FARTHEST_AIM);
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
