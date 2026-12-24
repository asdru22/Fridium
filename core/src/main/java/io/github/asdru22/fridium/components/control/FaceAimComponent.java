package io.github.asdru22.fridium.components.control;

/**
 * Its entity faces where it aims ({@link AimComponent}) instead of where it walks, as a hero behind a raised guard does.
 * Server side given and taken by the effect that raises it; mirrored onto the replica by {@code FaceAimField}, so the
 * own hero turns with the mouse at once.
 */
public final class FaceAimComponent implements ControlComponent {
}
