package io.github.asdru22.fridium.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BossBarLayoutTest {
    @Test
    void itIsCenteredAtTheTopAndNoWiderThanItNeeds() {
        for (int width : new int[]{120, 240, 320, 641}) {
            var layout = new BossBarLayout(width, 180);
            var bar = layout.bar(0);
            assertEquals(width / 2.0, bar.x() + bar.w() / 2.0, 1);
            assertTrue(bar.x() >= 0 && bar.w() <= 160);
            assertTrue(layout.name(0) < 180);
        }
    }

    @Test
    void nameBarAndEffectsOfEveryBossAreApart() {
        var layout = new BossBarLayout(320, 180);
        int above = 180;
        for (int i = 0; i < 3; i++) {
            var bar = layout.bar(i);
            var first = layout.effect(i, 0, 3);
            var last = layout.effect(i, 2, 3);
            assertTrue(layout.name(i) < above);
            assertTrue(bar.y() + bar.h() < layout.name(i));
            assertTrue(first.y() + first.h() < bar.y());
            assertEquals(320, first.x() + last.x() + last.w(), 1, "effects are centered");
            above = first.y();
        }
    }
}
