package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What a window's service is told, whichever window it is.
 */
class NpcServicesTest {
    private final List<String> told = new ArrayList<>();
    private final NpcService service = new NpcService() {
        @Override
        public void listen(MessageHandlers<Integer> handlers) {
            told.add("listen");
        }

        @Override
        public void met(Entity npc, Collection<Player> party) {
            told.add("met " + party.size());
        }

        @Override
        public void opened(int connection, Entity npc) {
            told.add("opened " + connection);
        }

        @Override
        public void bagGrew(int connection) {
            told.add("bag " + connection);
        }
    };

    /**
     * Another window's, which is open for nobody.
     */
    private final NpcService other = new NpcService() {
        @Override
        public void listen(MessageHandlers<Integer> handlers) {
        }

        @Override
        public void opened(int connection, Entity npc) {
            told.add("other");
        }

        @Override
        public void bagGrew(int connection) {
            told.add("other");
        }
    };

    @Test
    void theOpenWindowHearsOfNewItemsAndAnNpcMeetsThePartyOnce() {
        var world = new World();
        var npc = Npc.spawn(world, Npcs.MERCHANT, 1, 1);
        var hero = world.spawn();
        var npcs = new NpcServices(new RecordingOutbox(1), Map.of(NpcWindow.TRADE, service, NpcWindow.ENCHANT, other, NpcWindow.RAISE, other, NpcWindow.RESET, other),
            new MessageHandlers<>());
        npcs.meet(world, List.of());
        var player = new Player("a", "a", HeroSheet.of(HeroStart.basic(HeroClass.MAGE)));
        npcs.meet(world, List.of(player));
        npcs.meet(world, List.of(player, player));
        npcs.bagGrew(1, hero);
        hero.addComponent(VisitComponent.class, new VisitComponent(npc));
        npcs.bagGrew(1, hero);
        assertEquals(List.of("listen", "met 1", "bag 1"), told);
    }

    @Test
    void aWindowNobodyServesIsNoticedAtOnce() {
        assertThrows(IllegalArgumentException.class,
            () -> new NpcServices(new RecordingOutbox(), Map.of(NpcWindow.TRADE, service), new MessageHandlers<>()));
    }
}
