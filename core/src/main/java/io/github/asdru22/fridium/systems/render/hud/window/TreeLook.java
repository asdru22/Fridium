package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.systems.render.hud.ItemTooltip;

import java.util.List;

/**
 * Client side: how the {@link SkillsTab} lays out and draws one kind of tree. The tab pans, clips and picks; the look
 * says where each skill goes and draws it. Places within the tree are in game pixels from its top-left corner, x right
 * and y <b>down</b>; drawing methods get that corner's place on screen, {@code left} and {@code top}, where y is up.
 */
interface TreeLook {
    /**
     * Sizes the tree for this frame, as its texts change with the language. Call before anything else.
     */
    void measure();

    int width();

    int height();

    /**
     * Game pixels of the strip above the tree that scrolls only sideways; 0 for none.
     */
    default int headerHeight() {
        return 0;
    }

    /**
     * Left edge of the skill within the tree.
     */
    int x(SkillNode node);

    /**
     * Top edge of the skill within the tree.
     */
    int y(SkillNode node);

    /**
     * The side of the square the skill is picked by.
     */
    int size(SkillNode node);

    /**
     * Everything behind the skills.
     */
    void drawBehind(int left, int top);

    /**
     * The skill with its bottom-left corner at {@code x}, {@code y} on screen.
     */
    void drawNode(SkillNode node, int x, int y, boolean hover);

    /**
     * The strip whose top is at {@code top}.
     */
    default void drawHeader(int left, int top) {
    }

    /**
     * What shows beside the mouse over {@code node}; empty for nothing.
     */
    List<ItemTooltip.Line> tooltip(SkillNode node);

    Color tooltipOutline();

    /**
     * Lines a skill's window shows before it is bought, such as what buying it locks.
     */
    default List<String> notes(SkillNode node) {
        return List.of();
    }
}
