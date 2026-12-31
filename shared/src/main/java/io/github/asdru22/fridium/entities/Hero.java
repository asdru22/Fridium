package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.content.BaseStats;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.*;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.stats.Loadout;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;

/**
 * The server-side components every player character shares: movement, jumping, health, mana and aim, all driven by
 * the {@link PlayerInputComponent} its client fills. Clients add the sprite, shadow and camera themselves, from
 * the {@link HeroDef} named in its {@link NetKindComponent}. Its {@link InventoryComponent} and
 * {@link SkillsComponent} belong to the player, who keeps them from hero to hero; both are applied to its stats while
 * it is being built.
 */
public final class Hero {

    private Hero() {
    }

    /**
     * Spawns a hero of {@code def} with the skills the player has unlocked so far and their items. It casts nothing
     * until its skills grant it, and cannot attack without a weapon equipped.
     */
    public static Entity spawn(World world, HeroDef def, float f, float g, SkillsComponent skills,
                               InventoryComponent inventory) {
        return spawn(world, def, def.stats(), f, g, skills, inventory);
    }

    /**
     * {@link #spawn(World, HeroDef, float, float, SkillsComponent, InventoryComponent)} with {@code base} in place of the
     * base stats of {@code def}.
     */
    public static Entity spawn(World world, HeroDef def, BaseStats base, float f, float g, SkillsComponent skills,
                               InventoryComponent inventory) {
        var loadout = inventory.loadout();
        var abilities = new AbilitiesComponent();
        var stats = stats(base, skills, loadout, abilities);
        var hero = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.ACTOR))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GravityComponent.ACTOR))
            .addComponent(WasdMovementComponent.class, new WasdMovementComponent((float) stats.value(Stat.MOVE_SPEED)))
            .addComponent(JumpComponent.class, new JumpComponent((float) stats.value(Stat.JUMP_STRENGTH)))
            .addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES))
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_RIGHT))
            .addComponent(StatsComponent.class, stats)
            .addComponent(PerksComponent.class, new PerksComponent(loadout.perks()))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(HealthComponent.class, new HealthComponent(stats.value(Stat.MAX_HEALTH)))
            .addComponent(ManaComponent.class, new ManaComponent(stats.value(Stat.MAX_MANA)))
            .addComponent(InventoryComponent.class, inventory)
            .addComponent(AttackerComponent.class, new AttackerComponent(def.attackKind()))
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(CooldownsComponent.class, new CooldownsComponent())
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.HERO, def.heroClass().name()))
            .addComponent(AbilitiesComponent.class, abilities)
            .addComponent(SkillsComponent.class, skills);
        def.attack().accept(hero, inventory);
        skillsChanged(hero);
        return hero;
    }

    /**
     * Gives the hero the perks its skills now have, after one was unlocked or all were forgotten; its stats and abilities
     * got theirs as it was ({@link SkillsComponent#unlock}), or lost them ({@link #forgetSkills}).
     */
    public static void skillsChanged(Entity hero) {
        hero.getComponent(SkillsComponent.class).ifPresent(skills -> hero.getComponent(PerksComponent.class)
            .ifPresent(perks -> perks.add(SkillsComponent.class, skills.perks().toArray(Perk[]::new))));
    }

    /**
     * Resets the hero's skill tree ({@link SkillsComponent#reset}) and takes from it what the skills gave: their stats,
     * abilities and perks, and what these left on it, such as a charge or an effect. Its cooldowns run on. Its health and
     * mana are for {@link #maximaChanged}. Call outside {@link World} iteration.
     */
    public static void forgetSkills(Entity hero) {
        hero.getComponent(SkillsComponent.class).ifPresent(skills -> {
            skills.perks().forEach(perk -> perk.takenOff(hero));
            hero.getComponent(AbilitiesComponent.class).ifPresent(abilities -> abilities.forget(hero));
            hero.getComponent(StatsComponent.class).ifPresent(StatsComponent::forgetSkills);
            skills.reset();
            skillsChanged(hero);
        });
    }

    /**
     * The stats a new hero with base stats {@code base} has with {@code skills} unlocked and {@code inventory}'s items worn, without
     * timed effects: what clients show of their own hero, built the way {@link #spawn} builds them.
     */
    public static StatsComponent stats(BaseStats base, SkillsComponent skills, InventoryComponent inventory) {
        return stats(base, skills, inventory.loadout(), new AbilitiesComponent());
    }

    /**
     * {@link #stats(BaseStats, SkillsComponent, InventoryComponent)} without the item in cell {@code lifted}, which the
     * player has picked up.
     */
    public static StatsComponent stats(BaseStats base, SkillsComponent skills, InventoryComponent inventory, int lifted) {
        return stats(base, skills, inventory.loadoutWithout(lifted), new AbilitiesComponent());
    }

    /**
     * Base stats, then worn items, then skills, which also grant their abilities to {@code abilities}.
     */
    private static StatsComponent stats(BaseStats base, SkillsComponent skills, Loadout loadout,
                                        AbilitiesComponent abilities) {
        var stats = base.newStats();
        stats.setEquipment(loadout);
        skills.apply(stats, abilities);
        return stats;
    }

    /**
     * Gives the hero {@code base} as its base stats, after one was changed for good, and the maxima that follow.
     */
    public static void baseStatsChanged(Entity hero, BaseStats base) {
        hero.getComponent(StatsComponent.class).ifPresent(stats -> stats.setBase(base.values()));
        maximaChanged(hero);
    }

    /**
     * Brings the hero in line with its inventory after a worn item changed (moved in or out of a slot, or enchanted):
     * stats and worn perks from its new {@link InventoryComponent#loadout}, health and mana maxima from the new stats, and
     * the melee or ranged weapon from the weapon slot.
     */
    public static void equipmentChanged(Entity hero) {
        hero.getComponent(InventoryComponent.class).ifPresent(inventory -> {
            var loadout = inventory.loadout();
            hero.getComponent(StatsComponent.class).ifPresent(stats -> stats.setEquipment(loadout));
            hero.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of())).wear(loadout.perks())
                .forEach(perk -> perk.takenOff(hero));
        });
        maximaChanged(hero);
        hero.getComponent(InventoryComponent.class).ifPresent(inventory -> {
            hero.getComponent(MeleeAttackComponent.class)
                .ifPresent(melee -> melee.weapon = inventory.meleeWeapon().orElse(null));
            hero.getComponent(RangedAttackComponent.class)
                .ifPresent(ranged -> ranged.weapon = inventory.rangedWeapon().orElse(null));
        });
    }

    /**
     * Gives the hero the health and mana maxima its stats now say, after a worn item, a skill or a base stat changed them. More than
     * before gives nothing to fill them with.
     */
    public static void maximaChanged(Entity hero) {
        hero.getComponent(StatsComponent.class).ifPresent(stats -> {
            hero.getComponent(HealthComponent.class).ifPresent(h -> h.setMax(stats.value(Stat.MAX_HEALTH)));
            hero.getComponent(ManaComponent.class).ifPresent(m -> m.setMax(stats.value(Stat.MAX_MANA)));
        });
    }
}
