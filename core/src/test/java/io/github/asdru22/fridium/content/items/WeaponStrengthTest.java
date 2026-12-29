package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.progression.HeroClass;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * At one level no weapon is much stronger than the common one of its class: rarity gives another way to fight. Played
 * out, as mana, burns and speed that builds up have no simple formula: a hero without skills or armor attacks one foe
 * that stands still and has no defense, as often as it can. The bounds are the same at every level: a weapon that falls
 * behind as levels rise gets part of its damage from something that does not grow with them.
 */
class WeaponStrengthTest {
    private static final Map<HeroClass, List<ItemDef>> WEAPONS = Map.of(
        HeroClass.PALADIN, List.of(PaladinWeapons.DULL_SWORD, PaladinWeapons.SPEAR, PaladinWeapons.WAR_AXE,
            PaladinWeapons.BLOOD_OATH),
        HeroClass.ARCHER, List.of(ArcherWeapons.BOW, ArcherWeapons.LONGBOW, ArcherWeapons.RICOCHET_BOW,
            ArcherWeapons.SUNPIERCER),
        HeroClass.MAGE, List.of(MageWeapons.CROOKED_STAFF, MageWeapons.SPARK_WAND, MageWeapons.EMBER_STAFF,
            MageWeapons.STORM_STAFF),
        HeroClass.ROUGE, List.of(RougeWeapons.DAGGERS, RougeWeapons.STILETTO, RougeWeapons.FANGS,
            RougeWeapons.WHIRL_BLADES));

    /**
     * Damage per second dealt to one foe over {@code seconds}, on average over many fights; the hero's health is filled
     * up as it pays with it.
     */
    private static double perSecond(HeroClass hero, ItemDef weapon, int level, int seconds) {
        return IntStream.range(0, 40).parallel().mapToDouble(rolls -> {
            var arena = new WeaponArena(hero, weapon, level, rolls, CombatRecord.NONE);
            var foe = arena.foe(1, 0, 1e9);
            for (int i = 0; i < seconds * 60; i++) {
                arena.hero.getComponent(HealthComponent.class).ifPresent(h -> h.set(h.max()));
                arena.click();
            }
            return (1e9 - WeaponArena.health(foe)) / seconds;
        }).average().orElseThrow();
    }

    @Test
    void everyWeaponIsAboutAsStrongAsTheCommonOneOfItsClass() {
        var table = new StringBuilder("damage per second at level 1, over 10 s and 60 s, and at level 10 over 60 s\n");
        var far = new StringBuilder();
        for (var hero : HeroClass.values()) {
            double common = 0, grown = 0;
            for (var weapon : WEAPONS.get(hero)) {
                double first = perSecond(hero, weapon, 1, 60), tenth = perSecond(hero, weapon, 10, 60);
                table.append(String.format("%-8s %-14s %5.1f %5.1f %5.1f%n", hero, weapon.id(),
                    perSecond(hero, weapon, 1, 10), first, tenth));
                if (common == 0) {
                    common = first;
                    grown = tenth;
                }
                // Blood Oath's damage is paid for in health, which this fight gives back for free. Ember Staff's also
                // reaches everyone around its target, who all burn: it kills a pack several times as fast as the others.
                double most = weapon == PaladinWeapons.BLOOD_OATH ? 1.35 : 1.15;
                double least = weapon == MageWeapons.EMBER_STAFF ? 0.65 : 0.8;
                if (first < common * least || first > common * most || tenth < grown * least || tenth > grown * most)
                    far.append(weapon.id()).append(' ');
            }
        }
        System.out.println(table);
        assertEquals("", far.toString(), table.toString());
    }

    /**
     * 90 health at 4 a swing: against one foe that lasts it empties its wielder in less than half a minute.
     */
    @Test
    void bloodOathCannotFightForLongWithoutKills() {
        var arena = new WeaponArena(HeroClass.PALADIN, PaladinWeapons.BLOOD_OATH);
        arena.foe(1, 0, 1e9);
        for (int i = 0; i < 40 * 60; i++) arena.click();
        assertTrue(WeaponArena.health(arena.hero) < 5, "health " + WeaponArena.health(arena.hero));
        assertTrue(WeaponArena.health(arena.hero) >= 1);
    }
}
