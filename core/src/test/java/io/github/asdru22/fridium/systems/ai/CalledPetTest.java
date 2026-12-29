package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Belongings;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.Artefacts;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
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
 * The spirit wolf of a {@link Artefacts#WOLF_WHISTLE}: one per owner, for as long as the whistle is worn.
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
        var inventory = new InventoryComponent(HeroClass.PALADIN);
        assertTrue(inventory.store(ItemInstance.plain(TestItems.SWORD, weapon)));
        assertTrue(inventory.move(0, InventoryComponent.slotCell(EquipSlot.WEAPON)));
        assertTrue(inventory.store(ItemInstance.plain(Artefacts.WOLF_WHISTLE, level)));
        assertTrue(inventory.move(0, FIRST));
        return Hero.spawn(world, Heroes.PALADIN, 2, 2,
            new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS), inventory);
    }

    private void use(Entity hero) {
        var in = hero.getComponent(PlayerInputComponent.class).orElseThrow();
        in.aim.set(new Vector2(3, 3));
        in.artefacts |= 1;
        world.update(0.1f);
    }

    private List<Entity> wolves() {
        var wolves = new ArrayList<Entity>();
        world.eachEntity(FollowOwnerComponent.class, (e, follow) -> wolves.add(e));
        return wolves;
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
        world.update(30);
        ann.getComponent(io.github.asdru22.fridium.components.ability.ManaComponent.class).orElseThrow().restore(1000);
        use(ann);
        assertEquals(2, wolves().size());
        assertFalse(world.contains(old));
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
