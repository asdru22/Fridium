package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.Popup;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.List;
import java.util.function.Supplier;

/**
 * Client side: the window of a {@link DoorWindowSystem}, which decides what it shows: the players the door waits for, each
 * with a button to leave their hero behind, or the question whether to. Sizes are in font pixels.
 */
public final class DoorWindow extends Popup {
    private static final int PAD = 6, WIDTH = 214, BUTTON_WIDTH = 80, BUTTON_HEIGHT = 14, GAP = 2;

    /**
     * What the window was last filled from.
     */
    private record Shown(List<String> waiting, String leaving) {
    }

    private final UiSkin skin;
    private final DoorWindowSystem door;
    private Shown shown;

    public DoorWindow(UiSkin skin, DoorWindowSystem door) {
        super(skin, Color.CLEAR, Palette.OUTLINE);
        this.skin = skin;
        this.door = door;
        window.pad(PAD + 1);
        window.defaults().space(GAP);
    }

    @Override
    public void act(float delta) {
        var now = new Shown(List.copyOf(door.waiting()), door.leaving());
        if (!now.equals(shown)) {
            shown = now;
            window.clearChildren();
            if (now.leaving == null) list(now.waiting);
            else confirm(now.leaving);
        }
        super.act(delta);
    }

    private void list(List<String> waiting) {
        window.add(text(Palette.GOLD, () -> Text.get(Txt.DOOR_TITLE), Align.left)).width(WIDTH).row();
        var rows = new Table();
        rows.defaults().space(GAP);
        for (int i = 0; i < waiting.size(); i++) {
            int index = i;
            rows.add(text(Color.WHITE, () -> waiting.get(index), Align.left)).growX();
            button(rows, Txt.DOOR_LEAVE_BEHIND, () -> door.ask(index));
            rows.row();
        }
        window.add(rows).growX().row();
        var buttons = new Table();
        button(buttons, Txt.DOOR_CLOSE, door::close);
        window.add(buttons).spaceTop(PAD);
    }

    private void confirm(String name) {
        window.add(text(Color.WHITE, () -> Text.get(Txt.DOOR_LEAVE_CONFIRM, name), Align.center)).width(WIDTH).row();
        window.add(text(Palette.GOLD, () -> Text.get(Txt.DOOR_LEAVE_WARNING), Align.center)).growX().row();
        var buttons = new Table();
        buttons.defaults().space(GAP);
        button(buttons, Txt.DOOR_LEAVE_BEHIND, door::confirm);
        button(buttons, Txt.HOST_CANCEL, door::back);
        window.add(buttons).spaceTop(PAD);
    }

    /**
     * A text that goes on in lines under it when it is too wide.
     */
    private WindowText text(Color color, Supplier<String> words, int align) {
        var text = new WindowText(skin, color, words);
        text.setWrap(true);
        text.setAlignment(align);
        return text;
    }

    private void button(Table row, Txt label, Runnable action) {
        row.add(new PushButton(skin, label, () -> true, action)).size(BUTTON_WIDTH, BUTTON_HEIGHT);
    }
}
