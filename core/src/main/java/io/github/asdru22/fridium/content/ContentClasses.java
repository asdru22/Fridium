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
 * Finds the classes of one package, so a content kind whose constants are spread over several classes (item groups,
 * skill classes) needs no list of them: a new class in the package is found as it is. Reads the classes folder or the
 * jar the package was loaded from, whichever the game runs from.
 */
public final class ContentClasses {
    private ContentClasses() {
    }

    /**
     * Every named class in the package of {@code anchor}, nested ones included, by name; sub-packages are left out.
     * Only the folder or jar {@code anchor} itself came from is read, so the tests' classes of the same package are
     * not mixed in with the game's.
     *
     * @throws IllegalStateException if the classes cannot be listed or loaded
     */
    public static List<Class<?>> inPackageOf(Class<?> anchor) {
        var pkg = anchor.getPackageName();
        var loader = anchor.getClassLoader();
        var classes = new ArrayList<Class<?>>();
        for (var name : classNames(anchor, pkg.replace('.', '/'))) {
            try {
                classes.add(Class.forName(pkg + "." + name, false, loader));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        classes.sort(Comparator.comparing(Class::getName));
        return classes;
    }

    /**
     * Initializes every class {@link #inPackageOf} finds, so the constants they hold have registered.
     */
    public static void initializePackageOf(Class<?> anchor) {
        for (var type : inPackageOf(anchor)) {
            try {
                Class.forName(type.getName(), true, type.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /**
     * The simple binary names ({@code Outer$Inner}) of the classes directly in {@code dir}, skipping anonymous and
     * local classes ({@code Outer$1}), which hold no constants.
     */
    private static List<String> classNames(Class<?> anchor, String dir) {
        var source = anchor.getProtectionDomain().getCodeSource();
        if (source == null) throw new IllegalStateException("No code source for " + anchor.getName());
        try {
            var root = Path.of(source.getLocation().toURI());
            try (var files = Files.isDirectory(root) ? inFolder(root.resolve(dir)) : inJar(root, dir)) {
                return files
                    .filter(f -> f.endsWith(".class"))
                    .map(f -> f.substring(0, f.length() - ".class".length()))
                    .filter(ContentClasses::named)
                    .toList();
            }
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Stream<String> inFolder(Path dir) throws IOException {
        return Files.list(dir).filter(Files::isRegularFile).map(p -> p.getFileName().toString());
    }

    private static Stream<String> inJar(Path jar, String dir) throws IOException {
        var prefix = dir + "/";
        try (var file = new JarFile(jar.toFile())) {
            return file.stream()
                .map(e -> e.getName())
                .filter(n -> n.startsWith(prefix) && n.indexOf('/', prefix.length()) < 0)
                .map(n -> n.substring(prefix.length()))
                .toList()
                .stream();
        }
    }

    private static boolean named(String binaryName) {
        for (var part : binaryName.split("\\$"))
            if (part.isEmpty() || Character.isDigit(part.charAt(0))) return false;
        return true;
    }
}
