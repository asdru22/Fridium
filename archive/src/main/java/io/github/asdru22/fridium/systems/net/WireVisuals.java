package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;

import java.util.List;

/**
 * {@code NetKind.WIRE}: an electric wire, drawn through the points {@code WireField} gives it. It crackles as it is
 * strung and dies away as it goes. Its sounds are in {@code archive/assets}.
 */
final class WireVisuals implements ReplicaVisuals {
    private static final SoundRef STRUNG = new SoundRef("ability/wire", List.of("ability/wire_0", "ability/wire_1"));
    private static final SoundRef GONE =
        new SoundRef("ability/wire_gone", List.of("ability/wire_gone_0", "ability/wire_gone_1"));

    @Override
    public void build(World world, Entity e, Protocol.EntityState s, boolean own) {
        // Nothing beyond where it runs, which its field keeps up to date.
    }

    @Override
    public SoundRef arrival(String look) {
        return STRUNG;
    }

    @Override
    public SoundRef departure(String look) {
        return GONE;
    }
}
