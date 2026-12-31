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
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class HookSystemTest {
    private static final Ability HOOK = Abilities.GRAPPLING_HOOK;
    private static final int SIZE = 20, ROW = 2, BLOCK = 5;
    /**
     * Where a hero stands against the side of the block at {@link #BLOCK}.
     */
    private static final float AGAINST = BLOCK - 0.5f - Hitbox.ACTOR.radius();

    private World world;

    /**
     * Open grass, but for a line of {@code column} at f = {@link #BLOCK}.
     */
    private void level(BlockDef... column) {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++)
            for (int g = 0; g < SIZE; g++) level.column(f, g, f == BLOCK ? Blocks.stack(column) : Blocks.stack(Blocks.GRASS));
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
        HOOK.cast(world, hero, new Vector3(f, g, Level.FLOOR_H));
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
        for (var block : List.of(Blocks.WALL, Blocks.DIRT, Blocks.ROCK)) {
            level(Blocks.GRASS, block);
            // The cursor on the block and past it.
            for (float cursor : new float[]{BLOCK, 12}) {
                for (float from = 0; from < 4; from += 0.3f) {
                    var hero = actor(Team.HEROES, from, ROW);
                    hook(hero, cursor, ROW);
                    assertEquals(AGAINST, pos(hero).x, 0.02f, block.id() + " from " + from);
                    assertEquals(ROW, pos(hero).y, 1e-3f);
                    assertEquals(Level.FLOOR_H, pos(hero).z, 1e-3f);
                }
            }
        }
    }

    /**
     * The hook holds a trunk only where it meets one, and the hero comes as near to it as it is thin.
     */
    @Test
    void aTrunkIsCaughtOnlyWhereTheHookMeetsIt() {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) level.column(f, g, Blocks.stack(Blocks.GRASS));
        run(level.column(BLOCK, ROW, Blocks.stack(Blocks.GRASS, Blocks.TRUNK, Blocks.LEAVES)).build());
        var at = actor(Team.HEROES, 1, ROW);
        hook(at, 9, ROW);
        assertEquals(BLOCK - Blocks.TRUNK.shape().half() - Hitbox.ACTOR.radius(), pos(at).x, 0.02f);

        var past = actor(Team.HEROES, 1, ROW + 0.48f);
        hook(past, 8, ROW + 0.48f);
        assertEquals(8, pos(past).x, 0.02f, "beside the trunk, on its tile");
        assertEquals(Level.FLOOR_H, pos(past).z, 1e-3f, "under the leaves");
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
    void pullsToTheCursorOverOpenFloorAndHalfSteps() {
        for (var column : List.of(new BlockDef[]{Blocks.GRASS}, new BlockDef[]{Blocks.GRASS, Blocks.HALF_GRASS})) {
            level(column);
            for (float cursor : new float[]{3.1f, BLOCK, 9.3f}) {
                var hero = actor(Team.HEROES, 2, ROW);
                assertEquals(cursor - 2, hook(hero, cursor, ROW), 1e-3f);
                assertEquals(cursor, pos(hero).x, 0.02f);
                assertEquals(ROW, pos(hero).y, 1e-3f);
            }
        }
    }

    @Test
    void pullsAsFarAsItReachesToAFarCursor() {
        level(Blocks.GRASS);
        var hero = actor(Team.HEROES, 2, ROW);
        assertEquals(HookAbility.RANGE, hook(hero, 18, ROW), 1e-3f);
        assertEquals(2 + HookAbility.RANGE, pos(hero).x, 0.02f);
        var aslant = actor(Team.HEROES, 2, ROW);
        hook(aslant, 2 + 12, ROW + 16);
        assertEquals(2 + HookAbility.RANGE * 0.6f, pos(aslant).x, 0.02f);
        assertEquals(ROW + HookAbility.RANGE * 0.8f, pos(aslant).y, 0.02f);
    }

    @Test
    void aBlockPastTheCursorOrItsRangeDoesNotCatchIt() {
        level(Blocks.GRASS, Blocks.WALL);
        var hero = actor(Team.HEROES, 1, ROW);
        hook(hero, 3, ROW);
        assertEquals(3, pos(hero).x, 0.02f);
        float edge = BLOCK + 0.5f;
        var near = actor(Team.HEROES, edge + HookAbility.RANGE - 0.1f, ROW);
        hook(near, 0, ROW);
        assertEquals(edge + Hitbox.ACTOR.radius(), pos(near).x, 0.02f);
        var far = actor(Team.HEROES, edge + HookAbility.RANGE + 2, ROW);
        hook(far, 0, ROW);
        assertEquals(edge + 2, pos(far).x, 0.02f);
    }

    @Test
    void landsRightBesideAWallItWasThrownInFrontOf() {
        level(Blocks.GRASS, Blocks.WALL);
        var hero = actor(Team.HEROES, 1, ROW);
        hook(hero, BLOCK - 0.6f, ROW);
        assertEquals(AGAINST, pos(hero).x, 0.03f);
    }

    @Test
    void landsBeforeWhatIsNotSeen() {
        level(Blocks.GRASS, Blocks.BARRIER);
        var hero = actor(Team.HEROES, 2, ROW);
        assertEquals(BLOCK - 0.5f - 2, hook(hero, 12, ROW), 1e-3f, "but does not fly through");
        assertEquals(AGAINST, pos(hero).x, 0.03f);
        hook(hero, -9, ROW);
        assertEquals(-0.5f + Hitbox.ACTOR.radius(), pos(hero).x, 0.03f, "the edge of the map");
        level();
        hero = actor(Team.HEROES, 2, ROW);
        hook(hero, 12, ROW);
        assertEquals(AGAINST, pos(hero).x, 0.03f, "a hole");
        assertEquals(Level.FLOOR_H, pos(hero).z, 1e-3f);
        hook(hero, 12, ROW);
        assertEquals(AGAINST, pos(hero).x, 0.03f, "no nearer");
    }

    @Test
    void dropsWhereTheGroundIsLower() {
        var level = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++)
            for (int g = 0; g < SIZE; g++)
                level.column(f, g, f < BLOCK ? Blocks.stack(Blocks.GRASS, Blocks.DIRT) : Blocks.stack(Blocks.GRASS));
        run(level.build());
        var hero = actor(Team.HEROES, 2, ROW);
        pos(hero).z = 2;
        hook(hero, 9, ROW);
        for (int i = 0; i < 60; i++) world.update(Network.TICK);
        assertEquals(9, pos(hero).x, 0.02f);
        assertEquals(Level.FLOOR_H, pos(hero).z, 1e-3f);
    }

    @Test
    void isRefusedForACursorRightBesideTheHero() {
        level(Blocks.GRASS);
        var hero = actor(Team.HEROES, 2, ROW);
        assertEquals(Optional.of(Outcome.TOO_CLOSE), HOOK.refuse(world, hero, new Vector3(2, ROW, Level.FLOOR_H)));
        assertEquals(Optional.of(Outcome.TOO_CLOSE), HOOK.refuse(world, hero, new Vector3(2.9f, ROW, Level.FLOOR_H)));
        assertEquals(Optional.empty(), HOOK.refuse(world, hero, new Vector3(3.1f, ROW, Level.FLOOR_H)));
    }

    @Test
    void fliesUnderAFloatingBlock() {
        level(Blocks.GRASS, Blocks.AIR, Blocks.DIRT);
        var hero = actor(Team.HEROES, 2, ROW);
        assertEquals(7, hook(hero, 9, ROW), 1e-3f);
        assertEquals(9, pos(hero).x, 0.02f);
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
        HOOK.cast(world, hero, new Vector3(BLOCK, ROW, Level.FLOOR_H));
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
            var target = new Vector3(BLOCK, ROW, Level.FLOOR_H);
            assertEquals(Optional.empty(), HOOK.refuse(world, hero, target));
            HOOK.cast(world, hero, target);
            assertEquals(Optional.of(Outcome.ON_COOLDOWN), HOOK.refuse(world, hero, target));
            while (hero.hasComponent(HookComponent.class)) {
                assertEquals(Optional.of(Outcome.ON_COOLDOWN), HOOK.refuse(world, hero, target));
                world.update(Network.TICK);
            }
            assertEquals(Optional.empty(), HOOK.refuse(world, hero, new Vector3(1, ROW, Level.FLOOR_H)));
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
            new BlockDef[]{Blocks.GRASS, Blocks.WALL, Blocks.BARRIER})) {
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
            public void tookOff(World world, Ground level, Entity self, Vector3 from) {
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
        hook(hero, BLOCK, ROW);
        assertEquals(2, told.size());
        assertEquals(1, told.get(0), 1e-3f);
        assertEquals(AGAINST, told.get(1), 0.02f);
        hook(hero, BLOCK, ROW);
        assertEquals(2, told.size(), "against the block already");
        hook(hero, 2, ROW);
        assertEquals(4, told.size(), "without a block too");
        assertEquals(2, told.get(3), 0.02f);
    }
}
