package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.upgrades.EternalLight;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * An endless Light Beam its hero holds, until it attacks or has no mana left. It grows by a {@link #charge} it never lets
 * go of.
 * {@link io.github.asdru22.fridium.systems.ability.BeamSystem} runs it. Server side.
 */
public final class BeamComponent implements ControlComponent {
    /**
     * What it deals and takes, and how it turns.
     */
    public final EternalLight kind;
    /**
     * How strong it is by now, and the weapon worn as it began: with another one in hand it ends.
     */
    public final ChargeComponent charge;
    /**
     * Unit vector it shines along, on the f and g axes: it turns toward its hero's aim.
     */
    public final Vector2 dir;
    /**
     * Seconds it has shone.
     */
    public float time;
    /**
     * Seconds until it hits again.
     */
    public float wait;
    /**
     * Where it stops now: at a block or the end of its reach. Null until it first shone.
     */
    public Vector3 end;

    public BeamComponent(EternalLight kind, ChargeComponent charge, Vector2 dir) {
        this.kind = kind;
        this.charge = charge;
        this.dir = new Vector2(dir);
    }
}
