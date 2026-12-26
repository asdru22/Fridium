package io.github.asdru22.fridium.screens.splash;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SplashTimelineTest {
    private static final float LANDING = 30, STEP = 1 / 60f;
    private final SplashTimeline timeline = new SplashTimeline(LANDING);

    @Test
    void startsWithOneCellAlone() {
        assertEquals(1, timeline.cells(0));
        assertEquals(0, timeline.height(0), 1e-4f);
    }

    @Test
    void cellsAppearOneAtATime() {
        for (float t = 0; t < timeline.end(); t += STEP) {
            int more = timeline.cells(t + STEP) - timeline.cells(t);
            assertTrue(more == 0 || more == 1, "at " + t);
        }
        assertEquals(Asanoha.CELLS, timeline.cells(timeline.end()));
    }

    @Test
    void eachCellPopsOutAndIsBackBeforeTheStarMoves() {
        for (int i = 0; i < Asanoha.CELLS; i++) {
            float farthest = 0;
            for (float t = 0; t < timeline.end(); t += STEP) {
                if (timeline.cells(t) <= i) continue;
                farthest = Math.max(farthest, timeline.pop(i, t));
                if (timeline.height(t) != 0) assertEquals(0, timeline.pop(i, t), 1e-3f);
            }
            assertTrue(farthest > 8, "cell " + i);
        }
    }

    @Test
    void jumpsOnlyOnceWholeAndLandsHigher() {
        float highest = 0;
        for (float t = 0; t < timeline.end(); t += STEP) {
            float height = timeline.height(t);
            if (height > 0) assertEquals(Asanoha.CELLS, timeline.cells(t));
            highest = Math.max(highest, height);
        }
        assertTrue(highest > LANDING + 10);
        assertEquals(LANDING, timeline.height(timeline.end()));
    }

    @Test
    void hasLandedOnlyOnceTheJumpIsOver() {
        float lastInAir = 0;
        for (float t = 0; t < timeline.end(); t += STEP) {
            if (timeline.hasLanded(t)) assertEquals(LANDING, timeline.height(t));
            else lastInAir = t;
        }
        assertTrue(timeline.height(lastInAir) > LANDING, "still falling just before");
        assertTrue(timeline.hasLanded(lastInAir + STEP));
    }

    @Test
    void fallsWithoutAJerkAtTheLanding() {
        for (float t = 0; t < timeline.end(); t += STEP)
            assertTrue(Math.abs(timeline.height(t + STEP) - timeline.height(t)) < 8, "at " + t);
    }

    @Test
    void patternComesInAfterTheLandingAndBeforeTheFade() {
        for (float t = 0; t < timeline.end(); t += STEP) {
            if (timeline.pattern(t) > 0) assertEquals(LANDING, timeline.height(t));
            if (timeline.visible(t) < 1) assertEquals(1, timeline.pattern(t));
        }
        assertEquals(0, timeline.visible(timeline.end()), 1e-3f);
    }
}
