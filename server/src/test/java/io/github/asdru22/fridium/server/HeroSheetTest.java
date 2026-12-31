package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.combat.perks.QuickReload;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.skills.ArcherSkills;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.server.start.Presets;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class HeroSheetTest {
    private final World world = new World();
    private final HeroSheet sheet = HeroSheet.of(HeroStart.basic(HeroClass.values()[0]));

    private static int level(Entity body) {
        return body.getComponent(LevelComponent.class).orElseThrow().level;
    }

    @Test
    void newHeroStartsAtLevelZeroWithNoPoints() {
        assertEquals(0, sheet.progress().level());
        assertEquals(0, sheet.skills().points());
        assertEquals(0, level(sheet.spawn(world, 1, 1)));
    }

    @Test
    void xpBelowALevelChangesOnlyProgress() {
        assertEquals(EnumSet.of(HeroSheet.Part.PROGRESS), sheet.gainXp(1));
        assertEquals(0, sheet.skills().points());
    }

    @Test
    void eachLevelGivesOneSkillPointAndTheBodyTakesTheLevel() {
        var body = sheet.spawn(world, 1, 1);
        var changed = sheet.gainXp(LevelCurve.xpToNext(0) + LevelCurve.xpToNext(1));
        assertEquals(EnumSet.of(HeroSheet.Part.PROGRESS, HeroSheet.Part.SKILLS), changed);
        sheet.refresh(body, changed);
        assertEquals(2, sheet.skills().points());
        assertEquals(2, level(body));
    }

    @Test
    void xpGainedWithoutABodyIsKeptForTheNextOne() {
        sheet.gainXp(LevelCurve.xpToNext(0));
        assertEquals(1, sheet.skills().points());
        assertEquals(1, level(sheet.spawn(world, 1, 1)));
    }

    @Test
    void skillsAreUnlockedOnABody() {
        sheet.gainXp(Integer.MAX_VALUE / 2);
        var first = sheet.skills().tree().nodes().iterator().next();
        assertFalse(sheet.skills().has(first));
        assertEquals(EnumSet.of(HeroSheet.Part.SKILLS), sheet.unlockSkill(first.id(), sheet.spawn(world, 1, 1)));
        assertTrue(sheet.skills().has(first));
    }

    @Test
    void anItemOfAnyLevelIsWornByAHeroOfLevelZero() {
        var inventory = sheet.inventory();
        int cell = inventory.firstFree();
        assertTrue(inventory.store(ItemInstance.plain(TestItems.HELMET, 30)));
        int slot = InventoryComponent.slotCell(EquipSlot.HELMET);
        assertEquals(EnumSet.of(HeroSheet.Part.INVENTORY), sheet.moveItem(cell, slot));
        assertEquals(30, inventory.equipped(EquipSlot.HELMET).orElseThrow().level());
    }

    @Test
    void theSecondArtefactSlotStillOpensAtItsLevel() {
        var inventory = sheet.inventory();
        int cell = inventory.firstFree();
        assertTrue(inventory.store(ItemInstance.plain(TestItems.AMULET)));
        int slot = InventoryComponent.slotCell(EquipSlot.ARTEFACT_2);
        for (int level = 0; level < LevelRewards.levelOf(EquipSlot.ARTEFACT_2.unlock) - 1; level++)
            sheet.gainXp(LevelCurve.xpToNext(level));
        assertTrue(sheet.moveItem(cell, slot).isEmpty());
        // Swapping the empty slot with the bag item would equip it too.
        assertTrue(sheet.moveItem(slot, cell).isEmpty());
        assertTrue(inventory.get(slot).isEmpty());
        sheet.gainXp(LevelCurve.xpToNext(sheet.progress().level()));
        assertEquals(EnumSet.of(HeroSheet.Part.INVENTORY), sheet.moveItem(cell, slot));
    }

    @Test
    void theTestKitStartsAtItsPresetLevel() {
        assertEquals(Presets.MAXED.level(),HeroSheet.of(Presets.MAXED.startFor(HeroClass.values()[0])).progress().level());
    }

    @Test
    void sellingEmptiesTheCellAndPays() {
        var inventory = sheet.inventory();
        int cell = inventory.firstFree();
        inventory.store(ItemInstance.plain(TestItems.HELMET));
        assertEquals(EnumSet.of(HeroSheet.Part.INVENTORY, HeroSheet.Part.PROGRESS), sheet.sell(cell));
        assertTrue(inventory.get(cell).isEmpty());
        assertEquals(TestItems.HELMET.value(), sheet.progress().coins());
    }

    @Test
    void sellingAnEmptyCellOrAWornItemChangesNothing() {
        int weapon = InventoryComponent.slotCell(EquipSlot.WEAPON);
        var worn = sheet.inventory().get(weapon).orElseThrow();
        assertNotNull(worn);
        assertTrue(sheet.sell(sheet.inventory().firstFree()).isEmpty());
        assertTrue(sheet.sell(weapon).isEmpty());
        assertTrue(sheet.sell(-1).isEmpty());
        assertSame(worn, sheet.inventory().get(weapon).orElseThrow());
        assertEquals(0, sheet.progress().coins());
    }

    @Test
    void droppingTakesABagItemOnly() {
        var inventory = sheet.inventory();
        int cell = inventory.firstFree();
        var helmet = ItemInstance.plain(TestItems.HELMET);
        inventory.store(helmet);
        assertSame(helmet, sheet.drop(cell).orElseThrow());
        assertTrue(inventory.get(cell).isEmpty());
        assertTrue(sheet.drop(cell).isEmpty(), "empty cell");
        int weapon = InventoryComponent.slotCell(EquipSlot.WEAPON);
        assertTrue(sheet.drop(weapon).isEmpty(), "equip slot");
        assertTrue(inventory.get(weapon).isPresent());
    }

    @Test
    void coinsAddToProgress() {
        assertEquals(EnumSet.of(HeroSheet.Part.PROGRESS), sheet.addCoins(7));
        assertEquals(7, sheet.progress().coins());
    }

    @Test
    void aChangedBaseStatIsThereInEveryLaterBody() {
        double before = sheet.spawn(world, 1, 1).getComponent(StatsComponent.class).orElseThrow().value(Stat.MAX_HEALTH);
        double base = sheet.baseStats().get(Stat.MAX_HEALTH);
        assertEquals(EnumSet.of(HeroSheet.Part.BASE_STATS), sheet.setBaseStat(Stat.MAX_HEALTH, base + 40));
        var body = sheet.spawn(world, 1, 1);
        assertEquals(before + 40, body.getComponent(StatsComponent.class).orElseThrow().value(Stat.MAX_HEALTH), 1e-6);
        assertEquals(before + 40, body.getComponent(HealthComponent.class).orElseThrow().current(), 1e-6);
    }

    /**
     * In the order they were unlocked, not the one the tree lists them in: a skill may only open after later ones.
     */
    @Test
    void skillsKeepTheirUnlockOrderThroughASave() {
        var hero = HeroSheet.of(HeroStart.basic(HeroClass.ARCHER));
        hero.gainXp(Integer.MAX_VALUE / 2);
        var body = hero.spawn(world, 1, 1);
        var order = List.of(ArcherSkills.ARROW_RAIN, ArcherSkills.LIGHT_FEET, ArcherSkills.DEEP_FOCUS, ArcherSkills.GRAPPLING_HOOK,
            ArcherSkills.POWDER_KEG);
        for (var node : order) assertFalse(hero.unlockSkill(node.id(), body).isEmpty(), node.id());
        var loaded = HeroSheet.of(hero.toData().toStart());
        assertArrayEquals(order.stream().map(SkillNode::id).toArray(), loaded.skills().unlockedIds());
        assertEquals(hero.skills().points(), loaded.skills().points());
    }

    @Test
    void unknownSkillChangesNothing() {
        assertTrue(sheet.unlockSkill("no such skill", sheet.spawn(world, 1, 1)).isEmpty());
    }

    private static long reloads(Entity body) {
        return body.getComponent(PerksComponent.class).orElseThrow().all().stream()
            .filter(QuickReload.class::isInstance).count();
    }

    @Test
    void aSkillGivesItsPerksAtOnceAndToEveryLaterBody() {
        var hero = HeroSheet.of(HeroStart.basic(HeroClass.ARCHER));
        hero.gainXp(Integer.MAX_VALUE / 2);
        var body = hero.spawn(world, 1, 1);
        for (var node : List.of(ArcherSkills.ARROW_RAIN, ArcherSkills.LIGHT_FEET, ArcherSkills.QUICK_FINGERS,
            ArcherSkills.FULL_QUIVER, ArcherSkills.SHARP_RAIN, ArcherSkills.POWDER_KEG, ArcherSkills.DEEP_FOCUS,
            ArcherSkills.GRAPPLING_HOOK, ArcherSkills.KEEN_EYE, ArcherSkills.LIGHT_BEAM)) hero.unlockSkill(node.id(), body);
        assertEquals(0, reloads(body));
        assertFalse(hero.unlockSkill(ArcherSkills.QUICK_RELOAD.id(), body).isEmpty());
        assertEquals(1, reloads(body));
        assertEquals(1, reloads(hero.spawn(world, 1, 1)));
    }
}
