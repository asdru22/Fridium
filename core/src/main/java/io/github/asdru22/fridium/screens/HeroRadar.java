package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.StatGroup;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * How the heroes' base stats compare, for a radar graph: one axis per stat, each hero's value as a share of the highest
 * any hero has, so no numbers are needed to read it. A stat a hero does not name is 0 for it. Stats no hero has above 0
 * get no axis, nor do the {@link StatGroup#OTHER} ones, which do not tell heroes apart.
 *
 * @param axes   the compared stats, in {@link Stat} order
 * @param shares each hero's share, 0 to 1, of every axis, in the order of {@code axes}
 */
record HeroRadar(List<Stat> axes, Map<HeroClass, double[]> shares) {
    static HeroRadar of(List<HeroDef> heroes) {
        var axes = new ArrayList<Stat>();
        var highest = new ArrayList<Double>();
        for (var stat : Stat.values()) {
            if (stat.group() == StatGroup.OTHER) continue;
            double max = heroes.stream().mapToDouble(hero -> value(hero, stat)).max().orElse(0);
            if (max <= 0) continue;
            axes.add(stat);
            highest.add(max);
        }
        var shares = new EnumMap<HeroClass, double[]>(HeroClass.class);
        for (var hero : heroes) {
            var own = new double[axes.size()];
            for (int i = 0; i < own.length; i++) own[i] = value(hero, axes.get(i)) / highest.get(i);
            shares.put(hero.heroClass(), own);
        }
        return new HeroRadar(List.copyOf(axes), shares);
    }

    private static double value(HeroDef hero, Stat stat) {
        var value = hero.stats().get(stat);
        return value == null ? 0 : value;
    }
}
