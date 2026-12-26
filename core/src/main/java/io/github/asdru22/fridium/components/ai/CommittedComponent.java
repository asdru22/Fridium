package io.github.asdru22.fridium.components.ai;

import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Server side: the mob is in the middle of something it does not leave for anyone, such as a rush. Chasing, roaming and
 * strikes leave it alone, each keeping its state, and go on once this is gone. Whoever adds it takes it away.
 */
public final class CommittedComponent implements ControlComponent {
}
