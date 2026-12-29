package io.github.asdru22.fridium.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Which Gradle module each class is in. The compiler refuses a class in too narrow a module; this finds those in too wide
 * a one: classes of {@code shared} only one side uses. A class of {@code server} only the client uses is no mistake, as
 * the host's own game starts the server.
 */
final class Modules {
    private static final String SHARED = "shared", SERVER = "server", CLIENT = "client";
    /**
     * Parts of {@code shared} kept whole though one side alone uses some of their classes. What they use stays with them.
     */
    private static final List<String> WHOLE = List.of("content", "net", "strings", "combat.perks");
    /**
     * Classes of which one side uses only constants. The compiler copies those in, so the use does not show.
     */
    private static final Set<String> CONSTANTS_ONLY = Set.of("level.MapFiles");
    /**
     * The module's folder in where a class was read from, be it a folder of classes or a jar.
     */
    private static final Pattern FOLDER = Pattern.compile("/(shared|server|client)/(?:build|out|bin)/");

    private Modules() {
    }

    /**
     * Every class of {@code shared} that could move to the server's or the client's module, alone or with those that
     * use it, and every class whose module cannot be told.
     */
    static Set<String> violations(JavaClasses classes, ClassLinks links) {
        var modules = modules(classes);
        var byServer = usedFromShared(SERVER, modules, links);
        var byClient = usedFromShared(CLIENT, modules, links);
        var violations = new TreeSet<String>();
        modules.forEach((name, module) -> {
            if (module.isEmpty()) violations.add(name + " is in no module Modules.FOLDER knows");
            if (!module.equals(SHARED) || in(WHOLE, name) || CONSTANTS_ONLY.contains(name)) return;
            if (!byServer.contains(name)) violations.add(name + " is in shared, but the server does not use it");
            if (!byClient.contains(name)) violations.add(name + " is in shared, but the client does not use it");
        });
        return violations;
    }

    /**
     * The classes of {@code shared} that {@code module} or a part kept whole uses, directly or through others of
     * {@code shared}. What the client uses only through the server's module is not the client's.
     */
    private static Set<String> usedFromShared(String module, Map<String, String> modules, ClassLinks links) {
        var open = new ArrayDeque<String>();
        modules.forEach((name, its) -> {
            if (its.equals(module) || its.equals(SHARED) && in(WHOLE, name)) open.add(name);
        });
        var used = new TreeSet<String>();
        while (!open.isEmpty())
            for (var to : links.usedBy(open.remove()))
                if (SHARED.equals(modules.get(to)) && used.add(to)) open.add(to);
        return used;
    }

    /**
     * The module of each class by its name, empty if it cannot be told.
     */
    private static Map<String, String> modules(JavaClasses classes) {
        var modules = new TreeMap<String, String>();
        for (var type : classes) modules.put(ClassLinks.nameOf(type), moduleOf(type));
        return modules;
    }

    private static String moduleOf(JavaClass type) {
        var folder = FOLDER.matcher(type.getSource().map(source -> source.getUri().toString()).orElse(""));
        var module = "";
        // The last one, as the project's own path may hold such a folder too.
        while (folder.find()) module = folder.group(1);
        return module;
    }

    private static boolean in(List<String> packages, String name) {
        return packages.stream().anyMatch(p -> name.startsWith(p + "."));
    }
}
