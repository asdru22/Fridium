package io.github.asdru22.fridium.content.props;

import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * What a prop is drawn as at one time: a still sprite, a strip of frames shown over and over, or an idling character.
 *
 * @param sprite     the sprite, or the strip that holds all frames
 * @param frameWidth pixels each frame of the strip is wide; 0 for a still sprite and for a character
 * @param frameTime  seconds each frame of the strip is shown; 0 as above
 * @param character  whether the sprite is a character's strip, which has frames for more than idling and is outlined
 */
public record PropPicture(SpriteRef sprite, int frameWidth, float frameTime, boolean character) {
    static PropPicture still(SpriteRef sprite) {
        return new PropPicture(sprite, 0, 0, false);
    }

    static PropPicture strip(SpriteRef sprite, int frameWidth, float frameTime) {
        return new PropPicture(sprite, frameWidth, frameTime, false);
    }

    static PropPicture character(SpriteRef sprite) {
        return new PropPicture(sprite, 0, 0, true);
    }
}
