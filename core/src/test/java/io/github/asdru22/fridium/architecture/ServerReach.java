package io.github.asdru22.fridium.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Everything the server's code uses, directly or through other classes, up to the first class that is the client's:
 * the server ticks on a thread of its own, where nothing may draw, play a sound or read the keyboard.
 */
final class ServerReach {
    /**
     * Where the server's code starts: {@code content} too, as its classes are loaded by name.
     */
    private static final List<String> SERVER = List.of("server", "content", "combat");
    private static final List<String> CLIENT = List.of("Main", "audio", "client", "editor", "launch", "looks",
        "render", "screens", "systems.audio", "systems.camera", "systems.render", "ui");
    private static final List<String> LIBGDX_CLIENT = List.of("com.badlogic.gdx.audio", "com.badlogic.gdx.graphics",
        "com.badlogic.gdx.scenes");
    /**
     * Fields of {@code Gdx} only the client may read; {@code app} and {@code files} are anyone's.
     */
    private static final Set<String> GDX_CLIENT = Set.of("audio", "gl", "gl20", "gl30", "gl31", "gl32", "graphics",
        "input");

    private ServerReach() {
    }

    /**
     * Every use of a class of the client's by one the server reaches.
     */
    static Set<String> violations(JavaClasses classes, ClassLinks links) {
        var libGdx = libGdxUses(classes);
        var violations = new TreeSet<String>();
        var reached = new TreeSet<String>();
        for (var name : links.classes()) if (in(SERVER, name)) reached.add(name);
        var open = new ArrayDeque<>(reached);
        while (!open.isEmpty()) {
            var from = open.remove();
            if (in(SERVER, from) && libGdx.containsKey(from))
                violations.add(from + ", which the server runs, uses " + libGdx.get(from));
            for (var to : links.usedBy(from)) {
                if (in(CLIENT, to)) violations.add(from + ", which the server runs, uses the client's " + to);
                else if (libGdx.containsKey(to) && !in(SERVER, to))
                    violations.add(from + ", which the server runs, uses " + to + ", which uses " + libGdx.get(to));
                else if (reached.add(to)) open.add(to);
            }
        }
        return violations;
    }

    /**
     * For each class that uses a part of libGDX only the client may, the first such part by name.
     */
    private static Map<String, String> libGdxUses(JavaClasses classes) {
        var uses = new TreeMap<String, String>();
        for (var type : classes) {
            for (var dependency : type.getDirectDependenciesFromSelf()) {
                var target = dependency.getTargetClass().getBaseComponentType().getName();
                if (in(LIBGDX_CLIENT, target)) keepFirst(uses, type, target);
            }
            for (var access : type.getFieldAccessesFromSelf()) {
                var field = access.getTarget();
                if (field.getOwner().getName().equals("com.badlogic.gdx.Gdx") && GDX_CLIENT.contains(field.getName()))
                    keepFirst(uses, type, "Gdx." + field.getName());
            }
        }
        return uses;
    }

    private static void keepFirst(Map<String, String> uses, JavaClass type, String used) {
        uses.merge(ClassLinks.nameOf(type), used, (a, b) -> a.compareTo(b) <= 0 ? a : b);
    }

    private static boolean in(List<String> packages, String name) {
        return packages.stream().anyMatch(p -> name.equals(p) || name.startsWith(p + "."));
    }
}
