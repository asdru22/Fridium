package io.github.asdru22.fridium.systems.progression;

import com.badlogic.gdx.utils.IntArray;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.SplittableRandom;

/**
 * Server side: when a mob with {@link XpDropComponent} starts dying, rolls its XP for every player with a hero in the
 * world, each on their own, and hands it to {@link Listener}. Who dealt the damage does not matter. Add it after
 * {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, which marks the mob dying.
 */
public final class XpDropSystem implements GameSystem {
    private final SplittableRandom rng;
    private final Listener listener;
    private final IntArray connections = new IntArray();

    public XpDropSystem(SplittableRandom rng, Listener listener) {
        this.rng = rng;
        this.listener = listener;
    }

    @Override
    public void update(World world, float delta) {
        connections.clear();
        world.each(ClientConnectionComponent.class, c -> connections.add(c.connectionId()));
        world.eachEntity(XpDropComponent.class, (mob, xp) -> {
            if (xp.given || !mob.hasComponent(DyingComponent.class)) return;
            xp.given = true;
            for (int i = 0; i < connections.size; i++) {
                int amount = xp.drop.roll(rng);
                if (amount > 0) listener.gainXp(connections.get(i), amount);
            }
        });
    }

    @FunctionalInterface
    public interface Listener {
        /**
         * The player with {@code connectionId} earned {@code amount} XP.
         */
        void gainXp(int connectionId, int amount);
    }
}
