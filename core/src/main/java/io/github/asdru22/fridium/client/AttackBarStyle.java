package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.render.AttackBarLook;
import io.github.asdru22.fridium.render.Hidden;
import io.github.asdru22.fridium.render.OnCursor;
import io.github.asdru22.fridium.render.UnderHero;
import io.github.asdru22.fridium.strings.Txt;

/**
 * Where the attack cooldown bar is drawn, as the player chose.
 */
public enum AttackBarStyle {
    ON_CURSOR(Txt.OPTIONS_BAR_ON_CURSOR, new OnCursor()),
    UNDER_HERO(Txt.OPTIONS_BAR_UNDER_HERO, new UnderHero()),
    HIDDEN(Txt.OPTIONS_BAR_HIDDEN, new Hidden());

    private final Txt title;
    private final AttackBarLook look;

    AttackBarStyle(Txt title, AttackBarLook look) {
        this.title = title;
        this.look = look;
    }

    /**
     * Its name on the options screen.
     */
    public Txt title() {
        return title;
    }

    public AttackBarLook look() {
        return look;
    }
}
