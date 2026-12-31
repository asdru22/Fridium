package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What a level that changes does to who and what is on it, on the server.
 */
class LevelChangerTest {
    private static final BlockDef[] FLOOR = {Blocks.GRASS};
    /**
     * A wall across, open only at its far end.
     */
    private final Level level = walled();
    private final NavGrids grids = new NavGrids(level);
    private final NavGrid nav = grids.of(Hitbox.ACTOR);
    private final List<TileChange> told = new ArrayList<>();
    private final LevelChanger changer = new LevelChanger(level, grids, told::add);
    private final World world = new World()
        .addSystem(new ChaseSystem(grids))
        .addSystem(new HopSystem(level))
        .addSystem(new PhysicsSystem(level))
        .addSystem(new ProjectileSystem(new SplittableRandom(1), level, new HitResolver(new SplittableRandom(1))));

    private static Level walled() {
        var b = Level.builder(9, 12);
        for (int f = 0; f < 9; f++) for (int g = 0; g < 12; g++) b.column(f, g, Blocks.stack(FLOOR));
        for (int g = 0; g < 11; g++) b.column(4, g, Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.WALL, Blocks.BARRIER));
        // A hill one can stand on.
        return b.column(7, 7, Blocks.stack(Blocks.DIRT, Blocks.DIRT, Blocks.GRASS))
            .mark(new Marker(MarkerKind.HERO, 0, 0)).build();
    }

    private boolean change(int f, int g, BlockDef... blocks) {
        return changer.change(world, new TileChange(f, g, Blocks.stack(blocks)));
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) world.update(Network.TICK);
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private Entity orc(float f, float g, float h) {
        var orc = EnemySpawner.spawn(world, Enemies.ORC, f, g);
        pos(orc).z = h;
        return orc;
    }

    private Entity foe(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    @Test
    void whoStandsBesideAFallingPillarStaysAndMayWalkIn() {
        var beside = orc(3.1f, 1, Level.FLOOR_H);
        ticks(1);
        var before = pos(beside).cpy();
        assertTrue(change(4, 1, FLOOR));
        ticks(10);
        assertEquals(before, pos(beside));
        assertEquals(0, Collision.slide(level, Hitbox.ACTOR, pos(beside), 0.8f, 0));
        assertEquals(1, told.size());
    }

    @Test
    void whoStandsOnASinkingHillFallsToTheFloor() {
        var on = orc(7, 7, 3);
        ticks(1);
        assertEquals(3, pos(on).z);
        assertTrue(change(7, 7, FLOOR));
        ticks(1);
        assertTrue(pos(on).z < 3 && pos(on).z > 2, "falls, not jumps down");
        ticks(60);
        assertEquals(Level.FLOOR_H, pos(on).z);
        assertEquals(7, pos(on).x, 1e-4f);
    }

    @Test
    void rubbleHigherThanTheFloorLiftsNobodyBesideIt() {
        var beside = orc(3.1f, 1, Level.FLOOR_H);
        assertTrue(change(4, 1, Blocks.DIRT, Blocks.HALF_GRASS));
        ticks(5);
        assertEquals(Level.FLOOR_H, pos(beside).z);
        assertEquals(0, Collision.slide(level, Hitbox.ACTOR, pos(beside), 0.8f, 0), "a half step up");
    }

    @Test
    void aBlockThatAppearsLiftsWhoIsThere() {
        var on = orc(2, 2, Level.FLOOR_H);
        var edge = orc(2.6f, 2.3f, Level.FLOOR_H);
        var beside = orc(2, 3, Level.FLOOR_H);
        var grave = Tombstone.spawn(world, "Ann", 2, 2);
        assertTrue(change(2, 2, Blocks.DIRT, Blocks.GRASS));
        for (var lifted : List.of(on, edge, grave)) assertEquals(Level.FLOOR_H + 1, pos(lifted).z);
        assertEquals(Level.FLOOR_H, pos(beside).z);
        ticks(5);
        assertEquals(Level.FLOOR_H + 1, pos(on).z);
        assertEquals(2, nav.height(2, 2));
    }

    @Test
    void aRoofOverSomebodyLiftsNobody() {
        var under = orc(2, 2, Level.FLOOR_H);
        assertTrue(change(2, 2, Blocks.GRASS, Blocks.AIR, Blocks.DIRT));
        ticks(5);
        assertEquals(Level.FLOOR_H, pos(under).z);
    }

    /**
     * Nothing is kept, told or changed.
     */
    @Test
    void whatWouldTrapSomebodyIsRefused() {
        var on = orc(2, 2, Level.FLOOR_H);
        orc(2.6f, 5, Level.FLOOR_H);
        var before = LevelFormat.writeCompact(level);
        for (int g : new int[]{2, 5}) {
            assertFalse(change(2, g, Blocks.GRASS, Blocks.BARRIER));
            assertFalse(change(2, g, Blocks.GRASS, Blocks.WALL, Blocks.BARRIER));
            assertFalse(change(2, g), "a hole");
        }
        assertFalse(change(-1, 2, FLOOR));
        assertFalse(change(2, 2, FLOOR), "is so already");
        ticks(5);
        assertEquals(Level.FLOOR_H, pos(on).z);
        assertEquals(before, LevelFormat.writeCompact(level));
        assertTrue(told.isEmpty());
        assertEquals(Level.FLOOR_H, nav.height(2, 2));

        assertTrue(change(2, 8, Blocks.GRASS, Blocks.BARRIER), "nobody there");
        assertTrue(Float.isNaN(nav.height(2, 8)));
    }

    @Test
    void whatCannotFallIsPutDown() {
        var grave = Tombstone.spawn(world, "Ann", 7, 7);
        pos(grave).z = 3;
        var elsewhere = Tombstone.spawn(world, "Bob", 6, 7);
        change(7, 7, FLOOR);
        assertEquals(Level.FLOOR_H, pos(grave).z);
        assertEquals(Level.FLOOR_H, pos(elsewhere).z);
    }

    private Entity arrow(float f, float g, float h) {
        return ProjectileSpawner.spawn(world, Projectiles.ARROW, null, new Vector3(f, g, h), new Vector3(12, 0, 0),
            new Vector2(1, 0), 0, null);
    }

    @Test
    void anArrowFliesWhereThePillarWasAndOneStuckInItComesDown() {
        var stuck = arrow(3, 1, 2);
        ticks(10);
        assertFalse(stuck.getComponent(ProjectileComponent.class).orElseThrow().flying());
        assertTrue(pos(stuck).z > 1.5f && pos(stuck).x < 3.5f, "in its side");
        change(4, 1, FLOOR);
        assertEquals(Level.FLOOR_H, pos(stuck).z);

        var next = arrow(3, 1, 2);
        ticks(6);
        assertTrue(next.getComponent(ProjectileComponent.class).orElseThrow().flying());
        assertTrue(pos(next).x > 4);
    }

    @Test
    void theGridIsWhatItWouldBeMadeAnew() {
        var bodies = List.of(Hitbox.ACTOR, Hitbox.ACTOR.scaled(1.7f), Hitbox.ACTOR.scaled(3));
        // Made before the tiles change, so that they have to follow.
        bodies.forEach(grids::of);
        change(4, 1, FLOOR);
        change(7, 7, Blocks.DIRT, Blocks.HALF_GRASS);
        for (var body : bodies) {
            NavGrid anew = NavGrid.of(level, body), followed = grids.of(body);
            for (float f = 0; f < 9; f += 0.5f) for (float g = 0; g < 12; g += 0.5f) {
                assertEquals(anew.height(f, g), followed.height(f, g));
                for (float df = -0.5f; df <= 0.5f; df += 0.5f) for (float dg = -0.5f; dg <= 0.5f; dg += 0.5f)
                    assertEquals(anew.canStep(f, g, f + df, g + dg, 0.5f),
                        followed.canStep(f, g, f + df, g + dg, 0.5f));
            }
        }
        var path = new Array<Vector2>();
        assertTrue(nav.findPath(new Vector3(3, 1, 1), new Vector3(5, 1, 1), 0.5f, path));
        assertEquals(5, path.size, "straight through, half a tile at a time");
    }

    @Test
    void aMobOnItsWayAroundTurnsToTheNewGapWithinHalfASecond() {
        var orc = orc(2, 3, Level.FLOOR_H);
        foe(6, 1);
        ticks(30);
        float g = pos(orc).y;
        assertTrue(g > 3.2f, "goes up, around the wall: " + g);
        change(4, 1, FLOOR);
        ticks(31);
        g = pos(orc).y;
        ticks(5);
        assertTrue(pos(orc).y < g, "turned back");
        ticks(240);
        assertTrue(pos(orc).x > 4, "through the gap: " + pos(orc));
    }
}
