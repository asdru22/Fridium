package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.upgrades.HighGround;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.abilities.HookAbility;
import io.github.asdru22.fridium.content.abilities.HookUpgrade;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class HookSystemTest {
    private static final Ability HOOK = Abilities.GRAPPLING_HOOK;
    private static final int SIZE = 14, ROW = 2, BLOCK = 5;
    /**
     * Where a hero stands against the side of the block at {@link #BLOCK}.
     */
    private static final float AGAINST = BLOCK - 0.5f - Collision.RADIUS;

    private World world;

    /**
     * Open grass, but for a line of {@code column} at f = {@link #BLOCK}.
     */
    private void level(BlockDef... column) {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++)
            for (int g = 0; g < SIZE; g++) level.column(f, g, f == BLOCK ? List.of(column) : List.of(Blocks.GRASS));
        run(level.build());
    }

    private void run(Level level) {
        world = new World()
            .addSystem(new HookSystem(level))
            .addSystem(new DashSystem(level, new HitResolver(new SplittableRandom(1))))
            .addSystem(new PhysicsSystem(level));
    }

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GravityComponent.ACTOR))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    /**
     * Throws the hook of {@code hero} toward (f, g) and waits until it has it back. Returns the farthest the hook got.
     */
    private float hook(Entity hero, float f, float g) {
        HOOK.cast(world, hero, new Vector2(f, g));
        var from = new Vector3(pos(hero));
        float farthest = 0;
        for (int i = 0; i < 120 && hero.hasComponent(HookComponent.class); i++) {
            world.update(Network.TICK);
            var hook = hero.getComponent(HookComponent.class);
            if (hook.isPresent()) farthest = Math.max(farthest, Vector2.dst(from.x, from.y, hook.get().head.x, hook.get().head.y));
        }
        assertFalse(hero.hasComponent(HookComponent.class), "the hook never came back");
        assertFalse(hero.hasComponent(DashComponent.class), "the pull never ended");
        return farthest;
    }

    @Test
    void pullsUpAgainstAWallOrARaisedBlock() {
        for (var block : List.of(Blocks.WALL, Blocks.DIRT, Blocks.CASTLE_WALL, Blocks.ROCK, Blocks.TRUNK)) {
            level(Blocks.GRASS, block);
            // The cursor short of the block, on it and past it.
            for (float cursor : new float[]{2, BLOCK, 12}) {
                for (float from = 0; from < 4; from += 0.3f) {
                    var hero = actor(Team.HEROES, from, ROW);
                    hook(hero, Math.max(cursor, from + 0.1f), ROW);
                    assertEquals(AGAINST, pos(hero).x, 0.02f, block.id() + " from " + from);
                    assertEquals(ROW, pos(hero).y, 1e-3f);
                    assertEquals(Level.FLOOR_H, pos(hero).z, 1e-3f);
                }
            }
        }
    }

    @Test
    void pullsStraightAtAnAngle() {
        level(Blocks.GRASS, Blocks.WALL);
        var hero = actor(Team.HEROES, 1, ROW);
        hook(hero, BLOCK, ROW + 3);
        assertEquals(AGAINST, pos(hero).x, 0.02f);
        assertEquals((AGAINST - 1) * 3 / 4, pos(hero).y - ROW, 0.02f);
    }

    @Test
    void findsNothingToHoldOnOpenFloorAndHalfSteps() {
        for (var column : List.of(new BlockDef[]{Blocks.GRASS}, new BlockDef[]{Blocks.GRASS, Blocks.HALF_GRASS})) {
            level(column);
            var hero = actor(Team.HEROES, 2, ROW);
            assertEquals(HookAbility.RANGE, hook(hero, BLOCK, ROW), 1e-3f, "it is thrown all the same");
            assertEquals(2, pos(hero).x, 1e-3f);
        }
    }

    @Test
    void findsNothingToHoldPastItsRange() {
        level(Blocks.GRASS, Blocks.WALL);
        float edge = BLOCK + 0.5f;
        var near = actor(Team.HEROES, edge + HookAbility.RANGE - 0.1f, ROW);
        hook(near, 0, ROW);
        assertEquals(edge + Collision.RADIUS, pos(near).x, 0.02f);
        float far = edge + HookAbility.RANGE + 0.1f;
        var hero = actor(Team.HEROES, far, ROW);
        hook(hero, 0, ROW);
        assertEquals(far, pos(hero).x, 1e-3f);
    }

    @Test
    void holdsNothingThatIsNotSeen() {
        level(Blocks.GRASS, Blocks.BARRIER);
        var hero = actor(Team.HEROES, 2, ROW);
        assertEquals(BLOCK - 0.5f - 2, hook(hero, 12, ROW), 1e-3f, "but does not fly through");
        assertEquals(2, pos(hero).x, 1e-3f);
        hook(hero, -9, ROW);
        assertEquals(2, pos(hero).x, 1e-3f, "the edge of the map");
        level();
        hero = actor(Team.HEROES, 2, ROW);
        hook(hero, 12, ROW);
        assertEquals(2, pos(hero).x, 1e-3f, "a hole");
    }

    @Test
    void fliesUnderAFloatingBlock() {
        level(Blocks.GRASS, Blocks.AIR, Blocks.DIRT);
        var hero = actor(Team.HEROES, 2, ROW);
        assertEquals(HookAbility.RANGE, hook(hero, 12, ROW), 1e-3f);
    }

    @Test
    void aJumpDoesNotThrowItOverTheBlock() {
        level(Blocks.GRASS, Blocks.DIRT);
        var hero = actor(Team.HEROES, 2, ROW);
        pos(hero).z += 1.3f;
        hook(hero, BLOCK, ROW);
        assertEquals(AGAINST, pos(hero).x, 0.02f);
    }

    @Test
    void pullsFromWhereTheHeroWalkedMeanwhile() {
        level(Blocks.GRASS, Blocks.WALL);
        var hero = actor(Team.HEROES, 1, ROW);
        HOOK.cast(world, hero, new Vector2(BLOCK, ROW));
        world.update(Network.TICK);
        pos(hero).add(0, 0.5f, 0);
        while (hero.hasComponent(HookComponent.class)) world.update(Network.TICK);
        assertEquals(AGAINST, pos(hero).x, 0.02f);
    }

    @Test
    void passesFoesWithoutHurtingThem() {
        level(Blocks.GRASS, Blocks.WALL);
        var hero = actor(Team.HEROES, 1, ROW);
        var foe = actor(Team.MONSTERS, 3, ROW);
        hook(hero, BLOCK, ROW);
        assertEquals(AGAINST, pos(hero).x, 0.02f);
        assertEquals(100, foe.getComponent(HealthComponent.class).orElseThrow().current());
    }

    @Test
    void isRefusedUntilTheLastOneIsBack() {
        for (var column : List.of(new BlockDef[]{Blocks.GRASS}, new BlockDef[]{Blocks.GRASS, Blocks.WALL})) {
            level(column);
            var hero = actor(Team.HEROES, 1, ROW);
            var target = new Vector2(BLOCK, ROW);
            assertEquals(Optional.empty(), HOOK.refuse(world, hero, target));
            HOOK.cast(world, hero, target);
            assertEquals(Optional.of(Outcome.ON_COOLDOWN), HOOK.refuse(world, hero, target));
            while (hero.hasComponent(HookComponent.class)) {
                assertEquals(Optional.of(Outcome.ON_COOLDOWN), HOOK.refuse(world, hero, target));
                world.update(Network.TICK);
            }
            assertEquals(Optional.empty(), HOOK.refuse(world, hero, target));
        }
    }

    private Entity climber(float f, float g) {
        return actor(Team.HEROES, f, g)
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent().upgrade(new HighGround(2)));
    }

    @Test
    void highGroundPullsOntoBlocksOfOneAndTwo() {
        for (var column : List.of(new BlockDef[]{Blocks.GRASS, Blocks.DIRT},
            new BlockDef[]{Blocks.GRASS, Blocks.DIRT, Blocks.DIRT})) {
            level(column);
            for (float from = 0; from < AGAINST; from += 0.15f) {
                for (float aside : new float[]{0, 0.4f, 3}) {
                    var hero = climber(from, ROW);
                    hook(hero, BLOCK, ROW + aside);
                    for (int i = 0; i < 10; i++) world.update(Network.TICK);
                    String where = column.length + " high from " + from + " aside " + aside;
                    assertEquals(BLOCK, Math.round(pos(hero).x), where + " at " + pos(hero));
                    assertEquals(column.length, pos(hero).z, 1e-3f, where + " at " + pos(hero));
                }
            }
            var against = climber(AGAINST - 0.01f, ROW);
            hook(against, BLOCK, ROW);
            assertEquals(column.length, pos(against).z, 1e-3f, "from right beside it");
        }
    }

    @Test
    void highGroundOnlyPullsUpAgainstWhatIsHigherOrAWall() {
        for (var column : List.of(new BlockDef[]{Blocks.GRASS, Blocks.DIRT, Blocks.DIRT, Blocks.DIRT},
            new BlockDef[]{Blocks.GRASS, Blocks.CASTLE_WALL}, new BlockDef[]{Blocks.GRASS, Blocks.ROCK})) {
            level(column);
            var hero = climber(1, ROW);
            hook(hero, BLOCK, ROW);
            assertEquals(AGAINST, pos(hero).x, 0.02f);
            assertEquals(Level.FLOOR_H, pos(hero).z, 1e-3f);
        }
    }

    @Test
    void tellsItsUpgradesOnlyOfAPull() {
        var told = new ArrayList<Float>();
        var upgrade = new HookUpgrade() {
            @Override
            public void tookOff(World world, Entity self, Vector3 from) {
                told.add(from.x);
            }

            @Override
            public void landed(World world, Entity self, Vector3 at) {
                told.add(at.x);
            }
        };
        level(Blocks.GRASS, Blocks.WALL);
        var hero = actor(Team.HEROES, 1, ROW)
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent().upgrade(upgrade));
        hook(hero, 1, 10);
        assertEquals(List.of(), told);
        hook(hero, BLOCK, ROW);
        assertEquals(2, told.size());
        assertEquals(1, told.get(0), 1e-3f);
        assertEquals(AGAINST, told.get(1), 0.02f);
    }
}
