package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.List;

/**
 * The first screen of a multiplayer game, under the player's name ({@link NameScreen}, changed from the options): host
 * a game or join one, chosen with up and down and ENTER or the mouse. Hosting first chooses a new or saved
 * game ({@link HostScreen}), joining which game ({@link JoinScreen}); both lead to the {@link RoomScreen}; a third option opens the
 * {@link OptionsScreen}, the last quits, as a game that fills the screen has no other button for it. Shows why the last
 * game ended, if it did, in red.
 */
public final class MenuScreen extends MenuStage {
    private record Option(Txt label, Runnable pick) {
    }

    /**
     * The option last chosen, kept for the next menu.
     */
    private static int last;

    /**
     * The menu of the player called {@code name}, showing {@code message} if not null.
     */
    public MenuScreen(Navigator navigator, UiSkin skin, String name, String message) {
        super(skin, Txt.MENU_TITLE);
        var options = List.of(
            new Option(Txt.MENU_HOST_GAME, () -> navigator.chooseGame(name)),
            new Option(Txt.MENU_JOIN_GAME, () -> navigator.findGames(name)),
            new Option(Txt.MENU_OPTIONS, navigator::options),
            new Option(Txt.MENU_QUIT, Gdx.app::exit));
        var page = page(Txt.MENU_HINT);
        page.add(text(Text.get(Txt.MENU_NAME, name), skin.dim)).growX().row();
        page.add(list(options.stream().map(option -> Text.get(option.label)).toList(), last, row -> {
            last = row;
            options.get(row).pick.run();
        }));
        message(() -> message);
    }
}
