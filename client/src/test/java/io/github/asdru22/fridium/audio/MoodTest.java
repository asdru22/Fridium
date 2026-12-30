package io.github.asdru22.fridium.audio;

import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.SpawnPool;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MoodTest {
    private static Level holding(EnemyDef enemy) {
        return Level.builder(2, 1)
            .column(0, 0, Blocks.stack(Blocks.GRASS))
            .pool(new SpawnPool("mobs", List.of(new SpawnPool.Entry(enemy, 1))))
            .mark(new Marker(MarkerKind.MOB, 0, 0, "mobs", 0))
            .build();
    }

    @Test
    void aLevelWithAFoeIsAFight() {
        assertEquals(Mood.FIGHT, Mood.of(holding(Enemies.ORC)));
    }

    @Test
    void aLevelWithoutOneIsCalm() {
        assertEquals(Mood.CALM, Mood.of(Level.builder(1, 1).column(0, 0, Blocks.stack(Blocks.GRASS)).build()));
        assertEquals(Mood.CALM, Mood.of(holding(Enemies.DUMMY)));
    }

    @Test
    void theLobbyIsCalm() throws IOException {
        var assets = Files.isDirectory(Path.of("assets")) ? Path.of("assets") : Path.of("../assets");
        assertEquals(Mood.CALM, Mood.of(LevelFormat.read(Files.readString(assets.resolve("maps/lobby.json")))));
    }
}
