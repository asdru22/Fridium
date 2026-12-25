package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.Descriptions;
import io.github.asdru22.fridium.ui.stage.Popup;
import io.github.asdru22.fridium.ui.stage.PushButton;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.List;
import java.util.function.Supplier;

/**
 * Client side: the window of one skill, with its description and cost, what buying it locks, or why it is shut, and a
 * button to buy it. Either button or a click beside the window removes it. Sizes are in font pixels.
 */
final class SkillPopup extends Popup {
    private static final int WIDTH = 158, PAD = 6, BUTTON_HEIGHT = 14, GAP = 4;
    private static final Color DIM = new Color(0, 0, 0, 0.55f);

    private final UiSkin skin;

    /**
     * Tells of {@code node}, whose description names numbers from {@code stats}. {@code notes} are the lines of
     * {@link TreeLook#notes}, {@code icon} that of skill points, and {@code buy} buys it.
     */
    SkillPopup(UiSkin skin, SkillNode node, SkillsComponent skills, Supplier<StatsComponent> stats, List<String> notes,
               TextureRegion icon, Runnable buy) {
        super(skin, DIM, Palette.GOLD);
        this.skin = skin;
        window.pad(PAD + 1);
        window.defaults().growX();

        var title = new Table();
        title.add(new WindowText(skin, Palette.GOLD, () -> Text.skill(node))).left().expandX();
        // An ability's clicks, on the opposite side of the title.
        node.clicks().ifPresent(clicks -> title.add(new WindowText(skin, Palette.GOLD, () -> clicks)));
        window.add(title).width(WIDTH).spaceBottom(GAP).row();
        window.add(text(() -> Color.WHITE, () -> Descriptions.of(node.description(), stats.get()))).spaceBottom(GAP).row();

        var cost = new Table().left();
        cost.add(new Image(icon)).size(SkillsTab.ICON).spaceRight(SkillsTab.ICON_GAP);
        cost.add(new WindowText(skin, Color.WHITE,
            () -> Text.get(node.cost() == 1 ? Txt.SKILLS_COST_ONE : Txt.SKILLS_COST, node.cost())));
        window.add(cost).row();
        for (var note : notes) window.add(text(() -> Palette.DENIED, () -> note)).row();
        // Why it cannot be unlocked, or that it is; may be blank, but keeps its line.
        window.add(text(() -> skills.has(node) ? Palette.GOLD : Palette.DENIED,
                () -> skills.has(node) ? Text.get(Txt.SKILLS_UNLOCKED) : skills.shut(node).map(ShutText::of).orElse("")))
            .minHeight(PixelFont.LINE).spaceBottom(GAP).row();

        var buttons = new Table();
        buttons.defaults().growX().uniformX().height(BUTTON_HEIGHT).space(PAD);
        buttons.add(new PushButton(skin, Txt.SKILLS_CONFIRM, () -> skills.canUnlock(node), () -> {
            buy.run();
            remove();
        }));
        buttons.add(new PushButton(skin, Txt.SKILLS_CANCEL, () -> true, this::remove));
        window.add(buttons);
    }

    /**
     * A text that goes on in lines under it when it is too wide.
     */
    private WindowText text(Supplier<Color> color, Supplier<String> words) {
        var text = new WindowText(skin, color, words);
        text.setWrap(true);
        return text;
    }

    @Override
    protected void clickedBeside() {
        remove();
    }
}
