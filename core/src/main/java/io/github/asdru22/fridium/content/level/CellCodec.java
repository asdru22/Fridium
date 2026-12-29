package io.github.asdru22.fridium.content.level;

/**
 * A row of palette indices as a string of {@code 0-9a-zA-Z}, one character per cell, so a map file takes little more
 * than a byte per tile. A palette too big for one character writes two per cell, most significant first; which of the
 * two a row uses shows in its length, so no flag is stored.
 */
final class CellCodec {
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = ALPHABET.length();

    private CellCodec() {
    }

    /**
     * {@code cells} as a row, each an index into a palette of {@code kinds} entries.
     *
     * @throws IllegalArgumentException if the palette is too big even for two characters
     */
    static String encode(int[] cells, int kinds) {
        if (kinds > BASE * BASE) throw new IllegalArgumentException("A map holds at most " + BASE * BASE + " kinds");
        boolean wide = kinds > BASE;
        var row = new StringBuilder(cells.length * (wide ? 2 : 1));
        for (int cell : cells) {
            if (wide) row.append(ALPHABET.charAt(cell / BASE));
            row.append(ALPHABET.charAt(cell % BASE));
        }
        return row.toString();
    }

    /**
     * The {@code width} indices {@code row} holds.
     *
     * @throws IllegalArgumentException if {@code row} is not {@code width} cells long or has a character outside the
     *                                  alphabet
     */
    static int[] decode(String row, int width) {
        if (row.length() != width && row.length() != 2 * width)
            throw new IllegalArgumentException("not " + width + " wide");
        int size = row.length() == width ? 1 : 2;
        var cells = new int[width];
        for (int i = 0; i < row.length(); i++) {
            int digit = ALPHABET.indexOf(row.charAt(i));
            if (digit < 0) throw new IllegalArgumentException("bad character '" + row.charAt(i) + "'");
            cells[i / size] = cells[i / size] * BASE + digit;
        }
        return cells;
    }
}
