package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Input.Buttons;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.ui.Ui;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DoorWindowSystemTest {
    /**
     * With nothing to draw on or send through, any widget handled in the opening frame would throw.
     */
    @Test
    void theOpeningClickPressesNothingInTheWindow() {
        var raw = new ScriptedRawInput();
        var ui = new Ui(raw, null, null);
        var window = new DoorWindowSystem(null, new Controls(new Settings(), raw), ui, null, () -> 7, () -> false);
        var world = new World().addSystem(window);
        var door = new DoorStateComponent();
        door.waiting = List.of("bob");
        world.spawn()
            .addComponent(ReplicaComponent.class, new ReplicaComponent(7, NetKind.DOOR, 0))
            .addComponent(DoorStateComponent.class, door);

        raw.pressButton(Buttons.LEFT);
        world.update(0.01f);
        assertTrue(window.isOpen());
        assertTrue(ui.takesMouse(), "the click does not reach the game either");
    }
}
