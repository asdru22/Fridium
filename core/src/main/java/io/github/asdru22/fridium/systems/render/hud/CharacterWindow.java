package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;

/**
 * Client side: the character window, over most of the screen: a {@link TabStrip} and a close button over the page of the
 * {@link CharacterWindowSystem}'s tab. It fills the stage and takes all of the mouse. Sizes are in font pixels.
 */
public final class CharacterWindow extends Table {
    /**
     * From the screen's edge to the window, and from the window's edge to what is in it, borders not counted.
     */
    private static final int MARGIN = 4, PAD = 6;
    /**
     * Height of the tabs and side of the close button, and what lies between them and the line under them.
     */
    private static final int BAR = 15, RULE_GAP = 2;

    private final CharacterWindowSystem window;
    /**
     * Holds the page of the tab shown.
     */
    private final Cell<Actor> page;

    public CharacterWindow(UiSkin skin, CharacterWindowSystem window) {
        this.window = window;
        var bar = new Table();
        bar.add(new TabStrip(skin, window)).grow();
        var close = new PushButton(skin, Txt.WINDOW_CLOSE, () -> true, window::close);
        close.pad(0);
        bar.add(close).size(BAR);

        var frame = new Table();
        frame.setBackground(skin.box(Palette.OUTLINE, Palette.PANEL));
        frame.pad(1);
        frame.add(bar).growX().height(BAR).pad(PAD - 1, PAD - 1, RULE_GAP, PAD - 1).row();
        frame.add(new Image(skin.fill(Palette.OUTLINE))).growX().height(1).row();
        page = frame.add((Actor) null).grow().minSize(0).pad(RULE_GAP, PAD, PAD, PAD);

        pad(MARGIN - 1);
        add(frame).grow();
        setTouchable(Touchable.enabled);
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                var tab = window.current();
                if (!event.getTarget().isDescendantOf(tab.actor())) tab.clickedBeside();
            }
        });
    }

    @Override
    public void act(float delta) {
        page.setActor(window.current().actor());
        super.act(delta);
    }
}
