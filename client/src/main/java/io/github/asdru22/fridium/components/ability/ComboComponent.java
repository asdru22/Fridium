package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side, on the own hero only: the mouse combo being typed and the HUD's message about the last one.
 * {@link io.github.asdru22.fridium.systems.input.ClientInputSystem} fills {@link #combo},
 * {@link io.github.asdru22.fridium.systems.net.NetSyncSystem} sets the message from the server's cast result, and
 * {@link io.github.asdru22.fridium.systems.render.hud.PlayerHudSystem} draws both. Which combo casts what is the
 * server's {@link AbilitiesComponent}.
 */
public final class ComboComponent implements Component {
    /**
     * Seconds the HUD shows the result of a combo: the ability cast, or that mana was short.
     */
    public static final float MESSAGE_SHOWN = 1.2f;
    /**
     * Clicks of the combo in progress, such as {@code "LR"}; empty when none is.
     */
    public final StringBuilder combo = new StringBuilder();
    /**
     * Seconds since the last click of the combo in progress.
     */
    public float idle;
    /**
     * Counts casts refused, so the HUD can react to each one.
     */
    public int denials;
    /**
     * Text the HUD shows about the last combo, such as "Arrow Rain Cast"; null before the first.
     */
    public String message;
    /**
     * Whether {@link #message} reports a failure, such as a cast refused for lack of mana.
     */
    public boolean messageFailed;
    /**
     * Seconds the HUD keeps showing {@link #message}.
     */
    public float messageShown;

    /**
     * Shows {@code text} on the HUD for {@link #MESSAGE_SHOWN} seconds.
     */
    public void show(String text, boolean failed) {
        message = text;
        messageFailed = failed;
        messageShown = MESSAGE_SHOWN;
    }
}
