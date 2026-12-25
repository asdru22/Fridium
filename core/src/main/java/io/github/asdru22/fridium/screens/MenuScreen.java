package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.ScreenAdapter;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.Arrays;

/**
 * The first screen of a multiplayer game, under the player's name ({@link NameScreen}, changed from the options): host
 * a game or join one, chosen with up and down and ENTER or the mouse. Hosting first chooses a new or saved
 * game ({@link HostScreen}), joining which game ({@link JoinScreen}); both lead to the {@link RoomScreen}; a third option opens the {@link OptionsScreen}. Shows
 * why the last game ended, if it did, in red.
 */
public final class MenuScreen extends ScreenAdapter {
    private static final Txt[] OPTIONS = {Txt.MENU_HOST_GAME, Txt.MENU_JOIN_GAME, Txt.MENU_OPTIONS};
    /**
     * The option last chosen, kept for the next menu.
     */
    private static int option;

    private final Main main;
    private final MenuPage page;
    private final String message;

    public MenuScreen(Main main, PixelKit kit, String message) {
        this.main = main;
        this.message = message;
        page = new MenuPage(kit);
    }

    @Override
    public void render(float delta) {
        int y = page.begin(Text.get(Txt.MENU_TITLE), 4);
        int line = page.line();
        page.centered(Text.get(Txt.MENU_NAME, main.lastName()), MenuPage.DIM, y);
        y -= line * 2;
        var rows = Arrays.stream(OPTIONS).map(Text::get).toList();
        page.ui().begin();
        var choice = page.list(rows, y, option);
        page.ui().end();
        option = choice.selected();
        y -= line * rows.size();
        y -= line / 2;
        page.centered(Text.get(Txt.MENU_HINT), MenuPage.DIM, y);
        if (message != null) page.centered(message, MenuPage.ERROR, y - line * 2);
        page.end();
        // Last, as every option disposes this screen.
        if (choice.picked()) start();
    }

    private void start() {
        if (OPTIONS[option] == Txt.MENU_OPTIONS) main.options();
        else if (option == 0) main.chooseGame(main.lastName());
        else main.findGames(main.lastName());
    }
}
