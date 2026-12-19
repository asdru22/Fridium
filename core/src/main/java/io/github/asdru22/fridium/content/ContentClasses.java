package io.github.asdru22.fridium.content;

import java.util.List;

/**
 * Every class of the game's content: this package and the ones under it, as listed by the generated
 * {@link ContentIndex}. {@link Registry} loads them all on its first lookup, so a content constant registers wherever
 * it lives, and a new holder class (an item group, a hero's skill class) needs no list of classes anywhere.
 */
public final class ContentClasses {
    private static volatile boolean loaded;
    /**
     * Set while this thread initializes the classes, so a lookup made by one of them as it initializes does not start
     * over.
     */
    private static boolean loading;

    private ContentClasses() {
    }

    /**
     * Initializes every content class once, so every constant has registered. Later calls return at once.
     */
    static void loadAll() {
        if (loaded) return;
        synchronized (ContentClasses.class) {
            if (loaded || loading) return;
            loading = true;
            try {
                for (var name : ContentIndex.CLASSES) forName(name, true);
                loaded = true;
            } finally {
                loading = false;
            }
        }
    }

    /**
     * Every top-level content class, by name, without initializing them; for tests that check every constant.
     */
    public static List<Class<?>> all() {
        return ContentIndex.CLASSES.stream().<Class<?>>map(name -> forName(name, false)).toList();
    }

    private static Class<?> forName(String name, boolean initialize) {
        try {
            return Class.forName(name, initialize, ContentClasses.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Content class " + name + " is listed but missing", e);
        }
    }
}
