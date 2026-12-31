package io.github.asdru22.fridium.level;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.blocks.TestBlocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.TileChange;
import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What blocks do when they are struck or charged into, on a row of a few tiles.
 */
class BlockEventsTest {
    private static final CoinDrop VASE = new CoinDrop(1, 3), BOTH = new CoinDrop(5, 5);
    private final World world = new World();
    private final Entity hero = world.spawn().addComponent(PlayerComponent.class, new PlayerComponent());
    private final Entity mob = world.spawn();
    private final List<CoinDrop> coins = new ArrayList<>();
    private final List<Vector3> dropped = new ArrayList<>();
    private Level level;
    private LevelChanger changer;
    private HitResolver hits;

    /**
     * Grass with each of {@code on} on a tile of its own, bottom first.
     */
    private void on(BlockDef[]... on) {
        var b = Level.builder(on.length, 1);
        for (int f = 0; f < on.length; f++) {
            var stack = new ArrayList<BlockDef>(List.of(Blocks.GRASS));
            stack.addAll(List.of(on[f]));
            b.column(f, 0, Blocks.stack(stack.toArray(new BlockDef[0])));
        }
        level = b.build();
        var struck = new StruckTiles(level);
        changer = new LevelChanger(level, new NavGrids(level), change -> struck.changed(change.f(), change.g()));
        hits = new HitResolver(new SplittableRandom(1), CombatRecord.NONE,
            new BlockEvents(level, changer, struck, () -> 0, (drop, at) -> {
                coins.add(drop);
                dropped.add(at);
            }));
    }

    private static BlockDef[] tile(BlockDef... on) {
        return on;
    }

    private void strike(Entity by, float f, float radius) {
        hits.strikeBlocks(world, by, StruckArea.around(new Vector3(f, 0, Level.FLOOR_H), new Sphere(radius)));
    }

    private int blocks(int f) {
        return level.column(f, 0).size();
    }

    @Test
    void aVaseBreaksWhenAHeroStrikesItAndOnlyOnce() {
        on(tile(), tile(Blocks.VASE), tile(Blocks.WALL), tile(Blocks.VASE));
        strike(hero, 0, 0.7f);
        assertEquals(2, blocks(1), "out of reach");
        strike(hero, 0, 0.8f);
        assertEquals(Blocks.stack(Blocks.GRASS), level.column(1, 0));
        assertEquals(List.of(VASE), coins);
        assertEquals(new Vector3(1, 0, Level.FLOOR_H), dropped.getFirst());
        strike(hero, 1, 0.6f);
        assertEquals(1, coins.size());
        assertEquals(2, blocks(2), "a wall does not mind");
        assertEquals(2, blocks(3));
        strike(hero, 0, 5);
        assertEquals(List.of(VASE, VASE), coins);
    }

    @Test
    void onlyAHeroStrikesBlocks() {
        on(tile(), tile(Blocks.VASE));
        strike(mob, 1, 1);
        strike(null, 1, 1);
        assertEquals(2, blocks(1));
        assertFalse(hits.charge(world, mob, new GridPoint2(1, 0)), "nor does a charge break a vase");
        assertEquals(2, blocks(1));
    }

    @Test
    void aStrikeReachesNoOtherFloor() {
        on(tile(), tile(Blocks.WALL, Blocks.WALL, Blocks.VASE));
        strike(hero, 1, 1);
        assertEquals(4, blocks(1));
        hits.strikeBlocks(world, hero, StruckArea.around(new Vector3(1, 0, 3), new Sphere(1)));
        assertEquals(3, blocks(1));
        assertEquals(3, dropped.getFirst().z);
    }

    /**
     * The upper one would fall with the lower one: both are struck, so both give their coins.
     */
    @Test
    void vasesOnTopOfEachOtherAllBreak() {
        on(tile(), tile(Blocks.VASE, Blocks.VASE));
        strike(hero, 1, 1);
        assertEquals(1, blocks(1));
        assertEquals(2, coins.size());
    }

    @Test
    void aChargeBringsAPillarDownWithAllOnItAndNothingElse() {
        on(tile(Blocks.PILLAR, Blocks.PILLAR, Blocks.BARRIER), tile(Blocks.WALL), tile());
        strike(hero, 0, 1);
        assertEquals(4, blocks(0), "no attack does");
        assertTrue(hits.charge(world, mob, new GridPoint2(0, 0)));
        assertEquals(1, blocks(0));
        assertFalse(hits.charge(world, mob, new GridPoint2(0, 0)), "it is gone");
        assertFalse(hits.charge(world, mob, new GridPoint2(1, 0)));
        assertFalse(hits.charge(world, mob, new GridPoint2(9, 9)), "off the level");
        assertTrue(coins.isEmpty());
    }

    @Test
    void aBlockWithTwoBehavioursDoesBoth() {
        on(tile(TestBlocks.PILLAR_VASE), tile(), tile(TestBlocks.PILLAR_VASE));
        strike(hero, 0, 1);
        assertEquals(1, blocks(0));
        assertEquals(List.of(BOTH), coins);
        assertTrue(hits.charge(world, mob, new GridPoint2(2, 0)));
        assertEquals(1, blocks(2));
        assertEquals(1, coins.size(), "coins are for a strike");
    }

    @Test
    void theGroundItselfNeverBreaks() {
        level = Level.builder(1, 1).column(0, 0, Blocks.stack(Blocks.VASE)).build();
        var struck = new StruckTiles(level);
        changer = new LevelChanger(level, new NavGrids(level), change -> fail("it changed"));
        hits = new HitResolver(new SplittableRandom(1), CombatRecord.NONE,
            new BlockEvents(level, changer, struck, () -> 0, (drop, at) -> fail("it gave coins")));
        hits.strikeBlocks(world, hero, (feet, wide) -> true);
        assertEquals(1, blocks(0));
    }

    @Test
    void aVaseThatAppearsIsStruckToo() {
        on(tile(), tile());
        changer.change(world, new TileChange(1, 0, Blocks.stack(Blocks.GRASS, Blocks.VASE)));
        strike(hero, 1, 1);
        assertEquals(1, blocks(1));
        assertEquals(1, coins.size());
    }
}
