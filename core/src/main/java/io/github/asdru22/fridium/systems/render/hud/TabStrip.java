package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.systems.render.hud.window.WindowTab;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.ShadowLabel;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: the titles of a {@link CharacterWindowSystem}'s tabs side by side, written as {@link TabBar} fits them in
 * its width; a click shows a tab.
 */
final class TabStrip extends WidgetGroup {
    private final PixelFont font;
    private final CharacterWindowSystem window;
    private final List<Tab> tabs = new ArrayList<>();
    /**
     * The whole titles last laid out, which change with the language.
     */
    private List<String> titles = List.of();

    TabStrip(UiSkin skin, CharacterWindowSystem window) {
        font = skin.kit().font();
        this.window = window;
        for (var tab : window.tabs()) {
            var button = new Tab(skin, tab);
            tabs.add(button);
            addActor(button);
        }
        setTransform(false);
    }

    @Override
    public void act(float delta) {
        var now = window.tabs().stream().map(tab -> Text.get(tab.title())).toList();
        if (!now.equals(titles)) {
            titles = now;
            invalidate();
        }
        super.act(delta);
    }

    @Override
    public void layout() {
        // TabBar counts without the borders: one pixel at either end, and two of each gap.
        var bar = TabBar.fit(titles, font::width, (int) getWidth() - 2);
        int x = 0;
        for (int i = 0; i < titles.size(); i++) {
            var title = bar.titles().get(i);
            var tab = tabs.get(i);
            int width = font.width(title) + 2 * bar.pad() + 2;
            tab.setText(title);
            tab.setBounds(x, 0, width, getHeight());
            x += width + TabBar.GAP - 2;
        }
    }

    private final class Tab extends TextButton {
        private final WindowTab tab;

        Tab(UiSkin skin, WindowTab tab) {
            super("", skin.tab);
            this.tab = tab;
            pad(0);
            // Else a press that slides off by a few pixels still counts.
            getClickListener().setTapSquareSize(0);
            addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    window.show(tab);
                }
            });
        }

        /**
         * Whether it is the tab shown, whatever was clicked.
         */
        @Override
        public boolean isChecked() {
            // Asked by the super constructor too, before there is anything to ask.
            return tab != null && window.current() == tab;
        }

        @Override
        protected Label newLabel(String text, LabelStyle style) {
            return new ShadowLabel(text, style);
        }
    }
}
