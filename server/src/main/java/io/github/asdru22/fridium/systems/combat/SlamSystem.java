package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.AttackChance;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Reach;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Server side: runs {@link SlamComponent}s. A mob chasing a hero near enough and in plain sight stands still and winds
 * up, {@link CommittedComponent committed}, the area around it on the floor; then it hits every foe in the area with
 * nothing solid between them ({@link Reach#clear}), asked as it lands, so stepping behind a pillar in time is enough.
 * Add it right after {@link RushSystem}: whichever starts first keeps the other waiting.
 */
public final class SlamSystem implements GameSystem {
    private final RandomGenerator rng;
    private final Level level;
    private final HitResolver hits;
    private final Targeting targets = new Targeting();
    /**
     * Who slams this tick, dealt with after iterating: a hit may spawn entities.
     */
    private final List<Entity> landing = new ArrayList<>();

    public SlamSystem(RandomGenerator rng, Level level, HitResolver hits) {
        this.rng = rng;
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        if (world.first(SlamComponent.class).isEmpty()) return;
        targets.refresh(world);
        world.eachEntity(SlamComponent.class, TransformComponent.class, (mob, slam, t) -> advance(mob, slam, t.pos, delta));
        for (var mob : landing) land(world, mob);
        landing.clear();
    }

    private void advance(Entity mob, SlamComponent slam, Vector3 pos, float delta) {
        // None while its time stands still, less while it is slowed: clients are told how far it is, not how long it takes.
        float passed = Pace.delta(mob, TimeStop.delta(mob, delta));
        if (!slam.announced()) {
            slam.cooldown = Math.max(0, slam.cooldown - passed);
            if (slam.cooldown == 0 && passed > 0) begin(mob, slam, pos);
            return;
        }
        halt(mob);
        if (passed == 0 || !Combat.alive(mob)) return;
        slam.windupLeft -= passed;
        if (slam.windupLeft > 0) return;
        slam.windupLeft = 0;
        slam.cooldown = Combat.cooldown(mob, slam.slam.cooldown());
        mob.removeComponent(CommittedComponent.class);
        if (slam.braced) mob.removeComponent(ImmovableComponent.class);
        landing.add(mob);
    }

    /**
     * Starts the wind-up if the mob is free to and chases a hero near enough, with nothing between them.
     */
    private void begin(Entity mob, SlamComponent slam, Vector3 pos) {
        if (!AttackChance.free(level, mob, pos)) return;
        var hero = AttackChance.hero(targets, mob, pos);
        if (hero == null || hero.gap(HitboxComponent.middle(mob, pos)).length() > slam.slam.trigger()
            || !Reach.clear(level, pos, hero.pos())) return;
        slam.windup = slam.windupLeft = slam.slam.warning() + Network.DRAWN_LATE;
        mob.addComponent(CommittedComponent.class, new CommittedComponent());
        slam.braced = !mob.hasComponent(ImmovableComponent.class);
        if (slam.braced) mob.addComponent(ImmovableComponent.class, new ImmovableComponent());
        var dir = new Vector2(hero.pos().x - pos.x, hero.pos().y - pos.y);
        if (!dir.isZero()) mob.getComponent(FacingComponent.class).ifPresent(facing -> facing.faceWorld(dir));
        halt(mob);
    }

    private static void halt(Entity mob) {
        mob.getComponent(VelocityComponent.class).ifPresent(v -> {
            v.v.x = 0;
            v.v.y = 0;
        });
    }

    private void land(World world, Entity mob) {
        var slam = mob.getComponent(SlamComponent.class).orElseThrow().slam;
        var pos = mob.getComponent(TransformComponent.class).orElseThrow().pos;
        var ahead = mob.getComponent(FacingComponent.class)
            .map(f -> new Vector2(f.direction.worldF, f.direction.worldG)).orElseGet(() -> new Vector2(1, 0));
        Combat.playAttack(mob, ahead);
        var middle = HitboxComponent.middle(mob, pos);
        Hits.eachTarget(world, hits, mob, (target, t) -> {
            // Whoever it hit before may have hurt it back.
            if (!Combat.alive(mob) || !slam.reach().reaches(HitboxComponent.of(target).gap(middle, t.pos))
                || !Reach.clear(level, pos, t.pos)) return;
            var away = new Vector2(t.pos.x - pos.x, t.pos.y - pos.y);
            if (away.isZero()) away.set(ahead);
            Combat.attack(mob, rng).ifPresent(hit ->
                hits.land(mob, target, hit.scaled(slam.damage()), away.nor(), slam.knockback()));
        });
    }
}
