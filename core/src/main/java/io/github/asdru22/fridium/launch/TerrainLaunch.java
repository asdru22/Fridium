package io.github.asdru22.fridium.launch;

import com.badlogic.gdx.Gdx;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.level.terrain.TerrainGenerator;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.server.HeroPreset;

import java.util.Random;

/**
 * Generates a level of {@code terrain} and plays it alone as {@code hero}, starting from {@code preset} (basic when
 * null), straight away, to try terrain out. The level comes from {@code seed}, or when that is null from a new one each
 * time, which goes to the log so the same level can be asked for again. Leaving the game quits; why it ended, if for a
 * reason, goes to the log.
 */
public record TerrainLaunch(TerrainDef terrain, Long seed, HeroClass hero, HeroPreset preset) implements LaunchMode {
    @Override
    public void start(Main main) {
        // Rolled ones stay short, to be typed again.
        long rolled = seed != null ? seed : new Random().nextInt(1_000_000);
        Gdx.app.log("Terrain", "-D" + LaunchModes.TERRAIN + "=" + terrain.id() + " -D" + LaunchModes.SEED + "=" + rolled);
        main.playtest(TerrainGenerator.level(terrain, rolled), hero, preset);
    }

    @Override
    public void menu(Main main, String message) {
        if (message != null) Gdx.app.error("Playtest", message);
        Gdx.app.exit();
    }
}
