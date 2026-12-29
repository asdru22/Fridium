package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the endless Light Beam this hero holds, drawn from wherever the hero is drawn. Kept up to date by
 * {@code net.sync.BeamField}, drawn by {@link io.github.asdru22.fridium.systems.render.world.RenderSystem}. While the own
 * hero has it, a click ends the beam and is no attack.
 */
public final class BeamLineComponent implements Component {
    /**
     * Where it stops.
     */
    public final Vector3 end = new Vector3();
    /**
     * How strong it is, from 1 as it begins to 2 fully charged and 3 overcharged: the stronger, the thicker.
     */
    public float strength;
}
