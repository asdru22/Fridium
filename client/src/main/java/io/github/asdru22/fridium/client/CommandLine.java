package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.command.Syntaxes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The command being typed in a game, without its leading slash: editing, the lines sent before, and completing the last
 * word to one of its {@link #options}, of which one is highlighted. Keys arrive between frames, so {@link #submit} and
 * {@link #cancel} only ask for the line to close: it stays open until {@link #finish}, late in the frame, so nothing
 * else in it acts on the same press.
 */
public final class CommandLine {
    private static final int MAX_LENGTH = 100;

    private final List<String> history = new ArrayList<>();
    private String text = "";
    private boolean open, submitted, cancelled;
    /**
     * The line of {@link #history} shown; its size for the new one.
     */
    private int shown;
    /**
     * What the last word can be, and which of it is highlighted, or -1 for none.
     */
    private List<String> options = List.of();
    private int chosen = -1;
    /**
     * Whether {@link #complete} put the highlighted option in the line, so that it goes on to the next.
     */
    private boolean completed;

    public boolean isOpen() {
        return open;
    }

    /**
     * Starts an empty line.
     */
    public void open() {
        open = true;
        submitted = cancelled = false;
        edit("");
    }

    public String text() {
        return text;
    }

    public List<String> options() {
        return options;
    }

    /**
     * Index in {@link #options} of the highlighted one, or -1.
     */
    public int chosen() {
        return chosen;
    }

    /**
     * What {@link #complete} would add to the line as it is, empty if it would change what is there.
     */
    public String missing() {
        if (chosen < 0) return "";
        var word = text.substring(wordStart());
        var option = options.get(chosen);
        return option.startsWith(word) ? option.substring(word.length()) : "";
    }

    public void type(char c) {
        // The slash is drawn already.
        if (c == '/' && text.isEmpty() || text.length() >= MAX_LENGTH) return;
        edit(text + c);
    }

    public void erase() {
        if (!text.isEmpty()) edit(text.substring(0, text.length() - 1));
    }

    /**
     * Makes the last word the highlighted option, or, if it was made that already, the one {@code step} (1 or -1)
     * further, going around at the ends.
     */
    public void complete(int step) {
        if (options.isEmpty()) return;
        if (completed || chosen < 0) highlight(step);
        text = text.substring(0, wordStart()) + options.get(chosen);
        completed = true;
        shown = history.size();
    }

    /**
     * Down (1) or up (-1): highlights the next option without writing it, going around at the ends. Goes through the
     * lines sent before instead when there are no options, while one of those lines is shown unchanged, and up from the
     * top of an empty line.
     */
    public void move(int step) {
        boolean aboveAll = step < 0 && text.isEmpty() && chosen <= 0 && !history.isEmpty();
        if (options.isEmpty() || shown < history.size() || aboveAll) {
            recall(step);
            return;
        }
        highlight(step);
        completed = false;
    }

    public void submit() {
        submitted = true;
    }

    public void cancel() {
        cancelled = true;
    }

    /**
     * Closes the line if that was asked for, and returns it if it was submitted and says something.
     */
    public Optional<String> finish() {
        if (!open || !submitted && !cancelled) return Optional.empty();
        open = false;
        var line = text.strip();
        if (cancelled || line.isEmpty()) return Optional.empty();
        if (history.isEmpty() || !history.getLast().equals(line)) history.add(line);
        return Optional.of(line);
    }

    /**
     * Shows the line sent {@code step} lines later than the one shown, earlier when negative; past the newest, an empty
     * one. No option of an earlier line is highlighted, as {@link #move} does not go through them.
     */
    private void recall(int step) {
        int next = Math.clamp(shown + step, 0, history.size());
        // Nothing further that way: what was typed stays.
        if (next == shown) return;
        if (next == history.size()) {
            edit("");
            return;
        }
        write(history.get(next));
        shown = next;
        chosen = -1;
    }

    private void highlight(int step) {
        if (chosen < 0) chosen = step > 0 ? 0 : options.size() - 1;
        else chosen = Math.floorMod(chosen + step, options.size());
    }

    /**
     * Makes {@code line} the new one, whichever was shown.
     */
    private void edit(String line) {
        write(line);
        shown = history.size();
    }

    private void write(String line) {
        text = line;
        options = Syntaxes.complete(line);
        chosen = options.isEmpty() ? -1 : 0;
        completed = false;
    }

    /**
     * Where in the text its last word starts.
     */
    private int wordStart() {
        return text.lastIndexOf(' ') + 1;
    }
}
