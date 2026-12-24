package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.command.Syntaxes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The command being typed in a game, without its leading slash: editing, the lines sent before, and completing the last
 * word. Keys arrive between frames, so {@link #submit} and {@link #cancel} only ask for the line to close: it stays
 * open until {@link #finish}, late in the frame, so nothing else in it acts on the same press.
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
     * What the last word can be, and which of it {@link #complete} put there, or -1.
     */
    private List<String> options = List.of();
    private int chosen = -1;

    public boolean isOpen() {
        return open;
    }

    /**
     * Starts an empty line.
     */
    public void open() {
        open = true;
        submitted = cancelled = false;
        shown = history.size();
        write("");
    }

    public String text() {
        return text;
    }

    public List<String> options() {
        return options;
    }

    /**
     * Index in {@link #options} of the word completed to, or -1.
     */
    public int chosen() {
        return chosen;
    }

    public void type(char c) {
        // The slash is drawn already.
        if (c == '/' && text.isEmpty() || text.length() >= MAX_LENGTH) return;
        write(text + c);
    }

    public void erase() {
        if (!text.isEmpty()) write(text.substring(0, text.length() - 1));
    }

    /**
     * Makes the last word the next of {@link #options}, starting over after the last.
     */
    public void complete() {
        if (options.isEmpty()) return;
        chosen = (chosen + 1) % options.size();
        text = text.substring(0, text.lastIndexOf(' ') + 1) + options.get(chosen);
    }

    /**
     * Shows the line sent {@code step} lines later than the one shown, earlier when negative; past the newest, an empty
     * one.
     */
    public void recall(int step) {
        shown = Math.clamp(shown + step, 0, history.size());
        write(shown < history.size() ? history.get(shown) : "");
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

    private void write(String line) {
        text = line;
        options = Syntaxes.complete(line);
        chosen = -1;
    }
}
