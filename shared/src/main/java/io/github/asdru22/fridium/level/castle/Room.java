package io.github.asdru22.fridium.level.castle;

/**
 * A room of a castle.
 *
 * @param area    its floor
 * @param heading the way it is entered, along which it is laid out
 * @param at      which room of the way it is, counted from the first, or which one a side room hangs off
 */
record Room(Area area, Heading heading, int at) {
}
