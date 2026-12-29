package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.client.LevelWatch;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LevelUpPopupSystemTest {
    private final ProgressViewComponent progress = new ProgressViewComponent();
    private final XpCounterComponent xp = new XpCounterComponent();
    private final LevelUpPopupSystem popup = new LevelUpPopupSystem(new LevelWatch(progress, xp));
    private final World world = new World().addSystem(popup);

    @BeforeEach
    void start() {
        progress.known = true;
        reach(4);
    }

    private void reach(int level) {
        progress.level = level;
        world.update(0);
    }

    @Test
    void theLevelTheHeroComesWithShowsNothing() {
        assertFalse(popup.showing());
    }

    @Test
    void aLevelShowsOnceItsXpHasLanded() {
        progress.level = 5;
        progress.xp = 3;
        xp.launched(10);
        world.update(0);
        assertFalse(popup.showing());
        xp.landed(10);
        world.update(0);
        assertTrue(popup.showing());
        assertEquals(4, popup.before());
        assertEquals(5, popup.level());
    }

    @Test
    void itSettlesThenFadesAndEnds() {
        reach(5);
        assertEquals(2, popup.titleScale());
        assertEquals(0, popup.linesAlpha());
        world.update(LevelUpPopupSystem.SETTLE + LevelUpPopupSystem.LINES + 0.01f);
        assertEquals(1, popup.titleScale(), 1e-4f);
        assertEquals(1, popup.linesAlpha(), 1e-4f);
        assertEquals(1, popup.alpha());
        assertEquals(0, popup.rise());
        world.update(1.8f);
        assertTrue(popup.alpha() < 1 && popup.alpha() > 0);
        assertTrue(popup.rise() > 0);
        world.update(0.5f);
        assertFalse(popup.showing());
    }

    @Test
    void aLevelGainedWhileItShowsStartsItOverWithBoth() {
        reach(5);
        world.update(1);
        reach(7);
        assertEquals(4, popup.before());
        assertEquals(7, popup.level());
        assertEquals(2, popup.titleScale());
    }

    @Test
    void aLevelGainedAfterItEndedStandsAlone() {
        reach(5);
        world.update(LevelUpPopupSystem.END);
        reach(6);
        assertEquals(5, popup.before());
        assertEquals(6, popup.level());
    }

    @Test
    void aLevelLostShowsNothing() {
        reach(2);
        assertFalse(popup.showing());
        reach(3);
        assertTrue(popup.showing());
        assertEquals(2, popup.before());
    }
}
