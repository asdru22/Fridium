package io.github.asdru22.fridium.launch;

import com.badlogic.gdx.Gdx;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * Plays the map {@code map} alone as {@code hero}, straight away, to try it out. Leaving the game quits; why it ended,
 * if for a reason, goes to the log.
 */
public record PlaytestLaunch(String map, HeroClass hero) implements LaunchMode {
    @Override
    public void start(Main main) {
        main.playtest(map, hero);
    }

    @Override
    public void menu(Main main, String message) {
        if (message != null) Gdx.app.error("Playtest", message);
        Gdx.app.exit();
    }
}
