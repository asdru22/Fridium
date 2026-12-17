package io.github.asdru22.fridium.systems.level;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.level.ReviveComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReviveSystemTest {
    private static final int GRAVE = 7;
    /**
     * Exact in binary, so {@link io.github.asdru22.fridium.entities.Tombstone#REVIVE} is a whole number of steps: 40.
     */
    private static final float STEP = 0.125f;
    private final List<Entity> revived = new ArrayList<>();
    private final World world = new World();
    private final Entity hero = world.spawn()
        .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
        .addComponent(TransformComponent.class, new TransformComponent(1, 1, 0));
    private final Entity grave = world.spawn()
        .addComponent(TransformComponent.class, new TransformComponent(2, 1, 0))
        .addComponent(TombstoneComponent.class, new TombstoneComponent())
        .addComponent(NetIdComponent.class, new NetIdComponent(GRAVE));

    @BeforeEach
    void systems() {
        world.addSystem(new ReviveSystem(revived::add))
            // Hits taken last only one tick, as SnapshotSystem clears them.
            .addSystem((w, delta) -> w.each(HitsTakenComponent.class, taken -> taken.hits.clear()));
    }

    private void hold(int id, int steps) {
        hero.getComponent(PlayerInputComponent.class).orElseThrow().held = id;
        for (int i = 0; i < steps; i++) world.update(STEP);
    }

    private void hit(Hit hit) {
        hero.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).hits.add(hit);
    }

    @Test
    void bringsTheHeroBackAfterFiveSecondsHeldAndNotBefore() {
        hold(GRAVE, 39);
        assertTrue(revived.isEmpty(), "4.875 s is not enough");
        hold(GRAVE, 1);
        assertEquals(List.of(grave), revived);
    }

    @Test
    void lettingGoStartsTheHoldOver() {
        hold(GRAVE, 30);
        hold(-1, 1);
        assertEquals(0, hero.getComponent(ReviveComponent.class).orElseThrow().seconds);
        hold(GRAVE, 39);
        assertTrue(revived.isEmpty());
        hold(GRAVE, 1);
        assertEquals(1, revived.size());
    }

    @Test
    void walkingOutOfReachStartsTheHoldOver() {
        hold(GRAVE, 30);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(9, 9, 0);
        hold(GRAVE, 5);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(1, 1, 0);
        hold(GRAVE, 39);
        assertTrue(revived.isEmpty());
    }

    @Test
    void damageStartsTheHoldOverWhileTheButtonStaysDown() {
        hold(GRAVE, 30);
        hit(new Hit(1, false, Hit.Kind.MELEE));
        hold(GRAVE, 1);
        assertEquals(0, hero.getComponent(ReviveComponent.class).orElseThrow().seconds, "the hit tick counts nothing");
        hold(GRAVE, 39);
        assertTrue(revived.isEmpty());
        hold(GRAVE, 1);
        assertEquals(1, revived.size());
    }

    @Test
    void aDodgedHitDoesNotStopTheHold() {
        hold(GRAVE, 30);
        hit(new Hit(1, false, Hit.Kind.MELEE).dodge());
        hold(GRAVE, 10);
        assertEquals(1, revived.size());
    }

    @Test
    void aDyingHeroRevivesNobody() {
        hero.addComponent(DyingComponent.class, new DyingComponent());
        hold(GRAVE, 50);
        assertTrue(revived.isEmpty());
    }

    @Test
    void holdingSomethingElseIsNoRevive() {
        hold(GRAVE + 1, 50);
        assertTrue(revived.isEmpty());
        assertEquals(0, hero.getComponent(ReviveComponent.class).orElseThrow().fraction(5));
    }
}
