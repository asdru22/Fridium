package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.render.BarTextLook;
import io.github.asdru22.fridium.strings.Txt;

import java.util.List;

/**
 * Where the health and mana numbers show while the mouse is over their bar, as the player chose.
 */
public enum BarTextStyle {
    IN_BAR(Txt.OPTIONS_TEXT_IN_BAR, (text, area, tooltips, inBar) -> {
        if (tooltips.hovers(area)) inBar.accept(text);
    }),
    TOOLTIP(Txt.OPTIONS_TEXT_TOOLTIP, (text, area, tooltips, inBar) -> tooltips.offer(area, List.of(text))),
    NONE(Txt.OPTIONS_TEXT_NONE, (text, area, tooltips, inBar) -> {
    });

    private final Txt title;
    private final BarTextLook look;

    BarTextStyle(Txt title, BarTextLook look) {
        this.title = title;
        this.look = look;
    }

    /**
     * Its name on the options screen.
     */
    public Txt title() {
        return title;
    }

    public BarTextLook look() {
        return look;
    }
}
