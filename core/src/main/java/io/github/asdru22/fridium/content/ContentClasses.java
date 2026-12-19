package io.github.asdru22.fridium.content;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Every class of the game's content: this package and the ones under it. {@link Registry} loads them all on its first
 * lookup, so a content constant registers wherever it lives, and a new holder class (an item group, a hero's skill
 * class) needs no list of classes anywhere. Read from the classes folder or the jar the game runs from.
 */
public final class ContentClasses {
    private static final String ROOT = ContentClasses.class.getPackageName();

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
                for (var type : all()) initialize(type);
                loaded = true;
            } finally {
                loading = false;
            }
        }
    }

    /**
     * Every named content class, nested ones included, by name; for tests that check every constant.
     *
     * @throws IllegalStateException if the classes cannot be listed or loaded
     */
    public static List<Class<?>> all() {
        var loader = ContentClasses.class.getClassLoader();
        var classes = new ArrayList<Class<?>>();
        for (var name : classNames()) {
            try {
                classes.add(Class.forName(name, false, loader));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        classes.sort(Comparator.comparing(Class::getName));
        return classes;
    }

    private static void initialize(Class<?> type) {
        try {
            Class.forName(type.getName(), true, type.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Binary names of the classes under {@link #ROOT}, skipping anonymous and local classes ({@code Outer$1}), which
     * hold no constants.
     */
    private static List<String> classNames() {
        var source = ContentClasses.class.getProtectionDomain().getCodeSource();
        if (source == null) throw new IllegalStateException("No code source for the content classes");
        var dir = ROOT.replace('.', '/');
        try {
            var root = Path.of(source.getLocation().toURI());
            try (var files = Files.isDirectory(root) ? inFolder(root, dir) : inJar(root, dir)) {
                return files
                    .filter(f -> f.endsWith(".class"))
                    .map(f -> f.substring(0, f.length() - ".class".length()).replace('/', '.'))
                    .filter(ContentClasses::named)
                    .toList();
            }
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Paths under {@code root} of the files below {@code dir}, with {@code /} between folders.
     */
    private static Stream<String> inFolder(Path root, String dir) throws IOException {
        return Files.walk(root.resolve(dir))
            .filter(Files::isRegularFile)
            .map(p -> root.relativize(p).toString().replace('\\', '/'));
    }

    private static Stream<String> inJar(Path jar, String dir) throws IOException {
        var prefix = dir + "/";
        try (var file = new JarFile(jar.toFile())) {
            return file.stream()
                .map(e -> e.getName())
                .filter(n -> n.startsWith(prefix))
                .toList()
                .stream();
        }
    }

    private static boolean named(String binaryName) {
        var simple = binaryName.substring(binaryName.lastIndexOf('.') + 1);
        for (var part : simple.split("\\$"))
            if (part.isEmpty() || Character.isDigit(part.charAt(0))) return false;
        return true;
    }
}
