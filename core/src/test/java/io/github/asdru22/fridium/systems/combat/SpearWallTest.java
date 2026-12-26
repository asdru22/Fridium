package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.SpearWallComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.loot.LootTiers;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpearWallTest {
    /**
     * Ways a hit pushes a lancer that looks along +f: it comes from the other side.
     */
    private static final Vector2 FROM_FRONT = new Vector2(-1, 0), FROM_BEHIND = new Vector2(1, 0);

    private final World world = new World().addSystem(new SpearWallSystem());
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));

    /**
     * A lancer with its ability on, looking along +f, with health for many hits.
     */
    private Entity lancer(float f, float g) {
        var lancer = EnemySpawner.spawn(world, Enemies.ORC_LANCER, f, g, MobGrowth.NONE.tougher(10), LootTiers.FIRST, true);
        lancer.getComponent(FacingComponent.class).orElseThrow().direction = FacingComponent.Direction.UP_RIGHT;
        return lancer;
    }

    private static List<Entity> linked(Entity lancer) {
        return lancer.getComponent(SpearWallComponent.class).orElseThrow().linked;
    }

    /**
     * Damage {@code target} takes from a hit of 10 that pushes along {@code away}, dealt by someone new, whom no
     * invulnerability holds off.
     */
    private double damage(Entity target, Vector2 away) {
        var health = target.getComponent(HealthComponent.class).orElseThrow();
        double before = health.current();
        hits.land(world.spawn(), target, new Hit(10, false, Hit.Kind.MELEE), away, 0);
        return before - health.current();
    }

    @Test
    void lancersLinkWithinTwoTilesAndLetGoBeyond() {
        var a = lancer(1, 1);
        var b = lancer(3, 1);
        world.update(0.1f);
        assertEquals(List.of(b), linked(a));
        assertEquals(List.of(a), linked(b));

        b.getComponent(TransformComponent.class).orElseThrow().pos.x = 3.1f;
        world.update(0.1f);
        assertTrue(linked(a).isEmpty());
        assertTrue(linked(b).isEmpty());
    }

    @Test
    void aLinkedLancerTakesLessFromTheFrontOnly() {
        var a = lancer(1, 1);
        double full = damage(a, FROM_FRONT);
        lancer(2, 1);
        world.update(0.1f);

        assertEquals(full * 0.4, damage(a, FROM_FRONT), 1e-9);
        assertEquals(full * 0.4, damage(a, new Vector2(-1, 0.9f)), 1e-9, "from the front, at an angle");
        assertEquals(full, damage(a, FROM_BEHIND), 1e-9);
        assertEquals(full, damage(a, new Vector2(1, 0.9f)), 1e-9, "from behind, at an angle");
        assertEquals(full, damage(a, new Vector2()), 1e-9, "from no side, as thorns");
    }

    @Test
    void theFrontTurnsWithTheLancer() {
        var a = lancer(1, 1);
        lancer(2, 1);
        world.update(0.1f);
        double front = damage(a, FROM_FRONT);
        a.getComponent(FacingComponent.class).orElseThrow().direction = FacingComponent.Direction.DOWN_LEFT;
        assertEquals(front, damage(a, FROM_BEHIND), 1e-9);
        assertTrue(damage(a, FROM_FRONT) > front);
    }

    @Test
    void moreLinksProtectNoMore() {
        var a = lancer(1, 1);
        lancer(2, 1);
        world.update(0.1f);
        double withOne = damage(a, FROM_FRONT);
        lancer(1, 2);
        world.update(0.1f);
        assertEquals(2, linked(a).size());
        assertEquals(withOne, damage(a, FROM_FRONT), 1e-9);
    }

    @Test
    void aDyingLancerProtectsNobody() {
        var a = lancer(1, 1);
        double full = damage(a, FROM_FRONT);
        var b = lancer(2, 1);
        b.addComponent(DyingComponent.class, new DyingComponent());
        world.update(0.1f);
        assertTrue(linked(a).isEmpty());
        assertTrue(linked(b).isEmpty());
        assertEquals(full, damage(a, FROM_FRONT), 1e-9);
    }

    @Test
    void onlyLancersLinkAndOnlyWithAbilitiesOn() {
        assertFalse(EnemySpawner.spawn(world, Enemies.ORC_LANCER, 1, 1, MobGrowth.NONE, LootTiers.FIRST, false).hasComponent(SpearWallComponent.class));
        var a = lancer(1, 2);
        EnemySpawner.spawn(world, Enemies.ORC, 2, 2, MobGrowth.NONE, LootTiers.FIRST, true);
        world.update(0.1f);
        assertTrue(linked(a).isEmpty());
    }
}
