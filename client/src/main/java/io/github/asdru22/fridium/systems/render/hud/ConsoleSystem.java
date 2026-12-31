package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.utils.UIUtils;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.CommandLine;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.command.Syntaxes;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.GamePixels;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Client side: the command console at the top of the window. {@link Action#CONSOLE}, or typing a slash on any keyboard
 * layout, opens the {@link CommandLine}, with what its last word can be, or how the command is written, under it; up
 * and down highlight one of those words, or bring earlier lines back, Tab writes it and then the next ones (with Shift
 * the ones before), ENTER sends, Escape closes. The server's answers show below, for
 * {@link #LINGER} seconds once closed. Sizes are in game pixels. {@link #typing} must hear input events. Add it after
 * the windows.
 */
public final class ConsoleSystem implements GameSystem {
    private static final int PAD = 4, MAX_OPTIONS = 8, MAX_REPLIES = 6;
    /**
     * Height of a line's panel, and from its bottom to the text's baseline, room for a descender and its shadow.
     */
    private static final int ROW = PixelFont.LINE + 1, BASELINE = 3;
    private static final float LINGER = 6;
    /**
     * Seconds the cursor after the text stays on, then off.
     */
    private static final float BLINK = 0.5f;

    private final GamePixels canvas;
    private final Controls controls;
    private final CommandLine line;
    /**
     * Whether the console may not open: commands are off, or something else over the game has the keys.
     */
    private final BooleanSupplier covered;
    private final Consumer<String> send;
    /**
     * Newest first.
     */
    private final List<Reply> replies = new ArrayList<>();
    /**
     * Whether a slash was typed since the last frame while closed.
     */
    private boolean slash;
    /**
     * The first option in sight, when there are more than {@link #MAX_OPTIONS}.
     */
    private int firstOption;
    private float time;

    private final InputAdapter typing = new InputAdapter() {
        @Override
        public boolean keyTyped(char character) {
            if (!line.isOpen()) {
                slash |= character == '/';
                return false;
            }
            // As a character, unlike as a key, backspace repeats while held.
            if (character == '\b') line.erase();
            else if (character >= ' ' && character != 127) line.type(character);
            return true;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (!line.isOpen()) return false;
            switch (keycode) {
                case Keys.ENTER, Keys.NUMPAD_ENTER -> line.submit();
                case Keys.ESCAPE -> line.cancel();
                case Keys.TAB -> line.complete(UIUtils.shift() ? -1 : 1);
                case Keys.UP -> line.move(-1);
                case Keys.DOWN -> line.move(1);
                default -> {
                }
            }
            return true;
        }
    };

    public ConsoleSystem(GamePixels canvas, Controls controls, CommandLine line, BooleanSupplier covered,
                         Consumer<String> send) {
        this.canvas = canvas;
        this.controls = controls;
        this.line = line;
        this.covered = covered;
        this.send = send;
    }

    public InputProcessor typing() {
        return typing;
    }

    /**
     * Shows what the server answered to a command.
     */
    public void reply(Protocol.CommandReply reply) {
        replies.addFirst(new Reply(Text.get(reply.text, (Object[]) reply.args), reply.failed));
        if (replies.size() > MAX_REPLIES) replies.removeLast();
    }

    @Override
    public void update(World world, float delta) {
        time += delta;
        for (var reply : replies) reply.age += delta;
        if (line.isOpen()) line.finish().ifPresent(send);
        else if (!covered.getAsBoolean() && (slash || controls.justPressed(Action.CONSOLE))) line.open();
        slash = false;

        boolean open = line.isOpen();
        if (!open && replies.stream().noneMatch(reply -> reply.age < LINGER)) return;
        var kit = canvas.kit();
        kit.beginScreen();
        int top = canvas.height();
        if (open) top = drawHelp(drawLine(top));
        for (var reply : replies) {
            if (!open && reply.age >= LINGER) break;
            top = rows(reply.text, top, reply.failed ? Palette.DENIED : Color.WHITE);
        }
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    /**
     * The line being typed, dimmed after it what Tab would add, its start cut off if it is too long; returns the bottom
     * of what was drawn.
     */
    private int drawLine(int top) {
        var text = "/" + line.text();
        var missing = line.missing();
        var font = canvas.kit().font();
        // A minimised window has no room even for the cursor.
        while (!text.isEmpty() && font.width(text + missing + "_") > canvas.width() - 2 * PAD) text = text.substring(1);
        int bottom = row(text + ((int) (time / BLINK) % 2 == 0 ? "_" : ""), top, Color.WHITE);
        // Where the cursor starts, which counts the gap after the last letter.
        int end = font.width(text + "_") - font.width("_");
        if (!missing.isEmpty()) canvas.text(missing, PAD + end, bottom + BASELINE, Palette.DETAIL);
        return bottom;
    }

    /**
     * What the last word can be, scrolled to the highlighted one, or else how the command is written.
     */
    private int drawHelp(int top) {
        var options = line.options();
        if (options.isEmpty()) {
            var usage = Syntaxes.usage(line.text());
            return usage.isEmpty() ? top : rows(usage, top, Palette.DETAIL);
        }
        int chosen = Math.max(0, line.chosen());
        firstOption = Math.clamp(firstOption, Math.max(0, chosen - MAX_OPTIONS + 1), chosen);
        for (int i = firstOption; i < Math.min(options.size(), firstOption + MAX_OPTIONS); i++)
            top = row(options.get(i), top, i == line.chosen() ? Palette.GOLD : Palette.DETAIL);
        return top;
    }

    private int rows(String text, int top, Color color) {
        for (var part : TextWrap.lines(canvas.kit().font(), text, canvas.width() - 2 * PAD)) top = row(part, top, color);
        return top;
    }

    /**
     * One line of text on a panel as wide as the window, under {@code top}; returns its bottom.
     */
    private int row(String text, int top, Color color) {
        canvas.fill(Palette.OUTLINE, 0, top - ROW, canvas.width(), ROW);
        canvas.text(text, PAD, top - ROW + BASELINE, color);
        return top - ROW;
    }

    private static final class Reply {
        final String text;
        final boolean failed;
        /**
         * Seconds since it came.
         */
        float age;

        Reply(String text, boolean failed) {
            this.text = text;
            this.failed = failed;
        }
    }
}
