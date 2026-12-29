package io.github.asdru22.fridium.net.sync;

import com.badlogic.gdx.math.MathUtils;
import io.github.asdru22.fridium.components.ability.ChargeComponent;
import io.github.asdru22.fridium.components.control.ChargeStateComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * How far a hero has charged its Light Beam, from the server's {@link ChargeComponent} to the client's
 * {@link ChargeStateComponent}.
 */
final class ChargeField implements StateField {
    /**
     * What is sent for one that just began, as 0 means none.
     */
    private static final float LEAST = 0.001f;

    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(ChargeComponent.class)
            .ifPresent(charge -> s.charge = Math.max(LEAST, charge.full + charge.over));
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        if (b.charge <= 0) e.removeComponent(ChargeStateComponent.class);
        else e.getOrAdd(ChargeStateComponent.class, ChargeStateComponent::new).fill =
            MathUtils.lerp(a.charge, b.charge, alpha);
    }
}
