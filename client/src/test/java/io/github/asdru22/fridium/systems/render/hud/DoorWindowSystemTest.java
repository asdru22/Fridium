package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.Input.Buttons;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.components.level.DoorStateComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.ReplicaComponent;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DoorWindowSystemTest {
    private final ScriptedRawInput raw = new ScriptedRawInput();
    private final List<Protocol.LeaveBehind> sent = new ArrayList<>();
    private final List<SoundRef> heard = new ArrayList<>();
    private final DoorWindowSystem window =
        new DoorWindowSystem(new Controls(new Settings(), raw), sent::add, () -> 7, () -> false, heard::add);
    private final World world = new World().addSystem(window);
    private final DoorStateComponent door = new DoorStateComponent();

    @BeforeEach
    void clickTheDoor() {
        door.waiting = List.of("ann", "bob");
        world.spawn()
            .addComponent(ReplicaComponent.class, new ReplicaComponent(7, NetKind.PROP, Props.DOOR.id(), 0))
            .addComponent(DoorStateComponent.class, door);
        raw.pressButton(Buttons.LEFT);
        world.update(0.01f);
    }

    @Test
    void aClickOnAWaitingDoorOnlyOpensTheWindow() {
        assertTrue(window.isOpen());
        assertEquals(List.of("ann", "bob"), window.waiting());
        assertNull(window.leaving());
        assertTrue(sent.isEmpty());
    }

    @Test
    void leavingBehindIsAskedFirst() {
        window.ask(1);
        assertEquals("bob", window.leaving());
        assertTrue(sent.isEmpty());
        window.confirm();
        assertEquals(1, sent.size());
        assertEquals(1, sent.getFirst().index);
        assertEquals("bob", sent.getFirst().name);
        assertNull(window.leaving());
        assertTrue(window.isOpen());
    }

    @Test
    void backLeavesTheQuestionThenTheWindow() {
        window.ask(0);
        assertTrue(window.back());
        assertNull(window.leaving());
        assertTrue(window.back());
        assertFalse(window.isOpen());
        assertFalse(window.back());
        assertTrue(sent.isEmpty());
    }

    @Test
    void openingAndClosingAreHeardOnce() {
        window.close();
        window.close();
        assertEquals(List.of(Sounds.UI_OPEN, Sounds.UI_CLOSE), heard);
    }

    @Test
    void closesOnceTheDoorWaitsForNobody() {
        window.ask(0);
        door.waiting = List.of();
        world.update(0.01f);
        assertFalse(window.isOpen());
        assertNull(window.leaving());
    }
}
