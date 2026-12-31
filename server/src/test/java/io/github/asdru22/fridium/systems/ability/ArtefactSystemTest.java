package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.artefacts.GrantEffect;
import io.github.asdru22.fridium.combat.artefacts.HealBurst;
import io.github.asdru22.fridium.combat.artefacts.Taunt;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.AreaFlashComponent;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.combat.Cooldowns;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ArtefactSystemTest {
    private final World world = new World()
        .addSystem(new CooldownSystem())
        .addSystem(new ArtefactSystem(new HitResolver(new SplittableRandom(1))));

    /**
     * An artefact not registered in {@code Items}, doing {@code action}.
     */
    private static ItemDef artefact(ArtefactAction action, float cooldown, boolean aimed) {
        return artefact(action, cooldown, aimed, 0);
    }

    private static ItemDef artefact(ArtefactAction action, float cooldown, boolean aimed, double manaCost) {
        return artefact(ID, action, cooldown, aimed, manaCost);
    }

    private static ItemDef artefact(String id, ArtefactAction action, float cooldown, boolean aimed, double manaCost) {
        return ItemDef.builder(id)
            .sprite(Sprites.MISSING_ITEM)
            .type(ItemType.ARTEFACT)
            .rarity(Rarity.RARE)
            .activation(new ItemDef.Activation(action, cooldown, aimed, manaCost))
            .value(0)
            .build();
    }

    /**
     * A hero wearing {@code worn} in its artefact slots, from slot 1 on.
     */
    private Entity hero(ItemDef worn, float f, float g) {
        return hero(f, g, worn);
    }

    private Entity hero(float f, float g, ItemDef... worn) {
        var inventory = new InventoryComponent(HeroClass.values()[0]);
        for (int i = 0; i < worn.length; i++) {
            assertTrue(inventory.store(ItemInstance.plain(worn[i])));
            assertTrue(inventory.move(inventory.firstFree() - 1,
                InventoryComponent.slotCell(EquipSlot.ARTEFACTS.get(i))));
        }
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_RIGHT))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES))
            .addComponent(InventoryComponent.class, inventory)
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent());
    }

    private void press(Entity hero, float aimF, float aimG) {
        press(hero, 1, aimF, aimG);
    }

    /**
     * Presses the key of artefact slot {@code slot}, counted from 1.
     */
    private void press(Entity hero, int slot, float aimF, float aimG) {
        var in = hero.getComponent(PlayerInputComponent.class).orElseThrow();
        in.aim.set(aimF, aimG, Level.FLOOR_H);
        in.artefacts |= 1 << slot - 1;
    }

    private static Cooldowns cooldowns(Entity hero) {
        return hero.getComponent(CooldownsComponent.class).orElseThrow().cooldowns;
    }

    private static final String ID = "test", OTHER_ID = "other";
    private static final String FIRST = Cooldowns.artefact(ID), SECOND = Cooldowns.artefact(OTHER_ID);

    @Test
    void aGrantedEffectReachesItsWearerAloneOrTheAlliesInReach() {
        var alone = effectable(hero(artefact(new GrantEffect(Effects.STRENGTH, 5, null), 1, false), 2, 2));
        var near = effectable(hero(3, 2));

        press(alone, 3, 3);
        world.update(0.1f);
        assertTrue(has(alone, Effects.STRENGTH));
        assertFalse(has(near, Effects.STRENGTH));

        var horn = effectable(hero(artefact(new GrantEffect(Effects.STRENGTH, 5, new Sphere(2)), 1, false), 8, 8));
        var beside = effectable(hero(9, 8));
        press(horn, 9, 9);
        world.update(0.1f);
        assertTrue(has(horn, Effects.STRENGTH));
        assertTrue(has(beside, Effects.STRENGTH));
        assertFalse(has(near, Effects.STRENGTH), "out of reach");
    }

    private static Entity effectable(Entity entity) {
        return entity.addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(EffectsComponent.class, new EffectsComponent());
    }

    private static boolean has(Entity entity, EffectDef effect) {
        return entity.getComponent(EffectsComponent.class).orElseThrow().active().stream()
            .anyMatch(active -> active.def == effect);
    }

    @Test
    void anActiveArtefactActsOnceAndNotAgainUntilItsCooldownIsOver() {
        int[] used = {0};
        var hero = hero(artefact(use -> used[0]++, 1, false), 2, 2);

        press(hero, 3, 3);
        world.update(0.1f);
        assertEquals(1, used[0]);
        assertEquals(1, cooldowns(hero).left(FIRST), 1e-6);

        press(hero, 3, 3);
        world.update(0.5f);
        assertEquals(1, used[0], "still cooling down");

        world.update(0.5f);
        press(hero, 3, 3);
        world.update(0.1f);
        assertEquals(2, used[0], "ready again once the cooldown ran out");
    }

    @Test
    void cooldownReductionTakesItsPercentOffTheCooldown() {
        var hero = hero(artefact(use -> { }, 2, false), 2, 2);
        hero.addComponent(StatsComponent.class, new StatsComponent().with(Stat.COOLDOWN_REDUCTION, 25));
        press(hero, 3, 3);
        world.update(0.1f);
        assertEquals(1.5, cooldowns(hero).total(FIRST), 1e-6, "25% less than 2 seconds");
        assertEquals(1.5, cooldowns(hero).left(FIRST), 1e-6);
    }

    @Test
    void cooldownReductionIsCapped() {
        var hero = hero(artefact(use -> { }, 2, false), 2, 2);
        hero.addComponent(StatsComponent.class, new StatsComponent().with(Stat.COOLDOWN_REDUCTION, 500));
        press(hero, 3, 3);
        world.update(0.1f);
        double floor = 2 * (1 - Stat.COOLDOWN_REDUCTION.clamp(500) / 100);
        assertTrue(floor > 0, "the cap leaves some cooldown");
        assertEquals(floor, cooldowns(hero).total(FIRST), 1e-6);
    }

    @Test
    void eachSlotFiresOnItsOwnKeyAndCooldown() {
        int[] used = {0, 0};
        var hero = hero(2, 2, artefact(use -> used[0]++, 1, false), 
            artefact(OTHER_ID, use -> used[1]++, 3, false, 0));

        press(hero, 2, 3, 3);
        world.update(0.1f);
        assertArrayEquals(new int[]{0, 1}, used, "only slot 2's key was pressed");
        assertTrue(cooldowns(hero).ready(FIRST));
        assertFalse(cooldowns(hero).ready(SECOND));

        press(hero, 1, 3, 3);
        press(hero, 2, 3, 3);
        world.update(0.1f);
        assertArrayEquals(new int[]{1, 1}, used, "slot 1 is ready, slot 2 still cooling down");
    }

    @Test
    void movingAnArtefactToTheOtherSlotKeepsItsCooldown() {
        int[] used = {0};
        var hero = hero(artefact(use -> used[0]++, 5, false), 2, 2);
        press(hero, 1, 3, 3);
        world.update(0.1f);

        var inventory = hero.getComponent(InventoryComponent.class).orElseThrow();
        assertTrue(inventory.move(InventoryComponent.slotCell(EquipSlot.ARTEFACT_1),
            InventoryComponent.slotCell(EquipSlot.ARTEFACT_2)));
        press(hero, 2, 3, 3);
        world.update(0.1f);
        assertEquals(1, used[0], "still cooling down in its new slot");
    }

    @Test
    void aUseSpendsItsManaAndIsRefusedWithoutEnough() {
        int[] used = {0};
        var hero = hero(artefact(use -> used[0]++, 1, false, 30), 2, 2);
        var mana = new ManaComponent(50);
        hero.addComponent(ManaComponent.class, mana);

        press(hero, 3, 3);
        world.update(0.1f);
        assertEquals(1, used[0]);
        assertEquals(20, mana.current(), 1e-6);

        world.update(1);
        press(hero, 3, 3);
        world.update(0.1f);
        assertEquals(1, used[0], "20 mana is short of 30");
        assertEquals(20, mana.current(), 1e-6, "a refused use spends nothing");
        assertTrue(cooldowns(hero).ready(FIRST), "nor starts the cooldown");
        var results = hero.getComponent(PlayerInputComponent.class).orElseThrow().results;
        assertEquals(Protocol.CastResult.Outcome.NO_MANA, results.peek().outcome);
        assertTrue(results.peek().artefact);
    }

    @Test
    void aPressOnCooldownIsReported() {
        var hero = hero(artefact(use -> { }, 1, false), 2, 2);
        press(hero, 3, 3);
        world.update(0.1f);
        press(hero, 3, 3);
        world.update(0.1f);
        var results = hero.getComponent(PlayerInputComponent.class).orElseThrow().results;
        assertEquals(Protocol.CastResult.Outcome.CAST, results.first().outcome);
        assertEquals(Protocol.CastResult.Outcome.ON_COOLDOWN, results.peek().outcome);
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
        var hero = hero(TestItems.AMULET, 2, 2);
        press(hero, 3, 3);
        world.update(0.1f);
        assertFalse(hero.hasComponent(CooldownsComponent.class));
        assertEquals(0, hero.getComponent(PlayerInputComponent.class).orElseThrow().artefacts, "the press is dropped");
    }

    @Test
    void healBurstHealsItsWearerAndNearbyAlliesOnly() {
        var hero = hero(artefact(new HealBurst(30, new Sphere(2)), 1, false), 2, 2);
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
    void tauntMakesFoesInRangeChaseOnlyTheTaunterAndALaterTauntTakesThemOver() {
        var first = hero(artefact(new Taunt(new Sphere(3), 5), 1, false), 2, 2);
        var second = hero(artefact(new Taunt(new Sphere(3), 5), 1, false), 4, 2);
        var near = foe(3, 2);
        var far = foe(9, 9);

        press(first, 2, 2);
        world.update(0.1f);
        assertSame(first, aggro(near).target);
        assertTrue(aggro(near).taunted);
        assertNull(aggro(far).target, "out of range");
        var flash = world.first(AreaFlashComponent.class).orElseThrow().getComponent(AreaComponent.class).orElseThrow();
        assertEquals(3, flash.radius(), 1e-6, "the area reached flashes on the floor");
        assertTrue(effects(near).active().stream().anyMatch(a -> a.def == Effects.TAUNTED));

        aggro(near).provoke(second);
        assertSame(first, aggro(near).target, "a hit does not turn a taunted foe");

        press(second, 4, 2);
        world.update(0.1f);
        assertSame(second, aggro(near).target, "the newer taunt wins");
        assertEquals(2, aggro(near).taunts, "each taunt shows the mark");
        assertEquals(0, aggro(far).taunts);
    }

    private Entity foe(float f, float g) {
        var stats = new StatsComponent();
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.MONSTERS))
            .addComponent(StatsComponent.class, stats)
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(AggroComponent.class, new AggroComponent(8));
    }

    private static AggroComponent aggro(Entity e) {
        return e.getComponent(AggroComponent.class).orElseThrow();
    }

    private static EffectsComponent effects(Entity e) {
        return e.getComponent(EffectsComponent.class).orElseThrow();
    }

    @Test
    void onlyAnArtefactMayBeUsed() {
        var helmet = ItemDef.builder("test")
            .sprite(Sprites.MISSING_ITEM)
            .type(ItemType.HELMET)
            .rarity(Rarity.RARE)
            .activation(new ItemDef.Activation(use -> { }, 1, false));
        assertThrows(IllegalArgumentException.class, helmet::build);
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }
}
