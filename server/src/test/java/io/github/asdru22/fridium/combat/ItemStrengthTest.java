package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.artefacts.HealBurst;
import io.github.asdru22.fridium.combat.artefacts.PlantTotem;
import io.github.asdru22.fridium.combat.artefacts.ShootBolt;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.combat.spawn.PetSpawner;
import io.github.asdru22.fridium.combat.upgrades.Bastion;
import io.github.asdru22.fridium.combat.upgrades.Overflow;
import io.github.asdru22.fridium.combat.upgrades.Riposte;
import io.github.asdru22.fridium.combat.upgrades.SpikedShield;
import io.github.asdru22.fridium.combat.upgrades.Spite;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.ability.RiposteComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.Armor;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Loadout;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.Strength;
import io.github.asdru22.fridium.systems.ability.ArtefactSystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the levels of worn items make of abilities, artefacts, totems and enchantments, and that descriptions name the
 * same numbers.
 */
class ItemStrengthTest {
    /**
     * Growth of damage and health over the two levels above 1 of a level 3 item.
     */
    private static final double DAMAGE_3 = 1.08 * 1.08, HEALTH_3 = 1.1 * 1.1;
    private static final ItemInstance WEAPON_3 = ItemInstance.plain(PaladinWeapons.DULL_SWORD, 3);
    private static final ShootBolt BOLT = new ShootBolt(Projectiles.BOLT, 10, 20, 0);

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World().addSystem(new ArtefactSystem(hits)).addSystem(new TotemSystem(hits));
    private final Entity hero = actor(Team.HEROES, 0, 0);

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MAX_HEALTH, 1000))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(PerksComponent.class, new PerksComponent(List.of()))
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(InventoryComponent.class, new InventoryComponent(HeroClass.PALADIN))
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    /**
     * Has the hero wear {@code items} and nothing else from now on.
     */
    private void wear(ItemInstance... items) {
        var inventory = new InventoryComponent(HeroClass.PALADIN);
        for (var item : items) {
            assertTrue(inventory.store(item));
            assertTrue(inventory.move(0, InventoryComponent.slotCell(item.def().type().slot())));
        }
        hero.addComponent(InventoryComponent.class, inventory);
        var loadout = inventory.loadout();
        stats().setEquipment(loadout);
        hero.getComponent(PerksComponent.class).orElseThrow().wear(loadout.perks());
    }

    private StatsComponent stats() {
        return hero.getComponent(StatsComponent.class).orElseThrow();
    }

    private void learn(AbilityUpgrade upgrade) {
        hero.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    private static ItemInstance artefact(ArtefactAction action, int level) {
        return ItemInstance.plain(ItemDef.builder("test").sprite(Sprites.MISSING_ITEM).type(ItemType.ARTEFACT)
            .rarity(Rarity.RARE).activation(new ItemDef.Activation(action, 1, false)).build(), level);
    }

    /**
     * Uses the artefact in the first slot, aiming along +f.
     */
    private void use() {
        var in = hero.getComponent(PlayerInputComponent.class).orElseThrow();
        in.aim.set(5, 0, Level.FLOOR_H);
        in.artefacts = 1;
        world.update(0);
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        return health.max() - health.current();
    }

    private static void hurt(Entity e) {
        e.getComponent(HealthComponent.class).orElseThrow().set(500);
    }

    private static double healed(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current() - 500;
    }

    private Hit shot() {
        return world.first(ProjectileComponent.class).orElseThrow().getComponent(ProjectileComponent.class).orElseThrow().hit;
    }

    private static double described(ItemInstance artefact, StatsComponent stats, String number) {
        return artefact.description().args().args(stats).get(number);
    }

    private void land(Entity attacker, Entity target, double damage) {
        target.removeComponent(InvulnerableComponent.class);
        hits.land(attacker, target, new Hit(damage, false, Hit.Kind.MELEE).byWeapon(), new Vector2(1, 0), 0);
    }

    @Test
    void strengthIsThatOfTheWornWeaponAlone() {
        assertEquals(Strength.NONE, stats().strength());
        wear(ItemInstance.plain(Armor.IRONCLAD_CHESTPLATE, 9));
        assertEquals(Strength.NONE, stats().strength(), "armor gives none");
        wear(WEAPON_3, ItemInstance.plain(Armor.IRONCLAD_CHESTPLATE, 9));
        assertEquals(DAMAGE_3, stats().strength().damage(), 1e-12);
        assertEquals(HEALTH_3, stats().strength().heal(), 1e-12);
        wear();
        assertEquals(Strength.NONE, stats().strength());
        assertEquals(Strength.NONE, Combat.strength(world.spawn()), "one without stats");
    }

    @Test
    void onlyFlatDamageAndHealthOfAnItemGrow() {
        var item = ItemDef.builder("test").sprite(Sprites.MISSING_ITEM).type(ItemType.HELMET).rarity(Rarity.RARE)
            .bonuses(ItemDef.Bonus.flat(Stat.DAMAGE, 10), ItemDef.Bonus.flat(Stat.MAX_HEALTH, 100),
                ItemDef.Bonus.flat(Stat.DEFENSE, 4), ItemDef.Bonus.percent(Stat.MAX_HEALTH, 50)).build();
        stats().with(Stat.DAMAGE, 0).with(Stat.MAX_HEALTH, 100);
        stats().setEquipment(Loadout.of(List.of(ItemInstance.plain(item, 3))));
        assertEquals(10 * DAMAGE_3, stats().value(Stat.DAMAGE), 1e-9);
        assertEquals((100 + 100 * HEALTH_3) * 1.5, stats().value(Stat.MAX_HEALTH), 1e-9);
        assertEquals(4, stats().value(Stat.DEFENSE), 1e-9);
    }

    @Test
    void abilityDamageGrowsOnceWithTheWeapon() {
        assertEquals(10, Combat.abilityHit(hero, 10).amount(), 1e-9, "no weapon worn");
        wear(WEAPON_3);
        assertEquals(10 * DAMAGE_3, Combat.abilityHit(hero, 10).amount(), 1e-9);
        // Focus has grown with its own helmet, and the weapon does not grow it again.
        var helmet = ItemInstance.plain(Armor.IRONCLAD_HELMET, 2).withEnchant(new Enchant(Enchantments.FOCUS, 2));
        wear(WEAPON_3, helmet);
        assertEquals(10 * DAMAGE_3 + 16 * 1.08, Combat.abilityHit(hero, 10).amount(), 1e-9);
        wear(helmet);
        assertEquals(10 + 16 * 1.08, Combat.abilityHit(hero, 10).amount(), 1e-9);
    }

    @Test
    void dashesGrowWithTheWeaponAndSayWhatTheyDeal() {
        double plain = Abilities.DASH.args(stats()).get("damage");
        assertEquals(plain, DashBlow.of(hero, plain).hit().amount(), 1e-9);
        wear(WEAPON_3);
        assertEquals(plain * DAMAGE_3, DashBlow.of(hero, plain).hit().amount(), 1e-9);
        assertEquals(plain * DAMAGE_3, Abilities.DASH.args(stats()).get("damage"), 1e-9);
    }

    @Test
    void anArrowRainKeepsTheStrengthItWasCastWith() {
        wear(WEAPON_3);
        double says = Abilities.ARROW_RAIN.args(stats()).get("damage");
        Abilities.ARROW_RAIN.cast(world, hero, new Vector3(3, 0, Level.FLOOR_H));
        wear();
        var rain = world.first(ArrowRainComponent.class).orElseThrow().getComponent(ArrowRainComponent.class).orElseThrow();
        assertEquals(says, rain.hit.amount(), 1e-9);
        assertEquals(says, Abilities.ARROW_RAIN.args(stats()).get("damage") * DAMAGE_3, 1e-9);
    }

    @Test
    void aLightBeamDealsWhatItSays() {
        double plain = Abilities.LIGHT_BEAM.args(stats()).get("damage");
        wear(WEAPON_3);
        Abilities.LIGHT_BEAM.cast(world, hero, new Vector3(5, 0, Level.FLOOR_H));
        assertEquals(plain * DAMAGE_3, shot().amount(), 1e-9);
        assertEquals(plain * DAMAGE_3, Abilities.LIGHT_BEAM.args(stats()).get("damage"), 1e-9);
    }

    @Test
    void whatAGrownHealIsTooMuchBecomesAShieldInFull() {
        learn(new Overflow(0.1, 5));
        wear(WEAPON_3);
        double heal = Abilities.MENDING_TOTEM.args(stats()).get("heal");
        Abilities.MENDING_TOTEM.cast(world, hero, new Vector3());
        hero.getComponent(HealthComponent.class).orElseThrow().set(999);
        pulse();
        assertEquals(heal - 1, hero.getComponent(AbsorbComponent.class).orElseThrow().amount, 1e-3);
    }

    @Test
    void anArtefactDealsAsTheWeaponSaysNotItsOwnLevelAndABoltInFlightKeepsIt() {
        var orb = artefact(BOLT, 8);
        wear(orb);
        assertEquals(20, described(orb, stats(), "damage"), 1e-9);
        wear(orb, WEAPON_3);
        assertEquals(20 * DAMAGE_3, described(orb, stats(), "damage"), 1e-9);
        use();
        wear();
        assertEquals(20 * DAMAGE_3, shot().amount(), 1e-9);
    }

    @Test
    void anArtefactHealsAsItsOwnLevelSaysWhateverTheWeapon() {
        var charm = artefact(new HealBurst(30, new Sphere(3)), 3);
        for (var weapon : new ItemInstance[]{null, ItemInstance.plain(PaladinWeapons.DULL_SWORD, 9)}) {
            hero.removeComponent(CooldownsComponent.class);
            if (weapon == null) wear(charm);
            else wear(charm, weapon);
            assertEquals(30 * HEALTH_3, described(charm, stats(), "heal"), 1e-9);
            hurt(hero);
            use();
            assertEquals(30 * HEALTH_3, healed(hero), 1e-9);
        }
    }

    /**
     * What one action of the only totem standing does, right now.
     */
    private void pulse() {
        world.first(TotemComponent.class).orElseThrow().getComponent(TotemComponent.class).orElseThrow().timer = 0;
        world.update(0.001f);
    }

    private static double number(TotemDef def, String name) {
        return def.args(new StatsComponent(), TotemBoost.NONE).get(name);
    }

    @Test
    void anArtefactsTotemKeepsTheStrengthItWasPlantedWith() {
        actor(Team.MONSTERS, 2, 0);
        var idol = artefact(new PlantTotem(Totems.SENTRY), 8);
        wear(idol, WEAPON_3);
        double says = described(idol, stats(), "damage");
        assertEquals(number(Totems.SENTRY, "damage") * DAMAGE_3, says, 1e-9);
        use();
        wear();
        pulse();
        assertEquals(says, shot().amount(), 1e-9);
    }

    @Test
    void aHealingTotemOfAnArtefactFollowsTheArtefactAndThatOfAnAbilityTheWeapon() {
        double heal = number(Totems.HEALING, "heal");
        var seed = artefact(new PlantTotem(Totems.HEALING), 3);
        wear(seed, ItemInstance.plain(PaladinWeapons.DULL_SWORD, 9));
        assertEquals(heal * HEALTH_3, described(seed, stats(), "heal"), 1e-9);
        use();
        wear();
        hurt(hero);
        pulse();
        assertEquals(heal * HEALTH_3, healed(hero), 1e-3);
        world.despawn(world.first(TotemComponent.class).orElseThrow());
        world.update(0);

        double mending = Abilities.MENDING_TOTEM.args(stats()).get("heal");
        wear(seed, WEAPON_3);
        assertEquals(mending * HEALTH_3, Abilities.MENDING_TOTEM.args(stats()).get("heal"), 1e-9);
        Abilities.MENDING_TOTEM.cast(world, hero, new Vector3());
        wear();
        hurt(hero);
        pulse();
        assertEquals(mending * HEALTH_3, healed(hero), 1e-3);
    }

    @Test
    void aTotemOfNoWeaponStaysAsDefinedWhenOneIsPutOnLater() {
        Abilities.SENTRY_TOTEM.cast(world, hero, new Vector3());
        actor(Team.MONSTERS, 2, 0);
        wear(WEAPON_3);
        pulse();
        assertEquals(number(Totems.SENTRY, "damage"), shot().amount(), 1e-9);
    }

    @Test
    void flatDamageOfSkillsGrowsWithTheWeapon() {
        wear(WEAPON_3);
        var riposte = new Riposte(5, 5);
        learn(riposte);
        var counted = new RiposteComponent();
        counted.hits = 2;
        hero.addComponent(RiposteComponent.class, counted);
        assertEquals((10 + 2 * 5) * DAMAGE_3, DashBlow.of(hero, 10).hit().amount(), 1e-9);
        assertEquals(5 * DAMAGE_3, riposte.args(stats()).get("damage"), 1e-9);

        var spikes = new SpikedShield(new Thorns(4));
        var foe = actor(Team.MONSTERS, 1, 0);
        spikes.blocked(hits, hero, foe, new Hit(10, false, Hit.Kind.MELEE));
        assertEquals(4 * DAMAGE_3, lost(foe), 1e-9);
        assertEquals(4 * DAMAGE_3, spikes.args(stats()).get("damage"), 1e-9);

        var bastion = new Bastion(new Sphere(3), 0.5, 60, HitArea.blow(new Sphere(3)));
        assertEquals(40, bastion.burst(80, stats().strength()), 1e-9, "a share of what was blocked, which grew with the foes");
        assertEquals(60 * DAMAGE_3, bastion.burst(500, stats().strength()), 1e-9);
        assertEquals(60 * DAMAGE_3, bastion.args(stats()).get("most"), 1e-9);
    }

    @Test
    void aSpitefulTotemHurtsBackAsHardAsWhenItWasPlanted() {
        wear(WEAPON_3);
        var spite = new Spite(new Thorns(5));
        learn(spite);
        assertEquals(5 * DAMAGE_3, spite.args(stats()).get("damage"), 1e-9);
        Abilities.TAUNT_TOTEM.cast(world, hero, new Vector3());
        wear();
        var foe = actor(Team.MONSTERS, 1, 0);
        land(foe, world.first(TotemComponent.class).orElseThrow(), 10);
        assertEquals(5 * DAMAGE_3, lost(foe), 1e-9);
    }

    @Test
    void aPetHitsAsHardAsTheWeaponItsOwnerWoreWhenItCame() {
        double plain = Pets.WOLF.stats().newStats().value(Stat.DAMAGE);
        wear(WEAPON_3);
        var wolf = PetSpawner.spawn(world, Pets.WOLF, hero, 1, 1, Level.FLOOR_H);
        wear();
        assertEquals(plain * DAMAGE_3, wolf.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE), 1e-9);
    }

    @Test
    void enchantmentsOfFixedAmountsGrowWithTheItemTheyAreOn() {
        var leech = ItemInstance.plain(PaladinWeapons.DULL_SWORD, 3).withEnchant(new Enchant(Enchantments.LEECH, 2));
        var plate = ItemInstance.plain(Armor.IRONCLAD_CHESTPLATE, 2).withEnchant(new Enchant(Enchantments.THORNS, 3));
        wear(leech, plate);
        var foe = actor(Team.MONSTERS, 1, 0);
        hurt(hero);
        // Every strike of an attack heals, and one that is dodged does not.
        land(hero, foe, 1);
        land(hero, foe, 1);
        assertEquals(2 * 2 * HEALTH_3, healed(hero), 1e-9);
        foe.getComponent(StatsComponent.class).orElseThrow().with(Stat.DODGE_CHANCE, 1);
        land(hero, foe, 1);
        assertEquals(2 * 2 * HEALTH_3, healed(hero), 1e-9);

        var other = actor(Team.MONSTERS, 1, 1);
        land(other, hero, 1);
        assertEquals(6 * 1.08, lost(other), 1e-9);
        assertEquals(6 * 1.08, Enchantments.THORNS.description(3, 2).args().args(stats()).get("damage"), 1e-9);
        assertEquals(2 * HEALTH_3, Enchantments.LEECH.description(2, 3).args().args(stats()).get("heal"), 1e-9);
    }

    @Test
    void onlyLeechGrowthThornsFocusAndLastStandGrowWithTheirItem() {
        var growing = List.of(Enchantments.LEECH, Enchantments.GROWTH, Enchantments.THORNS, Enchantments.FOCUS,
            Enchantments.LAST_STAND);
        for (var enchantment : Enchantments.all()) for (int level = 1; level <= enchantment.maxLevel(); level++) {
            var stats = new StatsComponent();
            var first = enchantment.description(level, 1).args().args(stats);
            var tenth = enchantment.description(level, 10).args().args(stats);
            if (growing.contains(enchantment)) assertNotEquals(first, tenth, enchantment.id());
            else assertEquals(first, tenth, enchantment.id());
        }
        double tenth = Enchantments.GROWTH.description(2, 10).args().args(new StatsComponent()).get("max_health");
        assertEquals(20 * Math.pow(1.1, 9), tenth, 1e-9);
        double shield = Enchantments.LAST_STAND.description(2, 10).args().args(new StatsComponent()).get("shield");
        assertEquals(20 * Math.pow(1.1, 9), shield, 1e-9);
    }

    @Test
    void anItemsOwnPerksComeBeforeItsEnchantmentsAtItsLevel() {
        var vest = ItemDef.builder("test").sprite(Sprites.MISSING_ITEM).type(ItemType.CHESTPLATE).rarity(Rarity.EPIC)
            .perks(level -> List.of(new Thorns(level * 10))).described().build();
        var worn = ItemInstance.plain(vest, 4).withEnchant(new Enchant(Enchantments.THORNS, 1));
        var perks = Loadout.of(List.of(worn)).perks();
        assertEquals(2, perks.size());
        assertEquals(new Thorns(40), perks.getFirst());
        assertEquals(2 * Math.pow(1.08, 3), ((Thorns) perks.get(1)).amount(), 1e-9);
        assertEquals(40, worn.description().args().args(new StatsComponent()).get("damage"), 1e-9);

        var same = ItemDef.builder("test").sprite(Sprites.MISSING_ITEM).type(ItemType.BOOTS).rarity(Rarity.EPIC)
            .perk(new Thorns(1), new Thorns(2)).build();
        assertEquals(List.of(new Thorns(1), new Thorns(2)), same.perks(1));
        assertEquals(same.perks(1), same.perks(30));
        assertFalse(same.described());
        assertTrue(PaladinWeapons.DULL_SWORD.perks(5).isEmpty());
    }
}
