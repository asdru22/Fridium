package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.NpcWindow;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.MessageHandlers;
import io.github.asdru22.fridium.net.Outbox;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.systems.npc.VisitSystem;

import java.util.Collection;
import java.util.Map;

/**
 * Server side, one per {@link Match}: joins the NPCs of its world to what their windows do, one {@link NpcService} per
 * {@link NpcWindow}. Tells each client when a window opens or closes, as the {@link VisitSystem} says, and the service
 * of an open window what it must know. Tick thread only.
 */
final class NpcServices implements VisitSystem.Listener {
    private final Outbox outbox;
    private final Map<NpcWindow, NpcService> services;
    private boolean met;

    /**
     * @throws IllegalArgumentException if a window has no service
     */
    NpcServices(Outbox outbox, Map<NpcWindow, NpcService> services, MessageHandlers<Integer> handlers) {
        for (var window : NpcWindow.values())
            if (!services.containsKey(window)) throw new IllegalArgumentException("No service for " + window);
        this.outbox = outbox;
        this.services = Map.copyOf(services);
        this.services.values().forEach(service -> service.listen(handlers));
    }

    /**
     * Has every NPC of {@code world} meet {@code party}, the first time it is not empty. Not as the match is made: who
     * plays in it is known only once everyone came in.
     */
    void meet(World world, Collection<Player> party) {
        if (met || party.isEmpty()) return;
        met = true;
        world.eachEntity(NpcComponent.class, (npc, who) -> service(who.def()).met(npc, party));
    }

    /**
     * {@code npc} came into the world after it was made, as one summoned does: it meets {@code party} now, or with the
     * others if they have not yet.
     */
    void came(Entity npc, Collection<Player> party) {
        if (met) service(npc.getComponent(NpcComponent.class).orElseThrow().def()).met(npc, party);
    }

    /**
     * Items were added to the bag of {@code hero}, the player's of {@code connection}: the window it has open, if any,
     * hears of it.
     */
    void bagGrew(int connection, Entity hero) {
        hero.getComponent(VisitComponent.class).flatMap(visit -> visit.npc().getComponent(NpcComponent.class))
            .ifPresent(who -> service(who.def()).bagGrew(connection));
    }

    @Override
    public void opened(Entity hero, Entity npc) {
        hero.getComponent(ClientConnectionComponent.class).ifPresent(c -> {
            var def = npc.getComponent(NpcComponent.class).orElseThrow().def();
            service(def).opened(c.connectionId(), npc);
            var visit = new Protocol.NpcVisit();
            visit.npc = npc.getComponent(NetIdComponent.class).orElseThrow().id();
            visit.kind = def.id();
            outbox.toOne(c.connectionId(), visit);
        });
    }

    @Override
    public void closed(Entity hero) {
        hero.getComponent(ClientConnectionComponent.class).ifPresent(c -> {
            var visit = new Protocol.NpcVisit();
            visit.npc = Protocol.NpcVisit.NONE;
            outbox.toOne(c.connectionId(), visit);
        });
    }

    private NpcService service(NpcDef def) {
        return services.get(def.window());
    }
}
