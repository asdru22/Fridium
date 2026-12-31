package io.github.asdru22.fridium.systems.level;

import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.BlockEvents;
import io.github.asdru22.fridium.level.LevelChanger;
import io.github.asdru22.fridium.level.StruckTiles;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Spikes on tiles 1 and 2 of a row of grass, and on half a block at 4; 5 and 6 are higher ground.
 */
class SpikesTest {
    private static final int PERIOD = 3 * Network.TICK_RATE, RISE = 2 * Network.TICK_RATE,
        LATE = Math.round(Network.DRAWN_LATE * Network.TICK_RATE);
    private static final double HEALTH = 200, HURT = 20;

    private final Level level = Level.builder(7, 1)
        .column(0, 0, Blocks.stack(Blocks.GRASS))
        .column(1, 0, Blocks.stack(Blocks.GRASS, Blocks.SPIKES))
        .column(2, 0, Blocks.stack(Blocks.GRASS, Blocks.SPIKES))
        .column(3, 0, Blocks.stack(Blocks.GRASS))
        .column(4, 0, Blocks.stack(Blocks.GRASS, Blocks.HALF_GRASS, Blocks.SPIKES))
        .column(5, 0, Blocks.stack(Blocks.GRASS, Blocks.DIRT))
        .column(6, 0, Blocks.stack(Blocks.GRASS, Blocks.DIRT)).build();
    private final World world = new World();
    private final InvulnerableComponent frames = new InvulnerableComponent();
    private int tick = -1;

    SpikesTest() {
        var blocks = new BlockEvents(level, new LevelChanger(level, new NavGrids(level), change -> {
        }), new StruckTiles(level), () -> tick, (coins, at) -> fail());
        world.addSystem(new StandingSystem(blocks, new HitResolver(new SplittableRandom(1))));
    }

    private Entity actor(Team team, float f, float h) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, 0, h))
            .addComponent(HealthComponent.class, new HealthComponent(HEALTH))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.DEFENSE, 300))
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private static double lost(Entity e) {
        return HEALTH - e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    /**
     * Runs every tick up to {@code last}, included.
     */
    private void until(int last) {
        while (tick < last) {
            tick++;
            world.update(Network.TICK);
        }
    }

    @Test
    void theyHurtHeroesAndMobsAlikeOnceEachTimeTheyComeOut() {
        var hero = actor(Team.HEROES, 1, 1);
        var mob = actor(Team.MONSTERS, 2.3f, 1);
        until(RISE + LATE - 1);
        assertEquals(0, lost(hero), "players do not see them out yet");
        until(RISE + LATE);
        for (var who : new Entity[]{hero, mob}) assertEquals(HURT, lost(who), 1e-6, "a tenth, whatever its defense");
        until(PERIOD + RISE + LATE - 1);
        assertEquals(HURT, lost(hero), 1e-6);
        until(PERIOD + RISE + LATE);
        for (var who : new Entity[]{hero, mob}) assertEquals(2 * HURT, lost(who), 1e-6);
    }

    @Test
    void whoCrossesManyIsHurtOnceAndWhoComesLateIsToo() {
        var walker = actor(Team.HEROES, 0, 1);
        var pos = walker.getComponent(TransformComponent.class).orElseThrow().pos;
        until(RISE + LATE + 10);
        assertEquals(0, lost(walker), "beside them");
        pos.x = 1;
        until(RISE + LATE + 11);
        assertEquals(HURT, lost(walker), 1e-6);
        pos.x = 2;
        until(PERIOD);
        assertEquals(HURT, lost(walker), 1e-6);
    }

    @Test
    void whoIsNotOnTheGroundIsSafe() {
        var jumping = actor(Team.HEROES, 1, 1.5f);
        var onStep = actor(Team.HEROES, 4, 1.5f);
        var above = actor(Team.HEROES, 5, 2);
        until(PERIOD);
        assertEquals(0, lost(jumping));
        assertEquals(HURT, lost(onStep), 1e-6);
        assertEquals(0, lost(above));
    }

    @Test
    void whoCannotBeHurtNowIsHurtAsSoonAsItCan() {
        var hero = actor(Team.HEROES, 1, 1).addComponent(InvulnerableComponent.class, frames);
        frames.grant(100);
        until(RISE + LATE + 20);
        assertEquals(0, lost(hero));
        hero.removeComponent(InvulnerableComponent.class);
        until(RISE + LATE + 21);
        assertEquals(HURT, lost(hero), 1e-6);
        assertFalse(hero.hasComponent(InvulnerableComponent.class), "a foe may hit it right after");
    }

    /**
     * Server and client work it out from the same tick: they hurt only while they are drawn as out, by those who see
     * the level as late as it gets too.
     */
    @Test
    void theyHurtOnlyWhileTheyAreSeenOut() {
        var look = Blocks.SPIKES.state().look();
        assertEquals(0, look.shown(-1), "ticks before the first count as well");
        int out = 0;
        for (int t = 0; t < 2 * PERIOD; t++) {
            if (look.shown(t) == 0) out++;
            tick = t;
            var fresh = actor(Team.HEROES, 1, 1);
            world.update(Network.TICK);
            boolean hurt = lost(fresh) > 0;
            world.despawn(fresh);
            assertEquals(look.shown(t) == 0 && look.shown(t - LATE) == 0, hurt, "tick " + t);
        }
        assertEquals(2 * Network.TICK_RATE, out, "a second out of every three");
    }
}
