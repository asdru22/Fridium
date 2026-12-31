package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.content.abilities.SummonAbility;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.systems.combat.StrikeSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class PetTest {
    private static final Level LEVEL = Level.parse(
        "..............",
        "..............",
        "..............",
        "P.............");

    private final SplittableRandom rng = new SplittableRandom(1);
    private final World world = new World();

    private Entity hero(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private Entity pet(Entity owner, float f, float g) {
        return PetSpawner.spawn(world, Pets.WOLF, owner, f, g, Level.FLOOR_H);
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    private static TransformComponent at(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow();
    }

    private void run(float seconds) {
        for (float t = 0; t < seconds - 1e-4f; t += 0.05f) world.update(0.05f);
    }

    @Test
    void aPetIsOnItsOwnersTeamAndDropsNoLoot() {
        var pet = pet(hero(8, 1), 1, 1);
        assertEquals(Team.HEROES, pet.getComponent(TeamComponent.class).orElseThrow().team());
        assertFalse(pet.hasComponent(LootComponent.class));
    }

    @Test
    void withNothingToChaseAPetWalksAfterItsOwner() {
        world.addSystem(new LeashSystem()).addSystem(new ChaseSystem(new NavGrids(LEVEL)));
        var owner = hero(8.5f, 1.5f);
        var pet = pet(owner, 1.5f, 1.5f);
        world.update(0.05f);
        assertTrue(pet.getComponent(VelocityComponent.class).orElseThrow().v.x > 0, "heads for its owner");

        at(pet).pos.set(7.6f, 1.5f, Level.FLOOR_H);
        world.update(0.05f);
        assertEquals(0, pet.getComponent(VelocityComponent.class).orElseThrow().v.x, 1e-4f,
            "stops beside its owner");
    }

    @Test
    void aPetAttacksAnEnemyInRange() {
        world.addSystem(new StrikeSystem(rng, new HitResolver(rng)));
        var owner = hero(10, 1);
        pet(owner, 2, 1);
        var enemy = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(3, 1, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
        run(0.5f);
        assertTrue(health(enemy) < 100);
        assertEquals(100, health(owner));
    }

    @Test
    void anEnemyStrikesAPetNearerThanTheHero() {
        world.addSystem(new StrikeSystem(rng, new HitResolver(rng)));
        var owner = hero(8, 1);
        var pet = pet(owner, 3, 1);
        EnemySpawner.spawn(world, Enemies.ORC, 2, 1);
        run(0.6f);
        assertTrue(health(pet) < pet.getComponent(HealthComponent.class).orElseThrow().max());
        assertEquals(100, health(owner));
    }

    @Test
    void aPetPastItsLeashIsBroughtToItsOwner() {
        world.addSystem(new LeashSystem());
        var owner = hero(12, 1);
        var pet = pet(owner, 1, 1);
        world.update(0.05f);
        assertEquals(12, at(pet).pos.x, 1e-4f);
        assertEquals(1, at(pet).pos.y, 1e-4f);
    }

    @Test
    void aPetDiesWithItsOwnerOrWhenTheOwnerLeaves() {
        world.addSystem(new LeashSystem());
        var owner = hero(3, 1);
        var pet = pet(owner, 1, 1);
        world.update(0.05f);
        assertTrue(health(pet) > 0);
        owner.getComponent(HealthComponent.class).orElseThrow().set(0);
        world.update(0.05f);
        assertEquals(0, health(pet));

        var leaver = hero(3, 2);
        var other = pet(leaver, 1, 2);
        world.despawn(leaver);
        world.update(0.05f);
        world.update(0.05f);
        assertEquals(0, health(other));
    }

    @Test
    void summoningAgainReplacesThePet() {
        // Despawns take effect after a system runs, as casts happen inside one.
        world.addSystem((w, delta) -> {
        });
        var owner = hero(3, 1);
        var summon = new SummonAbility("summon", 0, Pets.WOLF);
        summon.cast(world, owner, new Vector3());
        world.update(0);
        summon.cast(world, owner, new Vector3());
        world.update(0);
        var pets = new ArrayList<Entity>();
        world.eachEntity(FollowOwnerComponent.class, (e, f) -> pets.add(e));
        assertEquals(1, pets.size());
    }
}
