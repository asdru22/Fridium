package io.github.asdru22.fridium.sprites;

/**
 * The name of a sprite in the atlas: its path under {@code sprites/} without the extension, such as
 * {@code blocks/grass_block}. Only a name, no texture, so the server may hold one. Take them from {@link Sprites}, which the
 * build generates from the files, so a sprite that does not exist is a compile error; only those of a block's variants
 * are found by name. A sprite nobody drew yet is {@link Sprites#MISSING}, written out where it is used.
 *
 * @param name path of the sprite, without the {@code _N} frame suffix
 */
public record SpriteRef(String name) {
    public SpriteRef {
        if (name == null || name.isEmpty()) throw new IllegalArgumentException("Empty sprite name");
    }
}
