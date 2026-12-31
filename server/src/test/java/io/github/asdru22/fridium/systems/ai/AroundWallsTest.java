package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.AttackInputSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.StrikeSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mobs whose blows a wall stops: they go where they get through, or as near as they can.
 */
class AroundWallsTest {
    private static final float FLOOR = Level.FLOOR_H;

    private Level level;
    private World world;
    private HitResolver hits;

    /**
     * Open ground 15 by 11 with {@code on} stacked on the grass of the tiles along f = 7 from {@code first} to
     * {@code last}, and a match's systems on it.
     */
    private void field(int first, int last, BlockDef... on) {
        field(7, 7, first, last, on);
    }

    private void field(int firstF, int lastF, int firstG, int lastG, BlockDef... on) {
        var stack = new BlockDef[on.length + 1];
        stack[0] = Blocks.GRASS;
        System.arraycopy(on, 0, stack, 1, on.length);
        var b = Level.builder(15, 11);
        for (int f = 0; f < 15; f++) for (int g = 0; g < 11; g++)
            b.column(f, g, f >= firstF && f <= lastF && g >= firstG && g <= lastG ? Blocks.stack(stack)
                : Blocks.stack(Blocks.GRASS));
        level = b.build();
        var rng = new SplittableRandom(1);
        hits = new HitResolver(rng, level);
        world = new World()
            .addSystem(new AggroSystem())
            .addSystem(new ChaseSystem(new NavGrids(level), hits))
            .addSystem(new StrikeSystem(rng, hits))
            .addSystem(new HopSystem(level))
            .addSystem(new PhysicsSystem(level))
            .addSystem(new ProjectileSystem(rng, level, hits));
    }

    private Entity hero(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, level.topAt(f, g)))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    /**
     * On whatever stands at (f, g).
     */
    private Entity mob(EnemyDef def, float f, float g) {
        var mob = EnemySpawner.spawn(world, def, f, g);
        pos(mob).z = level.topAt(f, g);
        return mob;
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static boolean hurt(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        return health.current() < health.max();
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / Network.TICK); i++) world.update(Network.TICK);
    }

    /**
     * The lancer's spear reaches past the wall, so it would have stood there for good.
     */
    @Test
    void itWalksAroundAWallAndStrikes() {
        for (EnemyDef def : new EnemyDef[]{Enemies.ORC, Enemies.ORC_LANCER, Enemies.ORC_SCOUT}) {
            field(3, 7, Blocks.WALL, Blocks.WALL);
            var mob = mob(def, 6.1f, 5);
            var hero = hero(7.9f, 5);
            pass(0.5f);
            assertFalse(hurt(hero), def.id() + " through the wall");
            pass(5.5f);
            assertTrue(hurt(hero), def.id() + " got to " + pos(mob));
        }
    }

    @Test
    void withNoWayAroundItStaysAsNearAsItGets() {
        field(0, 10, Blocks.WALL, Blocks.WALL);
        var mob = mob(Enemies.ORC_LANCER, 5, 5);
        var hero = hero(7.9f, 5);
        pass(6);
        assertFalse(hurt(hero));
        assertTrue(pos(mob).x < 7, "on its side: " + pos(mob));
        var before = new Vector3(pos(mob));
        pass(1);
        assertTrue(before.dst(pos(mob)) < 0.1f, "from " + before + " to " + pos(mob));
        assertFalse(mob.getComponent(StrikeComponent.class).orElseThrow().windingUp());
    }

    /**
     * Neither moves here.
     */
    @Test
    void aMobOnALedgeOneBlockUpAndAHeroBelowHitEachOther() {
        field(8, 14, 0, 10, Blocks.GRASS);
        world = new World().addSystem(new StrikeSystem(new SplittableRandom(1), hits))
            .addSystem(new AttackInputSystem(new SplittableRandom(1), hits));
        var mob = mob(Enemies.ORC, 7.9f, 5);
        assertEquals(FLOOR + 1, pos(mob).z, 1e-4f);
        var hero = hero(7, 5);
        var aim = new AimComponent();
        aim.dir.set(1, 0);
        var melee = new MeleeAttackComponent(TestItems.SWORD);
        hero.addComponent(AimComponent.class, aim).addComponent(MeleeAttackComponent.class, melee)
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE));
        hero.getComponent(StatsComponent.class).orElseThrow().with(Stat.ATTACK_SPEED, 1).with(Stat.RANGE, 1.5)
            .with(Stat.DAMAGE, 5);
        melee.clock.pressed = true;
        pass(1);
        assertTrue(hurt(hero), "from above");
        assertTrue(hurt(mob), "from below");
    }

    @Test
    void itStrikesFromALedgeAndUpToIt() {
        for (boolean above : new boolean[]{false, true}) {
            field(8, 14, 0, 10, Blocks.GRASS);
            var hero = hero(above ? 5 : 10, 5);
            mob(Enemies.ORC, above ? 10 : 5, 5);
            pass(4);
            assertTrue(hurt(hero), above ? "from above" : "from below");
        }
    }

    /**
     * Whether a scout at ({@code from}, 5) that does not walk shoots at a hero 4 tiles from it along f.
     */
    private boolean shoots(float from) {
        world = new World().addSystem(new StrikeSystem(new SplittableRandom(1), hits));
        var scout = mob(Enemies.ORC_SCOUT, from, 5);
        hero(from + 4, 5);
        world.update(Network.TICK);
        return scout.getComponent(StrikeComponent.class).orElseThrow().windingUp();
    }

    @Test
    void aScoutShootsWhereItsStoneGetsToNotWhereItCanWalk() {
        field(0, 10, Blocks.WALL);
        assertFalse(shoots(4), "at a wall");
        field(0, 10, Blocks.HALF_GRASS);
        assertTrue(shoots(4), "over a half block");
        field(8, 14, 0, 10, Blocks.GRASS, Blocks.GRASS);
        assertTrue(shoots(4), "up at someone at the edge of a ledge");
        assertFalse(shoots(5), "further back the edge hides them");
        var b = Level.builder(15, 11);
        for (int f = 0; f < 15; f++) for (int g = 0; g < 11; g++)
            b.column(f, g, f == 6 ? Blocks.stack() : Blocks.stack(Blocks.GRASS));
        hits = new HitResolver(new SplittableRandom(1), level = b.build());
        assertTrue(shoots(4), "over a hole");
    }
}
