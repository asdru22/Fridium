package io.github.asdru22.fridium.architecture;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Packages inside one top package that depend on each other in a circle, directly or through others of it.
 * {@link Layers} sees only the top packages.
 */
final class Circles {
    /**
     * Top packages whose own packages may use each other freely: content definitions name each other by design.
     */
    private static final Set<String> FREE = Set.of("content");

    private Circles() {
    }

    /**
     * Every use of a package by another of the same circle, with the classes that make it: the use with the fewest is
     * likely the one to cut.
     */
    static Set<String> violations(ClassLinks links) {
        var uses = packageUses(links);
        var violations = new TreeSet<String>();
        uses.forEach((from, used) -> used.forEach((to, classes) -> {
            if (reaches(uses, to, from))
                violations.add(from + " uses " + to + ", which uses it back: " + String.join(", ", classes));
        }));
        return violations;
    }

    /**
     * For each package, the others of its top package it uses, each with the uses of a class by a class behind it.
     */
    private static Map<String, Map<String, List<String>>> packageUses(ClassLinks links) {
        var uses = new TreeMap<String, Map<String, List<String>>>();
        for (var from : links.classes()) {
            if (FREE.contains(Layers.layerOf(from))) continue;
            for (var to : links.usedBy(from)) {
                if (!Layers.layerOf(from).equals(Layers.layerOf(to)) || packageOf(from).equals(packageOf(to))) continue;
                uses.computeIfAbsent(packageOf(from), name -> new TreeMap<>())
                    .computeIfAbsent(packageOf(to), name -> new ArrayList<>()).add(from + " uses " + to);
            }
        }
        return uses;
    }

    private static boolean reaches(Map<String, Map<String, List<String>>> uses, String from, String goal) {
        var reached = new TreeSet<>(Set.of(from));
        var open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            var next = open.remove();
            if (next.equals(goal)) return true;
            for (var to : uses.getOrDefault(next, Map.of()).keySet()) if (reached.add(to)) open.add(to);
        }
        return false;
    }

    /**
     * The package of {@code name}, or the class itself if it is in none.
     */
    private static String packageOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }
}
