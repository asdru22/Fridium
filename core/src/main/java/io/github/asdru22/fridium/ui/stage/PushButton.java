package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.function.BooleanSupplier;

/**
 * A button that does something when the mouse is let go over it, while {@code enabled} says it can.
 */
public final class PushButton extends TextButton {
    private final BooleanSupplier enabled;

    /**
     * {@code action} runs while events are handed out: see {@link UiStage#later}.
     */
    public PushButton(UiSkin skin, Txt label, BooleanSupplier enabled, Runnable action) {
        super(Text.get(label), skin.button);
        this.enabled = enabled;
        // Else a press that slides off by a few pixels still counts.
        getClickListener().setTapSquareSize(0);
        addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
    }

    @Override
    public boolean isDisabled() {
        // Asked by the super constructor too, before there is anything to ask.
        return enabled != null && !enabled.getAsBoolean();
    }

    @Override
    protected Label newLabel(String text, LabelStyle style) {
        return new ShadowLabel(text, style);
    }
}
