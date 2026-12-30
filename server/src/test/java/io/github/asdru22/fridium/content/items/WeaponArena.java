package io.github.asdru22.fridium.content.items;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Hero;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.ManaSystem;
import io.github.asdru22.fridium.systems.combat.AttackInputSystem;
import io.github.asdru22.fridium.systems.combat.BurnSystem;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.FollowUpSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.ShootInputSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.BiPredicate;
import java.util.stream.IntStream;

/**
 * For tests of weapons: a hero with one, on a wide flat floor among foes that stand where they are put, and the systems
 * of a match that make its attacks, in the match's order.
 */
final class WeaponArena {
    static final float TICK = 1 / 60f;
    static final int PLAYER = 1;
    /**
     * Where the hero stands, looking along +f.
     */
    static final float F = 10, G = 10;

    final World world = new World();
    final HitResolver hits;
    final Entity hero;

    WeaponArena(HeroClass heroClass, ItemDef weapon) {
        this(heroClass, weapon, 1, 1, CombatRecord.NONE);
    }

    WeaponArena(HeroClass heroClass, ItemDef weapon, int level, long rolls, CombatRecord record) {
        this(heroClass, weapon, level, rolls, record, (f, g) -> false);
    }

    /**
     * An arena with a wall four blocks high on each tile {@code wall} says.
     */
    WeaponArena(HeroClass heroClass, ItemDef weapon, int level, long rolls, CombatRecord record,
                BiPredicate<Integer, Integer> wall) {
        var rng = new SplittableRandom(rolls);
        var floor = Level.builder(40, 20);
        for (int f = 0; f < 40; f++) for (int g = 0; g < 20; g++)
            floor.column(f, g, Collections.nCopies(wall.test(f, g) ? 5 : 1, Blocks.GRASS.state()));
        var flat = floor.build();
        hits = new HitResolver(rng, record);
        var inventory = new InventoryComponent(heroClass);
        hero = Hero.spawn(world, Heroes.of(heroClass), F, G, new SkillsComponent(SkillTrees.of(heroClass), 0), inventory)
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(PLAYER));
        equip(ItemInstance.plain(weapon, level));
        aim(1, 0);
        world.addSystem(new EffectRuleSystem())
            .addSystem(new PhysicsSystem(flat))
            .addSystem(new ProjectileSystem(rng, flat, hits))
            .addSystem(new HitReactionSystem(flat))
            .addSystem(new ManaSystem())
            .addSystem(new EffectSystem())
            .addSystem(new AttackInputSystem(rng, hits))
            .addSystem(new FollowUpSystem(rng, hits))
            .addSystem(new ShootInputSystem(hits))
            .addSystem(new BurnSystem(hits));
    }

    /**
     * Puts {@code weapon} in the hero's hand, whatever was there.
     */
    void equip(ItemInstance weapon) {
        var inventory = hero.getComponent(InventoryComponent.class).orElseThrow();
        int hand = InventoryComponent.slotCell(EquipSlot.WEAPON);
        inventory.remove(hand);
        inventory.store(weapon);
        for (int i = 0; i < InventoryComponent.BAG; i++)
            if (inventory.get(i).filter(item -> item == weapon).isPresent()) inventory.move(i, hand);
        Hero.equipmentChanged(hero);
    }

    void aim(float df, float dg) {
        var aim = hero.getComponent(AimComponent.class).orElseThrow();
        aim.target.set(F + df * 100, G + dg * 100);
        aim.ground = Level.FLOOR_H;
        aim.dir.set(new Vector2(df, dg).nor());
    }

    /**
     * A foe {@code df} and {@code dg} tiles from the hero that neither dodges nor blocks.
     */
    Entity foe(float df, float dg, double health) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(F + df, G + dg, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(health))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS));
    }

    /**
     * Makes {@code e} block every hit it does not dodge.
     */
    static Entity blocking(Entity e) {
        return e.addComponent(PerksComponent.class, new PerksComponent(List.of(new Perk() {
            @Override
            public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
                return hit.block();
            }
        })));
    }

    /**
     * Takes the hero's luck: from now on it never crits but by what always does.
     */
    void noCrits() {
        stats(hero).with(Stat.CRIT_CHANCE, -10);
    }

    /**
     * Clicks once, whether the weapon is ready or not, and lets one tick pass.
     */
    void click() {
        var clock = Combat.clock(hero).orElseThrow();
        clock.pressed = true;
        pass(TICK);
        clock.pressed = false;
    }

    /**
     * Lets {@code seconds} pass without a click.
     */
    void pass(double seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) {
            world.update(TICK);
            world.eachEntity(KnockbackComponent.class, (e, k) -> e.removeComponent(KnockbackComponent.class));
        }
    }

    /**
     * Seconds until the hero may attack again.
     */
    float cooldown() {
        return Combat.clock(hero).orElseThrow().timer;
    }

    static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    double mana() {
        return hero.getComponent(ManaComponent.class).orElseThrow().current();
    }

    static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    static double[] hitsTaken(Entity e) {
        return e.getComponent(HitsTakenComponent.class)
            .map(taken -> IntStream.range(0, taken.hits.size).mapToDouble(i -> taken.hits.get(i).hit().amount()).toArray())
            .orElse(new double[0]);
    }

    static double sum(double[] amounts) {
        return Arrays.stream(amounts).sum();
    }
}
