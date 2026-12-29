package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.GameClient;
import io.github.asdru22.fridium.components.ability.SkillsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.systems.render.hud.CharacterWindow;
import io.github.asdru22.fridium.systems.render.hud.TooltipBox;
import io.github.asdru22.fridium.systems.render.hud.WindowTab;
import io.github.asdru22.fridium.ui.GamePixels;
import io.github.asdru22.fridium.ui.stage.UiSkin;
import io.github.asdru22.fridium.ui.stage.WindowText;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Client side: the character window's skill tree, drawn by a {@link TreeLook}: {@link CellTreeLook} where skills have
 * cells, else {@link DepthTreeLook}. The skill points left show at the top right. Clicking a skill opens its
 * {@link SkillPopup}, whose Confirm button sends {@link Protocol.UnlockSkill}; the server then answers with the new
 * {@link Protocol.SkillState}. A tree larger than the tab is dragged with the mouse or scrolled with the wheel
 * ({@link TreePane}). Sizes are in font pixels.
 */
public final class SkillsTab implements WindowTab {
    /**
     * The skill point icon, a square as tall as a capital letter, and the gap between it and the text after it.
     */
    static final int ICON = PixelFont.HEIGHT, ICON_GAP = 2;

    private final UiSkin skin;
    private final GameClient client;
    private final SkillsComponent skills;
    /**
     * The own hero's stats, which a skill's description names its numbers from.
     */
    private final Supplier<StatsComponent> stats;
    private final TextureRegion icon;
    private final TreeLook look;
    private final Table page;
    /**
     * The window of the skill last picked, or null; on the stage only while it is open.
     */
    private SkillPopup popup;

    /**
     * {@code canvas} is the one {@link GamePixels#onStage}.
     */
    public SkillsTab(GamePixels canvas, UiSkin skin, GameClient client, SkillsComponent skills,
                     Supplier<StatsComponent> stats, TextureRegion icon,
                     Function<SkillNode, Optional<? extends TextureRegion>> skillIcons) {
        this.skin = skin;
        this.client = client;
        this.skills = skills;
        this.stats = stats;
        this.icon = icon;
        look = skills.tree().placed() ? new CellTreeLook(canvas, skills, skillIcons)
            : new DepthTreeLook(canvas, skills);
        var tooltip = new TooltipBox(canvas);
        var tree = new TreeActor(canvas, look, skills.tree(), this::open);
        page = new Table() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                super.draw(batch, parentAlpha);
                if (tree.hovered() == null) return;
                var lines = look.tooltip(tree.hovered());
                if (!lines.isEmpty()) tooltip.draw(lines, look.tooltipOutline(), 0);
            }
        };
        var points = new Table().right();
        points.add(new Image(icon)).size(ICON).spaceRight(ICON_GAP);
        points.add(new WindowText(skin, Palette.GOLD, () -> String.valueOf(skills.points())));
        page.add(points).growX().row();
        var pane = new TreePane(tree);
        page.add(new TreeHeader(look, pane)).growX().row();
        page.add(pane).grow().minSize(0);
    }

    @Override
    public Txt title() {
        return Txt.WINDOW_SKILLS;
    }

    @Override
    public Action key() {
        return Action.SKILLS;
    }

    @Override
    public Actor actor() {
        return page;
    }

    private void open(SkillNode node) {
        back();
        skin.play(Sounds.UI_CLICK);
        popup = new SkillPopup(skin, node, skills, stats, look.notes(node), icon, () -> {
            var request = new Protocol.UnlockSkill();
            request.id = node.id();
            client.send(request);
            skin.play(Sounds.UI_SKILL);
        });
        // Part of the character window, so it stays over it whatever else opens, and leaves with it.
        popup.setFillParent(true);
        page.firstAscendant(CharacterWindow.class).addActor(popup);
        // The press gave it to the tree, which the wheel must not move under the window.
        page.getStage().setScrollFocus(null);
    }

    /**
     * Closes the skill's window, if one is open.
     */
    @Override
    public boolean back() {
        return popup != null && popup.remove();
    }

    @Override
    public void reset() {
        back();
    }
}
