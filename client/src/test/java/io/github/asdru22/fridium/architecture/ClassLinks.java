package io.github.asdru22.fridium.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Which of the game's classes uses which other, by name within the game's package ({@code server.Match}). A nested
 * class counts as the file it is written in, so moving code into one changes nothing.
 */
final class ClassLinks {
    static final String GAME = "io.github.asdru22.fridium";
    private final Map<String, Set<String>> uses = new TreeMap<>();

    ClassLinks(JavaClasses classes) {
        for (var type : classes) {
            var from = nameOf(type);
            var used = uses.computeIfAbsent(from, name -> new TreeSet<>());
            for (var dependency : type.getDirectDependenciesFromSelf()) {
                var target = dependency.getTargetClass().getBaseComponentType();
                if (!target.getName().startsWith(GAME + ".")) continue;
                var to = nameOf(target);
                if (!to.equals(from)) used.add(to);
            }
        }
    }

    static String nameOf(JavaClass type) {
        var name = type.getName().substring(GAME.length() + 1);
        int nested = name.indexOf('$');
        return nested < 0 ? name : name.substring(0, nested);
    }

    Set<String> classes() {
        return uses.keySet();
    }

    Set<String> usedBy(String name) {
        return uses.getOrDefault(name, Set.of());
    }
}
