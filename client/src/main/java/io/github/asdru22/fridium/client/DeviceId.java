package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.net.DeviceIds;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * This computer's id, made once and kept in a file: a host knows a player's hero by it, so the hero comes back whatever
 * the player is called. Copies of the game open on one computer share it; the host tells them apart by the order they
 * join ({@link io.github.asdru22.fridium.server.Room#join}).
 */
public final class DeviceId {
    private DeviceId() {
    }

    /**
     * The id kept in the file in the user's home folder, which outlives the game's own files.
     */
    public static String standard() {
        return load(Path.of(System.getProperty("user.home"), ".fridium", "device.txt"));
    }

    /**
     * The id kept in {@code file}, made and written there the first time. If the file cannot be read or written, a
     * new id for this run only.
     */
    public static String load(Path file) {
        try {
            if (Files.isRegularFile(file)) {
                var kept = Files.readString(file, StandardCharsets.UTF_8).strip();
                // A host takes nothing else for one.
                if (DeviceIds.checked(kept) != null) return kept;
            }
        } catch (IOException e) {
            Log.error("Device", "Reading " + file + " failed", e);
        }
        var id = UUID.randomUUID().toString();
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, id, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.error("Device", "Keeping the device id failed", e);
        }
        return id;
    }
}
