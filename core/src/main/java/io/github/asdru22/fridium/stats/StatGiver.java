package io.github.asdru22.fridium.stats;

/**
 * Something that gives stat modifiers, all tagged with one {@link Source} so they can be taken away together: a worn
 * item, a timed effect.
 */
public interface StatGiver {
    Source source();

    StatNode stats();

}
