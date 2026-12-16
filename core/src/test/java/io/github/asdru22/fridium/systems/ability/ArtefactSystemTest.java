package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.artefacts.HealBurst;
import io.github.asdru22.fridium.components.ability.ArtefactCooldownComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ArtefactSystemTest {
    private final World world = new World().addSystem(new ArtefactSystem(new HitResolver(new SplittableRandom(1))));

    /**
     * An artefact not registered in {@code Items}, doing {@code action}.
     */
    private static ItemDef artefact(ArtefactAction action, float cooldown, boolean aimed) {
        return new ItemDef("test", "Test", Sprites.MISSING_ITEM, ItemType.ARTEFACT, Rarity.RARE, 0, null, List.of(),
            null, 0, new ItemDef.Activation(action, cooldown, aimed));
    }

    private Entity hero(ItemDef worn, float f, float g) {
        var inventory = new InventoryComponent(HeroClass.values()[0]);
        assertTrue(inventory.store(ItemInstance.plain(worn)));
        assertTrue(inventory.move(inventory.firstFree() - 1, InventoryComponent.slotCell(EquipSlot.ARTEFACT)));
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_RIGHT))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES))
            .addComponent(InventoryComponent.class, inventory)
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent());
    }

    private void press(Entity hero, float aimF, float aimG) {
        var in = hero.getComponent(PlayerInputComponent.class).orElseThrow();
        in.aim.set(aimF, aimG);
        in.artefacts++;
    }

    @Test
    void anActiveArtefactActsOnceAndNotAgainUntilItsCooldownIsOver() {
        int[] used = {0};
        var hero = hero(artefact(use -> used[0]++, 1, false), 2, 2);

        press(hero, 3, 3);
        world.update(0.1f);
        assertEquals(1, used[0]);
        assertEquals(1, hero.getComponent(ArtefactCooldownComponent.class).orElseThrow().left, 1e-6);

        press(hero, 3, 3);
        world.update(0.5f);
        assertEquals(1, used[0], "still cooling down");

        world.update(0.5f);
        press(hero, 3, 3);
        world.update(0.1f);
        assertEquals(2, used[0], "ready again once the cooldown ran out");
    }

    @Test
    void artefactCooldownTakesItsPercentOffTheCooldown() {
        var hero = hero(artefact(use -> { }, 2, false), 2, 2);
        hero.addComponent(StatsComponent.class, new StatsComponent().with(Stat.ARTEFACT_COOLDOWN, 25));
        press(hero, 3, 3);
        world.update(0.1f);
        var cooldown = hero.getComponent(ArtefactCooldownComponent.class).orElseThrow();
        assertEquals(1.5, cooldown.total, 1e-6, "25% less than 2 seconds");
        assertEquals(1.5, cooldown.left, 1e-6);
    }

    @Test
    void artefactCooldownReductionIsCapped() {
        var hero = hero(artefact(use -> { }, 2, false), 2, 2);
        hero.addComponent(StatsComponent.class, new StatsComponent().with(Stat.ARTEFACT_COOLDOWN, 500));
        press(hero, 3, 3);
        world.update(0.1f);
        double floor = 2 * (1 - Stat.ARTEFACT_COOLDOWN.clamp(500) / 100);
        assertTrue(floor > 0, "the cap leaves some cooldown");
        assertEquals(floor, hero.getComponent(ArtefactCooldownComponent.class).orElseThrow().total, 1e-6);
    }

    @Test
    void noPressNoUse() {
        int[] used = {0};
        hero(artefact(use -> used[0]++, 1, false), 2, 2);
        world.update(0.1f);
        assertEquals(0, used[0]);
    }

    @Test
    void anAimedUseTurnsTheHeroTowardTheAim() {
        var hero = hero(artefact(use -> { }, 1, true), 2, 2);
        var expected = FacingComponent.Direction.DOWN_RIGHT.towardWorld(0, 1);
        assertNotEquals(FacingComponent.Direction.DOWN_RIGHT, expected, "the test needs a turn");

        press(hero, 2, 3);
        world.update(0.1f);
        assertEquals(expected, hero.getComponent(FacingComponent.class).orElseThrow().direction);
    }

    @Test
    void aSelfCastUseLeavesTheHeroFacingAsItWas() {
        var hero = hero(artefact(use -> { }, 1, false), 2, 2);
        press(hero, 1, 1);
        world.update(0.1f);
        assertEquals(FacingComponent.Direction.DOWN_RIGHT, hero.getComponent(FacingComponent.class).orElseThrow().direction);
    }

    @Test
    void aPassiveArtefactIgnoresTheKey() {
        var hero = hero(Artefacts.AMULET, 2, 2);
        press(hero, 3, 3);
        world.update(0.1f);
        assertFalse(hero.hasComponent(ArtefactCooldownComponent.class));
        assertEquals(0, hero.getComponent(PlayerInputComponent.class).orElseThrow().artefacts, "the press is dropped");
    }

    @Test
    void healBurstHealsItsWearerAndNearbyAlliesOnly() {
        var hero = hero(artefact(new HealBurst(30, 2), 1, false), 2, 2);
        var ally = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(3, 2, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        var farAlly = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(8, 8, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        var foe = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(2, 3, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
        for (var e : List.of(hero, ally, farAlly, foe)) e.getComponent(HealthComponent.class).orElseThrow().set(50);

        press(hero, 2, 2);
        world.update(0.1f);
        assertEquals(80, health(hero), 1e-6);
        assertEquals(80, health(ally), 1e-6);
        assertEquals(50, health(farAlly), 1e-6);
        assertEquals(50, health(foe), 1e-6);
    }

    @Test
    void onlyAnArtefactMayBeUsed() {
        assertThrows(IllegalArgumentException.class, () -> new ItemDef("test", "Test", Sprites.MISSING_ITEM,
            ItemType.HELMET, Rarity.RARE, 0, null, List.of(), null, 0, new ItemDef.Activation(use -> { }, 1, false)));
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }
}
