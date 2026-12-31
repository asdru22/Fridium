package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.dashes.Pull;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.components.ability.HookComponent.Phase;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.HookAbility;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Flies each {@link HookComponent} out along its {@link HookPath}, then pulls its hero there with a
 * {@link DashComponent}, so the client predicts the pull like any dash: up against the block it holds, or as near to its
 * end as the hero has room. One that would not move its hero comes back. The hero walks freely until the pull. Add it
 * after player input, which casts, and before {@link DashSystem}.
 */
public final class HookSystem implements GameSystem {
    /**
     * Tiles kept free between the hero and what stops it, so rounding never has it run into that a tick early.
     */
    private static final float CLEAR = 0.01f;

    private final Level level;
    private final List<Entity> throwers = new ArrayList<>();

    public HookSystem(Level level) {
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(HookComponent.class, TransformComponent.class, (hero, hook, t) -> throwers.add(hero));
        // After iterating, as upgrades may spawn.
        for (var hero : throwers) {
            var hook = hero.getComponent(HookComponent.class).orElseThrow();
            var pos = hero.getComponent(TransformComponent.class).orElseThrow().pos;
            if (over(world, hero, hook, pos, delta)) hero.removeComponent(HookComponent.class);
            else hook.head = hand(pos, pos.z).lerp(hook.end, hook.out);
        }
        throwers.clear();
    }

    /**
     * Runs {@code hook} for a tick; true once its hero has it back.
     */
    private boolean over(World world, Entity hero, HookComponent hook, Vector3 pos, float delta) {
        if (hook.end == null) aim(hook, HitboxComponent.of(hero), pos);
        float step = HookAbility.THROW_SPEED * delta / Math.max(hook.length, CLEAR);
        switch (hook.phase) {
            case OUT -> {
                hook.out = Math.min(1, hook.out + step);
                if (hook.out < 1) return false;
                hook.phase = pull(world, hero, hook, pos) ? Phase.PULLING : Phase.BACK;
                return false;
            }
            case PULLING -> {
                return !hero.hasComponent(DashComponent.class);
            }
            default -> {
                hook.out -= step;
                return hook.out <= 0;
            }
        }
    }

    /**
     * Finds out where {@code hook} flies. It leaves at the same height over the ground from a hero in mid-jump, so that
     * jumping does not throw it over the block aimed at.
     */
    private void aim(HookComponent hook, Hitbox body, Vector3 pos) {
        var path = HookPath.of(level, hand(pos, Collision.ground(level, body, pos.x, pos.y, pos.z)), hook.dir,
            hook.reach);
        hook.end = path.end();
        hook.length = path.length();
        if (path.held() == null) return;
        hook.tile = path.held().tile();
        hook.half = path.held().half();
    }

    /**
     * Where a hero at {@code pos}, its feet at height {@code h}, holds the rope.
     */
    private static Vector3 hand(Vector3 pos, float h) {
        return new Vector3(pos.x, pos.y, h + HookComponent.HEIGHT);
    }

    /**
     * Starts pulling {@code hero} to where {@code hook} is: up against the block it holds, or in an arc onto it
     * ({@link HookArc}) if it can. False if it cannot get any nearer, or another dash moves it.
     */
    private boolean pull(World world, Entity hero, HookComponent hook, Vector3 pos) {
        // From where it stands now: it may have walked since it threw the hook.
        var way = new Vector2(hook.end.x - pos.x, hook.end.y - pos.y);
        float length = way.len();
        way.nor();
        var body = HitboxComponent.of(hero);
        float distance = (hook.tile == null ? room(body, pos, way, length)
            : Math.min(length, distance(body, pos, way, hook.tile, hook.half))) - CLEAR;
        if (hero.hasComponent(DashComponent.class)) return false;
        var arc = arc(hero, hook, pos);
        if (arc.isEmpty() && distance < CLEAR) return false;
        for (var upgrade : HookUpgrade.of(hero)) upgrade.tookOff(world, level, hero, pos);
        if (arc.isPresent()) {
            hero.getComponent(VelocityComponent.class).ifPresent(v -> v.v.z = arc.get().lift());
            dash(hero, arc.get().dir(), arc.get().speed(), arc.get().ticks());
            return true;
        }

        // Whole ticks, each as much slower as it takes to end on the spot.
        int ticks = MathUtils.ceil(distance / (HookAbility.PULL_SPEED * Network.TICK));
        dash(hero, way, distance / (ticks * Network.TICK), ticks);
        return true;
    }

    /**
     * The jump onto the block, if one of the hero's upgrades lets it go up there.
     */
    private Optional<HookArc> arc(Entity hero, HookComponent hook, Vector3 pos) {
        if (hook.tile == null) return Optional.empty();
        float climb = 0;
        for (var upgrade : HookUpgrade.of(hero)) climb = Math.max(climb, upgrade.climb());
        return climb > 0 ? HookArc.of(level, HitboxComponent.of(hero), pos, hook.end, hook.tile, climb) : Optional.empty();
    }

    /**
     * How far along {@code way}, a unit vector, and at most {@code length} tiles a hero of {@code body} at {@code pos} has room to stand:
     * short of a hole, an invisible wall and the edge of the map. 0 if nowhere.
     */
    private float room(Hitbox body, Vector3 pos, Vector2 way, float length) {
        float ground = Collision.ground(level, body, pos.x, pos.y, pos.z);
        for (float at = length; at > 0; at -= CLEAR)
            if (Collision.fits(level, body, pos.x + way.x * at, pos.y + way.y * at, ground, Collision.STEP_UP)) return at;
        return 0;
    }

    private static void dash(Entity hero, Vector2 way, float speed, int ticks) {
        // Half a tick short of its last one, so that rounding cannot add another.
        float seconds = (ticks - 0.5f) * Network.TICK;
        hero.addComponent(DashComponent.class, new DashComponent(way, speed, seconds, new Pull(), 0));
        hero.getComponent(FacingComponent.class).ifPresent(f -> f.faceWorld(way));
    }

    /**
     * Tiles an actor of {@code body} at {@code pos} goes along {@code dir}, a unit vector toward {@code tile}, until it touches the block
     * on it that is {@code half} tiles to each side.
     */
    static float distance(Hitbox body, Vector3 pos, Vector2 dir, GridPoint2 tile, float half) {
        return Math.max(distance(body, pos.x, dir.x, tile.x, half),
            distance(body, pos.y, dir.y, tile.y, half));
    }

    private static float distance(Hitbox body, float pos, float dir, int tile, float half) {
        return dir == 0 ? Float.NEGATIVE_INFINITY
            : (tile - Math.copySign(half + body.radius(), dir) - pos) / dir;
    }
}
