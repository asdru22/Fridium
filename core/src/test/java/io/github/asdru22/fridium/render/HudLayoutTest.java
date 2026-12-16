package io.github.asdru22.fridium.render;

import io.github.asdru22.fridium.items.EquipSlot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudLayoutTest {
    @Test
    void effectsFillFromTheBarsOutwardThenUp() {
        var layout = new HudLayout(240);
        var first = layout.effect(0);
        assertTrue(first.x() + first.w() <= layout.health().x());
        assertEquals(layout.health().y(), first.y());
        assertEquals(first.x() - HudLayout.SLOT, layout.effect(1).x());
        assertEquals(first.x(), layout.effect(HudLayout.ROW).x());
        assertEquals(first.y() + HudLayout.SLOT, layout.effect(HudLayout.ROW).y());
    }

    @Test
    void partsStayInsideTheWindowAndApart() {
        for (int width : new int[]{208, 240, 400}) {
            var layout = new HudLayout(width);
            assertTrue(layout.effect(HudLayout.ROW - 1).x() >= 0);
            assertTrue(layout.health().x() + layout.health().w() < layout.mana().x());
            assertEquals(layout.mana().x() + layout.mana().w(), layout.xp().x() + layout.xp().w());
            var lastArtefact = layout.artefact(EquipSlot.ARTEFACTS.size() - 1);
            assertTrue(lastArtefact.x() + lastArtefact.w() <= width);
            assertEquals(layout.artefact(0).x() + HudLayout.SLOT + HudLayout.ARTEFACT_GAP, layout.artefact(1).x());
        }
    }
}
