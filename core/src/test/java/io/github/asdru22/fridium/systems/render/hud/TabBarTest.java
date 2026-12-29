package io.github.asdru22.fridium.systems.render.hud;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TabBarTest {
    private static final List<String> TITLES = List.of("Inventario", "Statistiche", "Livello");

    /**
     * Every letter 5 pixels wide.
     */
    private static TabBar fit(int room) {
        return TabBar.fit(TITLES, title -> title.length() * 5, room);
    }

    @Test
    void titlesWithRoomStayAsTheyAre() {
        // 28 letters, 3 titles padded twice by 4, 2 gaps of 3.
        assertEquals(new TabBar(TITLES, 4), fit(170));
    }

    @Test
    void paddingGoesFirst() {
        assertEquals(new TabBar(TITLES, 3), fit(169));
        assertEquals(new TabBar(TITLES, 2), fit(158));
    }

    @Test
    void thenTheWidestTitleIsCut() {
        assertEquals(List.of("Inventario", "Statistic.", "Livello"), fit(157).titles());
        assertEquals(List.of("I.", "S.", "L."), fit(0).titles(), "as short as it gets");
    }
}
