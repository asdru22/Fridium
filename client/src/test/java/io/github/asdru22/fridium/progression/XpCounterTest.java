package io.github.asdru22.fridium.progression;

import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class XpCounterTest {
    @Test
    void xpInFlightIsNotShownYetEvenAcrossALevelUp() {
        var progress = new ProgressViewComponent();
        progress.level = 1;
        progress.xp = 5;
        progress.xpToNext = LevelCurve.xpToNext(1);
        var counter = new XpCounterComponent();
        counter.launched(15);

        var shown = counter.shown(progress);
        assertEquals(0, shown.level());
        assertEquals((LevelCurve.xpToNext(0) - 10) / (float) LevelCurve.xpToNext(0), shown.fraction());

        counter.landed(15);
        assertEquals(1, counter.shown(progress).level());
        assertEquals(15, counter.landed);
    }
}
