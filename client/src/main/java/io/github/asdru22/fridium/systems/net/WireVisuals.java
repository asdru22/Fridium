package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;

/**
 * {@link NetKind#WIRE}: an electric wire, drawn through the points {@code WireField} gives it. It crackles as it is
 * strung and dies away as it goes.
 */
final class WireVisuals implements ReplicaVisuals {
    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        // Nothing beyond where it runs, which its field keeps up to date.
    }

    @Override
    public SoundRef arrival() {
        return Sounds.ABILITY_WIRE;
    }

    @Override
    public SoundRef departure() {
        return Sounds.ABILITY_WIRE_GONE;
    }
}
