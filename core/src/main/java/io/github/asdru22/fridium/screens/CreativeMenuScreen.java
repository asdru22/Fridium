package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.ChoiceList;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.ArrayList;
import java.util.List;

/**
 * The menu of creative mode: a list of "new map" and one row per map to edit, from the built-in test room and those
 * saved in {@link MapFiles#FOLDER}, the lobby among them, picked with up and down and ENTER or the mouse. 1 also builds
 * a new map and 2 edits the last one highlighted. Shows why the editor closed, if it did for a reason, in red.
 */
public final class CreativeMenuScreen extends MenuStage {
    /**
     * The map last highlighted, kept for the next menu.
     */
    private static String chosen = MapFiles.LOBBY;

    private final List<String> maps = MapFiles.names();
    /**
     * Row 0 is the new map, the maps follow.
     */
    private final ChoiceList list;

    public CreativeMenuScreen(Main main, UiSkin skin, String message) {
        super(skin, Txt.CREATIVE_TITLE);
        var rows = new ArrayList<String>();
        rows.add(Text.get(Txt.CREATIVE_NEW_MAP));
        rows.addAll(maps);
        list = list(rows, maps.indexOf(chosen) + 1, row -> {
            if (row > 0) chosen = maps.get(row - 1);
            main.create(row == 0 ? null : chosen);
        });
        page(Txt.CREATIVE_HINT).add(list);
        key(Keys.NUM_1, () -> main.create(null));
        key(Keys.NUM_2, () -> main.create(chosen));
        message(() -> message);
    }

    @Override
    protected void update() {
        if (list.selected() > 0) chosen = maps.get(list.selected() - 1);
    }
}
