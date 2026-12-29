package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A button that does something when the mouse is let go over it, while {@code enabled} says it can, once the frame is
 * drawn ({@link UiStage#later}).
 */
public final class PushButton extends TextButton {
    private final Supplier<Txt> label;
    private final BooleanSupplier enabled;

    public PushButton(UiSkin skin, Txt label, BooleanSupplier enabled, Runnable action) {
        this(skin, () -> label, enabled, action);
    }

    /**
     * One whose {@code label} is asked every frame.
     */
    public PushButton(UiSkin skin, Supplier<Txt> label, BooleanSupplier enabled, Runnable action) {
        super(Text.get(label.get()), skin.button);
        this.label = label;
        this.enabled = enabled;
        // Else a press that slides off by a few pixels still counts.
        getClickListener().setTapSquareSize(0);
        addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                skin.play(Sounds.UI_CLICK);
                UiStage.later(actor, action);
            }
        });
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        setText(Text.get(label.get()));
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
