package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.asdru22.fridium.content.skills.SkillNode;
import io.github.asdru22.fridium.content.skills.SkillTree;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.function.Consumer;

/**
 * Client side: a whole skill tree as its {@link TreeLook} draws it, in the middle of the actor where that is larger. A
 * click on a skill picks it; one that a {@link TreePane} takes for a drag does not. Sizes are in font pixels.
 */
final class TreeActor extends Widget {
    private final GamePixels canvas;
    private final TreeLook look;
    private final SkillTree tree;
    private final Vector2 mouse = new Vector2();
    private final ClickListener click;
    /**
     * The tree's size when last measured, which changes with the language.
     */
    private int width, height;
    /**
     * The skill under the mouse as last drawn, and the one the mouse button went down on; null for none.
     */
    private SkillNode hovered, pressed;

    TreeActor(GamePixels canvas, TreeLook look, SkillTree tree, Consumer<SkillNode> picked) {
        this.canvas = canvas;
        this.look = look;
        this.tree = tree;
        click = new ClickListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (!super.touchDown(event, x, y, pointer, button)) return false;
                pressed = nodeAt(x, y);
                return true;
            }

            @Override
            public void clicked(InputEvent event, float x, float y) {
                if (pressed != null && pressed == nodeAt(x, y)) picked.accept(pressed);
            }
        };
        addListener(click);
        measure();
    }

    private void measure() {
        look.measure();
        if (width == look.width() && height == look.height()) return;
        width = look.width();
        height = look.height();
        invalidateHierarchy();
    }

    /**
     * The skill under the mouse as last drawn, or null.
     */
    SkillNode hovered() {
        return hovered;
    }

    /**
     * From the actor's left edge to the tree's, and from its bottom to the tree's top.
     */
    int left() {
        return (int) (getWidth() - width) / 2;
    }

    private int top() {
        return (int) (getHeight() + height) / 2;
    }

    /**
     * The skill at {@code x}, {@code y} in the actor, or null.
     */
    private SkillNode nodeAt(float x, float y) {
        float treeX = x - left(), treeY = top() - y;
        for (var node : tree.nodes()) {
            int size = look.size(node);
            float inX = treeX - look.x(node), inY = treeY - look.y(node);
            if (inX >= 0 && inX < size && inY > 0 && inY <= size) return node;
        }
        return null;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        measure();
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        stageToLocalCoordinates(mouse.set(canvas.mouseX(), canvas.mouseY()));
        hovered = click.isOver() ? nodeAt(mouse.x, mouse.y) : null;
        int left = (int) getX() + left(), top = (int) getY() + top();
        // What is behind first, so skills cover the ends of its lines.
        look.drawBehind(left, top);
        for (var node : tree.nodes())
            look.drawNode(node, left + look.x(node), top - look.y(node) - look.size(node), node == hovered);
    }

    @Override
    public float getPrefWidth() {
        return width;
    }

    @Override
    public float getPrefHeight() {
        return height;
    }
}
