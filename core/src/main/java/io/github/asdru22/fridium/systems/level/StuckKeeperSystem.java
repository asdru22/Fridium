package io.github.asdru22.fridium.systems.level;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.RoamComponent;
import io.github.asdru22.fridium.components.combat.AggressorComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.level.KeeperComponent;
import io.github.asdru22.fridium.components.level.SpawnMarkerComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Movement;

/**
 * Server side: a mob nobody can reach must never lock the party in. A {@link KeeperComponent} mob that has neither hit
 * nor been hit for {@link #QUIET} seconds goes back to its marker, calm and with no path, its health as it was. A
 * dodged or blocked hit on it counts as one, and so does health lost to anything else. One that is at its marker
 * already, within its roaming, only calms down, so a guard that never left does not move. One in the middle of a rush
 * ({@link CommittedComponent}) finishes it first, as its line is on the floor already. The time runs only while a
 * living hero's time does. Add it after every system that hurts, after {@link DoorLockSystem} and before
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem}, which clears the hits taken.
 */
public final class StuckKeeperSystem implements GameSystem {
    static final float QUIET = 20;
    /**
     * Tiles beyond its roaming radius a mob still counts as at its marker: others push it.
     */
    private static final float SLACK = 1.5f;

    private final Level level;
    private final NavGrid nav;
    private final Array<GridPoint2> path = new Array<>();

    public StuckKeeperSystem(Level level, NavGrid nav) {
        this.level = level;
        this.nav = nav;
    }

    @Override
    public void update(World world, float delta) {
        boolean reachable = world.find(PlayerInputComponent.class, TransformComponent.class,
            (hero, in, at) -> !hero.hasComponent(DyingComponent.class) && !TimeStop.stopped(hero)).isPresent();
        world.eachEntity(KeeperComponent.class, SpawnMarkerComponent.class, (mob, keeper, from) -> {
            if (mob.hasComponent(DyingComponent.class) || TimeStop.stopped(mob)) return;
            double health = mob.getComponent(HealthComponent.class).map(HealthComponent::current).orElse(0.0);
            boolean hurt = health < keeper.health
                || mob.getComponent(HitsTakenComponent.class).map(taken -> taken.hits.size > 0).orElse(false);
            keeper.health = health;
            if (hurt) {
                keeper.quiet = 0;
                return;
            }
            if (!reachable) return;
            keeper.quiet += delta;
            // Its own last hit on a hero, a pet or a totem.
            keeper.quiet = mob.getComponent(AggressorComponent.class)
                .map(a -> Math.min(keeper.quiet, a.ago)).orElse(keeper.quiet);
            if (keeper.quiet < QUIET || mob.hasComponent(CommittedComponent.class)) return;
            keeper.quiet = 0;
            sendHome(mob, from);
        });
    }

    /**
     * Calms {@code mob}, and puts it back on its marker unless it is there already.
     */
    private void sendHome(Entity mob, SpawnMarkerComponent from) {
        var t = mob.getComponent(TransformComponent.class).orElse(null);
        if (t == null) return;
        var roam = mob.getComponent(RoamComponent.class).orElse(null);
        var marker = from.marker();
        var home = roam != null ? roam.home
            : new Vector3(marker.f(), marker.g(), level.top(marker.f(), marker.g()));
        boolean away = !atHome(mob, t.pos, home, roam == null ? 0 : roam.radius);
        mob.getComponent(AggroComponent.class).ifPresent(AggroComponent::calm);
        mob.getComponent(ChaseAIComponent.class).ifPresent(ai -> {
            ai.chasing = false;
            ai.clearPath();
        });
        if (!away) return;
        t.pos.set(home);
        if (roam != null) roam.stop(1);
        mob.getComponent(VelocityComponent.class).ifPresent(v -> v.v.setZero());
        mob.getComponent(StrikeComponent.class).ifPresent(strike -> strike.windupLeft = -1);
        mob.removeComponent(KnockbackComponent.class);
    }

    /**
     * Whether {@code mob} at {@code pos} is within its roaming of {@code home}, on a tile it walks to from there: a
     * step it cannot get up, or a wall it was pushed into, is not home however near.
     */
    private boolean atHome(Entity mob, Vector3 pos, Vector3 home, float radius) {
        if (Vector2.dst(pos.x, pos.y, home.x, home.y) > radius + SLACK) return false;
        float climb = Movement.climb(mob);
        var here = new GridPoint2(NavGrid.tile(pos.x), NavGrid.tile(pos.y));
        var there = new GridPoint2(NavGrid.tile(home.x), NavGrid.tile(home.y));
        // Both ways: down a drop is a way there, but no way back.
        return nav.findPath(there, here, climb, path) && nav.findPath(here, there, climb, path);
    }
}
