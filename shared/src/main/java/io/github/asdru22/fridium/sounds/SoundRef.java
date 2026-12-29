package io.github.asdru22.fridium.sounds;

import java.util.List;

/**
 * The name of a sound effect: its path under {@code assets/sounds/} without the extension, such as {@code combat/hit}.
 * Only a name, no audio, so the server and content may hold one. Take them from {@link Sounds}, which the build generates
 * from the files, so a sound that does not exist is a compile error.
 *
 * @param name  path of the sound, without the {@code _N} variant suffix
 * @param files the files it is played from, one picked at random each time, named as {@code name} is
 */
public record SoundRef(String name, List<String> files) {
    public SoundRef {
        if (name == null || name.isEmpty()) throw new IllegalArgumentException("Empty sound name");
        files = List.copyOf(files);
        if (files.isEmpty()) throw new IllegalArgumentException("Sound " + name + " has no file");
    }
}
