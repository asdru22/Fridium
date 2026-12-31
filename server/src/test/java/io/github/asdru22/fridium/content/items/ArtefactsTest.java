package io.github.asdru22.fridium.content.items;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.Strength;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.FoesSystem;
import io.github.asdru22.fridium.systems.physics.MovementStatsSystem;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ArtefactsTest {
    private final World world = new World()
        .addSystem(new MovementStatsSystem())
        .addSystem(new FoesSystem())
        .addSystem(new EffectSystem());
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));

    private Entity hero(ItemDef worn, int level) {
        var inventory = new InventoryComponent(HeroClass.PALADIN);
        assertTrue(inventory.store(ItemInstance.plain(worn, level)));
        assertTrue(inventory.move(0, InventoryComponent.slotCell(EquipSlot.ARTEFACTS.getFirst())));
        return Hero.spawn(world, Heroes.PALADIN, 5, 5,
            new SkillsComponent(SkillTrees.of(HeroClass.PALADIN), SkillTrees.START_POINTS), inventory);
    }

    private Entity foe(float f, double health) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, 5, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(health))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
    }

    private static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    /**
     * What a hit of 100 from {@code by} costs a fresh foe far from everyone.
     */
    private double dealt(Entity by, Hit.Kind kind) {
        var target = foe(30, 1000);
        hits.land(by, target, new Hit(100, false, kind), new Vector2(1, 0), 0);
        double lost = 1000 - health(target).current();
        world.despawn(target);
        return lost;
    }

    @Test
    void thereAreEighteenEachOfItsRarity() {
        var expected = new HashMap<String, Rarity>();
        for (var id : List.of("ruby_ring", "sapphire_ring", "whetstone")) expected.put(id, Rarity.COMMON);
        for (var id : List.of("storm_orb", "mending_charm", "shield_amulet", "life_seed", "sentry_idol", "war_horn",
            "swift_feather")) expected.put(id, Rarity.RARE);
        for (var id : List.of("shadow_cloak", "meteor_shard", "wolf_whistle", "wooden_spoon", "vampire_fang",
            "cloud_charm"))
            expected.put(id, Rarity.EPIC);
        for (var id : List.of("champions_amulet", "hourglass")) expected.put(id, Rarity.LEGENDARY);
        var found = new HashMap<String, Rarity>();
        for (var item : Items.all()) {
            if (item.type() != ItemType.ARTEFACT) continue;
            found.put(item.id(), item.rarity());
            assertEquals("items/" + item.id(), item.sprite().name());
            assertNotEquals(Sprites.MISSING_ITEM, item.sprite());
        }
        assertEquals(expected, found);
    }

    @Test
    void thePlainOnesGiveMoreOfTheirStatThanAnyOther() {
        for (var entry : Map.of(Artefacts.RUBY_RING, Stat.MAX_HEALTH, Artefacts.SAPPHIRE_RING, Stat.MAX_MANA,
            Artefacts.WHETSTONE, Stat.CRIT_CHANCE).entrySet()) {
            var plain = entry.getKey();
            assertNull(plain.activation());
            for (var item : Items.all())
                if (item.type() == ItemType.ARTEFACT && item != plain)
                    assertTrue(given(item, entry.getValue()) < given(plain, entry.getValue()), item.id());
        }
    }

    private static double given(ItemDef item, Stat stat) {
        return item.stats().modifiers().stream().filter(m -> m.stat() == stat).mapToDouble(m -> m.value()).sum();
    }

    /**
     * The numbers of a description at level 4 of the artefact, worn with a weapon of level 2.
     */
    @Test
    void descriptionsSayTheNumbersOfTheirLevel() {
        var stats = new StatsComponent();
        assertEquals(40 * ItemGrowth.health(4), arg(Artefacts.RUBY_RING, stats, "max_health"), 1e-9);
        assertEquals(40, arg(Artefacts.SAPPHIRE_RING, stats, "max_mana"), 1e-9);
        assertEquals(12, arg(Artefacts.WHETSTONE, stats, "crit_chance"), 1e-9);
        assertEquals(12 * ItemGrowth.health(4), arg(Artefacts.VAMPIRE_FANG, stats, "heal"), 1e-9);
        assertEquals(1, arg(Artefacts.CLOUD_CHARM, stats, "air_jumps"), 1e-9);
        assertEquals(0.2, arg(Artefacts.SWIFT_FEATHER, stats, "move_speed"), 1e-9, "worn");
        assertEquals(50, arg(Artefacts.SWIFT_FEATHER, stats, "given_move_speed"), 1e-9, "used");
        assertEquals(6, arg(Artefacts.STORM_ORB, stats, "cooldown"), 1e-6);
        assertEquals(25, arg(Artefacts.METEOR_SHARD, stats, "ability_damage"), 1e-9);
        assertEquals(3, arg(Artefacts.SWIFT_FEATHER, stats, "seconds"), 1e-9);
        assertEquals(40 * ItemGrowth.health(4), arg(Artefacts.WOLF_WHISTLE, stats, "health"), 1e-9);
        assertEquals(6, arg(Artefacts.WOLF_WHISTLE, stats, "damage"), 1e-9);
        assertEquals(8, arg(Artefacts.CHAMPIONS_AMULET, stats, "per_foe"), 1e-9);
        assertEquals(3, arg(Artefacts.CHAMPIONS_AMULET, stats, "near"), 1e-9);
        assertEquals(40, arg(Artefacts.CHAMPIONS_AMULET, stats, "most"), 1e-9);
        assertEquals(10, arg(Artefacts.CHAMPIONS_AMULET, stats, "radius"), 1e-9);
        assertEquals(50, arg(Artefacts.HOURGLASS, stats, "slow"), 1e-9);
        assertEquals(4, arg(Artefacts.HOURGLASS, stats, "radius"), 1e-9);
    }

    private static double arg(ItemDef item, StatsComponent stats, String name) {
        return item.description(4).args().args(stats).get(name);
    }

    /**
     * A percent, so it is worth as much of an ability at any level of the weapon.
     */
    @Test
    void theMeteorShardGrowsWithTheAbilities() {
        var stats = hero(Artefacts.METEOR_SHARD, 1).getComponent(StatsComponent.class).orElseThrow();
        for (int level : new int[]{1, 20})
            assertEquals(20 * ItemGrowth.damage(level) * 1.25, stats.abilityDamage(20, Strength.ofWeapon(level)), 1e-9);
    }

    @Test
    void theChampionsAmuletCountsTheFoesNearItAtTheHit() {
        var hero = hero(Artefacts.CHAMPIONS_AMULET, 1);
        var near = foe(6, 100);
        foe(8.3f, 100);
        foe(8.4f, 100);
        world.update(0);
        assertEquals(116, dealt(hero, Hit.Kind.MELEE), 1e-9, "two within 3 tiles");
        assertEquals(116, dealt(hero, Hit.Kind.MAGIC), 1e-9, "abilities and artefacts too");

        // Between two ticks: dead ones and those who walked off count no more.
        health(near).set(0);
        assertEquals(108, dealt(hero, Hit.Kind.MELEE), 1e-9);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.x = 20;
        assertEquals(100, dealt(hero, Hit.Kind.MELEE), 1e-9);
    }

    @Test
    void itStopsAtFortyPercentAndLeavesOutHiddenFoesAndAllies() {
        var hero = hero(Artefacts.CHAMPIONS_AMULET, 1);
        for (int i = 0; i < 4; i++) foe(5 + i / 2f, 100);
        foe(6, 100).addComponent(HiddenComponent.class, new HiddenComponent());
        foe(6, 100).addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        world.update(0);
        assertEquals(132, dealt(hero, Hit.Kind.MELEE), 1e-9);
        for (int i = 0; i < 5; i++) foe(6, 100);
        world.update(0);
        assertEquals(140, dealt(hero, Hit.Kind.MELEE), 1e-9);
    }

    @Test
    void takenOffTheAmuletDoesNothingAndItsPetsNeverHaveIt() {
        var hero = hero(Artefacts.CHAMPIONS_AMULET, 1);
        var wolf = PetSpawner.spawn(world, Pets.WOLF, hero, 5, 5, Level.FLOOR_H);
        foe(6, 100);
        world.update(0);
        assertEquals(100, dealt(wolf, Hit.Kind.MELEE), 1e-9);
        assertEquals(108, dealt(hero, Hit.Kind.MELEE), 1e-9);
        assertTrue(hero.getComponent(InventoryComponent.class).orElseThrow()
            .move(InventoryComponent.slotCell(EquipSlot.ARTEFACTS.getFirst()), 0));
        Hero.equipmentChanged(hero);
        assertEquals(100, dealt(hero, Hit.Kind.MELEE), 1e-9);
    }

    private void kill(Entity by, boolean weapon) {
        var hit = new Hit(100, false, Hit.Kind.MAGIC);
        hits.land(by, foe(6, 10), weapon ? hit.byWeapon() : hit, new Vector2(1, 0), 0);
    }

    @Test
    void theVampireFangHealsOnEachKillOfItsWearersOwnHits() {
        var hero = hero(Artefacts.VAMPIRE_FANG, 3);
        double each = 12 * ItemGrowth.health(3);
        health(hero).set(10);
        kill(hero, true);
        assertEquals(10 + each, health(hero).current(), 1e-9);
        kill(hero, false);
        assertEquals(10 + 2 * each, health(hero).current(), 1e-9, "an ability's");

        hits.land(hero, foe(6, 1000), new Hit(100, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        kill(PetSpawner.spawn(world, Pets.WOLF, hero, 5, 5, Level.FLOOR_H), false);
        assertEquals(10 + 2 * each, health(hero).current(), 1e-9, "no kill, and a pet's kill");

        health(hero).set(health(hero).max() - 1);
        kill(hero, true);
        assertEquals(health(hero).max(), health(hero).current(), 1e-9);
        health(hero).set(0);
        kill(hero, true);
        assertEquals(0, health(hero).current(), "a shot that lands after its shooter died");
    }

    @Test
    void theSwiftFeatherReachesWhatPredictionWalksWithAndEnds() {
        var hero = hero(Artefacts.SWIFT_FEATHER, 1);
        var walk = hero.getComponent(WasdMovementComponent.class).orElseThrow();
        world.update(0);
        float before = walk.speed;
        assertEquals(3.7f, before, 1e-5f);
        Artefacts.SWIFT_FEATHER.activation().action().use(new ArtefactAction.Use(world, hits, new Targeting(), hero, "test",
            new Vector3(), Strength.NONE));
        world.update(2.9f);
        assertEquals(before * 1.5f, walk.speed, 1e-5f);
        assertTrue(hero.getComponent(EffectsComponent.class).orElseThrow().has(Effects.SWIFT));
        world.update(0.2f);
        world.update(0);
        assertEquals(before, walk.speed, 1e-5f);
    }
}
