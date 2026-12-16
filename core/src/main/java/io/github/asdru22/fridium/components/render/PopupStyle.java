package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.ui.Numbers;

/**
 * What a popup counts, and so its text and colour.
 */
public enum PopupStyle {
    /**
     * Damage dealt: white, or orange with "!" after a crit; red on the player so it never reads as damage dealt.
     */
    DAMAGE {
        @Override
        public PopupStyle after(Hit hit) {
            return hit.dodged() ? DODGE : this;
        }

        @Override
        public String text(long shown, boolean crit) {
            return Numbers.compact(shown) + (crit ? "!" : "");
        }

        @Override
        public Color fill(boolean crit, boolean onPlayer) {
            if (onPlayer) return Palette.POPUP_PLAYER_HURT;
            return crit ? Palette.POPUP_CRIT : Palette.POPUP_DAMAGE;
        }
    },
    /**
     * A dodge shows as text and wins over numbers merged into the same popup.
     */
    DODGE {
        @Override
        public String text(long shown, boolean crit) {
            return "DODGE!";
        }

        @Override
        public Color fill(boolean crit, boolean onPlayer) {
            return Palette.POPUP_DODGE;
        }
    },
    /**
     * Health given back, shown with a "+".
     */
    HEAL {
        @Override
        public String text(long shown, boolean crit) {
            return Numbers.compact(Math.max(1, shown)); // a sliver of health never reads "+0"
        }

        @Override
        public Color fill(boolean crit, boolean onPlayer) {
            return Palette.HEAL;
        }
    };

    /**
     * The style once {@code hit} is merged in.
     */
    public PopupStyle after(Hit hit) {
        return this;
    }

    public abstract String text(long shown, boolean crit);

    public abstract Color fill(boolean crit, boolean onPlayer);
}
