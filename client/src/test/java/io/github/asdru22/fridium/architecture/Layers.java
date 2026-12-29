package io.github.asdru22.fridium.architecture;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The order of the game's top packages, so that they cannot come to depend on each other in a circle: a package may use
 * only those listed before it. Packages inside one top package may use each other freely.
 */
final class Layers {
    /**
     * Lowest first. A class that lies in no package of its own is listed by its name.
     */
    private static final List<String> ORDER = List.of(
        // Used by everything, know nothing of the game.
        "Iso", "Log", "sprites", "sounds", "strings", "random", "ecs",
        // The game's rules and what they work on.
        "progression", "items", "stats", "physics", "components", "ai", "combat", "net", "content", "text",
        "level", "entities", "command",
        // What a player sees, hears and presses.
        "IsoView", "render", "looks", "audio", "client", "ui",
        // What puts it all together. Systems of both sides: the Gradle modules keep the client's off the server.
        "systems", "server", "editor", "screens", "launch", "Main");
    /**
     * Pairs that use each other by design, the lower one first: components hold content definitions and hits, and perks,
     * upgrades and effects describe themselves as content does. A pair belongs here only if ordinary new content
     * needs it.
     */
    private static final Map<String, Set<String>> TWO_WAY = Map.of(
        "components", Set.of("combat", "content"),
        "combat", Set.of("content"));

    private Layers() {
    }

    /**
     * Every use of a class in a higher layer, and every package that has no layer yet.
     */
    static Set<String> violations(ClassLinks links) {
        var violations = new TreeSet<String>();
        for (var from : links.classes()) {
            if (!ORDER.contains(layerOf(from)))
                violations.add(layerOf(from) + " has no place in Layers.ORDER yet: add it");
            for (var to : links.usedBy(from))
                if (!allowed(layerOf(from), layerOf(to))) violations.add(from + " uses " + to + ", of a higher layer");
        }
        return violations;
    }

    private static boolean allowed(String from, String to) {
        return ORDER.indexOf(to) <= ORDER.indexOf(from) || TWO_WAY.getOrDefault(from, Set.of()).contains(to);
    }

    /**
     * The top package of {@code name}, or the class itself if it is in none.
     */
    private static String layerOf(String name) {
        int dot = name.indexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }
}
