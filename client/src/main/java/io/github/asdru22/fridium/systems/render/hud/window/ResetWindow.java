package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.NpcWindowSystem;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.Popup;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.function.Supplier;

/**
 * Client side: the window of a Druid: what it does, the skill points that come back, and a button that resets the skill
 * tree once pressed twice, as {@link ResetChoice} says. Sizes are in font pixels.
 */
public final class ResetWindow extends Popup {
    private static final int PAD = 6, WIDTH = 170, GAP = 2;
    private static final int BUTTON_WIDTH = 60, BUTTON_HEIGHT = 14;

    private final UiSkin skin;
    private final ResetChoice choice;

    public ResetWindow(UiSkin skin, NpcWindowSystem npcs, ResetChoice choice) {
        super(skin, Color.CLEAR, Palette.OUTLINE);
        this.skin = skin;
        this.choice = choice;
        window.pad(PAD + 1);
        window.add(text(() -> Palette.GOLD, () -> npcs.npc() == null ? null : Text.npc(npcs.npc()))).width(WIDTH).row();
        window.add(text(() -> Color.WHITE, () -> Text.get(Txt.RESET_TEXT))).growX().padTop(PAD).row();
        window.add(text(this::noteColor, this::note)).growX().padTop(PAD).row();
        var buttons = new Table();
        buttons.defaults().size(BUTTON_WIDTH, BUTTON_HEIGHT).space(GAP);
        buttons.add(new PushButton(skin, () -> choice.sure() ? Txt.SKILLS_CONFIRM : Txt.RESET_DO, choice::canPress,
            choice::press));
        buttons.add(new PushButton(skin, Txt.TRADE_CLOSE, () -> true, npcs::close));
        window.add(buttons).padTop(PAD);
    }

    /**
     * The points that come back, a question once the button was pressed, or why it cannot be.
     */
    private String note() {
        int points = choice.points();
        if (points == 0) return Text.get(Txt.RESET_NONE);
        if (choice.sure()) return Text.get(Txt.RESET_SURE);
        return Text.get(points == 1 ? Txt.RESET_POINTS_ONE : Txt.RESET_POINTS, points);
    }

    private Color noteColor() {
        if (choice.points() == 0) return Palette.LOCKED;
        return choice.sure() ? Palette.DENIED : Palette.GOLD;
    }

    /**
     * A centred text that goes on in lines under it when it is too wide.
     */
    private WindowText text(Supplier<Color> color, Supplier<String> words) {
        var text = new WindowText(skin, color, words);
        text.setWrap(true);
        text.setAlignment(Align.center);
        return text;
    }
}
