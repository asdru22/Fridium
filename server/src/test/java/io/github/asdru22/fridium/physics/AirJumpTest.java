package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.physics.MovementStatsSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The jump in the air of a {@link Artefacts#CLOUD_CHARM}, on the server and in the client's prediction, which must stay
 * the same tick for tick.
 */
class AirJumpTest {
    private static final BlockState A = Blocks.AIR.state(), G = Blocks.GRASS.state();
    /**
     * Highest a jump from the ground gets above it, and a tick by which it has.
     */
    private static final float SINGLE = 9 * 9 / (2 * 30f);
    private static final int APEX = 18;

    private World world;
    private Entity hero;
    /**
     * The prediction, stepped beside the server.
     */
    private Level level;
    private final Vector3 pos = new Vector3(), vel = new Vector3();
    private final AirJumps air = new AirJumps();
    private float highest;

    /**
     * A strip along f of these columns, the hero with the charm on the one at {@code f}.
     */
    private void start(float f, List<List<BlockState>> columns) {
        var b = Level.builder(columns.size(), 1);
        for (int i = 0; i < columns.size(); i++) b.column(i, 0, columns.get(i));
        level = b.build();
        world = new World()
            .addSystem(new MovementStatsSystem())
            .addSystem(new PlayerInputSystem(level))
            .addSystem(new DashSystem(level, new HitResolver(new SplittableRandom(1))))
            .addSystem(new PhysicsSystem(level));
        var inventory = new InventoryComponent(HeroClass.PALADIN);
        assertTrue(inventory.store(ItemInstance.plain(Artefacts.CLOUD_CHARM)));
        hero = Hero.spawn(world, Heroes.PALADIN, f, 0,
            new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS), inventory);
        wear(true);
        at().z = Collision.ground(level, Hitbox.ACTOR, f, 0, Float.POSITIVE_INFINITY);
        pos.set(at());
    }

    private static List<List<BlockState>> flat(int length) {
        return Collections.nCopies(length, List.of(G));
    }

    /**
     * Moves the charm into its slot, or back into the bag.
     */
    private void wear(boolean on) {
        var inventory = hero.getComponent(InventoryComponent.class).orElseThrow();
        int slot = InventoryComponent.slotCell(EquipSlot.ARTEFACTS.getFirst());
        int bag = 0;
        assertTrue(on ? inventory.move(bag, slot) : inventory.move(slot, bag));
        Hero.equipmentChanged(hero);
    }

    private Vector3 at() {
        return hero.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private Vector3 speed() {
        return hero.getComponent(VelocityComponent.class).orElseThrow().v;
    }

    private JumpComponent jump() {
        return hero.getComponent(JumpComponent.class).orElseThrow();
    }

    /**
     * One tick of both sides, and what they agree on.
     */
    private void tick(float moveF, boolean press, Vector2 dash) {
        var in = hero.getComponent(PlayerInputComponent.class).orElseThrow();
        in.move.set(moveF, 0);
        in.jumps = press ? 1 : 0;
        world.update(Network.TICK);
        Movement.step(level, pos, vel, moveF, 0, press, air, dash, Network.TICK, Movers.of(hero));
        assertEquals(at().x, pos.x, 1e-5f, "f");
        assertEquals(at().z, pos.z, 1e-5f, "h");
        assertEquals(speed().z, vel.z, 1e-5f, "vh");
        assertEquals(jump().air.used, air.used, "jumps used");
        highest = Math.max(highest, pos.z);
    }

    /**
     * {@code ticks} ticks walking at {@code moveF}, jumping in those of {@code presses}, counted from 0.
     */
    private void run(int ticks, float moveF, Integer... presses) {
        var at = Set.of(presses);
        for (int i = 0; i < ticks; i++) tick(moveF, at.contains(i), null);
    }

    @Test
    void aSecondPressInTheAirJumpsAgainAndAThirdDoesNothingUntilItLands() {
        start(1, flat(3));
        run(60, 0, 0);
        float single = highest;
        assertEquals(Level.FLOOR_H + SINGLE, single, 0.1f);
        assertEquals(0, air.used, "jumped once, from the ground");

        highest = 0;
        run(APEX + 1, 0, 0, APEX);
        assertEquals(1, air.used);
        run(5, 0, 2);
        assertEquals(1, air.used, "the third press finds none left");
        run(80, 0);
        assertEquals(Level.FLOOR_H + 2 * SINGLE, highest, 0.2f);
        assertEquals(Level.FLOOR_H, pos.z, 1e-4f);
        assertEquals(0, air.used, "back on the ground");

        highest = 0;
        run(100, 0, 0, APEX);
        assertEquals(Level.FLOOR_H + 2 * SINGLE, highest, 0.2f, "again after landing");
    }

    @Test
    void walkingOffALedgeLeavesTheOneInTheAir() {
        start(1, List.of(List.of(G, G, G), List.of(G, G, G), List.of(G), List.of(G), List.of(G), List.of(G), List.of(G)));
        int ticks = 0;
        while (Collision.onGround(level, Hitbox.ACTOR, pos)) {
            tick(1, false, null);
            assertTrue(++ticks < 60, "never fell off");
        }
        run(3, 1);
        assertTrue(vel.z < 0);
        tick(1, true, null);
        assertTrue(vel.z > 8, "up again");
        run(2, 1);
        tick(1, true, null);
        assertEquals(1, air.used);
        run(80, 0);
        assertEquals(Level.FLOOR_H, pos.z, 1e-4f);
    }

    @Test
    void itWorksDuringALeapToo() {
        start(1, flat(9));
        Abilities.INTERCEPT.cast(world, hero, new Vector3(6, 0, Level.FLOOR_H));
        // The client learns of a leap from the snapshot after its first tick.
        world.update(Network.TICK);
        pos.set(at());
        vel.set(speed());
        var dash = new Vector2(vel.x, vel.y);
        int left = Math.round(hero.getComponent(DashComponent.class).orElseThrow().timeLeft(Network.TICK) / Network.TICK);
        assertTrue(left > 6);
        for (int i = 0; i < left; i++) tick(0, i == 4, dash);
        assertEquals(1, air.used);
        assertTrue(hero.hasComponent(DashComponent.class), "it lasts as long as it said");
    }

    @Test
    void takenOffInTheAirItGivesNoneAndPutBackOnNoMoreThanWasLeft() {
        start(1, flat(3));
        run(5, 0, 0);
        wear(false);
        tick(0, false, null);
        float falling = vel.z;
        tick(0, true, null);
        assertTrue(vel.z < falling, "no jump left without it");
        assertEquals(0, air.used);

        wear(true);
        tick(0, false, null);
        tick(0, true, null);
        assertEquals(1, air.used);
        wear(false);
        tick(0, false, null);
        wear(true);
        tick(0, false, null);
        falling = vel.z;
        tick(0, true, null);
        assertTrue(vel.z < falling, "swapping it brings none back");
        run(80, 0);
        assertEquals(0, air.used);
    }

    /**
     * Under a bridge, one block over the head: neither jump gets through, and the second is used up.
     */
    @Test
    void aCeilingStopsBothJumps() {
        start(1, Collections.nCopies(3, List.of(G, A, A, G)));
        at().z = pos.z = Level.FLOOR_H;
        run(12, 0, 0, 8);
        assertEquals(1, air.used);
        run(60, 0);
        assertEquals(Level.FLOOR_H + 2 - Hitbox.ACTOR.height(), highest, 1e-3f);
        assertEquals(Level.FLOOR_H, pos.z, 1e-4f);
    }

    /**
     * From beside a bridge two blocks up, which one jump does not reach.
     */
    @Test
    void itLandsOnABridgeOneJumpDoesNotReach() {
        List<BlockState> bridge = List.of(G, A, G);
        start(1, List.of(List.of(G), List.of(G), List.of(G), bridge, bridge, bridge, bridge, bridge, bridge));
        run(APEX, 0, 0);
        run(80, 1);
        assertTrue(pos.z < 2, "walks under or beside it after one jump");

        start(1, List.of(List.of(G), List.of(G), List.of(G), bridge, bridge, bridge, bridge, bridge, bridge));
        vel.setZero();
        air.used = 0;
        run(APEX, 0, 0);
        tick(1, true, null);
        run(40, 1);
        run(30, 0);
        assertEquals(3, pos.z, 1e-4f, "on top");
        assertEquals(0, air.used, "a bridge is ground");
    }

    /**
     * Nobody gets under a bridge over nothing, where there is no floor to fall on, however they jump at it; from above
     * it is ground like any other.
     */
    @Test
    void aBridgeOverNothingIsOnlyEnteredFromAbove() {
        List<BlockState> bridge = List.of(A, G);
        start(4, List.of(bridge, bridge, bridge, List.of(G), List.of(G), List.of(G)));
        run(60, -1);
        assertTrue(pos.x > 2.5f, "stopped at " + pos.x);
        assertEquals(Level.FLOOR_H, pos.z, 1e-4f);
        run(APEX, -1, 0);
        tick(-1, true, null);
        run(40, -1);
        assertTrue(pos.x < 2.5f, "onto it, at " + pos.x);
        assertEquals(2, pos.z, 1e-4f);
        assertEquals(0, air.used);
    }
}
