package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.content.loot.Finder;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.DecoDef;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enchantments.EnchantmentDef;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.*;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.pets.PetDef;
import io.github.asdru22.fridium.content.pets.Pets;
import io.github.asdru22.fridium.content.sets.ArmorSetDef;
import io.github.asdru22.fridium.content.sets.ArmorSets;
import io.github.asdru22.fridium.content.skills.SkillTree;
import io.github.asdru22.fridium.content.skills.SkillTrees;
import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.content.terrain.Terrains;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.text.Language;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.Descriptions;
import com.badlogic.gdx.files.FileHandle;
import io.github.asdru22.fridium.items.ItemType;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ContentTest {
    private static final Path SOURCES = Path.of("../shared/src/main/java/io/github/asdru22/fridium");

    @Test
    void everyHeroClassHasADefinition() {
        for (var heroClass : HeroClass.values()) assertEquals(heroClass, Heroes.of(heroClass).heroClass());
    }

    @Test
    void idsFromTheNetworkFindTheirDefinitions() {
        for (var enemy : Enemies.all()) assertSame(enemy, Enemies.byId(enemy.id()));
        for (var item : Items.all()) assertSame(item, Items.get(item.id()));
        assertThrows(IllegalArgumentException.class, () -> Enemies.byId("no-such-enemy"));
        assertThrows(IllegalArgumentException.class, () -> Items.get("no-such-item"));
    }

    @Test
    void enchantmentsHaveUniqueIdsAndWorkAtEveryLevel() {
        var ids = new java.util.HashSet<String>();
        for (var e : Enchantments.all()) {
            assertTrue(ids.add(e.id()), "duplicate " + e.id());
            assertSame(e, Enchantments.get(e.id()));
            assertTrue(e.maxLevel() >= 1, e.id());
            for (int level = 1; level <= e.maxLevel(); level++) {
                assertNotNull(e.bonuses(level, 1), e.id());
                assertNotNull(e.perks(level, 1), e.id());
            }
        }
        assertThrows(IllegalArgumentException.class, () -> Enchantments.get("no-such-enchantment"));
    }

    @Test
    void armorPiecesShareNoEnchantmentAndEachKindOfWeaponHasOneOfItsOwn() {
        for (var e : Enchantments.all())
            assertTrue(e.kinds().size() == 1 || e.kinds().stream().allMatch(type -> type.fits(EquipSlot.WEAPON)), e.id());
        for (var type : ItemType.values()) {
            long own = Enchantments.all().stream().filter(e -> e.kinds().equals(Set.of(type))).count();
            if (type.fits(EquipSlot.WEAPON)) assertEquals(1, own, type.name());
            if (type == ItemType.ARTEFACT) assertTrue(Enchantments.all().stream().noneMatch(e -> e.fits(type)));
        }
    }

    /**
     * Else it would act on abilities and artefacts too.
     */
    @Test
    void enchantmentsOfWeaponsActOnItsHitsOnly() {
        for (var e : Enchantments.all())
            if (e.kinds().stream().anyMatch(type -> type.fits(EquipSlot.WEAPON)))
                for (var perk : e.perks(1, 1)) assertInstanceOf(WeaponHits.class, perk, e.id());
    }

    /**
     * What is special about a weapon is so about its own hits only.
     */
    @Test
    void perksOfWeaponsActOnItsHitsOnly() {
        for (var item : Items.all())
            if (item.type().fits(EquipSlot.WEAPON))
                for (var perk : item.perks(1)) assertInstanceOf(WeaponHits.class, perk, item.id());
    }

    @Test
    void enchantmentsCostMoreWithEachLevel() {
        for (var e : Enchantments.all()) {
            assertTrue(e.basePrice() >= 15 && e.basePrice() <= 30, e.id());
            assertFalse(e.kinds().isEmpty(), e.id());
            var times = List.of(1, 3, 6, 10);
            for (int level = 1; level <= e.maxLevel(); level++)
                assertEquals(e.basePrice() * times.get(level - 1), e.price(level), e.id());
            assertThrows(IllegalArgumentException.class, () -> e.price(e.maxLevel() + 1));
        }
    }

    @Test
    void enchantmentCompatibilityIsSymmetricAndNeverExcludesItself() {
        for (var a : Enchantments.all()) {
            assertTrue(Enchantments.compatible(a, a), a.id());
            for (var b : Enchantments.all())
                assertEquals(Enchantments.compatible(a, b), Enchantments.compatible(b, a), a.id() + " " + b.id());
        }
        assertFalse(Enchantments.compatible(Enchantments.PROTECTION, Enchantments.THORNS));
    }

    /**
     * A set's bonus needs all its pieces worn at once, so it must have exactly one per armor slot.
     */
    @Test
    void everySetHasOnePiecePerArmorSlot() {
        for (var set : ArmorSets.all()) {
            var slots = Items.all().stream().filter(item -> item.set() == set).map(item -> item.type().slot()).toList();
            assertEquals(ArmorSetDef.PIECES, slots.size(), set.id());
            assertEquals(Set.of(EquipSlot.HELMET, EquipSlot.CHESTPLATE, EquipSlot.BOOTS), Set.copyOf(slots), set.id());
        }
    }

    /**
     * Else a set's bonus could never be had, nor a hero find a weapon it can use.
     */
    @Test
    void chestsDropAWeaponForEveryHeroFromTheStartAndEveryItemInTheEnd() {
        for (var hero : HeroClass.values()) {
            var rng = new java.util.SplittableRandom(1);
            var early = new java.util.HashSet<ItemDef>();
            var late = new java.util.HashSet<ItemDef>();
            for (int i = 0; i < 20_000; i++) {
                early.addAll(LootTables.CHEST.roll(rng, new Finder(Heroes.of(hero), 0, LootPlace.NO_ROOM)));
                late.addAll(LootTables.CHEST.roll(rng, new Finder(Heroes.of(hero), 0, LootPlace.NO_ROOM.prize())));
            }
            assertTrue(early.stream().anyMatch(item -> Heroes.of(hero).weapons().contains(item.type())), hero.name());
            assertEquals(java.util.Set.copyOf(Items.all()), late, hero.name());
        }
    }

    @Test
    void everyItemHasARarity() {
        for (var item : Items.all()) assertNotNull(item.rarity(), item.id());
    }

    @Test
    void onlyWeaponSlotItemsShapeMeleeAttacks() {
        for (var item : Items.all()) {
            if (item.shape() != null) assertEquals(EquipSlot.WEAPON, item.type().slot(), item.id());
        }
        assertNull(ArcherWeapons.BOW.shape(), "a bow shoots, it does not swing");
        assertNotNull(PaladinWeapons.SPEAR.shape());
    }

    /**
     * A constant built with a record constructor instead of its registering builder or factory would exist but never be
     * found by id from the network or a saved map. Constants are looked for in every content class.
     */
    @Test
    void everyContentConstantIsRegistered() throws IllegalAccessException {
        assertConstantsFound(BlockDef.class, Blocks::byId, BlockDef::id);
        assertConstantsFound(DecoDef.class, Decos::byId, DecoDef::id);
        assertConstantsFound(EffectDef.class, Effects::get, EffectDef::id);
        assertConstantsFound(EnemyDef.class, Enemies::byId, EnemyDef::id);
        assertConstantsFound(EnchantmentDef.class, Enchantments::get, EnchantmentDef::id);
        assertConstantsFound(LootTable.class, LootTables::get, LootTables::id);
        assertConstantsFound(HeroDef.class, Heroes::of, HeroDef::heroClass);
        assertConstantsFound(TotemDef.class, Totems::get, TotemDef::id);
        assertConstantsFound(NpcDef.class, Npcs::get, NpcDef::id);
        assertConstantsFound(TerrainDef.class, Terrains::byId, TerrainDef::id);
        assertConstantsFound(CastleDef.class, Terrains::byId, CastleDef::id);
        assertConstantsFound(PetDef.class, Pets::get, PetDef::id);
        assertConstantsFound(SkillTree.class, SkillTrees::of, SkillTree::hero);
        int items = assertConstantsFound(ItemDef.class, Items::get, ItemDef::id);
        assertEquals(Items.all().size(), items, "an item is registered but not a constant, or the reverse");
    }

    /**
     * Checks every static field of {@code type} in every content class is what {@code lookup} finds by its key.
     *
     * @return how many there were
     */
    private static <K, T> int assertConstantsFound(Class<T> type, Function<K, ?> lookup, Function<T, K> key)
        throws IllegalAccessException {
        int found = 0;
        for (var holder : ContentClasses.all()) {
            for (var field : holder.getDeclaredFields()) {
                if (field.getType() != type || !Modifier.isStatic(field.getModifiers())) continue;
                field.setAccessible(true);
                var def = type.cast(field.get(null));
                assertSame(def, lookup.apply(key.apply(def)), holder.getSimpleName() + "." + field.getName());
                found++;
            }
        }
        assertTrue(found > 0, type.getSimpleName() + ": no constants found");
        return found;
    }

    /**
     * Each lookup throws for a name missing from the bundle.
     */
    @Test
    void everyContentIdHasANameInTheBundle() {
        for (var language : Language.values()) assertEveryContentIdHasAName(language);
    }

    private static void assertEveryContentIdHasAName(Language language) {
        Text.load(new FileHandle(new File("../assets/i18n/strings")), language);
        for (var item : Items.all()) assertFalse(Text.item(item).isBlank(), item.id());
        for (var item : Items.all()) if (item.lore()) assertFalse(Text.itemLore(item).isBlank(), item.id());
        for (var set : ArmorSets.all()) assertFalse(Text.set(set).isBlank(), set.id());
        for (var effect : Effects.all()) {
            assertFalse(Text.effect(effect).isBlank(), effect.id());
            assertFalse(Text.effectDescription(effect).isBlank(), effect.id());
        }
        for (var enchantment : Enchantments.all())
            assertFalse(Text.enchantment(enchantment).isBlank(), enchantment.id());
        for (var heroClass : HeroClass.values())
            assertFalse(Text.heroDescription(heroClass).isBlank(), heroClass.name());
        for (var ability : Abilities.all()) assertFalse(Text.ability(ability).isBlank(), ability.id());
        for (var pet : Pets.all()) assertFalse(Text.pet(pet).isBlank(), pet.id());
        for (var npc : Npcs.all()) assertFalse(Text.npc(npc).isBlank(), npc.id());
        for (var totem : Totems.all()) assertFalse(Text.totem(totem).isBlank(), totem.id());
        for (var heroClass : HeroClass.values())
            for (var skill : SkillTrees.of(heroClass).nodes()) assertFalse(Text.skill(skill).isBlank(), skill.id());
        for (var heroClass : HeroClass.values())
            for (var archetype : SkillTrees.of(heroClass).archetypes())
                assertFalse(Text.archetype(archetype).isBlank(), archetype.id());
        for (var stat : Stat.values()) assertFalse(Text.stat(stat).isBlank(), stat.name());
    }

    /**
     * {@link Descriptions#of} throws for a missing text or a number its text names but its def does not give.
     */
    @Test
    void everyDescriptionFillsIn() {
        for (var language : Language.values()) assertEveryDescriptionFillsIn(language);
    }

    private static void assertEveryDescriptionFillsIn(Language language) {
        Text.load(new FileHandle(new File("../assets/i18n/strings")), language);
        var stats = new StatsComponent();
        for (var item : Items.all())
            if (item.described()) assertFalse(Descriptions.of(item.description(3), stats).contains("{"), item.id());
        for (var enchantment : Enchantments.all())
            for (int level = 1; level <= enchantment.maxLevel(); level++)
                assertFalse(Descriptions.of(enchantment.description(level, 3), stats).contains("{"), enchantment.id());
        for (var set : ArmorSets.all()) assertFalse(Descriptions.of(set.description(3), stats).contains("{"), set.id());
        for (var heroClass : HeroClass.values())
            for (var skill : SkillTrees.of(heroClass).nodes())
                assertFalse(Descriptions.of(skill.description(), stats).contains("{"), skill.id());
    }

    @Test
    void everyStatHasAGroup() {
        for (var stat : Stat.values()) assertNotNull(stat.group(), stat.name());
    }

    @Test
    void itemsComeInTypeOrder() {
        var all = Items.all();
        for (int i = 1; i < all.size(); i++)
            assertTrue(all.get(i - 1).type().compareTo(all.get(i).type()) <= 0, all.get(i).id());
    }

    @Test
    void itemStatsAreFreshEachCall() {
        assertNotSame(ArcherWeapons.BOW.stats(), ArcherWeapons.BOW.stats());
        assertEquals(ArcherWeapons.BOW.bonuses().size(), ArcherWeapons.BOW.stats().modifiers().size());
    }

    /**
     * Definitions, sprite names and sound names are read by the server too, so they must not pull in anything that draws, or in
     * the systems and screens that use them.
     */
    @Test
    void contentAndAssetNamesStayFreeOfDrawingAndSystems() throws IOException {
        var forbidden = List.of("import com.badlogic.gdx.graphics", "import com.badlogic.gdx.audio", "import io.github.asdru22.fridium.audio.",
            "import io.github.asdru22.fridium.systems.",
            "import io.github.asdru22.fridium.screens.", "import io.github.asdru22.fridium.client.",
            "import io.github.asdru22.fridium.server.");
        for (var folder : List.of("content", "sprites", "sounds")) {
            try (Stream<Path> files = Files.walk(SOURCES.resolve(folder))) {
                for (var file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                    for (var line : Files.readAllLines(file))
                        for (var bad : forbidden)
                            assertFalse(line.startsWith(bad), file + " must not have: " + line);
                }
            }
        }
    }

    @Test
    void directionalBlocksComeBackAfterAFullTurn() {
        for (var block : Blocks.all()) {
            assertSame(block, Blocks.inView(block, 4), block.id());
            for (int q = 0; q < 4; q++) {
                var look = Blocks.inView(block, q);
                assertEquals(block.height(), look.height(), block.id() + " turned " + q);
                assertEquals(block.shape(), look.shape(), block.id() + " turned " + q);
            }
        }
        assertSame(Blocks.BRIDGE_WE, Blocks.inView(Blocks.BRIDGE_NS, 1));
        assertSame(Blocks.GRASS_PATH_NW, Blocks.inView(Blocks.GRASS_PATH_NE, 1));
        assertSame(Blocks.GRASS_PATH_ESW, Blocks.inView(Blocks.GRASS_PATH_NSW, 1));
        assertSame(Blocks.GRASS_PATH_CROSS, Blocks.inView(Blocks.GRASS_PATH_CROSS, 1));
        assertSame(Blocks.GRASS_PATH_SE, Blocks.inView(Blocks.GRASS_PATH_NE, -1));
    }
}
