package io.github.asdru22.fridium.launch;

import com.badlogic.gdx.Screen;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.screens.Navigator;
import io.github.asdru22.fridium.server.start.HeroPreset;
import io.github.asdru22.fridium.ui.stage.UiSkin;

/**
 * The running program as a {@link LaunchMode} sees it: what the mode's own screens need, and maps played straight away.
 */
public interface GameShell extends Navigator {
    PixelKit kit();

    UiSkin skin();

    LaunchOptions launchOptions();

    /**
     * The name the player goes by; empty until it chose one ({@link #askName}).
     */
    String lastName();

    /**
     * Shows {@code next} and disposes the screen it replaces.
     */
    void switchTo(Screen next);

    /**
     * Plays the saved map {@code map} alone as {@code hero}, starting from {@code preset} (basic when null).
     */
    void playtest(String map, HeroClass hero, HeroPreset preset);

    /**
     * Plays {@code level}, one only in memory, such as generated terrain, alone as {@code hero}, as the other
     * {@link #playtest} does.
     */
    void playtest(Level level, HeroClass hero, HeroPreset preset);
}
