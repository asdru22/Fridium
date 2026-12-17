package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.Log;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * The player ids this computer was given, one per game it played: a host knows a player's hero by that id, so it
 * comes back whatever the player is called. One game's id is no use in another. Kept as one line per id, {@code game
 * id}, only ever added to, so two copies of the game open at once cannot lose each other's lines; such copies share
 * the ids and the host hands each a different hero.
 */
public final class PlayerIds {
    private final Path file;

    public PlayerIds(Path file) {
        this.file = file;
    }

    /**
     * The file in the user's home folder, which outlives the game's own files.
     */
    public static PlayerIds standard() {
        return new PlayerIds(Path.of(System.getProperty("user.home"), ".fridium", "players.txt"));
    }

    /**
     * Every id kept for the game with id {@code game}, oldest first; none if it cannot be read.
     */
    public List<String> of(String game) {
        var ids = new ArrayList<String>();
        if (game == null || !Files.isRegularFile(file)) return ids;
        try {
            for (var line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                var parts = line.strip().split(" ");
                if (parts.length == 2 && parts[0].equals(game) && !ids.contains(parts[1])) ids.add(parts[1]);
            }
        } catch (IOException e) {
            Log.error("Players", "Reading " + file + " failed", e);
        }
        return ids;
    }

    /**
     * Keeps {@code id} for the game with id {@code game}, unless it is kept already.
     */
    public void remember(String game, String id) {
        if (game == null || id == null || game.contains(" ") || id.contains(" ") || of(game).contains(id)) return;
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, game + " " + id + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
        } catch (IOException e) {
            Log.error("Players", "Keeping the player id failed", e);
        }
    }
}
