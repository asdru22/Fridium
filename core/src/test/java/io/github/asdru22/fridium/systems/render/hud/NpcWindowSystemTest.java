package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NpcWindowSystemTest {
    private final List<Protocol.LeaveNpc> sent = new ArrayList<>();
    private final List<SoundRef> heard = new ArrayList<>();
    private final NpcWindowSystem window = new NpcWindowSystem(sent::add, heard::add);
    private final World world = new World().addSystem(window);

    private void visit(int npc) {
        var visit = new Protocol.NpcVisit();
        visit.npc = npc;
        visit.kind = npc == Protocol.NpcVisit.NONE ? null : Npcs.MERCHANT.id();
        window.visit(visit);
    }

    private void deny() {
        var denied = new Protocol.Denied();
        denied.reason = Txt.TRADE_BAG_FULL;
        window.denied(denied);
    }

    @Test
    void theServerOpensAndClosesIt() {
        assertFalse(window.isOpen());
        visit(7);
        assertTrue(window.shows(NpcWindow.TRADE));
        assertEquals(Npcs.MERCHANT, window.npc());
        visit(Protocol.NpcVisit.NONE);
        assertFalse(window.isOpen() || window.shows(NpcWindow.TRADE));
        assertTrue(sent.isEmpty(), "the server knows already");
        assertEquals(List.of(Sounds.UI_OPEN, Sounds.UI_CLOSE), heard);
    }

    @Test
    void thePlayerClosesItAndTheServerIsTold() {
        visit(7);
        assertTrue(window.back());
        assertFalse(window.isOpen());
        assertEquals(1, sent.size());
        assertFalse(window.back());
        window.close();
        // As the server closes one the player just closed.
        visit(Protocol.NpcVisit.NONE);
        assertEquals(1, sent.size());
        assertEquals(List.of(Sounds.UI_OPEN, Sounds.UI_CLOSE), heard);
    }

    @Test
    void aRefusalShowsForAWhileWhileOpen() {
        deny();
        assertNull(window.refusal());
        visit(7);
        assertNull(window.refusal());
        deny();
        world.update(NpcWindowSystem.REFUSAL_SECONDS / 2);
        assertEquals(Txt.TRADE_BAG_FULL, window.refusal());
        world.update(NpcWindowSystem.REFUSAL_SECONDS);
        assertNull(window.refusal());
        deny();
        window.close();
        visit(7);
        assertNull(window.refusal());
    }
}
