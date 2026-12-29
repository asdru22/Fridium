package io.github.asdru22.fridium.systems.progression;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DamageLedgerComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.SplittableRandom;

/**
 * Server side: when a mob with {@link XpDropComponent} starts dying, rolls its XP once and splits it evenly among the
 * players who landed at least one hit on it ({@link DamageLedgerComponent}), whatever damage they did: {@code round(xp /
 * players)}, {@code xp} being the roll times {@link XpDropComponent#factor}, rounded. So whoever draws a mob's attention or gets behind it loses nothing by it. A player who landed none gets
 * none; a mob nobody hit gives nothing. One who left meanwhile ({@link Listener#playing}) takes no share from the
 * others. Each grant goes to {@link Listener}, which gives it
 * to the player whether its hero is alive or not. The kill goes to the player who dealt the largest share. Add it after
 * {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, which marks the mob dying.
 */
public final class XpRewardSystem implements GameSystem {
    private final SplittableRandom rng;
    private final Listener listener;

    public XpRewardSystem(SplittableRandom rng, Listener listener) {
        this.rng = rng;
        this.listener = listener;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(XpDropComponent.class, TransformComponent.class, (mob, xp, at) -> {
            if (xp.given || !mob.hasComponent(DyingComponent.class)) return;
            xp.given = true;
            var ledger = mob.getComponent(DamageLedgerComponent.class);
            if (ledger.isEmpty()) return;
            ledger.get().top().ifPresent(listener::kill);
            // Scaled before the split, so a share is never smaller than the unscaled one.
            int amount = (int) Math.min(Integer.MAX_VALUE, Math.round(xp.drop.roll(rng) * xp.factor));
            var players = ledger.get().players().stream().filter(listener::playing).toList();
            if (players.isEmpty()) return;
            int share = Math.round((float) amount / players.size());
            if (share > 0) for (int connection : players) listener.gainXp(connection, share, at.pos);
        });
    }

    public interface Listener {
        /**
         * The player with {@code connectionId} earned {@code amount} XP from a mob that died at {@code at}. Called while
         * iterating the world, and {@code at} is the mob's own position: copy it to keep it.
         */
        void gainXp(int connectionId, int amount, Vector3 at);

        /**
         * Whether the player with {@code connectionId} is still there to get XP, its hero alive or not.
         */
        default boolean playing(int connectionId) {
            return true;
        }

        /**
         * The player with {@code connectionId} dealt the largest share of a mob that started dying: the kill is its.
         * Called before the mob's XP grants.
         */
        default void kill(int connectionId) {
        }
    }
}
