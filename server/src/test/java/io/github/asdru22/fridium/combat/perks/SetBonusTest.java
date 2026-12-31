package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.*;
import io.github.asdru22.fridium.components.ability.*;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.combat.*;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.items.MageWeapons;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.items.RougeWeapons;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.VitalsData;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.*;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the bonus of each armor set does, worn by real heroes whose hits never crit unless said, with weapons of 10 damage.
 */
class SetBonusTest {
    private static final Level LEVEL = Level.parse(
        "................", "................", "................", "................",
        "................", "................", "P...............");
    /**
     * Adding up floats, as the power of an effect is one.
     */
    private static final double NEAR = 1e-4;
    private static final ItemDef SWORD = melee("set_sword", ItemType.SWORD, Combo.SINGLE);
    private static final ItemDef DAGGERS = melee("set_daggers", ItemType.DAGGERS, Combo.of(0.1f, 100, 50));
    private static final ItemDef BOW = ranged("set_bow", ItemType.BOW, Projectiles.ARROW, 0);
    private static final ItemDef STAFF = ranged("set_staff", ItemType.STAFF, Projectiles.ARROW, 10);

    private double dealt, taken, healed, spent;
    private final HitResolver hits = new HitResolver(new SplittableRandom(1), new CombatRecord() {
        @Override
        public void damageDealt(int connection, double amount) {
            dealt += amount;
        }

        @Override
        public void damageTaken(int connection, double amount) {
            taken += amount;
        }

        @Override
        public void healed(int connection, double amount) {
            healed += amount;
        }

        @Override
        public void manaSpent(int connection, double amount) {
            spent += amount;
        }
    });
    private World world = world(LEVEL);

