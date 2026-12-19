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

    public static final ItemDef SWORD = ItemDef.builder("test_sword")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.SWORD)
        .rarity(Rarity.COMMON)
        .melee(new AttackShape.Arc(110))
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 10),
            Bonus.flat(Stat.RANGE, 1.5))
        .value(5)
        .build();
    public static final ItemDef SPEAR = ItemDef.builder("test_spear")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.SPEAR)
        .rarity(Rarity.RARE)
        .level(3)
        .melee(new AttackShape.Line(0.6f))
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 20),
            Bonus.flat(Stat.RANGE, 3))
        .value(15)
        .build();
    public static final ItemDef BOW = ItemDef.builder("test_bow")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOW)
        .rarity(Rarity.COMMON)
        .ranged(Projectiles.ARROW)
        .bonuses(
            Bonus.flat(Stat.DAMAGE, 8),
            Bonus.flat(Stat.RANGE, 7),
            Bonus.flat(Stat.PROJECTILE_SPEED, 16))
        .value(5)
        .build();
    public static final ItemDef HELMET = ItemDef.builder("test_helmet")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.HELMET)
        .rarity(Rarity.RARE)
        .level(2)
        .set(SET)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 2),
            Bonus.flat(Stat.MAX_HEALTH, 10))
        .value(12)
        .lore()
        .build();
    public static final ItemDef CHESTPLATE = ItemDef.builder("test_chestplate")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.CHESTPLATE)
        .rarity(Rarity.EPIC)
        .level(1)
        .set(SET)
        .bonuses(
            Bonus.flat(Stat.DEFENSE, 4),
            Bonus.flat(Stat.MAX_HEALTH, 25))
        .value(40)
        .build();
    public static final ItemDef SET_BOOTS = ItemDef.builder("test_set_boots")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOOTS)
        .rarity(Rarity.RARE)
        .level(1)
        .set(SET)
        .bonuses(Bonus.flat(Stat.DEFENSE, 2))
        .value(15)
        .build();
    public static final ItemDef BOOTS = ItemDef.builder("test_boots")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.BOOTS)
        .rarity(Rarity.COMMON)
        .bonuses(Bonus.flat(Stat.DEFENSE, 1))
        .value(5)
        .build();
    /**
     * A passive artefact.
     */
    public static final ItemDef AMULET = ItemDef.builder("test_amulet")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.LEGENDARY)
        .level(2)
        .bonuses(Bonus.flat(Stat.MAX_HEALTH, 30))
        .value(100)
        .build();
    /**
     * An active, self-cast artefact.
     */
    public static final ItemDef ORB = ItemDef.builder("test_orb")
        .sprite(Sprites.MISSING_ITEM)
        .type(ItemType.ARTEFACT)
        .rarity(Rarity.RARE)
        .level(1)
        .activation(new ItemDef.Activation(new HealBurst(30, 3), 3, false))
        .bonuses(Bonus.flat(Stat.MAX_MANA, 10))
        .value(15)
        .build();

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
