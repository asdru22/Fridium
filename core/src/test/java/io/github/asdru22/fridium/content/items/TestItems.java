package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.AttackShape;
import io.github.asdru22.fridium.combat.artefacts.HealBurst;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.ItemDef.Bonus;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.sprites.Sprites;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.util.List;

/**
 * Items of the tests' own, so tuning the numbers of the real ones never breaks a test. They sit in this package to
 * reach {@link Items#REGISTRY}: a test that sends items as ids (saves, snapshots, {@code ItemInstance.of}) adds
 * {@code @ExtendWith(TestItems.class)} so they can be found by id, and they are taken out again after the class so
 * the real registry stays as the game has it.
 */
public final class TestItems implements BeforeAllCallback, AfterAllCallback {
    /**
     * Worn together with {@link #SET_BOOTS}, {@link #HELMET} and {@link #CHESTPLATE}.
     */
    public static final ArmorSetDef SET = new ArmorSetDef("test_set", List.of(Bonus.flat(Stat.DEFENSE, 5)), List.of());

    public static final ItemDef SWORD = new ItemDef("test_sword", Sprites.MISSING_ITEM, ItemType.SWORD, Rarity.COMMON,
        0, null, List.of(Bonus.flat(Stat.DAMAGE, 10), Bonus.flat(Stat.RANGE, 1.5)), new AttackShape.Arc(110),
        null, 5, null);
    public static final ItemDef SPEAR = new ItemDef("test_spear", Sprites.MISSING_ITEM, ItemType.SPEAR, Rarity.RARE,
        3, null, List.of(Bonus.flat(Stat.DAMAGE, 20), Bonus.flat(Stat.RANGE, 3)), new AttackShape.Line(0.6f),
        null, 15, null);
    public static final ItemDef BOW = new ItemDef("test_bow", Sprites.MISSING_ITEM, ItemType.BOW, Rarity.COMMON,
        0, null, List.of(Bonus.flat(Stat.DAMAGE, 8), Bonus.flat(Stat.RANGE, 7),
        Bonus.flat(Stat.PROJECTILE_SPEED, 16)), null, Projectiles.ARROW, 5, null);
    public static final ItemDef HELMET = new ItemDef("test_helmet", Sprites.MISSING_ITEM, ItemType.HELMET, Rarity.RARE,
        2, SET, List.of(Bonus.flat(Stat.DEFENSE, 2), Bonus.flat(Stat.MAX_HEALTH, 10)), null, null, 12, null);
    public static final ItemDef CHESTPLATE = new ItemDef("test_chestplate", Sprites.MISSING_ITEM, ItemType.CHESTPLATE,
        Rarity.EPIC, 1, SET, List.of(Bonus.flat(Stat.DEFENSE, 4), Bonus.flat(Stat.MAX_HEALTH, 25)), null, null, 40, null);
    public static final ItemDef SET_BOOTS = new ItemDef("test_set_boots", Sprites.MISSING_ITEM, ItemType.BOOTS,
        Rarity.RARE, 1, SET, List.of(Bonus.flat(Stat.DEFENSE, 2)), null, null, 15, null);
    public static final ItemDef BOOTS = new ItemDef("test_boots", Sprites.MISSING_ITEM, ItemType.BOOTS, Rarity.COMMON,
        0, null, List.of(Bonus.flat(Stat.DEFENSE, 1)), null, null, 5, null);
    /**
     * A passive artefact.
     */
    public static final ItemDef AMULET = new ItemDef("test_amulet", Sprites.MISSING_ITEM, ItemType.ARTEFACT,
        Rarity.LEGENDARY, 2, null, List.of(Bonus.flat(Stat.MAX_HEALTH, 30)), null, null, 100, null);
    /**
     * An active, self-cast artefact.
     */
    public static final ItemDef ORB = new ItemDef("test_orb", Sprites.MISSING_ITEM, ItemType.ARTEFACT, Rarity.RARE,
        1, null, List.of(Bonus.flat(Stat.MAX_MANA, 10)), null, null, 15,
        new ItemDef.Activation(new HealBurst(30, 3), 3, false));

    private static final List<ItemDef> ALL = List.of(SWORD, SPEAR, BOW, HELMET, CHESTPLATE, SET_BOOTS, BOOTS, AMULET,
        ORB);

    /**
     * How many bag cells of {@code inventory} hold {@code def}.
     */
    public static int inBag(InventoryComponent inventory, ItemDef def) {
        int n = 0;
        for (int i = 0; i < InventoryComponent.BAG; i++) if (inventory.get(i).filter(item -> item.def() == def).isPresent()) n++;
        return n;
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        for (var item : ALL) Items.REGISTRY.register(item);
    }

    @Override
    public void afterAll(ExtensionContext context) {
        for (var item : ALL) Items.REGISTRY.unregister(item);
    }
}