    private World world(Level level) {
        return new World()
        .addSystem(new PlayerInputSystem(level, hits, (connection, mana) -> {
        }))
        .addSystem(new PerkTickSystem())
        .addSystem(new EffectRuleSystem())
        .addSystem(new PhysicsSystem(level))
        .addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits))
        .addSystem(new HitReactionSystem(level))
        .addSystem(new EffectSystem())
        .addSystem(new AttackInputSystem(new SplittableRandom(3), hits))
        .addSystem(new FollowUpSystem(new SplittableRandom(4), hits))
        .addSystem(new RepeatShotSystem())
        .addSystem(new ShootInputSystem(hits));
    }

    private static ItemDef melee(String id, ItemType type, Combo combo) {
        return ItemDef.builder(id).sprite(Sprites.MISSING_ITEM).type(type).rarity(Rarity.COMMON)
            .melee(new AttackShape.Arc(120), combo)
            .bonuses(Bonus.flat(Stat.DAMAGE, 10), Bonus.flat(Stat.RANGE, 2), Bonus.flat(Stat.ATTACK_SPEED, 2)).build();
    }

    private static ItemDef ranged(String id, ItemType type, ProjectileDef projectile, double mana) {
        return ItemDef.builder(id).sprite(Sprites.MISSING_ITEM).type(type).rarity(Rarity.COMMON).ranged(projectile)
            .bonuses(Bonus.flat(Stat.DAMAGE, 10), Bonus.flat(Stat.RANGE, 8), Bonus.flat(Stat.PROJECTILE_SPEED, 16),
                Bonus.flat(Stat.ATTACK_SPEED, 2), Bonus.flat(Stat.ATTACK_MANA_COST, mana)).build();
    }

    /**
     * A hero at (4, 3) aiming along +f, wearing {@code weapon} and all of {@code set}, both of level 1.
     */
    private Entity hero(HeroClass kind, ItemDef weapon, ArmorSetDef set) {
        var inventory = new InventoryComponent(kind);
        wear(inventory, ItemInstance.plain(weapon));
        for (var piece : List.of("helmet", "chestplate", "boots"))
            wear(inventory, ItemInstance.plain(Items.get(set.id() + "_" + piece)));
        var hero = Hero.spawn(world, Heroes.of(kind), 4, 3, new SkillsComponent(SkillTrees.of(kind), 0), inventory)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(1));
        // Damage is the weapon's alone; the sets' own chances are taken away by a base far below them.
        stats(hero).with(Stat.DAMAGE, 0).with(Stat.CRIT_CHANCE, -5).with(Stat.DODGE_CHANCE, -5);
        input(hero).aim.set(10, 3, Level.FLOOR_H);
        return hero;
    }

    private static void wear(InventoryComponent inventory, ItemInstance item) {
        int free = inventory.firstFree();
        assertTrue(inventory.store(item));
        assertTrue(inventory.move(free, InventoryComponent.slotCell(item.def().type().slot())));
    }

    /**
     * Takes the boots off into the bag, then puts them on again.
     */
    private static void swapBoots(Entity hero) {
        var inventory = hero.getComponent(InventoryComponent.class).orElseThrow();
        int slot = InventoryComponent.slotCell(EquipSlot.BOOTS), free = inventory.firstFree();
        assertTrue(inventory.move(slot, free));
        Hero.equipmentChanged(hero);
        assertTrue(inventory.move(free, slot));
        Hero.equipmentChanged(hero);
    }

    private Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g);
    }

    private Entity actor(Team team, float f, float g, Perk... perks) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team))
            .addComponent(PerksComponent.class, new PerksComponent(List.of(perks)));
    }

    private static PlayerInputComponent input(Entity hero) {
        return hero.getComponent(PlayerInputComponent.class).orElseThrow();
    }

    private static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    private static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    private static ManaComponent mana(Entity e) {
        return e.getComponent(ManaComponent.class).orElseThrow();
    }

    private static EffectsComponent effects(Entity e) {
        return e.getComponent(EffectsComponent.class).orElseThrow();
    }

    /**
     * Health {@code foe} lost since the last time asked, and gives it back.
     */
    private static double lost(Entity foe) {
        double lost = health(foe).max() - health(foe).current();
        health(foe).set(health(foe).max());
        return lost;
    }

    private void run(float seconds) {
        for (int i = 0; i < Math.round(seconds * Network.TICK_RATE); i++) world.update(Network.TICK);
    }

    /**
     * One press of the attack button, then time for all the attack does and for the next.
     */
    private void attack(Entity hero) {
        input(hero).attacks = 1;
        run(0.6f);
    }

    /**
     * A hit of {@code amount} on {@code hero} by {@code attacker}, whatever hit it just before.
     */
    private void hurt(Entity attacker, Entity hero, double amount) {
        hits.followUp(attacker, hero, new Hit(amount, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
    }

    private void strike(Entity hero, Entity foe, double amount, boolean crit) {
        hits.followUp(hero, foe, new Hit(amount, crit, Hit.Kind.MELEE).byWeapon(), new Vector2(1, 0), 0);
    }

    private static Ability spell(double cost, Outcome refusal) {
        return new Ability() {
            @Override
            public String id() {
                return "set_spell";
            }

            @Override
            public double manaCost(StatsComponent stats) {
                return cost;
            }

            @Override
            public Optional<Outcome> refuse(World world, Entity caster, Vector3 target) {
                return Optional.ofNullable(refusal);
            }

            @Override
            public void cast(World world, Entity caster, Vector3 target) {
            }
        };
    }

    private void cast(Entity hero, Ability ability) {
        hero.addComponent(AbilitiesComponent.class, new AbilitiesComponent().bind("RRR", ability));
        input(hero).combos.add("RRR");
        world.update(Network.TICK);
    }

    // Ironclad. The hero has 126 health and 15 defense, taken away here so that numbers are round.

    private Entity ironclad(ItemDef weapon) {
        var hero = hero(weapon == DAGGERS ? HeroClass.ROUGE : HeroClass.PALADIN, weapon, ArmorSets.IRONCLAD);
        stats(hero).with(Stat.DEFENSE, -15);
        return hero;
    }

    @Test
    void ironcladAddsWhatItStoredToOneHitOfASwingThroughSeveralFoes() {
        var hero = ironclad(SWORD);
        var foes = List.of(foe(5, 3), foe(5, 3.5f), foe(5, 2.5f));
        hurt(foes.getFirst(), hero, 20);
        hurt(foes.getFirst(), hero, 10);
        assertEquals(9, effects(hero).power(Effects.RETALIATION), NEAR);
        attack(hero);
        assertEquals(39, foes.stream().mapToDouble(SetBonusTest::lost).sum(), NEAR, "once, not on each foe");
        assertFalse(effects(hero).has(Effects.RETALIATION));
        attack(hero);
        assertEquals(30, foes.stream().mapToDouble(SetBonusTest::lost).sum(), NEAR);
    }

    @Test
    void ironcladGivesItToTheFirstStrikeOfSeveral() {
        var hero = ironclad(DAGGERS);
        var foe = foe(5, 3);
        hurt(foe, hero, 20);
        attack(hero);
        assertEquals(10 + 6 + 5, lost(foe), NEAR);
    }

    @Test
    void ironcladStoresOnlyWhatDefenseAndShieldsLetThrough() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.IRONCLAD);
        var foe = foe(5, 3);
        hurt(foe, hero, 23);
        assertEquals(6, effects(hero).power(Effects.RETALIATION), NEAR, "23 is 20 behind 15 defense");
        hero.addComponent(AbsorbComponent.class, new AbsorbComponent(100, 9));
        hurt(foe, hero, 23);
        assertEquals(6, effects(hero).power(Effects.RETALIATION), NEAR);
    }

    @Test
    void ironcladKeepsItThroughADodgedOrBlockedHitAndAnAbility() {
        var hero = ironclad(SWORD);
        var foe = foe(5, 3);
        hurt(foe, hero, 20);
        stats(foe).with(Stat.DODGE_CHANCE, 1);
        strike(hero, foe, 10, false);
        stats(foe).with(Stat.DODGE_CHANCE, 0);
        foe.getComponent(PerksComponent.class).orElseThrow().add("wall", new Perk() {
            @Override
            public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
                return hit.block();
            }
        });
        strike(hero, foe, 10, false);
        foe.getComponent(PerksComponent.class).orElseThrow().remove("wall");
        assertEquals(0, lost(foe));
        hits.followUp(hero, foe, Combat.abilityHit(hero, 10), new Vector2(1, 0), 0);
        assertEquals(10, lost(foe), NEAR, "an ability neither gets nor uses it");
        strike(hero, foe, 10, false);
        assertEquals(16, lost(foe), NEAR);
    }

    @Test
    void ironcladStoresAtMostAQuarterOfMaxHealthAndForEightSeconds() {
        var hero = ironclad(SWORD);
        var foe = foe(5, 3);
        for (int i = 0; i < 10; i++) {
            hurt(foe, hero, 100);
            health(hero).set(health(hero).max());
        }
        assertEquals(126 / 4.0, effects(hero).power(Effects.RETALIATION), NEAR);
        run(7.9f);
        assertTrue(effects(hero).has(Effects.RETALIATION));
        run(0.2f);
        assertFalse(effects(hero).has(Effects.RETALIATION));
        strike(hero, foe, 10, false);
        assertEquals(10, lost(foe), NEAR);
    }

    @Test
    void ironcladStoreGoesThroughADoorButNotThroughTakingAPieceOff() {
        var hero = ironclad(SWORD);
        var foe = foe(5, 3);
        hurt(foe, hero, 20);
        var next = ironclad(SWORD);
        VitalsData.of(hero).applyTo(next);
        assertEquals(6, effects(next).power(Effects.RETALIATION), NEAR);

        swapBoots(hero);
        assertFalse(effects(hero).has(Effects.RETALIATION));
        strike(hero, foe, 10, false);
        assertEquals(10, lost(foe), NEAR);
        health(hero).set(0);
        assertNull(VitalsData.of(hero), "nor through death");
    }

    @Test
    void hitsOfAPetOrTotemNeitherGetNorUseWhatTheirOwnerStored() {
        var hero = ironclad(SWORD);
        var foe = foe(5, 3);
        var pet = actor(Team.HEROES, 5, 4);
        hurt(foe, hero, 20);
        strike(pet, foe, 10, false);
        assertEquals(10, lost(foe), NEAR);
        assertTrue(effects(hero).has(Effects.RETALIATION));
    }

    // Templar.

    @Test
    void templarHealsCasterAndAlliesNearOnACastThatCostsMana() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.TEMPLAR);
        var near = actor(Team.HEROES, 7.3f, 3);
        var far = actor(Team.HEROES, 7.4f, 3);
        var foe = foe(5, 3);
        for (var e : List.of(hero, near, far, foe)) health(e).set(50);
        cast(hero, spell(20, null));
        assertEquals(56, health(hero).current(), 1e-9);
        assertEquals(56, health(near).current(), 1e-9);
        assertEquals(50, health(far).current(), 1e-9);
        assertEquals(50, health(foe).current(), 1e-9);
        assertEquals(12, healed, 1e-9);
    }

    @Test
    void templarHealsNobodyOnARefusedUnpaidOrFreeCast() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.TEMPLAR);
        health(hero).set(50);
        cast(hero, spell(20, Outcome.NO_TARGET));
        cast(hero, spell(1000, null));
        cast(hero, spell(0, null));
        assertEquals(50, health(hero).current(), 1e-9);
        // A leap a chain gives for nothing.
        hero.getOrAdd(LeapChainComponent.class, LeapChainComponent::new).give("test", 5);
        cast(hero, Abilities.INTERCEPT);
        assertTrue(hero.hasComponent(DashComponent.class), "it did leap");
        assertEquals(50, health(hero).current(), 1e-9);
        hero.removeComponent(DashComponent.class);
        cast(hero, Abilities.INTERCEPT);
        assertEquals(56, health(hero).current(), 1e-9, "one paid for does");
    }

    // Hunter.

    @Test
    void hunterStrengthensAWholeAttackAfterWaitingAndOnlyThatOne() {
        var hero = hero(HeroClass.ROUGE, DAGGERS, ArmorSets.HUNTER);
        var foes = List.of(foe(5, 3), foe(5, 3.5f));
        run(2.4f);
        assertFalse(effects(hero).has(Effects.STEADY_AIM));
        attack(hero);
        for (var foe : foes) assertEquals(15, lost(foe), NEAR, "too early");
        run(2);
        assertTrue(effects(hero).has(Effects.STEADY_AIM), "its icon shows");
        attack(hero);
        assertFalse(effects(hero).has(Effects.STEADY_AIM));
        for (var foe : foes) assertEquals(27, lost(foe), NEAR, "both strikes, on both");
        attack(hero);
        for (var foe : foes) assertEquals(15, lost(foe), NEAR);
    }

    @Test
    void hunterArrowIsStrongerForEveryFoeItPassesThroughThoughItLandsLater() {
        var bow = ranged("set_long", ItemType.BOW, Projectiles.LIGHT_BEAM, 0);
        assertTrue(Projectiles.LIGHT_BEAM.pierce() > 0);
        var hero = hero(HeroClass.ARCHER, bow, ArmorSets.HUNTER);
        var foes = List.of(foe(8, 3), foe(9, 3));
        run(2.6f);
        input(hero).attacks = 1;
        world.update(Network.TICK);
        assertFalse(effects(hero).has(Effects.STEADY_AIM), "used up as it is shot");
        run(0.6f);
        for (var foe : foes) assertEquals(18, lost(foe), NEAR);
        attack(hero);
        for (var foe : foes) assertEquals(10, lost(foe), NEAR);
    }

    @Test
    void hunterMissUsesItUpAndAnAbilityDoesNot() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.HUNTER);
        run(2.6f);
        cast(hero, spell(10, null));
        assertTrue(effects(hero).has(Effects.STEADY_AIM));
        attack(hero);
        assertFalse(effects(hero).has(Effects.STEADY_AIM));
        var foe = foe(5, 3);
        attack(hero);
        assertEquals(10, lost(foe), NEAR);
    }

    @Test
    void hunterWaitIsNotShortenedByGearOrDoors() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.HUNTER);
        var foe = foe(5, 3);
        run(2.6f);
        attack(hero);
        assertEquals(18, lost(foe), NEAR);
        swapBoots(hero);
        attack(hero);
        assertEquals(10, lost(foe), NEAR);

        run(2.6f);
        var next = hero(HeroClass.PALADIN, SWORD, ArmorSets.HUNTER);
        VitalsData.of(hero).applyTo(next);
        world.despawn(hero);
        attack(next);
        assertEquals(10, lost(foe), NEAR, "a new body waits anew");
    }

    // Gale.

    /**
     * Every which attack of the Gale is made twice.
     */
    private static final int GALE = 6;

    @Test
    void galeStrikesTwiceEverySixthTimeWithEveryStrikeOfItsWeapon() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.GALE);
        var foe = foe(5, 3);
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 5; i++) {
                attack(hero);
                assertEquals(10, lost(foe), NEAR);
            }
            attack(hero);
            assertEquals(20, lost(foe), NEAR, "the one made again does not count");
        }
        var rouge = hero(HeroClass.ROUGE, DAGGERS, ArmorSets.GALE);
        world.despawn(hero);
        for (int i = 0; i < 5; i++) attack(rouge);
        assertEquals(75, lost(foe), NEAR);
        attack(rouge);
        assertEquals(30, lost(foe), NEAR, "100, 50, 100 and 50 percent");
    }

    @Test
    void galeShootsTwiceForTheManaOfOneAndBothHitTheSameFoe() {
        var hero = hero(HeroClass.MAGE, STAFF, ArmorSets.GALE);
        var foe = foe(8, 3);
        for (int i = 0; i < 5; i++) attack(hero);
        assertEquals(50, lost(foe), NEAR);
        assertEquals(50, spent, 1e-9);
        input(hero).attacks = 1;
        for (int flying : new int[]{1, 1, 1, 2, 2}) {
            world.update(Network.TICK);
            assertEquals(flying, flying(), "the second three ticks after the first");
        }
        run(0.6f);
        assertEquals(20, lost(foe), NEAR);
        assertEquals(60, spent, 1e-9);
        attack(hero);
        assertEquals(10, lost(foe), NEAR);
    }

    /**
     * Projectiles in the air, not those stuck in the ground.
     */
    private int flying() {
        int[] flying = {0};
        world.each(ProjectileComponent.class, p -> {
            if (p.flying()) flying[0]++;
        });
        return flying[0];
    }

    /**
     * An archer of the Gale whose next attack is made twice.
     */
    private Entity galeArcher() {
        var hero = hero(HeroClass.ARCHER, BOW, ArmorSets.GALE);
        stats(hero).with(Stat.KNOCKBACK, 0);
        for (int i = 1; i < GALE; i++) attack(hero);
        return hero;
    }

    @Test
    void galeShootsBothDownFromALedge() {
        var row = "11111...........";
        var ledge = Level.parse(row, row, row, row, row, row, "P" + row.substring(1));
        world = world(ledge);
        var hero = hero(HeroClass.ARCHER, BOW, ArmorSets.GALE);
        var at = hero.getComponent(TransformComponent.class).orElseThrow().pos;
        at.set(3, 3, ledge.top(3, 3));
        assertEquals(Level.FLOOR_H + 1, at.z, 1e-6f);
        input(hero).aim.set(5, 3, Level.FLOOR_H);
        var foe = foe(5, 3);
        for (int i = 1; i < GALE; i++) attack(hero);
        assertEquals(10 * (GALE - 1), lost(foe), NEAR);
        attack(hero);
        assertEquals(20, lost(foe), NEAR);
    }

    @Test
    void galeShootsBothAsFarAsTheBowReaches() {
        var hero = galeArcher();
        // The farthest a foe can stand and still be hit by one arrow.
        float reach = 0;
        for (float f = 14; f > 10 && reach == 0; f -= 0.05f) {
            var foe = foe(f, 3);
            hero.getComponent(AttackCountComponent.class).orElseThrow().attacks = 0;
            attack(hero);
            if (lost(foe) > 0) reach = f;
            world.despawn(foe);
            world.update(Network.TICK);
        }
        assertTrue(reach >= 12, "the bow's 8 tiles: " + reach);
        var foe = foe(reach, 3);
        hero.getComponent(AttackCountComponent.class).orElseThrow().attacks = GALE - 1;
        attack(hero);
        assertEquals(20, lost(foe), NEAR);
    }

    @Test
    void galeShootsAgainFromWhereItStoodWhereverItIsByThen() {
        var hero = galeArcher();
        var foe = foe(8, 3);
        input(hero).attacks = 1;
        world.update(Network.TICK);
        hero.getComponent(TransformComponent.class).orElseThrow().pos.set(4, 5, Level.FLOOR_H);
        input(hero).aim.set(0, 5, Level.FLOOR_H);
        run(0.6f);
        assertEquals(20, lost(foe), NEAR);
    }

    @Test
    void galeDoesNotShootAgainForWhoeverDiedOrLeft() {
        var alive = galeArcher();
        input(alive).attacks = 1;
        world.update(Network.TICK);
        run(0.05f);
        assertEquals(2, flying());
        world.despawn(alive);
        run(1);

        var dead = galeArcher();
        input(dead).attacks = 1;
        world.update(Network.TICK);
        health(dead).set(0);
        run(0.05f);
        assertEquals(1, flying());
        world.despawn(dead);
        run(1);
        assertEquals(0, flying());

        var gone = galeArcher();
        input(gone).attacks = 1;
        world.update(Network.TICK);
        world.despawn(gone);
        run(0.05f);
        assertEquals(1, flying());
    }

    /**
     * Damage the last attack made once and the one made twice by {@code hero} of the Gale do to a foe a tile away that
     * nothing moves, with {@code ready} run before each attack.
     */
    private double[] onceAndTwice(Entity hero, Runnable ready) {
        var foe = foe(5, 3).addComponent(ImmovableComponent.class, new ImmovableComponent());
        double[] done = new double[GALE];
        for (int i = 0; i < GALE; i++) {
            ready.run();
            input(hero).attacks = 1;
            run(2);
            done[i] = lost(foe);
        }
        return new double[]{done[GALE - 2], done[GALE - 1]};
    }

    @Test
    void galeMakesFangsCritWithTheLastStrikeOfEachRound() {
        var hero = hero(HeroClass.ROUGE, RougeWeapons.FANGS, ArmorSets.GALE);
        var done = onceAndTwice(hero, () -> {
        });
        var combo = RougeWeapons.FANGS.combo();
        double shares = combo.share(0) + combo.share(1) + combo.share(2) * stats(hero).value(Stat.CRIT_MULTIPLIER);
        assertEquals(stats(hero).value(Stat.DAMAGE) * shares, done[0], NEAR);
        assertEquals(2 * done[0], done[1], NEAR);
    }

    /**
     * A kill makes the War Axe ready again, but clicking at once must not cost the repeat or waste the next swing.
     */
    @Test
    void galeRepeatsTheWarAxeBeforeAKillLetsItSwingAgain() {
        var hero = hero(HeroClass.PALADIN, PaladinWeapons.WAR_AXE, ArmorSets.GALE);
        for (int i = 1; i < GALE; i++) {
            input(hero).attacks = 1;
            run(3);
        }
        var tough = foe(5, 3).addComponent(ImmovableComponent.class, new ImmovableComponent());
        health(foe(5, 3.5f)).set(1);
        double strike = stats(hero).value(Stat.DAMAGE);
        for (int tick = 0; tick < 30; tick++) {
            input(hero).attacks = 1;
            world.update(Network.TICK);
        }
        assertEquals(3 * strike, lost(tough), NEAR, "twice, and the next swing");
    }

    @Test
    void galePaysBloodOathOnceForBoth() {
        var hero = hero(HeroClass.PALADIN, PaladinWeapons.BLOOD_OATH, ArmorSets.GALE);
        var paid = new ArrayList<Double>();
        var done = onceAndTwice(hero, () -> paid.add(lost(hero)));
        paid.add(lost(hero));
        assertEquals(0, paid.getFirst());
        assertTrue(paid.get(GALE - 1) > 0);
        assertEquals(paid.get(GALE - 1), paid.get(GALE), 1e-9, "the one made twice costs what the one before did");
        assertEquals(2 * done[0], done[1], NEAR);
    }

    @Test
    void galePaysStormStaffOnceAndBothBoltsAreAsStrong() {
        var hero = hero(HeroClass.MAGE, MageWeapons.STORM_STAFF, ArmorSets.GALE);
        var before = new ArrayList<Double>();
        var done = onceAndTwice(hero, () -> {
            mana(hero).set(80);
            before.add(spent);
        });
        before.add(spent);
        assertEquals(20, before.get(GALE - 1) - before.get(GALE - 2), 1e-9);
        assertEquals(20, before.get(GALE) - before.get(GALE - 1), 1e-9);
        assertEquals(2 * done[0], done[1], NEAR);
    }

    @Test
    void galeCountsMissesButNotThroughTakingAPieceOff() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.GALE);
        for (int i = 0; i < 5; i++) attack(hero);
        var foe = foe(5, 3);
        attack(hero);
        assertEquals(20, lost(foe), NEAR);
        for (int i = 0; i < 5; i++) attack(hero);
        lost(foe);
        swapBoots(hero);
        attack(hero);
        assertEquals(10, lost(foe), NEAR);
    }

    // Spellblade.

    @Test
    void spellbladeStrengthensOneWeaponHitAfterAnyNumberOfCasts() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.SPELLBLADE);
        var foes = List.of(foe(5, 3), foe(5, 3.5f));
        cast(hero, spell(20, Outcome.NO_TARGET));
        assertFalse(effects(hero).has(Effects.SPELLBLADE), "refused");
        cast(hero, spell(5, null));
        cast(hero, spell(0, null));
        hits.followUp(hero, foes.getFirst(), Combat.abilityHit(hero, 10), new Vector2(1, 0), 0);
        // The set's own 20% ability damage.
        assertEquals(12, lost(foes.getFirst()), NEAR, "abilities do not use it");
        attack(hero);
        assertEquals(26, foes.stream().mapToDouble(SetBonusTest::lost).sum(), NEAR);
        attack(hero);
        assertEquals(20, foes.stream().mapToDouble(SetBonusTest::lost).sum(), NEAR);
    }

    @Test
    void spellbladeWaitsTenSecondsForAHitThatLandsAndIsLostWithAPiece() {
        var hero = hero(HeroClass.PALADIN, SWORD, ArmorSets.SPELLBLADE);
        var foe = foe(5, 3);
        cast(hero, spell(5, null));
        stats(foe).with(Stat.DODGE_CHANCE, 1);
        attack(hero);
        stats(foe).with(Stat.DODGE_CHANCE, 0);
        attack(hero);
        assertEquals(16, lost(foe), NEAR);

        cast(hero, spell(5, null));
        swapBoots(hero);
        attack(hero);
        assertEquals(10, lost(foe), NEAR);

        cast(hero, spell(5, null));
        run(10.1f);
        attack(hero);
        assertEquals(10, lost(foe), NEAR);
    }

    // Void: 78 health and 180 mana.

    @Test
    void voidTakesAThirdOffManaAfterDefenseAndShieldsAndCountsOnlyHealth() {
        var hero = hero(HeroClass.MAGE, STAFF, ArmorSets.VOID);
        var foe = foe(5, 3);
        stats(hero).with(Stat.DEFENSE, 100);
        hero.addComponent(AbsorbComponent.class, new AbsorbComponent(10, 9));
        hurt(foe, hero, 60);
        assertEquals(78 - 14, health(hero).current(), 1e-9, "60, 30 behind defense, 20 behind the shield");
        assertEquals(180 - 6, mana(hero).current(), 1e-9);
        assertEquals(14, taken, 1e-9);
        assertEquals(14, hero.getComponent(HitsTakenComponent.class).orElseThrow().hits.peek().hit().amount(), 1e-9);
        assertEquals(0, spent, 1e-9, "no mana spent on an attack or ability");
    }

    @Test
    void voidWithTooLittleManaLeavesTheRestToHealthAndMaySaveALife() {
        var hero = hero(HeroClass.MAGE, STAFF, ArmorSets.VOID);
        var foe = foe(5, 3);
        mana(hero).set(4);
        hurt(foe, hero, 20);
        assertEquals(78 - 16, health(hero).current(), 1e-9);
        assertEquals(0, mana(hero).current(), 1e-9);
        hurt(foe, hero, 20);
        assertEquals(78 - 36, health(hero).current(), 1e-9);

        mana(hero).set(100);
        health(hero).set(50);
        hurt(foe, hero, 70);
        assertEquals(1, health(hero).current(), 1e-9, "49 of 70 reach it");
        hurt(foe, hero, 2);
        assertTrue(health(hero).isDead());
    }

    @Test
    void aHigherLevelMakesManaTakeMoreDamageForTheSamePrice() {
        var hero = actor(Team.HEROES, 1, 1, new ManaShield(30, 2)).addComponent(ManaComponent.class, new ManaComponent(100));
        hurt(foe(5, 3), hero, 100);
        assertEquals(930, health(hero).current(), 1e-9);
        assertEquals(85, mana(hero).current(), 1e-9);
    }

    // Shadow.

    @Test
    void shadowHidesWhoeverDodgesForAMomentAndAMobForgetsIt() {
        var hero = hero(HeroClass.ROUGE, DAGGERS, ArmorSets.SHADOW);
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 5, 3);
        hits.land(hero, orc, new Hit(1, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        assertSame(hero, orc.getComponent(AggroComponent.class).orElseThrow().target);
        hurt(orc, hero, 1);
        assertFalse(effects(hero).has(Effects.INVISIBLE), "a hit that lands does nothing");

        stats(hero).with(Stat.DODGE_CHANCE, 1);
        hurt(orc, hero, 1);
        assertEquals(1.5f, effects(hero).left(Effects.INVISIBLE), 1e-6f);
        world.update(Network.TICK);
        assertTrue(hero.hasComponent(HiddenComponent.class));
        assertEquals(0, orc.getComponent(AggroComponent.class).orElseThrow().left);
        stats(hero).with(Stat.DODGE_CHANCE, -5);
        attack(hero);
        assertTrue(hero.hasComponent(HiddenComponent.class), "attacking does not end it");
        run(1);
        assertFalse(hero.hasComponent(HiddenComponent.class));
    }

    @Test
    void shadowNeverShortensAnInvisibilityThatLastsLonger() {
        var hero = hero(HeroClass.ROUGE, DAGGERS, ArmorSets.SHADOW);
        stats(hero).with(Stat.DODGE_CHANCE, 1);
        effects(hero).apply(stats(hero), Effects.INVISIBLE, 4);
        hurt(foe(5, 3), hero, 1);
        assertEquals(4, effects(hero).left(Effects.INVISIBLE), 1e-6f);
        run(3);
        hurt(foe(5, 3), hero, 1);
        assertEquals(1.5f, effects(hero).left(Effects.INVISIBLE), 1e-6f);
    }

    private static AggroComponent aggro(Entity mob) {
        return mob.getComponent(AggroComponent.class).orElseThrow();
    }

    @Test
    void shadowShakesOffWhoeverIsAngryAgainWithEveryDodge() {
        var hero = hero(HeroClass.ROUGE, DAGGERS, ArmorSets.SHADOW);
        stats(hero).with(Stat.DODGE_CHANCE, 1);
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 5, 3);
        var other = EnemySpawner.spawn(world, Enemies.ORC, 5, 4);
        for (int dodge = 0; dodge < 3; dodge++) {
            aggro(orc).provoke(hero);
            aggro(other).provoke(hero);
            hurt(orc, hero, 1);
            world.update(Network.TICK);
            assertEquals(0, aggro(orc).left, "dodge " + dodge);
            assertEquals(0, aggro(other).left, "dodge " + dodge);
            assertTrue(hero.hasComponent(HiddenComponent.class));
        }
        // Also while hidden for longer, as by the cloak.
        effects(hero).apply(stats(hero), Effects.INVISIBLE, 4);
        world.update(Network.TICK);
        aggro(orc).provoke(hero);
        hurt(orc, hero, 1);
        world.update(Network.TICK);
        assertEquals(0, aggro(orc).left);
        aggro(orc).provoke(hero);
        world.update(Network.TICK);
        assertTrue(aggro(orc).left > 0, "no dodge, nobody calms");
    }

    @Test
    void shadowKeepsTheMobsItsWearerTauntedButVanishingOnPurposeDoesNot() {
        var hero = hero(HeroClass.ROUGE, DAGGERS, ArmorSets.SHADOW);
        stats(hero).with(Stat.DODGE_CHANCE, 1);
        var taunted = EnemySpawner.spawn(world, Enemies.ORC, 5, 3);
        aggro(taunted).taunt(hero, 5);
        for (int dodge = 0; dodge < 2; dodge++) {
            hurt(taunted, hero, 1);
            world.update(Network.TICK);
            assertTrue(hero.hasComponent(HiddenComponent.class));
            assertEquals(5, aggro(taunted).left);
        }
        effects(hero).apply(stats(hero), Effects.INVISIBLE, 4);
        world.update(Network.TICK);
        assertEquals(0, aggro(taunted).left, "the cloak, though hidden already");

        aggro(taunted).taunt(hero, 5);
        effects(hero).end(stats(hero), Effects.INVISIBLE);
        world.update(Network.TICK);
        effects(hero).apply(stats(hero), Effects.INVISIBLE, 4);
        world.update(Network.TICK);
        assertEquals(0, aggro(taunted).left, "the cloak alone");
    }

    // Cutthroat.

    private Entity cutthroat(Perk... more) {
        var hero = hero(HeroClass.ROUGE, DAGGERS, ArmorSets.CUTTHROAT);
        hero.getComponent(PerksComponent.class).orElseThrow().add("more", more);
        return hero;
    }

    @Test
    void cutthroatCritKillsWhoWasBelowAFifthBeforeIt() {
        var hero = cutthroat();
        var foe = foe(5, 3);
        health(foe).set(205);
        strike(hero, foe, 5, true);
        assertEquals(200, health(foe).current(), 1e-9, "not below before the hit");
        strike(hero, foe, 5, true);
        assertEquals(195, health(foe).current(), 1e-9, "exactly a fifth is not below");
        strike(hero, foe, 5, false);
        assertEquals(190, health(foe).current(), 1e-9, "no crit");
        stats(foe).with(Stat.DEFENSE, 300);
        dealt = 0;
        strike(hero, foe, 5, true);
        assertTrue(health(foe).isDead(), "whatever its defense");
        assertEquals(190, dealt, 1e-9);
        assertEquals(190, foe.getComponent(HitsTakenComponent.class).orElseThrow().hits.peek().hit().amount(), 1e-9);
    }

    @Test
    void cutthroatKillLeavesNothingOver() {
        var excess = new double[]{-1};
        var hero = cutthroat(new Perk() {
            @Override
            public void onKill(HitResolver hits, Entity self, Entity victim, Hit killing, double over) {
                excess[0] = over;
            }
        });
        var foe = foe(5, 3);
        health(foe).set(100);
        strike(hero, foe, 5, true);
        assertEquals(0, excess[0], 1e-9);
        var weak = foe(5, 3);
        health(weak).set(3);
        strike(hero, weak, 5, true);
        assertEquals(2, excess[0], 1e-9, "what the hit itself had over");
    }

    @Test
    void cutthroatDodgedCritKillsNobody() {
        var hero = cutthroat();
        var foe = foe(5, 3);
        health(foe).set(100);
        stats(foe).with(Stat.DODGE_CHANCE, 1);
        strike(hero, foe, 5, true);
        assertEquals(100, health(foe).current(), 1e-9);
    }

    @Test
    void cutthroatNeedsAHitOfTheWeapon() {
        var hero = cutthroat();
        var foe = foe(5, 3);
        health(foe).set(100);
        hits.followUp(hero, foe, new Hit(5, true, Hit.Kind.MAGIC), new Vector2(1, 0), 0);
        assertEquals(95, health(foe).current(), 1e-9, "not one of an ability, even if it could crit");
        strike(actor(Team.HEROES, 4, 4), foe, 5, true);
        assertEquals(90, health(foe).current(), 1e-9, "nor one of its pet");
    }

    @Test
    void cutthroatHurtsABossMoreAndADummyAsEver() {
        var hero = cutthroat();
        var boss = foe(5, 3).addComponent(BossComponent.class, new BossComponent("test"));
        health(boss).set(300);
        strike(hero, boss, 10, true);
        assertEquals(290, health(boss).current(), 1e-9);
        health(boss).set(199);
        strike(hero, boss, 10, true);
        assertEquals(184, health(boss).current(), 1e-9);

        var dummy = foe(5, 3).addComponent(UnkillableComponent.class, new UnkillableComponent(3));
        health(dummy).set(100);
        strike(hero, dummy, 10, true);
        assertEquals(90, health(dummy).current(), 1e-9);
    }
}
