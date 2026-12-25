package io.github.asdru22.fridium.client.discovery;

import io.github.asdru22.fridium.Log;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

/**
 * Asks the Tailscale app on this computer for its {@link TailscaleStatus}, through its command line program.
 */
public final class TailscaleCli {
    /**
     * Seconds the program may take before it is given up on.
     */
    private static final int TIMEOUT = 5;
    /**
     * Where Tailscale's installers put the program. Looked up here before the PATH, which a game started before
     * Tailscale was installed has an old copy of.
     */
    private static final List<Path> INSTALLED = List.of(
        Path.of("C:/Program Files/Tailscale/tailscale.exe"),
        Path.of("/Applications/Tailscale.app/Contents/MacOS/Tailscale"),
        Path.of("/usr/bin/tailscale"),
        Path.of("/usr/local/bin/tailscale"),
        Path.of("/opt/homebrew/bin/tailscale"));

    private TailscaleCli() {
    }

    /**
     * Blocks until the program answers, at most {@link #TIMEOUT} seconds.
     */
    public static TailscaleStatus status() {
        var program = program();
        if (program.isEmpty()) return TailscaleStatus.MISSING;
        try {
            return TailscaleStatus.parse(run(program.get()));
        } catch (IOException e) {
            Log.error("Tailscale", "Running " + program.get() + " failed", e);
            return TailscaleStatus.OFF;
        }
    }

    private static Optional<Path> program() {
        return Stream.concat(INSTALLED.stream(), onPath()).filter(Files::isRegularFile).findFirst();
    }

    private static Stream<Path> onPath() {
        var path = System.getenv("PATH");
        if (path == null) return Stream.empty();
        var name = System.getProperty("os.name").startsWith("Windows") ? "tailscale.exe" : "tailscale";
        return Stream.of(path.split(File.pathSeparator))
            .filter(folder -> !folder.isBlank())
            .flatMap(folder -> {
                try {
                    return Stream.of(Path.of(folder, name)).filter(Path::isAbsolute);
                } catch (InvalidPathException e) {
                    return Stream.empty();
                }
            });
    }

    /**
     * What {@code program} prints for its status, empty if it takes too long.
     */
    private static String run(Path program) throws IOException {
        var builder = new ProcessBuilder(program.toString(), "status", "--json")
            .redirectError(ProcessBuilder.Redirect.DISCARD);
        // On a Mac the app and the command line are one program, which this makes act as the latter.
        builder.environment().put("TAILSCALE_BE_CLI", "1");
        var process = builder.start();
        // Read meanwhile: the program would wait for ever on a full pipe.
        var output = CompletableFuture.supplyAsync(() -> {
            try {
                return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        try {
            if (process.waitFor(TIMEOUT, TimeUnit.SECONDS)) return output.exceptionally(e -> "").join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        process.destroyForcibly();
        return "";
    }
}
