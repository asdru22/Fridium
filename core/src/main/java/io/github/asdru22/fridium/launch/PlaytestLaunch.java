package io.github.asdru22.fridium.launch;

import com.badlogic.gdx.Gdx;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.HeroPreset;

/**
 * Plays the map {@code map} alone as {@code hero}, starting from {@code preset} (basic when null), straight away, to try it out. Leaving the game quits; why it ended,
 * if for a reason, goes to the log.
 */
public record PlaytestLaunch(String map, HeroClass hero, HeroPreset preset) implements LaunchMode {
    @Override
    public void start(Main main) {
        main.playtest(map, hero, preset);
    }

    @Override
    public void menu(Main main, String message) {
        if (message != null) Gdx.app.error("Playtest", message);
        Gdx.app.exit();
    }
}
