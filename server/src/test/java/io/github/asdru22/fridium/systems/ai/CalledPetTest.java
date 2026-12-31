package io.github.asdru22.fridium.systems.ai;

import io.github.asdru22.fridium.combat.Belongings;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ArtefactSystem;
import io.github.asdru22.fridium.systems.ability.CooldownSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The spirit wolf of a {@link Artefacts#WOLF_WHISTLE} and the cat of a {@link Artefacts#WOODEN_SPOON}: one per owner, for
 * as long as the artefact is worn.
 */
class CalledPetTest {
    private static final int FIRST = InventoryComponent.slotCell(EquipSlot.ARTEFACTS.get(0)),
        SECOND = InventoryComponent.slotCell(EquipSlot.ARTEFACTS.get(1));

    private final World world = new World()
        .addSystem(new CooldownSystem())
        .addSystem(new ArtefactSystem(new HitResolver(new SplittableRandom(1))))
        .addSystem(new LeashSystem())
        .addSystem(new CalledPetSystem());

    /**
     * A paladin wearing a whistle of {@code level} in its first slot, and a sword of {@code weapon}.
     */
    private Entity hero(int level, int weapon) {
        return hero(Artefacts.WOLF_WHISTLE, level, weapon);
    }

    private Entity hero(ItemDef artefact, int level, int weapon) {
        var inventory = new InventoryComponent(HeroClass.PALADIN);
        assertTrue(inventory.store(ItemInstance.plain(TestItems.SWORD, weapon)));
        assertTrue(inventory.move(0, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertTrue(inventory.store(ItemInstance.plain(artefact, level)));
        assertTrue(inventory.move(0, FIRST));
        return Hero.spawn(world, Heroes.PALADIN, 2, 2,
            new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS), inventory);
    }

    private void use(Entity hero) {
        var in = hero.getComponent(PlayerInputComponent.class).orElseThrow();
        in.aim.set(3, 3, Level.FLOOR_H);
        in.artefacts |= 1;
        world.update(0.1f);
    }

    /**
     * Uses the artefact again, cooled down and with the mana for it.
     */
    private void useOnceReady(Entity hero) {
        world.update(30);
        hero.getComponent(ManaComponent.class).orElseThrow().restore(1000);
        use(hero);
    }

    private List<Entity> wolves() {
        return pets(Pets.WOLF);
    }

    /**
     * The pets of kind {@code def}, the oldest first.
     */
    private List<Entity> pets(PetDef def) {
        var pets = new ArrayList<Entity>();
        world.eachEntity(FollowOwnerComponent.class, (e, follow) -> {
            if (follow.def() == def) pets.add(e);
        });
        return pets;
    }

    private static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    private static InventoryComponent inventory(Entity hero) {
        return hero.getComponent(InventoryComponent.class).orElseThrow();
    }

    @Test
    void itHasHealthByTheWhistlesLevelAndDamageByTheWeapons() {
        use(hero(5, 3));
        var wolf = wolves().getFirst();
        assertEquals(40 * ItemGrowth.health(5), health(wolf).max(), 1e-9);
        assertEquals(health(wolf).max(), health(wolf).current());
        assertEquals(6 * ItemGrowth.damage(3),
            wolf.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE), 1e-9);
    }

    @Test
    void usedAgainItReplacesTheWolfOfItsOwnerOnly() {
        var ann = hero(1, 1);
        use(ann);
        use(hero(1, 1));
        assertEquals(2, wolves().size(), "one each");
        var old = wolves().getFirst();
        use(ann);
        assertTrue(world.contains(old), "still cooling down");
        useOnceReady(ann);
        assertEquals(2, wolves().size());
        assertFalse(world.contains(old));
    }

    @Test
    void theSpoonReplacesTheCatButLeavesPetsOfOtherKinds() {
        var hero = hero(Artefacts.WOODEN_SPOON, 1, 1);
        var wolf = PetSpawner.spawn(world, Pets.WOLF, hero, 2, 2, Level.FLOOR_H);
        use(hero);
        var old = pets(Pets.SIAMESE_CAT).getFirst();
        useOnceReady(hero);
        assertEquals(1, pets(Pets.SIAMESE_CAT).size());
        assertFalse(world.contains(old));
        assertTrue(world.contains(wolf));
    }

    @Test
    void withAStatForMorePetsOnlyTheOldestBeyondThemGoes() {
        var hero = hero(Artefacts.WOODEN_SPOON, 1, 1);
        hero.getComponent(StatsComponent.class).orElseThrow().with(Stat.PET_COUNT, 1);
        use(hero);
        var first = pets(Pets.SIAMESE_CAT).getFirst();
        useOnceReady(hero);
        assertEquals(2, pets(Pets.SIAMESE_CAT).size());
        assertTrue(world.contains(first));
        useOnceReady(hero);
        assertEquals(2, pets(Pets.SIAMESE_CAT).size());
        assertFalse(world.contains(first));
    }

    @Test
    void itDiesWhenTheWhistleComesOffButNotWhenItChangesSlots() {
        var hero = hero(1, 1);
        use(hero);
        var wolf = wolves().getFirst();
        assertTrue(inventory(hero).move(FIRST, SECOND));
        world.update(0.1f);
        assertTrue(health(wolf).current() > 0, "worn in the other slot");
        assertTrue(inventory(hero).move(SECOND, 0));
        world.update(0.1f);
        assertEquals(0, health(wolf).current());
    }

    @Test
    void aPetNoArtefactCalledDoesNotMind() {
        var hero = hero(1, 1);
        assertTrue(inventory(hero).move(FIRST, 0));
        var pet = PetSpawner.spawn(world, Pets.WOLF, hero, 2, 2, Level.FLOOR_H);
        world.update(0.1f);
        assertEquals(40, health(pet).current());
    }

    @Test
    void itEndsWithItsOwner() {
        var dying = hero(1, 1);
        use(dying);
        health(dying).set(0);
        world.update(0.1f);
        assertEquals(0, health(wolves().getFirst()).current());

        var leaver = hero(1, 1);
        use(leaver);
        world.addSystem((w, delta) -> Belongings.despawn(w, leaver)).update(0.1f);
        assertEquals(1, wolves().size(), "gone with the one who left; the other's still dies");
    }
}
