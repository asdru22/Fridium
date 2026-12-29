package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.looks.CharacterSprites;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.HeroPortrait;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.List;
import java.util.function.Consumer;

/**
 * A row of cards, one per {@link HeroClass}, for the room: the hero's idle animation, an info button, its name, its
 * {@link BaseStatLines} and who plays it. Everything comes from the hero's definition, so a new hero gets a card without
 * changes here.
 */
final class HeroCards extends Table {
    /**
     * Who plays the heroes, asked every frame.
     */
    interface Players {
        /**
         * The name of who plays {@code hero}, null for no one.
         */
        String owner(HeroClass hero);

        /**
         * The hero of the player looking, or null.
         */
        HeroClass mine();
    }

    private static final HeroClass[] HEROES = HeroClass.values();
    /**
     * Between cards and from the window's sides, and widest a card grows, in font pixels.
     */
    private static final int GAP = 4, WIDTH = 80;
    /**
     * Side of the square info button, in font pixels.
     */
    private static final int INFO_SIZE = 9;

    private final UiSkin skin;
    private final Players players;

    /**
     * {@code picked} gets the hero whose card was clicked, {@code asked} the one whose info button was, while events are
     * handed out.
     */
    HeroCards(UiSkin skin, CharacterSprites characters, Players players, Consumer<HeroClass> picked,
              Consumer<HeroClass> asked) {
        this.skin = skin;
        this.players = players;
        pad(0, GAP, 0, GAP);
        defaults().space(GAP).uniformX().fill().prefWidth(WIDTH).minWidth(0);
        for (int i = 0; i < HEROES.length; i++) add(new Card(i + 1, HEROES[i], characters, picked, asked));
    }

    /**
     * The heroes, in the order of their cards and number keys.
     */
    static HeroClass[] heroes() {
        return HEROES;
    }

    private final class Card extends Table {
        private final HeroClass hero;
        private final Portraits portrait;
        private final Label status = new Label(null, skin.plain);
        private final PushButton info;
        private final ClickListener click;
        /**
         * What the card is drawn with now, null before the first time.
         */
        private Color border;

        Card(int number, HeroClass hero, CharacterSprites characters, Consumer<HeroClass> picked,
             Consumer<HeroClass> asked) {
            this.hero = hero;
            var def = Heroes.of(hero);
            portrait = new Portraits(List.of(new HeroPortrait(characters, def)));
            info = new PushButton(skin, Txt.ROOM_INFO, () -> true, () -> asked.accept(hero));
            info.pad(0);
            // Else the press would pick the card under it too.
            info.addListener(new InputListener() {
                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    event.stop();
                    return false;
                }
            });
            click = new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    skin.play(Sounds.UI_CLICK);
                    picked.accept(hero);
                }
            };
            click.setTapSquareSize(0);
            addListener(click);
            setTouchable(Touchable.enabled);
            status.setAlignment(Align.center);
            status.setEllipsis(true);

            var corner = new Table().top().right();
            corner.add(info).size(INFO_SIZE);
            var title = new Table();
            title.add(new Label(String.valueOf(number), skin.dim));
            title.add(new Label(Text.hero(hero), skin.title)).expandX();
            look();
            pad(GAP);
            defaults().growX();
            add(title).row();
            add(new Stack(portrait, corner)).row();
            // The width is the card's to give: the lines shrink to it.
            add(new BaseStatLines(skin, def)).minWidth(0).padTop(GAP).grow().row();
            add(status).minWidth(0);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            look();
        }

        /**
         * Shows who plays the hero now.
         */
        private void look() {
            var owner = players.owner(hero);
            boolean mine = hero == players.mine(), hovered = click.isOver() && !info.isOver();
            border(hovered ? Color.WHITE : mine ? Palette.READY : owner != null ? Palette.LOCKED : Palette.OUTLINE);
            portrait.setColor(owner != null && !mine ? Palette.LOCKED : Color.WHITE);
            status.setText(mine ? Text.get(Txt.ROOM_YOU) : owner != null ? owner : Text.get(Txt.ROOM_FREE));
            status.setColor(mine ? Palette.READY : owner != null ? Palette.DENIED : Palette.DIM);
        }

        private void border(Color color) {
            // A new background has the card laid out again.
            if (color == border) return;
            border = color;
            setBackground(skin.box(color, Palette.PANEL));
        }
    }
}
