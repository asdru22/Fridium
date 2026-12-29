package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.Popup;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.Arrays;

/**
 * The window over the room that tells one hero apart from the others: its name, a {@link RadarGraph} and its
 * description. Its button or a click beside the window removes it.
 */
final class HeroInfoPopup extends Popup {
    private static final int PAD = 8;
    /**
     * Side of the square close button, and its distance from the window's corner, in font pixels.
     */
    private static final int CLOSE_SIZE = 9, CLOSE_MARGIN = 3;
    private static final Color DIMMED = new Color(0, 0, 0, 0.6f);
    private static final HeroRadar RADAR = HeroRadar.of(Arrays.stream(HeroClass.values()).map(Heroes::of).toList());

    HeroInfoPopup(UiSkin skin, HeroClass hero) {
        super(skin, DIMMED, Palette.OUTLINE);
        var close = new PushButton(skin, Txt.ROOM_CLOSE, () -> true, this::remove);
        close.pad(0);
        var description = new Label(Text.heroDescription(hero), skin.plain);
        description.setWrap(true);
        description.setAlignment(Align.center);

        window.pad(CLOSE_MARGIN + 1);
        // As wide as the button on the other side, so the name is in the middle.
        window.add().size(CLOSE_SIZE);
        window.add(new Label(Text.hero(hero), skin.title)).expandX();
        window.add(close).size(CLOSE_SIZE).top().row();
        window.add(new RadarGraph(skin, RADAR, hero)).colspan(3).pad(0, PAD, 0, PAD).row();
        window.add(description).colspan(3).growX().pad(PAD);
    }

    @Override
    protected void clickedBeside() {
        remove();
    }
}
